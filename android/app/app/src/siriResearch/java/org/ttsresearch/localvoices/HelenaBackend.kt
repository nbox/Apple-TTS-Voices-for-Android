package org.ttsresearch.localvoices

import android.util.Log
import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.nio.IntBuffer
import java.nio.LongBuffer
import java.util.Random

/** Concrete Helena1068 CLC -> own six Tacotron graphs -> own row-major h448.
 * Different source I/O, stepwise attention, RF2/history4 and no prenet dropout.
 * The existing typed ONNX/native mechanisms are reused, not a general Nitro VM.
 */
internal class HelenaOnnxPipeline(private val folder:File,private val luisa:Boolean=false,private val francesca:Boolean=false,private val oren:Boolean=false,private val minji:Boolean=false,private val xander:Boolean=false):AutoCloseable {
    // Five exact source contracts only, not a model/plugin registry.
    private val dropout=luisa || francesca || oren || minji || xander
    private val receptive=if(francesca)4 else 2
    private val historyFrames=if(francesca)8 else 4
    private val voice=if(xander) "Xander" else if(minji) "Minji" else if(oren) "Oren" else if(francesca) "Francesca" else if(luisa) "Luisa" else "Helena"
    private val env=OrtEnvironment.getEnvironment().also { it.setTelemetry(false) }
    private val sessions=mutableMapOf<String,OrtSession>()
    private val table=JSONObject(File(folder,if(xander) "xander-text-tables.json" else if(minji) "minji-text-tables.json" else if(oren) "oren-text-tables.json" else if(francesca) "francesca-text-tables.json" else if(luisa) "luisa-text-tables.json" else "helena-text-tables.json").readText())
    private val symbols=table.getJSONObject("phone_map").let { p -> p.keys().asSequence().associateWith { p.getInt(it) } }
    private val stepNames=table.getJSONArray("step_outputs").let { p -> List(p.length()) { p.getString(it) } }
    init {
        try {
            check(listOf(luisa,francesca,oren,minji,xander).count { it }<=1)
            check(table.getInt("schema")==1 && table.getString("voice")==voice && table.getString("locale")== (if(xander) "en-ZA" else if(minji) "ko-KR" else if(oren) "ja-JP" else if(francesca) "it-IT" else if(luisa) "es-ES" else "de-DE"))
            check(table.getInt("content_version")== (if(xander)1045 else if(minji)1039 else if(oren)1033 else if(francesca)1061 else if(luisa) 1011 else 1068))
            check(table.getInt("streaming_receptive_field")==receptive &&
                table.getInt("history_frames")==historyFrames && table.getInt("frame_size")==240 && table.getInt("sample_rate")==24000 && stepNames.size==9)
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(1);options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT)
                for(name in listOf("encoder","memory","location","context","decoder-step","postnet"))
                    sessions[name]=env.createSession(File(folder,"tacotron-$name.onnx").path,options)
            }
        } catch(t:Throwable) { close();throw t }
    }
    override fun close() { sessions.values.forEach { it.close() };sessions.clear() }
    private data class Value(val data:Any,val shape:LongArray) {
        fun floats()=data as FloatArray
        fun longs()=data as LongArray
        fun boolean()=(data as BooleanArray).single()
        fun shape(vararg expected:Long):Value {
            check(shape.contentEquals(expected)) { "Pinned Helena graph geometry changed" };return this
        }
    }
    private fun f(data:FloatArray,vararg shape:Long)=Value(data,shape)
    private fun l(data:LongArray,vararg shape:Long)=Value(data,shape)
    private fun bool(value:Boolean)=Value(booleanArrayOf(value),longArrayOf(1))
    private fun run(name:String,values:Map<String,Value>,outputs:Set<String>):Map<String,Value> {
        val inputs=mutableMapOf<String,OnnxTensor>()
        try {
            for((key,value) in values) inputs[key]=when(val data=value.data) {
                is FloatArray->OnnxTensor.createTensor(env,FloatBuffer.wrap(data),value.shape)
                is IntArray->OnnxTensor.createTensor(env,IntBuffer.wrap(data),value.shape)
                is LongArray->OnnxTensor.createTensor(env,LongBuffer.wrap(data),value.shape)
                is BooleanArray->OnnxTensor.createTensor(env,ByteBuffer.wrap(ByteArray(data.size) { if(data[it]) 1.toByte() else 0.toByte() }),value.shape,OnnxJavaType.BOOL)
                else->error("Unsupported concrete Helena input type")
            }
            val session=sessions.getValue(name)
            check(inputs.keys==session.inputNames) { "Pinned Helena $name input contract changed" }
            return session.run(inputs,outputs).use { result -> outputs.associateWith { key ->
                val tensor=result.get(key).orElseThrow { IllegalStateException("Missing Helena output $key") } as OnnxTensor
                val info=tensor.info
                check(info.shape.all { it in 0..65536 } && info.shape.fold(1L) { size,dim -> size*dim }<=512*1024) { "Unbounded Helena output" }
                val data:Any=when(info.type) {
                    OnnxJavaType.FLOAT->tensor.floatBuffer.let { b -> FloatArray(b.remaining()).also { b.get(it);check(it.all(Float::isFinite)) } }
                    OnnxJavaType.INT64->tensor.longBuffer.let { b -> LongArray(b.remaining()).also { b.get(it) } }
                    OnnxJavaType.BOOL->tensor.byteBuffer.let { b -> BooleanArray(b.remaining()) { b.get().toInt()!=0 } }
                    else->error("Unexpected source Helena output type ${info.type}")
                }
                Value(data,info.shape.copyOf())
            } }
        } finally { inputs.values.forEach { it.close() } }
    }

    fun synthesize(chunk:MauiBridge.SourceChunk,parameters:SpeechParameters,canceled:()->Boolean):ShortArray? {
        require(parameters.pitch==100) { "$voice: высота фиксирована100%" }
        if(canceled()) return null
        val phones=if(dropout) LuisaPhones.sourceChunkIds(chunk,symbols,francesca=francesca,oren=oren,minji=minji,xander=xander) else HelenaPhones.sourceChunkIds(chunk,symbols)
        val count=phones.size.toLong()
        val encoder=run("encoder",mapOf("input" to Value(phones,longArrayOf(1,count))),setOf("encoder_output"))
            .getValue("encoder_output").shape(1,count,1024)
        val memory=run("memory",mapOf("encoder_output" to encoder),setOf("alignment","attention_keys"))
        var alignment=memory.getValue("alignment").shape(1,count)
        val keys=memory.getValue("attention_keys").shape(1,count,128)
        val state=if(dropout) mutableMapOf("nespresso_input_10" to f(FloatArray(1024),1,1024),
            "nespresso_input_12" to keys,"nespresso_input_13" to f(FloatArray(1024),1,1024),
            "nespresso_input_14" to bool(false),"nespresso_input_15" to alignment,
            "nespresso_input_16" to f(FloatArray(1024),1,1024),"nespresso_input_17" to f(FloatArray(1024),1,1024),
            "nespresso_input_19" to f(floatArrayOf(.9f),1),"nespresso_input_20" to f(FloatArray(1024),1,1024),
            "nespresso_input_21" to f(FloatArray(81),1,81))
        else mutableMapOf("nespresso_input_10" to keys,"nespresso_input_12" to f(floatArrayOf(.9f),1),
            "nespresso_input_13" to f(FloatArray(1024),1,1024),"nespresso_input_14" to f(FloatArray(1024),1,1024),
            "nespresso_input_16" to f(FloatArray(81),1,81),"nespresso_input_17" to f(FloatArray(1024),1,1024),
            "nespresso_input_18" to f(FloatArray(1024),1,1024),"nespresso_input_19" to bool(false),
            "nespresso_input_20" to alignment,"nespresso_input_21" to f(FloatArray(1024),1,1024))
        val random=Random(if(xander)1045L else if(minji)1039L else if(oren)1033L else if(francesca)1061L else if(luisa) 1011L else 1068L);var history=FloatArray(0);val emitted=mutableListOf<FloatArray>();var frames=0;var finished=false
        for(block in 0 until 80) {
            val rows=mutableListOf<FloatArray>()
            for(index in 0 until 5) {
                if(canceled()) return null
                val location=run("location",mapOf("previous_alignment" to alignment),setOf("location_features","location_shape"))
                state["nespresso_input_11"]=l(location.getValue("location_shape").shape(3).longs().copyOfRange(0,2),2)
                state[if(dropout) "nespresso_input_18" else "nespresso_input_15"]=location.getValue("location_features").shape(1,count,32)
                if(dropout) {
                    state["dropout_uniform1"]=f(FloatArray(256) { random.nextFloat() },1,256)
                    state["dropout_uniform2"]=f(FloatArray(256) { random.nextFloat() },1,256)
                }
                state["attention_standard_normal"]=f(FloatArray(phones.size) { random.nextGaussian().toFloat() },1,count)
                val output=run("decoder-step",state,stepNames.toSet());val out=stepNames.map { output.getValue(it) }
                val context=run("context",mapOf("previous_alignment" to alignment,
                    "shifted_residual" to f(out[1].floats().copyOfRange(0,phones.size),1,count),
                    "encoder_output" to encoder,"attention_probability" to out[3]),setOf("alignment","context"))
                alignment=context.getValue("alignment").shape(1,count)
                val packed=out[4].floats();check(packed.size==162) { "Helena decoder no longer emits two81-feature frames" }
                rows+=packed.copyOfRange(0,80)+packed.copyOfRange(81,161)
                finished=out[0].shape(1,1).boolean()
                if(dropout) {
                    state["nespresso_input_10"]=out[7];state["nespresso_input_13"]=out[5]
                    state["nespresso_input_14"]=bool(finished);state["nespresso_input_15"]=alignment
                    state["nespresso_input_16"]=out[2];state["nespresso_input_17"]=out[6]
                    state["nespresso_input_20"]=context.getValue("context");state["nespresso_input_21"]=out[8]
                } else {
                    state["nespresso_input_13"]=context.getValue("context");state["nespresso_input_14"]=out[7]
                    state["nespresso_input_16"]=out[8];state["nespresso_input_17"]=out[6];state["nespresso_input_18"]=out[5]
                    state["nespresso_input_19"]=bool(finished);state["nespresso_input_20"]=alignment;state["nespresso_input_21"]=out[2]
                }
                if(finished) break
            }
            val raw=FloatArray(rows.size*160) { rows[it/160][it%160] };val postInput=history+raw;val total=postInput.size/80
            val refined=run("postnet",mapOf("nespresso_input_31" to f(postInput,1,total.toLong(),80)),setOf("postnet_mel"))
                .getValue("postnet_mel").shape(1,total.toLong(),80).floats()
            check(refined.all { it in .1f..1f }) { "Helena source clipping changed" }
            val head=if(block==0) 0 else receptive;val tail=if(finished) 0 else receptive
            check(head+tail<=total)
            val value=refined.copyOfRange(head*80,(total-tail)*80);emitted+=value;frames+=value.size/80
            if(frames>800) throw SimoneTextFrontend.UnsupportedText("$voice: превышена длина звукового фрагмента")
            history=postInput.copyOfRange(maxOf(0,postInput.size-historyFrames*80),postInput.size)
            if(finished) break
        }
        if(!finished || frames !in 1..800) throw SimoneTextFrontend.UnsupportedText("$voice: исходная акустическая последовательность не завершена")
        if(canceled()) return null
        val mel=FloatArray(frames*80);var offset=0
        for(block in emitted) { block.copyInto(mel,offset);offset+=block.size }
        val profile=if(xander) "siri-xander-neural-1045 locale=en-ZA" else if(minji) "siri-minji-neural-1039 locale=ko-KR" else if(oren) "siri-oren-neural-1033 locale=ja-JP" else if(francesca) "siri-francesca-neural-1061 locale=it-IT" else if(luisa) "siri-luisa-neural-1011 locale=es-ES" else "siri-helena-neural-1068 locale=de-DE"
        Log.i("LocalVoices","sourceTacotron profile=$profile phones=${phones.size} frames=$frames liveCLC=true originalMacRuntime=false")
        // The kernel is common row-major h448 code, not Marie's weights.
        val pcm=MarieVocoder.render(mel,frames,File(folder,if(xander) "vocoder-xander1045-h448.weights" else if(minji) "vocoder-minji1039-h448.weights" else if(oren) "vocoder-oren1033-h448.weights" else if(francesca) "vocoder-francesca1061-h448.weights" else if(luisa) "vocoder-luisa1011-h448.weights" else "vocoder-helena1068-h448.weights").path,SimoneCancelGate(canceled)) ?: return null
        if(parameters.rate==100) return pcm
        if(frames !in 2..398) throw SimoneTextFrontend.UnsupportedText("$voice: сократите фрагмент для изменения скорости")
        val changed=SimoneVocoder.changeNaturalRate(FloatArray(pcm.size) { pcm[it]/32767f },parameters.rate,SimoneCancelGate(canceled)) ?: return null
        return ShortArray(changed.size) { (changed[it].coerceIn(-1f,1f)*32767f).toInt().toShort() }
    }
}
