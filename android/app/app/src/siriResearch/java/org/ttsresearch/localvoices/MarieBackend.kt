package org.ttsresearch.localvoices

import android.database.sqlite.SQLiteDatabase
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

/** Only source Marie1076 TorchT + POS/liaison + Tacotron + own h448.
 * No Apple runtime, prerecorded mel, FastSpeech substitution or language guess.
 */
internal class MarieOnnxPipeline(private val folder:File):AutoCloseable {
    private val env=OrtEnvironment.getEnvironment().also { it.setTelemetry(false) }
    private val sessions=mutableMapOf<String,OrtSession>()
    private val table=JSONObject(File(folder,"marie-text-tables.json").readText())
    private val source=table.getJSONObject("source")
    private val target=table.getJSONArray("target").let { values -> List(values.length()) { values.getString(it) } }
    private val pos=MariePartOfSpeech(File(folder,"pos-model").readBytes())
    private val dictionary=SQLiteDatabase.openDatabase(File(folder,"pron-dict.db").path,null,
        SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
    private val dictionaryPhones=mutableListOf<String>()
    private val dictionaryTags=mutableMapOf<String,Int>()
    private val frontend:MarieTextFrontend
    private val stepNames=table.getJSONArray("step_outputs").let { names -> List(names.length()) { names.getString(it) } }
    init {
        try {
            check(table.getInt("schema")==1 && table.getString("voice")=="Marie" && table.getInt("content_version")==1076 &&
                table.getBoolean("source_input_reversed") && table.getInt("bos_row")==0 && table.getInt("eos_row")==0 && target.size==57 &&
                table.getInt("streaming_receptive_field")==4 && table.getInt("frame_size")==240 && table.getInt("sample_rate")==24000)
            dictionary.rawQuery("SELECT value FROM Metadata WHERE name='version'",null).use { rows -> check(rows.moveToFirst() && rows.getString(0)=="3.0") }
            dictionary.rawQuery("SELECT rowid,phon FROM Phoneme ORDER BY rowid",null).use { rows ->
                while(rows.moveToNext()) { check(rows.getInt(0)==dictionaryPhones.size+1);dictionaryPhones+=rows.getString(1) }
            }
            check(dictionaryPhones.size in 1..256)
            dictionary.rawQuery("SELECT rowid,pos FROM PartOfSpeech",null).use { rows ->
                while(rows.moveToNext()) dictionaryTags[rows.getString(1)]=rows.getInt(0)-1
            }
            val phones=table.getJSONObject("phone_map").let { values -> values.keys().asSequence().associateWith { values.getInt(it) } }
            val rawRules=JSONObject(File(folder,"phoneme-rules.json").readText()).getJSONArray("rules")
            val rules=List(rawRules.length()) { index -> rawRules.getJSONObject(index).getJSONArray("strings").let { fields -> List(fields.length()) { fields.getString(it) } } }
            frontend=MarieTextFrontend(phones,rules)
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(1);options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT)
                for(name in listOf("frontend-encoder","frontend-decoder","tacotron-encoder","tacotron-memory",
                        "tacotron-location","tacotron-context","tacotron-decoder-step","tacotron-postnet"))
                    sessions[name]=env.createSession(File(folder,"$name.onnx").path,options)
            }
        } catch(t:Throwable) { close();throw t }
    }
    override fun close() { sessions.values.forEach { it.close() };sessions.clear();dictionary.close() }

    // Typed local I/O for the eight actual source graphs, including BOOL and
    // INT64 shape vectors. No FLOAT cast of length/state/bool inputs.
    private data class Value(val data:Any,val shape:LongArray) {
        fun floats()=data as FloatArray
        fun longs()=data as LongArray
        fun boolean()=(data as BooleanArray).single()
        fun shape(vararg expected:Long):Value {
            check(shape.contentEquals(expected)) { "Pinned Marie graph geometry changed" };return this
        }
    }
    private fun f(values:FloatArray,vararg shape:Long)=Value(values,shape)
    private fun l(values:LongArray,vararg shape:Long)=Value(values,shape)
    private fun bool(value:Boolean)=Value(booleanArrayOf(value),longArrayOf(1))
    private fun run(name:String,values:Map<String,Value>,outputs:Set<String>):Map<String,Value> {
        val inputs=mutableMapOf<String,OnnxTensor>()
        try {
            for((key,value) in values) inputs[key]=when(val data=value.data) {
                is FloatArray->OnnxTensor.createTensor(env,FloatBuffer.wrap(data),value.shape)
                is IntArray->OnnxTensor.createTensor(env,IntBuffer.wrap(data),value.shape)
                is LongArray->OnnxTensor.createTensor(env,LongBuffer.wrap(data),value.shape)
                is BooleanArray->OnnxTensor.createTensor(env,ByteBuffer.wrap(ByteArray(data.size) { if(data[it]) 1.toByte() else 0.toByte() }),value.shape,OnnxJavaType.BOOL)
                else->error("Unsupported concrete Marie input type")
            }
            val session=sessions.getValue(name)
            check(inputs.keys==session.inputNames) { "Pinned Marie $name input contract changed" }
            return session.run(inputs,outputs).use { result -> outputs.associateWith { key ->
                val tensor=result.get(key).orElseThrow { IllegalStateException("Missing Marie output $key") } as OnnxTensor
                val info=tensor.info
                check(info.shape.all { it in 0..65536 } && info.shape.fold(1L) { size,dim -> size*dim }<=512*1024) { "Unbounded Marie output" }
                val data:Any=when(info.type) {
                    OnnxJavaType.FLOAT->tensor.floatBuffer.let { buffer -> FloatArray(buffer.remaining()).also { buffer.get(it);check(it.all(Float::isFinite)) } }
                    OnnxJavaType.INT64->tensor.longBuffer.let { buffer -> LongArray(buffer.remaining()).also { buffer.get(it) } }
                    OnnxJavaType.BOOL->tensor.byteBuffer.let { buffer -> BooleanArray(buffer.remaining()) { buffer.get().toInt()!=0 } }
                    else->error("Unexpected source Marie output type ${info.type}")
                }
                Value(data,info.shape.copyOf())
            } }
        } finally { inputs.values.forEach { it.close() } }
    }

    private fun rawPhones(word:String,tag:String,canceled:()->Boolean):List<String>? {
        // Own source formatter uses sil when a nonlexical token has no
        // pronunciation item. Do not send punctuation into the word G2P or
        // delete it; its real configured acoustic ID is emitted afterwards.
        if(MarieTextFrontend.isInlinePunctuation(word)) return listOf("sil")
        val tagRow=dictionaryTags[tag] ?: 0
        dictionary.rawQuery("SELECT pronunciation FROM Dictionary WHERE spelling=? AND pos IN (?,0) ORDER BY CASE WHEN pos=? THEN 0 ELSE 1 END,rowid LIMIT 1",
            arrayOf(word,tagRow.toString(),tagRow.toString())).use { rows ->
            if(rows.moveToFirst()) {
                val bytes=rows.getBlob(0)
                check(bytes.size in 1..256 && bytes.all { (it.toInt() and 255)<dictionaryPhones.size }) { "Invalid original Marie dictionary IDs" }
                return bytes.joinToString(" ") { dictionaryPhones[it.toInt() and 255] }.trim().split(Regex("\\s+"))
            }
        }
        val codes=word.codePoints().toArray().reversed()
        val ids=LongArray(codes.size) { index ->
            val symbol=String(Character.toChars(codes[index]))
            val row=source.optInt(symbol,-1)
            if(row !in 1..167) throw SimoneTextFrontend.UnsupportedText("Marie: нет исходной буквы $symbol")
            row-1L
        }
        if(canceled()) return null
        val encoded=run("frontend-encoder",mapOf("source_ids" to l(ids,1,ids.size.toLong())),setOf("attention_memory","initial_cell"))
        val memory=encoded.getValue("attention_memory").shape(1,ids.size.toLong(),200)
        var cell=encoded.getValue("initial_cell").shape(1,200);var hidden=f(FloatArray(200),1,200)
        var row=0;val labels=mutableListOf<String>()
        for(index in 0 until 32) {
            if(canceled()) return null
            val decoded=run("frontend-decoder",mapOf("target_id" to l(longArrayOf(row.toLong()),1),"cell" to cell,"hidden" to hidden,"attention_memory" to memory),
                setOf("probabilities","next_cell","next_hidden"))
            val probabilities=decoded.getValue("probabilities").shape(1,57).floats()
            row=probabilities.indices.maxBy { probabilities[it] }
            cell=decoded.getValue("next_cell").shape(1,200);hidden=decoded.getValue("next_hidden").shape(1,200)
            if(row==0) {
                if(labels.isEmpty()) throw SimoneTextFrontend.UnsupportedText("Marie: пустое исходное произношение")
                return labels
            }
            labels+=target[row]
        }
        throw SimoneTextFrontend.UnsupportedText("Marie: исходная фонетическая последовательность не завершена")
    }

    fun synthesize(sentence:MarieTextFrontend.Sentence,parameters:SpeechParameters,canceled:()->Boolean):ShortArray? {
        require(parameters.pitch==100) { "Marie: высота фиксирована100%" }
        if(canceled()) return null
        // The original POS driver admits both text and ncpv token kinds.
        // Keep inline signs in its context instead of linking words over them.
        val tags=pos.tags(sentence.words).map { it.label }
        val raw=sentence.words.indices.map { rawPhones(sentence.words[it],tags[it],canceled) ?: return null }
        val phones=frontend.phones(sentence,tags,raw);val count=phones.size.toLong()
        val encoder=run("tacotron-encoder",mapOf("input" to Value(phones,longArrayOf(1,count))),setOf("encoder_output"))
            .getValue("encoder_output").shape(1,count,1024)
        val memory=run("tacotron-memory",mapOf("encoder_output" to encoder),setOf("alignment","attention_keys"))
        var alignment=memory.getValue("alignment").shape(1,count)
        val keys=memory.getValue("attention_keys").shape(1,count,128)
        val state=mutableMapOf("nespresso_input_10" to f(FloatArray(1024),1,1024),"nespresso_input_12" to keys,
            "nespresso_input_13" to f(FloatArray(1024),1,1024),"nespresso_input_14" to bool(false),"nespresso_input_15" to alignment,
            "nespresso_input_16" to f(FloatArray(1024),1,1024),"nespresso_input_17" to f(FloatArray(1024),1,1024),
            "nespresso_input_19" to f(floatArrayOf(.9f),1),"nespresso_input_20" to f(FloatArray(1024),1,1024),
            "nespresso_input_21" to f(FloatArray(81),1,81))
        // Proper uniform/normal realizations, not saved/random-reference input.
        // Java RNG seed1076 differs from both NumPy PCG64 and original Apple.
        val random=Random(1076);var history=FloatArray(0);val emitted=mutableListOf<FloatArray>();var frames=0;var finished=false
        for(chunk in 0 until 80) {
            val rows=mutableListOf<FloatArray>()
            for(index in 0 until 5) {
                if(canceled()) return null
                val location=run("tacotron-location",mapOf("previous_alignment" to alignment),setOf("location_features","location_shape"))
                state["nespresso_input_11"]=l(location.getValue("location_shape").shape(3).longs().copyOfRange(0,2),2)
                state["nespresso_input_18"]=location.getValue("location_features").shape(1,count,32)
                state["dropout_uniform1"]=f(FloatArray(256) { random.nextFloat() },1,256)
                state["dropout_uniform2"]=f(FloatArray(256) { random.nextFloat() },1,256)
                state["attention_standard_normal"]=f(FloatArray(phones.size) { random.nextGaussian().toFloat() },1,count)
                val output=run("tacotron-decoder-step",state,stepNames.toSet());val out=stepNames.map { output.getValue(it) }
                val context=run("tacotron-context",mapOf("previous_alignment" to alignment,"shifted_residual" to f(out[1].floats().copyOfRange(0,phones.size),1,count),
                    "encoder_output" to encoder,"attention_probability" to out[3]),setOf("alignment","context"))
                alignment=context.getValue("alignment").shape(1,count)
                val packed=out[4].floats();check(packed.size==162) { "Marie decoder no longer emits two81-feature frames" }
                rows+=packed.copyOfRange(0,80)+packed.copyOfRange(81,161)
                finished=out[0].shape(1,1).boolean()
                state["nespresso_input_10"]=out[7];state["nespresso_input_13"]=out[5]
                state["nespresso_input_14"]=bool(finished);state["nespresso_input_15"]=alignment
                state["nespresso_input_16"]=out[2];state["nespresso_input_17"]=out[6]
                state["nespresso_input_20"]=context.getValue("context");state["nespresso_input_21"]=out[8]
                if(finished) break
            }
            val rawMel=FloatArray(rows.size*160) { rows[it/160][it%160] }
            val postInput=history+rawMel;val total=postInput.size/80
            val refined=run("tacotron-postnet",mapOf("nespresso_input_31" to f(postInput,1,total.toLong(),80)),setOf("postnet_mel"))
                .getValue("postnet_mel").shape(1,total.toLong(),80).floats()
            check(refined.all { it in .1f..1f }) { "Marie source clipping contract changed" }
            val head=if(chunk==0) 0 else 4;val tail=if(finished) 0 else 4
            check(head+tail<=total)
            val value=refined.copyOfRange(head*80,(total-tail)*80);emitted+=value;frames+=value.size/80
            if(frames>800) throw SimoneTextFrontend.UnsupportedText("Marie: превышена длина звукового фрагмента")
            history=postInput.copyOfRange(maxOf(0,postInput.size-8*80),postInput.size)
            if(finished) break
        }
        if(!finished || frames !in 1..800) throw SimoneTextFrontend.UnsupportedText("Marie: исходная акустическая последовательность не завершена")
        if(canceled()) return null
        val mel=FloatArray(frames*80);var offset=0
        for(block in emitted) { block.copyInto(mel,offset);offset+=block.size }
        Log.i("LocalVoices","marie profile=siri-marie-neural-1076 locale=fr-FR phones=${phones.size} frames=$frames sourcePOS=true originalRuntime=false")
        val pcm=MarieVocoder.render(mel,frames,File(folder,"vocoder-marie1076-h448.weights").path,SimoneCancelGate(canceled)) ?: return null
        if(parameters.rate==100) return pcm
        // Same existing bounded waveform-rate ABI; do not claim Tacotron
        // feature scaling or relabel the sample rate as a speed control.
        if(frames !in 2..398) throw SimoneTextFrontend.UnsupportedText("Marie: сократите фрагмент для изменения скорости")
        val changed=SimoneVocoder.changeNaturalRate(FloatArray(pcm.size) { pcm[it]/32767f },parameters.rate,SimoneCancelGate(canceled)) ?: return null
        return ShortArray(changed.size) { (changed[it].coerceIn(-1f,1f)*32767f).toInt().toShort() }
    }
}

internal object MarieVocoder {
    init { System.loadLibrary("localvoices_simone") }
    external fun render(mel:FloatArray,frames:Int,weights:String,gate:SimoneCancelGate):ShortArray?
}
