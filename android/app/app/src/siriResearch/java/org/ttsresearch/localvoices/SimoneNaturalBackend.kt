package org.ttsresearch.localvoices

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtProvider
import ai.onnxruntime.OrtLoggingLevel
import ai.onnxruntime.OrtSession
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.round

/** Exact FP16 bytes in a native/direct buffer: avoid OrtUtil copying a heap
 * ByteBuffer-as-ShortBuffer view for every multi-megabyte SoundStorm prompt. */
internal fun readNaturalHalfBuffer(file:File,shape:LongArray):ShortBuffer {
    var count=1L
    for(dimension in shape) {
        require(dimension>0 && dimension<=3_000_000L/count)
        count*=dimension
    }
    require(file.length()==count*2)
    val bytes=ByteBuffer.allocateDirect((count*2).toInt()).order(ByteOrder.LITTLE_ENDIAN)
    file.inputStream().channel.use { channel ->
        while(bytes.hasRemaining()) check(channel.read(bytes)>0) { "Truncated Natural5029 prompt" }
    }
    bytes.flip()
    return bytes.asShortBuffer().also { check(it.isDirect && it.remaining().toLong()==count) }
}

// Ten source ANETEC states: 208896 FP32 elements per bank (835584 bytes).
// The 200 Ki-element helper limit applies to each tensor, not their sum.
internal const val NATURAL_ANETEC_STATE_ELEMENTS=208_896L

/** One bounded ANETEC state/output bank, caller-owned for pinned ORT outputs. */
internal fun allocateNaturalFloatBuffer(shape:LongArray):FloatBuffer {
    var count=1L
    for(dimension in shape) {
        require(dimension>0 && dimension<=200L*1024/count)
        count*=dimension
    }
    return ByteBuffer.allocateDirect((count*4).toInt()).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .also { check(it.isDirect && it.remaining().toLong()==count) }
}

/** Concrete Natural5029 primary route: live own G2P -> P2A -> SoundStorm -> ANETEC.
 * No Apple runtime, cached phonemes, prerecorded audio or compact model. Sessions
 * are owned by this one pipeline, bounded to four fixed models and closed with
 * it; tensors remain per-run. Full Hydra/precision are not claimed.
 */
