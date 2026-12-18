package org.ttsresearch.localvoices

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.nio.FloatBuffer
import java.nio.IntBuffer

/** Four pinned Tara1029 graphs and the measured h384 kernel. This is not
 * Simone with renamed weights, an Apple runtime, or a prerecorded sample.
 */
internal class TaraOnnxPipeline(private val folder: File,private val aman:Boolean=false):AutoCloseable {
    private val environment=OrtEnvironment.getEnvironment().also { it.setTelemetry(false) }
    private val sessions=mutableMapOf<String,OrtSession>()
    private val frontend:TaraTextFrontend
    init {
        val data=JSONObject(File(folder,"tara-text-tables-private.json").readText(Charsets.UTF_8))
        check(data.getString("format")==(if(aman) "LocalVoices-private-Aman1027-v1" else "LocalVoices-private-Tara1029-v1") && data.getString("locale")=="en-IN" &&
            data.getInt("content_version")==if(aman) 1027 else 1029)
        check(data.getInt("compatibility_version")==71 && data.getString("post")=="hyphen-xsampa")
        val source=data.getJSONArray("encoder_vocab");val target=data.getJSONArray("decoder_vocab")
        val bytes=data.getJSONArray("byte_code_points");val map=data.getJSONObject("phone_map")
        check(source.length()==20000 && target.length()==10000 && bytes.length()==256 && map.length()==112)
        frontend=TaraTextFrontend(TaraTextFrontend.Tables(
            (0 until source.length()).associate { source.getString(it) to it },
            List(target.length()) { target.getString(it) },IntArray(256) { bytes.getInt(it) },
            map.keys().asSequence().associateWith { map.getInt(it) },data.getString("pretokenizer_regex")))
        try {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(1);options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT)
                for(role in listOf("tts-encoder","tts-decoder","acoustic-encoder","acoustic-decoder"))
                    sessions[role]=environment.createSession(File(folder,"$role.onnx").path,options)
            }
        } catch(t:Throwable) { close();throw t }
    }
    override fun close() { sessions.values.forEach { it.close() };sessions.clear() }

    private data class Value(val data:FloatArray,val shape:LongArray)
    // Local I/O for these four concrete graphs. INT32 is not misbound as the
    // legacy Simone LongBuffer contract, including scalar acoustic length.
    private fun run(role:String,floats:Map<String,Pair<FloatArray,LongArray>>,
                    integers:Map<String,Pair<IntArray,LongArray>> = emptyMap(),
                    outputs:Set<String>,integerOutputs:Set<String> = emptySet()):Map<String,Value> {
        val inputs=mutableMapOf<String,OnnxTensor>()
        try {
            for((name,data) in floats) inputs[name]=OnnxTensor.createTensor(environment,FloatBuffer.wrap(data.first),data.second)
            for((name,data) in integers) inputs[name]=OnnxTensor.createTensor(environment,IntBuffer.wrap(data.first),data.second)
            val session=sessions.getValue(role)
            check(inputs.keys==session.inputNames) { "Pinned Tara $role input contract changed" }
            return session.run(inputs,outputs).use { result -> outputs.associateWith { name ->
                val tensor=result.get(name).orElseThrow { IllegalStateException("Missing Tara output $name") } as OnnxTensor
                val info=tensor.info
                val values=if(name in integerOutputs) {
                    check(info.type==OnnxJavaType.INT32) { "Tara $name is not the pinned INT32 output" }
                    val buffer=tensor.intBuffer;FloatArray(buffer.remaining()) { buffer.get().toFloat() }
                } else {
                    check(info.type==OnnxJavaType.FLOAT) { "Tara $name is not the pinned FLOAT output" }
                    val buffer=tensor.floatBuffer;FloatArray(buffer.remaining()).also { buffer.get(it) }
                }
                check(values.size<=512*1024 && values.all { it.isFinite() }) { "Invalid bounded Tara output $name" }
                Value(values,info.shape.copyOf())
            } }
        } finally { inputs.values.forEach { it.close() } }
    }
    private fun Value.requireShape(vararg dimensions:Long):FloatArray {
        check(shape.contentEquals(dimensions)) { "Pinned Tara output geometry changed" };return data
    }

    fun synthesize(profile:Profile,text:String,parameters:SpeechParameters,canceled:()->Boolean):ShortArray? {
        check(if(aman) profile==SimoneBackend.AMAN else profile in SimoneBackend.TARA_PROFILES) {
            "NeuralAX pipeline/profile mismatch; no substitute"
        }
        val source=frontend.encode(text,profile.locale);if(canceled()) return null
        val memory=run("tts-encoder",mapOf("input_ids" to (source.map { it.toFloat() }.toFloatArray() to longArrayOf(1,source.size.toLong()))),
            outputs=setOf("encoder_hidden_states","cross_past_key_output","cross_past_values_output"))
        val hidden=memory.getValue("encoder_hidden_states").requireShape(1,source.size.toLong(),256)
        val crossKey=memory.getValue("cross_past_key_output").requireShape(5,1,2,source.size.toLong(),128)
        val crossValue=memory.getValue("cross_past_values_output").requireShape(5,1,2,source.size.toLong(),128)
        var key=FloatArray(0);var value=FloatArray(0);var current=1
        val rows=mutableListOf<Int>()
        for(position in 0 until 100) {
            if(canceled()) return null
            val next=run("tts-decoder",mapOf(
                "decoder_input_ids" to (floatArrayOf(current.toFloat()) to longArrayOf(1,1)),
                "encoder_hidden_states" to (hidden to longArrayOf(1,source.size.toLong(),256)),
                "cross_past_key" to (crossKey to longArrayOf(5,1,2,source.size.toLong(),128)),
                "cross_past_values" to (crossValue to longArrayOf(5,1,2,source.size.toLong(),128)),
                "self_past_key" to (key to longArrayOf(5,1,2,position.toLong(),128)),
                "self_past_values" to (value to longArrayOf(5,1,2,position.toLong(),128))),
                outputs=setOf("output_id","self_past_key_output","self_past_values_output"),integerOutputs=setOf("output_id"))
            val id=next.getValue("output_id").requireShape(1,1).single()
            check(id==id.toInt().toFloat() && id.toInt() in 0 until 10000) { "Tara output ID outside source vocabulary" }
            current=id.toInt();rows+=current
            key=next.getValue("self_past_key_output").requireShape(5,1,2,position+1L,128)
            value=next.getValue("self_past_values_output").requireShape(5,1,2,position+1L,128)
            if(current==2) break
        }
        val phones=frontend.phones(rows);val count=phones.size.toLong()
        if(canceled()) return null
        val scales=FloatArray(phones.size*3) { i -> when(i%3) { 0->100f/parameters.rate;1->parameters.pitch/100f;else->1f } }
        val encoded=run("acoustic-encoder",mapOf(
            "input_feature_scale" to (scales to longArrayOf(1,count,3)),
            "input_feature_bias" to (FloatArray(phones.size*3) to longArrayOf(1,count,3)),
            "input_feature_variance_scale_switch" to (FloatArray(phones.size*3) to longArrayOf(1,count,3))),
            integers=mapOf("input" to (phones to longArrayOf(1,count)),"input_length" to (intArrayOf(phones.size) to longArrayOf(1))),
            outputs=setOf("Identity","Identity_1","Identity_2"),integerOutputs=setOf("Identity","Identity_1"))
        val length=encoded.getValue("Identity_1").requireShape().single();val frames=length.toInt()
        if(frames !in 1..1000 || length!=frames.toFloat()) throw SimoneTextFrontend.UnsupportedText("Tara: фрагмент слишком длинный")
        val alignment=encoded.getValue("Identity").requireShape(1,count)
        check(alignment.size==phones.size && alignment.last()==frames.toFloat() && alignment.all { it>=0 } &&
            alignment.toList().zipWithNext().all { (a,b)->a<=b }) { "Tara acoustic alignment contract changed" }
        val features=encoded.getValue("Identity_2").requireShape(1,frames.toLong(),128)
        if(canceled()) return null
        val mel=run("acoustic-decoder",mapOf("input_decoder_input" to (features to longArrayOf(1,frames.toLong(),128))),
            integers=mapOf("input_decoder_length" to (intArrayOf(frames) to longArrayOf(1))),outputs=setOf("Identity"))
            .getValue("Identity").requireShape(1,frames.toLong(),80)
        check(mel.all { it in 0f..1f }) { "Tara normalized mel contract changed" }
        Log.i("LocalVoices","tara profile=${profile.id} locale=${profile.locale} sourceLocale=en-IN sourceTokens=${source.size} targetTokens=${rows.size} phones=${phones.size} frames=$frames originalRuntime=false")
        if(canceled()) return null
        return TaraVocoder.render(mel,frames,File(folder,if(aman) "vocoder-aman1027-h384.weights" else "vocoder-tara1029-h384.weights").path,SimoneCancelGate(canceled),if(aman) 1027 else 1029)
    }
}

internal object TaraVocoder {
    init { System.loadLibrary("localvoices_simone") }
    external fun render(mel:FloatArray,frames:Int,weights:String,gate:SimoneCancelGate,contentVersion:Int):ShortArray?
}