internal class SimoneNaturalPipeline(private val folder:File,private val profile:Profile):AutoCloseable {
    private val isAaron=profile==SimoneBackend.AARON_NATURAL
    private val contentVersion=when(profile) {
        SimoneBackend.NATURAL -> 5029
        SimoneBackend.AARON_NATURAL -> 5030
        else -> error("Unknown Natural profile; no substitution")
    }
    private val env=OrtEnvironment.getEnvironment().also { it.setTelemetry(false) }
    private val data=JSONObject(File(folder,"natural$contentVersion-private.json").readText())
    private val frontend=SimoneTextFrontend.load(File(folder,"g2p-text-tables-private.json"),
        profile.files.single { it.name=="g2p-text-tables-private.json" }.sha256)
    private val phoneMap=data.getJSONObject("phone_map").let { obj -> obj.keys().asSequence().associateWith { obj.getInt(it) } }
    private val promptShape=longArrayOf(6,if(isAaron) 475 else 408,16,32)
    init {
        val format=if(isAaron) "LocalVoices-private-AaronNatural5030-v1" else "LocalVoices-private-SimoneNatural5029-v1"
        check(data.getString("format")==format && data.getInt("content_version")==contentVersion &&
            data.getInt("compatibility_version")==71 && data.getString("locale")=="en-US" &&
            data.getString("post")=="hyphen-nash" && data.getString("bos")=="*" && data.getString("eos")=="~")
        check((0 until 8).map { data.getJSONArray("schedule").getInt(it) }==listOf(8,1,1,1,1,1,1,1))
        check((0 until 8).map { data.getJSONArray("q_starts").getInt(it) }==listOf(0,8,9,10,11,12,13,14))
        check(data.getDouble("source_gain")==0.8 && phoneMap.size==73)
        if(isAaron) {
            val shape=data.getJSONArray("decoder_prompt_shape")
            check(shape.length()==promptShape.size && promptShape.indices.all { shape.getLong(it)==promptShape[it] })
        }
    }
    private val modelNames=listOf("g2p-encoder-portable.onnx","g2p-decoder-step-portable.onnx","encoder.onnx","decoder.onnx")
    private val modelSessions=arrayOfNulls<OrtSession>(4)
    override fun close() { modelSessions.forEach { it?.close() };modelSessions.fill(null) }
    private inline fun <T> withSession(file:String,block:(OrtSession)->T):T {
        val index=modelNames.indexOf(file);check(index>=0) { "Unknown Natural5029 fixed model" }
        val reused=modelSessions[index]!=null
        val model=modelSessions[index] ?: session(file).also { modelSessions[index]=it }
        Log.i("LocalVoices","natural$contentVersion model=$file reused=$reused")
        return block(model)
    }
    /** Open only the four pinned models in the existing installation worker.
     * No tensors/inference/PCM: preparation time must not consume an utterance
     * deadline. The caller owns rollback/close on cancellation or load failure. */
    fun prepare(canceled:()->Boolean) {
        for(file in modelNames) {
            check(!canceled()) { "Отменено" }
            withSession(file) { }
        }
        check(!canceled()) { "Отменено" }
        Log.i("LocalVoices","natural$contentVersion stage=prepared-models models=4 inference=false")
    }
    private fun session(file:String):OrtSession = OrtSession.SessionOptions().use {
        it.setIntraOpNumThreads(1);it.setInterOpNumThreads(1)
        it.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
        if(file=="decoder.onnx") {
            // Fixed Natural SoundStorm only; same model/weights/15-step schedule.
            // Independent Sherpa reference checks availability before appending.
            check(OrtEnvironment.getAvailableProviders().contains(OrtProvider.XNNPACK)) {
                "Natural$contentVersion: XNNPACK отсутствует в этой runtime-библиотеке"
            }
            it.addXnnpack(mapOf("intra_op_num_threads" to "1"))
            it.addConfigEntry("session.intra_op.allow_spinning","0")
            // Existing private session log: distinguish registration from actual
            // graph placement. No new inspector/profiling output or UI trace.
            it.setSessionLogLevel(OrtLoggingLevel.ORT_LOGGING_LEVEL_VERBOSE)
            it.setSessionLogVerbosityLevel(0)
            Log.i("LocalVoices","natural$contentVersion model=$file requestedProvider=XNNPACK intraOpThreads=1 sameGraph=true")
        }
        env.createSession(File(folder,file).path,it)
    }
    private fun f(values:FloatArray,vararg shape:Long)=OnnxTensor.createTensor(env,FloatBuffer.wrap(values),shape)
    private fun l(values:LongArray)=OnnxTensor.createTensor(env,LongBuffer.wrap(values),longArrayOf(values.size.toLong()))
    private fun h(values:ShortArray,shape:LongArray)=OnnxTensor.createTensor(env,ShortBuffer.wrap(values),shape,OnnxJavaType.FLOAT16)
    private fun halfFile(name:String,shape:LongArray):OnnxTensor {
        return OnnxTensor.createTensor(env,readNaturalHalfBuffer(File(folder,name),shape),shape,OnnxJavaType.FLOAT16)
    }
    private fun <T> run(model:OrtSession,input:Map<String,OnnxTensor>,outputs:Set<String>,block:(OrtSession.Result)->T):T {
        try {
            check(input.keys==model.inputNames && outputs.all { it in model.outputNames })
            return model.run(input,outputs).use(block)
        } finally { input.values.forEach { it.close() } }
    }
    private fun tensor(result:OrtSession.Result,name:String,type:OnnxJavaType,shape:LongArray):OnnxTensor {
        val t=result.get(name).orElseThrow { IllegalStateException("Missing Natural5029 output $name") } as OnnxTensor
        check(t.info.type==type && t.info.shape.contentEquals(shape)) { "Natural5029 output contract changed: $name" }
        return t
    }
    private fun floats(result:OrtSession.Result,name:String,shape:LongArray):FloatArray {
        val t=tensor(result,name,OnnxJavaType.FLOAT,shape);val b=t.floatBuffer
        check(b.remaining()<=200*1024)
        return FloatArray(b.remaining()).also { b.get(it);check(it.all { x->x.isFinite() }) }
    }
    private fun ints(result:OrtSession.Result,name:String,shape:LongArray):IntArray {
        val b=tensor(result,name,OnnxJavaType.INT32,shape).intBuffer
        check(b.remaining()<=200)
        return IntArray(b.remaining()).also { b.get(it) }
    }
    private fun phones(sentence:SimoneTextFrontend.Sentence,canceled:()->Boolean):IntArray? {
        val source=frontend.encodeSentence(sentence)
        val memory=withSession("g2p-encoder-portable.onnx") { model ->
            run(model,mapOf("word_ids" to l(source.rows),"position_ids" to l(source.positions)),setOf("memory")) {
                floats(it,"memory",longArrayOf(source.rows.size.toLong(),256))
            }
        }
        if(canceled()) return null
        var sums=FloatArray(1280);var count=floatArrayOf(0f);var row=1
        val rows=mutableListOf<Int>()
        withSession("g2p-decoder-step-portable.onnx") { model ->
            for(position in 0 until 64) {
                if(canceled()) return null
                run(model,mapOf("memory" to f(memory,source.rows.size.toLong(),256),
                    "previous_sum" to f(sums,5,1,256),"previous_count" to f(count,1),
                    "word_id" to l(longArrayOf(row.toLong())),"position_id" to l(longArrayOf(position.toLong()))),
                    setOf("logits","next_sum","next_count")) {
                    val logits=floats(it,"logits",longArrayOf(1,10951))
                    logits[2]=Float.NEGATIVE_INFINITY;if(position==0) logits[1]=Float.NEGATIVE_INFINITY
                    row=logits.indices.maxBy { i->logits[i] };rows+=row
                    sums=floats(it,"next_sum",longArrayOf(5,1,256));count=floats(it,"next_count",longArrayOf(1))
                    check(count[0]==position+1f)
                }
                if(row==1) break
            }
        }
        val ids=SimoneNaturalPhones.encode(frontend.targetWordsFromRows(rows),phoneMap)
        Log.i("LocalVoices","natural$contentVersion liveG2P=true phoneIds=${ids.joinToString(",")} hydra=false")
        return ids
    }
    fun synthesize(sentence:SimoneTextFrontend.Sentence,parameters:SpeechParameters,canceled:()->Boolean):ShortArray? {
        // Model remains neutral: rate is a separate own waveform operation.
        // Pitch is still unsupported and never silently ignored/renamed rate.
        if(parameters.pitch!=100)
            throw SimoneTextFrontend.UnsupportedText("Natural$contentVersion: пока установите высоту 100%; скорость и громкость регулируются")
        require(parameters.rate in 50..400)
        if(canceled()) return null
        val ids=phones(sentence,canceled) ?: return null
        var frames=0
        val condition=withSession("encoder.onnx") { model ->
            val input=mutableMapOf("phone" to f(ids.map { it.toFloat() }.toFloatArray(),1,ids.size.toLong()),
                "seq_len_1" to f(floatArrayOf(ids.size.toFloat()),1))
            try {
                val prompts=data.getJSONArray("encoder_prompts");check(prompts.length()==7)
                for(i in 0 until prompts.length()) {
                    val r=prompts.getJSONObject(i);val dims=r.getJSONArray("shape")
                    input[r.getString("input")]=halfFile(r.getString("file"),LongArray(dims.length()) { dims.getLong(it) })
                }
            } catch(t:Throwable) { input.values.forEach { it.close() };throw t }
            run(model,input,setOf("var_1679","lengths")) {
                val raw=it.get("var_1679").get() as OnnxTensor
                val shape=raw.info.shape
                check(shape.size==3 && shape[0]==1L && shape[2]==512L)
                frames=shape[1].toInt()
                if(frames !in 2..200) throw SimoneTextFrontend.UnsupportedText("Natural$contentVersion: сократите предложение (лимит 200 кадров)")
                val lengths=ints(it,"lengths",longArrayOf(1,ids.size.toLong()))
                check(lengths.all { n->n>=0 } && lengths.toList().zipWithNext().all { (a,b)->a<=b } && lengths.last()==frames)
                floats(it,"var_1679",longArrayOf(1,frames.toLong(),512))
            }
        }
        Log.i("LocalVoices","natural$contentVersion stage=encoder frames=$frames optimization=BASIC")
        if(canceled()) return null
        val packed=FloatArray(frames*521)
        for(t in 0 until frames) {
            condition.copyInto(packed,t*521+1,t*512,(t+1)*512)
            for(q in 0 until 8) packed[t*521+513+q]=1024f
        }
        val starts=intArrayOf(0,8,9,10,11,12,13,14)
        val codes=IntArray(frames*8) { 1024 }
        var prompts=emptyMap<String,ShortBuffer>()
        Log.i("LocalVoices","natural$contentVersion stage=soundstorm-loading")
        withSession("decoder.onnx") { model ->
            Log.i("LocalVoices","natural$contentVersion stage=soundstorm-loaded")
            var current=-1;var known=0
            for(iteration in 0 until 15) {
                if(canceled()) return null
                val q=starts.indexOfLast { it<=iteration }
                if(q!=current) {
                    for(t in 0 until frames) packed[t*521]=0f
                    known=0;current=q
                    prompts=listOf("k","v").associateWith { kind ->
                        readNaturalHalfBuffer(File(folder,"prompt_${kind}_vq_$q.bin"),promptShape)
                    }
                }
                val ratio=(iteration-starts[q]+1).toFloat()/(if(q==0) 8 else 1)
                val remaining=(frames.toFloat()*cos(ratio.toDouble()*PI*0.5).toFloat()).toInt()
                val k=frames-known-remaining;check(k in 0..frames-known)
                if(k==0) continue
                val input=mutableMapOf("var_1" to f(packed,1,frames.toLong(),521),
                    "pred_lens" to f(floatArrayOf(frames.toFloat()),1),"layer_q" to f(floatArrayOf(q.toFloat()),1),
                    "k_tensor_1" to f(floatArrayOf(k.toFloat()),1),"var_5" to f(floatArrayOf(0f),1))
                try {
                    for((kind,buffer) in prompts) input["prompt_${kind}_1"]=
                        OnnxTensor.createTensor(env,buffer.duplicate(),promptShape,OnnxJavaType.FLOAT16)
                } catch(t:Throwable) { input.values.forEach { it.close() };throw t }
                run(model,input,setOf("var_1435","var_1437","var_1439")) {
                    val shape=longArrayOf(k.toLong())
                    val labels=ints(it,"var_1435",shape);val batch=ints(it,"var_1437",shape);val times=ints(it,"var_1439",shape)
                    check(labels.all { n->n in 0..1023 } && batch.all { n->n==0 } &&
                        times.all { n->n in 0 until frames } && times.toSet().size==k)
                    for(i in 0 until k) {
                        val t=times[i];check(packed[t*521]==0f)
                        codes[t*8+q]=labels[i];packed[t*521+513+q]=labels[i].toFloat();packed[t*521]=1f
                    }
                }
                known+=k
                if(iteration==0) Log.i("LocalVoices","natural$contentVersion stage=soundstorm-step0 directPrompts=true")
            }
        }
        check(codes.all { it in 0..1023 })
        Log.i("LocalVoices","natural$contentVersion stage=soundstorm frames=$frames scheduleSteps=15")
        if(canceled()) return null
        val pcm=SimoneVocoder.renderNatural(codes,frames,folder.path,SimoneCancelGate(canceled)) ?: return null
        check(pcm.size==(frames-1)*480 && pcm.all { it.isFinite() }) { "Natural5029 native PCM contract changed" }
        Log.i("LocalVoices","natural$contentVersion stage=anetec-native frames=$frames layers=30 window=causal-prefix elu=source-fp16 originalRuntime=false")
        check(pcm.any { it!=0f }) { "Empty Natural5029 waveform" }
        if(canceled()) return null
        // Keep100% unchanged; no extra DSP/library call on the closed base path.
        val changed=if(parameters.rate==100) pcm else
            SimoneVocoder.changeNaturalRate(pcm,parameters.rate,SimoneCancelGate(canceled)) ?: return null
        check(changed.isNotEmpty() && changed.size<=SimoneNaturalPhones.pcmFrameBudget(parameters.rate)*240 && changed.all { it.isFinite() })
        Log.i("LocalVoices","natural$contentVersion profile=${profile.id} primary=true compact=false frames=$frames chunks=${frames-1} sampleRate=24000 waveformRate=${parameters.rate} rateKernel=own originalRuntime=false")
        return ShortArray(changed.size) { i -> round(changed[i].toDouble()*0.8*32768).coerceIn(-32768.0,32767.0).toInt().toShort() }
    }
}
