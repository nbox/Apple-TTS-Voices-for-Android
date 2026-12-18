package org.ttsresearch.localvoices

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.Locale

/** Private concrete Simone1276 prototype. Same service and packet storage;
 * no Apple runtime, Python server, alternate phonemizer or hidden voice.
 * Full Hydra normalization/ShiftedAlignments/prosody are still pending.
 */
internal class SimoneBackend(private val context: Context,private val maui:MauiBackend) {
    private var pipeline: SimoneOnnxPipeline?=null
    private var tara: TaraOnnxPipeline?=null
    private var aman: TaraOnnxPipeline?=null
    private var marie:MarieOnnxPipeline?=null
    private var helena:HelenaOnnxPipeline?=null
    private var luisa:HelenaOnnxPipeline?=null
    private var francesca:HelenaOnnxPipeline?=null
    private var oren:HelenaOnnxPipeline?=null
    private var minji:HelenaOnnxPipeline?=null
    private var xander:HelenaOnnxPipeline?=null
    private var yelena:YelenaOnnxPipeline?=null
    private var yelenaProfile:String?=null
    private var natural:SimoneNaturalPipeline?=null
    private var naturalProfileId:String?=null
    private var naturalDataStamp:List<Pair<Long,Long>>?=null
    fun close() { pipeline?.close();pipeline=null;tara?.close();tara=null;aman?.close();aman=null;marie?.close();marie=null;helena?.close();helena=null;luisa?.close();luisa=null;francesca?.close();francesca=null;oren?.close();oren=null;minji?.close();minji=null;xander?.close();xander=null;yelena?.close();yelena=null;yelenaProfile=null;closeNatural() }
    private fun closeNatural() {natural?.close();natural=null;naturalProfileId=null;naturalDataStamp=null}
    private fun naturalStamp(store:VoiceStore,profile:Profile)=profile.files.map { spec ->
        File(store.folder(profile),spec.name).let { it.length() to it.lastModified() }
    }
    /** The fixed cache groups follow actual shared pipelines, not language tags.
     * Called under NativeBackend's lock before the target folder can change. */
    @Synchronized fun closeProfileSessions(profile:Profile) {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH)
        when(sessionFamily(profile)) {
            SessionFamily.NATURAL -> if(naturalProfileId==profile.id) closeNatural()
            SessionFamily.TARA -> {tara?.close();tara=null}
            SessionFamily.AMAN -> {aman?.close();aman=null}
            SessionFamily.MARIE -> {marie?.close();marie=null}
            SessionFamily.HELENA -> {helena?.close();helena=null}
            SessionFamily.LUISA -> {luisa?.close();luisa=null}
            SessionFamily.FRANCESCA -> {francesca?.close();francesca=null}
            SessionFamily.OREN -> {oren?.close();oren=null}
            SessionFamily.MINJI -> {minji?.close();minji=null}
            SessionFamily.XANDER -> {xander?.close();xander=null}
            SessionFamily.YELENA -> {yelena?.close();yelena=null;yelenaProfile=null}
            SessionFamily.SIMONE -> {pipeline?.close();pipeline=null}
        }
    }
    enum class SessionFamily { SIMONE, NATURAL, TARA, AMAN, MARIE, HELENA, LUISA, FRANCESCA, OREN, MINJI, XANDER, YELENA }
    fun boundedInputs(profile:Profile,text:String):List<String> = when {
        profile==MARIE -> MarieTextFrontend.boundedInputs(text)
        profile==HELENA || profile==LUISA || profile==FRANCESCA || profile==OREN || profile==MINJI || profile==XANDER -> YelenaPhones.boundedInputs(text) // Bounded slicing only, not Russian phones.
        isRussian(profile) -> YelenaPhones.boundedInputs(text)
        isTara(profile) -> TaraTextFrontend.boundedInputs(text)
        else -> SimoneTextFrontend.boundedInputs(text)
    }

    @Synchronized fun synthesize(profile: Profile,text: String,parameters: SpeechParameters,
                                 canceled: ()->Boolean,sink: (ByteArray)->Boolean): Long {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH && PROFILES.any { it==profile })
        require(parameters.rate in 50..400 && parameters.pitch in 50..200)
        require(parameters.volume in 0..100)
        Log.i("LocalVoices","parameters locale=${profile.locale} profile=${profile.id} rate=${parameters.rate} pitch=${parameters.pitch} volume=${parameters.volume} backend=SIRI_RESEARCH")
        // One frontend owns admission/canonicalization. A second ASCII gate
        // here would reject the measured U+2019 spelling before normalization.
        val isTara=isTara(profile)
        if(isTara) TaraTextFrontend.admit(text,profile.locale)
        val sentences=if(isTara || isRussian(profile) || profile==MARIE || profile==HELENA || profile==LUISA || profile==FRANCESCA || profile==OREN || profile==MINJI || profile==XANDER) emptyList() else SimoneTextFrontend.sentences(text)
        if(canceled()) return 0
        val store=VoiceStore(context)
        ensureData(store,profile,canceled)
        if(canceled()) return 0
        if(profile==MARIE) {
            val model=marie ?: MarieOnnxPipeline(store.folder(profile)).also { marie=it }
            var bytes=0L
            for(sentence in MarieTextFrontend.sentences(text)) {
                if(canceled()) break
                val pcm=model.synthesize(sentence,parameters,canceled) ?: break
                val converted=SimonePcm.toServiceRate(pcm,parameters.volume,maxFrames=800)
                for(offset in converted.indices step 8192) {
                    if(canceled()) return bytes
                    val chunk=converted.copyOfRange(offset,minOf(offset+8192,converted.size))
                    if(!sink(chunk)) return bytes
                    bytes+=chunk.size
                }
            }
            return bytes
        }
        if(profile==HELENA || profile==LUISA || profile==FRANCESCA || profile==OREN || profile==MINJI || profile==XANDER) {
            val folder=store.folder(profile)
            val model=if(profile==XANDER) xander ?: HelenaOnnxPipeline(folder,xander=true).also { xander=it }
                else if(profile==MINJI) minji ?: HelenaOnnxPipeline(folder,minji=true).also { minji=it }
                else if(profile==OREN) oren ?: HelenaOnnxPipeline(folder,oren=true).also { oren=it }
                else if(profile==FRANCESCA) francesca ?: HelenaOnnxPipeline(folder,francesca=true).also { francesca=it }
                else if(profile==LUISA) luisa ?: HelenaOnnxPipeline(folder,luisa=true).also { luisa=it }
                else helena ?: HelenaOnnxPipeline(folder).also { helena=it }
            val chunks=maui.russianSourceWords(profile,folder,text,canceled) // Historical JNI name; exact source selector.
            var bytes=0L
            for(item in chunks) {
                if(canceled()) break
                val pcm=model.synthesize(item,parameters,canceled) ?: break
                val converted=SimonePcm.toServiceRate(pcm,parameters.volume,maxFrames=800)
                for(offset in converted.indices step 8192) {
                    if(canceled()) return bytes
                    val part=converted.copyOfRange(offset,minOf(offset+8192,converted.size))
                    if(!sink(part)) return bytes
                    bytes+=part.size
                }
            }
            return bytes
        }
        if(isRussian(profile)) {
            val folder=store.folder(profile)
            val source=profile==YELENA_SOURCE || profile==ALEKSEI
            if(yelenaProfile!=profile.id) { yelena?.close();yelena=null;yelenaProfile=null }
            val model=yelena ?: YelenaOnnxPipeline(folder,source,aleksei=profile==ALEKSEI).also { yelena=it;yelenaProfile=profile.id }
            val chunks=if(source) {
                YelenaPhones.admit(text)
                maui.russianSourceWords(profile,folder,text,canceled).toList()
            } else listOf<MauiBridge.SourceChunk?>(null)
            var bytes=0L
            for(item in chunks) {
                val pcm=if(source) model.synthesizeSource(checkNotNull(item),parameters,canceled)
                    else model.synthesize(text,parameters,canceled) { value -> maui.russianPhones(folder,value,canceled) }
                if(pcm==null) break
                val converted=SimonePcm.toServiceRate(pcm,parameters.volume,maxFrames=YelenaPhones.MAX_FRAMES)
                for(offset in converted.indices step 8192) {
                    if(canceled()) return bytes
                    val chunk=converted.copyOfRange(offset,minOf(offset+8192,converted.size))
                    if(!sink(chunk)) return bytes
                    bytes+=chunk.size
                }
            }
            return bytes
        }
        if(isTara) {
            val model=if(profile==AMAN) aman ?: TaraOnnxPipeline(store.folder(profile),aman=true).also { aman=it }
                else tara ?: TaraOnnxPipeline(store.folder(profile)).also { tara=it }
            val pcm=model.synthesize(profile,text,parameters,canceled) ?: return 0
            val converted=SimonePcm.toServiceRate(pcm,parameters.volume,20000)
            var bytes=0L
            for(offset in converted.indices step 8192) {
                if(canceled()) break
                val chunk=converted.copyOfRange(offset,minOf(offset+8192,converted.size))
                if(!sink(chunk)) break
                bytes+=chunk.size
            }
            return bytes
        }
        if(isNatural(profile)) {
            if(naturalProfileId!=profile.id) closeNatural()
            val model=natural ?: SimoneNaturalPipeline(store.folder(profile),profile).also {
                natural=it;naturalProfileId=profile.id;naturalDataStamp=naturalStamp(store,profile)
            }
            var bytes=0L
            for(sentence in sentences) {
                if(canceled()) break
                val pcm=model.synthesize(sentence,parameters,canceled) ?: break
                val converted=SimonePcm.toServiceRate(pcm,parameters.volume,maxFrames=SimoneNaturalPhones.pcmFrameBudget(parameters.rate))
                for(offset in converted.indices step 8192) {
                    if(canceled()) return bytes
                    val chunk=converted.copyOfRange(offset,minOf(offset+8192,converted.size))
                    if(!sink(chunk)) return bytes
                    bytes+=chunk.size
                }
            }
            return bytes
        }
        val model=pipeline ?: SimoneOnnxPipeline(store.folder(PROFILE)).also { pipeline=it }
        var bytes=0L
        for(sentence in sentences) {
            if(canceled()) break
            val pcm=model.synthesize(sentence,parameters,canceled) ?: break
            val converted=SimonePcm.toServiceRate(pcm,parameters.volume)
            for(offset in converted.indices step 8192) {
                if(canceled()) return bytes
                val chunk=converted.copyOfRange(offset,minOf(offset+8192,converted.size))
                if(!sink(chunk)) return bytes
                bytes+=chunk.size
            }
        }
        return bytes
    }

    /** Install bundled data outside a system utterance deadline. */
    @Synchronized fun prepare(profile:Profile,canceled:()->Boolean,progress:(Long)->Unit) {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH && profile in PROFILES)
        check(!canceled()) { "Отменено" }
        // Each family owns independent sessions/files. A Tara preparation must
        // not discard Natural's four already prepared models (and vice versa).
        // Tara languages share one cached pipeline, as do the two Yelena paths.
        closeProfileSessions(profile)
        val store=VoiceStore(context)
        ensureData(store,profile,canceled,progress)
        if(isNatural(profile)) {
            // Release the other Natural voice's handles before loading ~300 MB of
            // models. Data and selection of the other voice are not touched.
            check(!canceled()) { "Отменено" }
            closeNatural()
            val candidate=SimoneNaturalPipeline(store.folder(profile),profile)
            try {
                candidate.prepare(canceled)
                val stamp=naturalStamp(store,profile)
                check(!canceled()) { "Отменено" }
                naturalDataStamp=stamp;natural=candidate;naturalProfileId=profile.id
            } catch(t:Throwable) { candidate.close();throw t }
        }
    }

    private fun ensureData(store: VoiceStore,profile:Profile,canceled: ()->Boolean,
                           progress:(Long)->Unit = {}) {
        if(store.packs.installed(profile)) {
            check(!canceled()) { "Отменено" }
            val cachedNatural=isNatural(profile) && natural!=null && naturalProfileId==profile.id
            if(!cachedNatural || naturalStamp(store,profile)!=naturalDataStamp) {
                synchronized(FilePackStore.lock) { PackChecks.validate(profile,store.folder(profile),canceled) }
                // A validated file replacing a model must not reuse live old weights.
                if(cachedNatural) closeNatural()
            }
            progress(profile.files.sumOf { it.bytes });return
        }
        PackChecks.requireSpace(store.root.usableSpace,profile.files.sumOf { it.bytes }+64L*1024*1024)
        val operation=store.packs.newOperation()
        try {
            val stage=File(operation,"stage");check(stage.mkdir());PackChecks.plain(stage)
            var copied=0L
            for(spec in profile.files) {
                check(!canceled()) { "Отменено" }
                val file=File(stage,spec.name);PackChecks.plain(file)
                context.assets.open(bundledAssetPath(profile,spec)).use { input ->
                    file.outputStream().use { output ->
                        val buffer=ByteArray(65536);var bytes=0L
                        while(true) {
                            check(!canceled()) { "Отменено" }
                            val n=input.read(buffer);if(n<0) break
                            bytes+=n;check(bytes<=spec.bytes);output.write(buffer,0,n)
                            copied+=n;progress(copied)
                        }
                        check(bytes==spec.bytes);output.fd.sync()
                    }
                }
            }
            PackChecks.validate(profile,stage,canceled)
            check(!canceled()) { "Отменено" }
            store.packs.activate(profile,operation) { check(!canceled()) { "Отменено" } }
        } catch(t: Throwable) { if(operation.exists()) store.packs.cleanup(operation);throw t }
    }

    companion object {
        val PROFILE: Profile=Simone1276Profile.VALUE
        val NATURAL: Profile=Simone5029Profile.VALUE
        val AARON_NATURAL:Profile=Aaron5030Profile.VALUE
        private fun isNatural(profile:Profile)=profile==NATURAL || profile==AARON_NATURAL
        val TARA_PROFILES:List<Profile> = listOf(Tara1029Profile.VALUE,Tara1029Profile.HINDI,Tara1029Profile.GUJARATI,Tara1029Profile.MARATHI,Tara1029Profile.PUNJABI,Tara1029Profile.BENGALI,Tara1029Profile.ODIA)
        val AMAN:Profile=Aman1027Profile.VALUE
        val MARIE:Profile=Marie1076Profile.VALUE
        val HELENA:Profile=Helena1068Profile.VALUE
        val LUISA:Profile=Luisa1011Profile.VALUE
        val FRANCESCA:Profile=Francesca1061Profile.VALUE
        val OREN:Profile=Oren1033Profile.VALUE
        val MINJI:Profile=Minji1039Profile.VALUE
        val XANDER:Profile=Xander1045Profile.VALUE
        val YELENA:Profile=Yelena1125Profile.VALUE
        val YELENA_SOURCE:Profile=Yelena1125Profile.SOURCE
        val ALEKSEI:Profile=Aleksei1112Profile.VALUE
        val PROFILES:List<Profile> = listOf(PROFILE,YELENA,YELENA_SOURCE,NATURAL,ALEKSEI,AMAN,MARIE,HELENA,LUISA,FRANCESCA,OREN,MINJI)+TARA_PROFILES+AARON_NATURAL+
            (if(BuildConfig.MAUI_RESEARCH) listOf(XANDER) else emptyList())
        private fun isTara(profile:Profile)=profile in TARA_PROFILES || profile==AMAN
        private fun isRussian(profile:Profile)=profile==YELENA || profile==YELENA_SOURCE || profile==ALEKSEI
        fun sessionFamily(profile:Profile):SessionFamily {
            check(profile in PROFILES) { "Unknown exact Siri profile" }
            return when {
                isNatural(profile) -> SessionFamily.NATURAL
                profile==AMAN -> SessionFamily.AMAN
                profile==MARIE -> SessionFamily.MARIE
                profile==HELENA -> SessionFamily.HELENA
                profile==LUISA -> SessionFamily.LUISA
                profile==FRANCESCA -> SessionFamily.FRANCESCA
                profile==OREN -> SessionFamily.OREN
                profile==MINJI -> SessionFamily.MINJI
                profile==XANDER -> SessionFamily.XANDER
                isTara(profile) -> SessionFamily.TARA
                isRussian(profile) -> SessionFamily.YELENA // One cached Russian pipeline, exact profile-bound weights.
                else -> SessionFamily.SIMONE
            }
        }
        fun bundledAssetPath(profile:Profile,spec:DataFile):String {
            if(profile==AMAN && spec.name in setOf("tts-encoder.onnx","tts-decoder.onnx")) {
                val shared=Tara1029Profile.VALUE.files.single { it.name==spec.name }
                check(shared.bytes==spec.bytes && shared.sha256==spec.sha256) {
                    "Aman shared source frontend must retain exact bytes and SHA; acoustic/voice data are never aliased"
                }
                return "tara1029/${spec.name}"
            }
            check(spec in profile.files) { "Unknown exact Siri data file" }
            if(profile==ALEKSEI && spec.name in setOf("broker.hdr","clc_rur_cfg3.dat",
                    "clc_rur_milena_cfg3.dat","uselect_milena_full.dat")) {
                val shared=YELENA_SOURCE.files.single { it.name==spec.name }
                check(shared.bytes==spec.bytes && shared.sha256==spec.sha256) { "Shared source5.2 frontend must stay exact" }
                return "${assetDirectory(YELENA_SOURCE)}/${spec.name}"
            }
            if(profile==YELENA_SOURCE && spec.name in setOf("acoustic-decoder-dynamic.onnx",
                    "acoustic-encoder-dynamic.onnx","vocoder-h448-original.weights")) {
                val shared=YELENA.files.single { it.name==spec.name }
                check(shared.bytes==spec.bytes && shared.sha256==spec.sha256) { "Yelena source acoustic weights must stay exact" }
                return "${assetDirectory(YELENA)}/${spec.name}"
            }
            if(isNatural(profile) && spec.name in setOf("g2p-encoder-portable.onnx",
                    "g2p-decoder-step-portable.onnx","g2p-text-tables-private.json")) {
                val shared=PROFILE.files.single { it.name==spec.name }
                check(shared.bytes==spec.bytes && shared.sha256==spec.sha256) {
                    "Shared English frontend must have identical pinned bytes and SHA"
                }
                return "${assetDirectory(PROFILE)}/${spec.name}"
            }
            if(profile==AARON_NATURAL && spec.name in setOf("anetec-native-f16.bin","elu-source-f16.bin","vq-embeddings-fp16.bin")) {
                val shared=NATURAL.files.single { it.name==spec.name }
                check(shared==spec) { "Shared ANETEC must have identical pinned bytes and SHA" }
                return "${assetDirectory(NATURAL)}/${spec.name}"
            }
            return "${assetDirectory(profile)}/${spec.name}"
        }
        fun assetDirectory(profile:Profile):String=when {
            profile==PROFILE->"siri1276"
            profile==NATURAL->"simone5029"
            profile==AARON_NATURAL->"aaron5030"
            profile==YELENA->"yelena1125"
            profile==YELENA_SOURCE->"yelena1125-source"
            profile==ALEKSEI->"aleksei1112"
            profile==AMAN->"aman1027"
            profile==MARIE->"marie1076"
            profile==HELENA->"helena1068"
            profile==LUISA->"luisa1011"
            profile==FRANCESCA->"francesca1061"
            profile==OREN->"oren1033"
            profile==MINJI->"minji1039"
            profile==XANDER->"xander1045"
            isTara(profile)->"tara1029"
            else->error("Unknown exact Siri profile; no substitute")
        }
    }
}

internal class SimoneOnnxPipeline(private val folder: File): AutoCloseable {
    private val env=OrtEnvironment.getEnvironment().also { it.setTelemetry(false) }
    private val sessions=mutableMapOf<String,OrtSession>()
    private val table=File(folder,"g2p-text-tables-private.json")
    private val frontend=SimoneTextFrontend.load(table,SimoneBackend.PROFILE.files.single { it.name==table.name }.sha256)
    private val roles=JSONObject(table.readText(Charsets.UTF_8)).getJSONObject("graph_inputs")
    init {
        try {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(1);options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT)
                for((component,name) in mapOf("g2p-encoder" to "g2p-encoder-portable.onnx",
                    "g2p-decoder" to "g2p-decoder-step-portable.onnx",
                    "acoustic-encoder" to "acoustic-encoder-dynamic.onnx",
                    "acoustic-decoder" to "acoustic-decoder-dynamic.onnx")) {
                    sessions[component]=env.createSession(File(folder,name).path,options)
                }
            }
        } catch(t: Throwable) { close();throw t }
    }
    override fun close() { sessions.values.forEach { it.close() };sessions.clear() }

    // Local I/O helper for the four actual graphs, not a backend framework.
    private fun run(component: String,floats: Map<String,Pair<FloatArray,LongArray>>,
                    integers: Map<String,LongArray> = emptyMap(),outputs: Set<String>): Map<String,FloatArray> {
        val inputs=mutableMapOf<String,OnnxTensor>()
        try {
            for((name,data) in floats) inputs[name]=OnnxTensor.createTensor(env,FloatBuffer.wrap(data.first),data.second)
            for((name,values) in integers) inputs[name]=OnnxTensor.createTensor(env,LongBuffer.wrap(values),longArrayOf(values.size.toLong()))
            val session=sessions.getValue(component)
            check(inputs.keys==session.inputNames) { "Pinned Simone graph input contract changed" }
            return session.run(inputs,outputs).use { result ->
                outputs.associateWith { name ->
                    val tensor=result.get(name).orElseThrow { IllegalStateException("Missing Simone output $name") } as OnnxTensor
                    val buffer=tensor.floatBuffer
                    val values=FloatArray(buffer.remaining());buffer.get(values)
                    check(values.size<=1024*256 && values.all { it.isFinite() }) { "Invalid bounded Simone output $name" }
                    values
                }
            }
        } finally { inputs.values.forEach { it.close() } }
    }

    fun synthesize(sentence: SimoneTextFrontend.Sentence,parameters: SpeechParameters,canceled: ()->Boolean): ShortArray? {
        if(canceled()) return null
        val source=frontend.encodeSentence(sentence)
        val postSentence=sentence.copy(inline=sentence.inline.filter { it.mark!="," })
        val needsAlignment=postSentence.inline.isNotEmpty()
        val memory=run("g2p-encoder",emptyMap(),mapOf("word_ids" to source.rows,"position_ids" to source.positions),setOf("memory")).getValue("memory")
        check(memory.size==source.rows.size*256)
        var sums=FloatArray(5*256);var count=floatArrayOf(0f);var row=1
        val rows=mutableListOf<Int>()
        val alignments=mutableListOf<FloatArray>()
        for(position in 0 until 64) {
            if(canceled()) return null
            val output=run("g2p-decoder",mapOf(
                "memory" to (memory to longArrayOf(source.rows.size.toLong(),256)),
                "previous_sum" to (sums to longArrayOf(5,1,256)),
                "previous_count" to (count to longArrayOf(1))),
                mapOf("word_id" to longArrayOf(row.toLong()),"position_id" to longArrayOf(position.toLong())),
                setOf("logits","next_sum","next_count")+
                    (if(needsAlignment) setOf("alignment") else emptySet()))
            val logits=output.getValue("logits");check(logits.size==10951)
            logits[2]=Float.NEGATIVE_INFINITY;if(position==0) logits[1]=Float.NEGATIVE_INFINITY
            row=logits.indices.maxBy { logits[it] };rows+=row
            if(needsAlignment) alignments+=output.getValue("alignment")
            sums=output.getValue("next_sum");count=output.getValue("next_count")
            check(sums.size==1280 && count.size==1 && count[0]==position+1f)
            if(row==1) break
        }
        val groups=if(needsAlignment) frontend.alignedSourceWords(source,rows,alignments) else emptyList()
        val inline=frontend.inlineTargets(postSentence,groups)
        val phones=frontend.phonesFromRows(rows,sentence.ending,inline) // requires a genuine G2P EOS
        if(sentence.inline.isNotEmpty()) Log.i("LocalVoices","simone sourceCommas=${sentence.inline.count { it.mark=="," }} inlinePlaced=${inline.values.sumOf { it.size }}/${postSentence.inline.size} sourceWords=$groups targetMarks=$inline")
        if(canceled()) return null
        val p=phones.ids.size.toLong()
        val encoded=run("acoustic-encoder",mapOf(
            roles.getString("graph_encoder_input_name") to (phones.ids.map { it.toFloat() }.toFloatArray() to longArrayOf(1,p)),
            roles.getString("graph_encoder_input_length_name") to (floatArrayOf(p.toFloat()) to longArrayOf(1)),
            roles.getString("graph_encoder_input_feature_scale_name") to
                (SimoneTextFrontend.acousticScales(p.toInt(),parameters.rate,parameters.pitch) to longArrayOf(1,p,3)),
            roles.getString("graph_encoder_input_feature_bias_name") to (FloatArray((p*3).toInt()) to longArrayOf(1,p,3)),
            roles.getString("graph_encoder_input_feature_variance_scale_switch_name") to (FloatArray((p*3).toInt()) to longArrayOf(1,p,3))),
            outputs=setOf("Identity","Identity_2","Identity_3"))
        val length=encoded.getValue("Identity_2");check(length.size==1)
        val frames=length[0].toInt();check(frames in 1..400 && length[0]==frames.toFloat())
        val alignment=encoded.getValue("Identity")
        check(alignment.size==p.toInt() && alignment.last()==frames.toFloat() &&
            alignment.toList().zipWithNext().all { (a,b) -> a<=b })
        val features=encoded.getValue("Identity_3");check(features.size==frames*256)
        if(canceled()) return null
        val mel=run("acoustic-decoder",mapOf("input_decoder_input" to (features to longArrayOf(1,frames.toLong(),256)),
            "input_decoder_length" to (length to longArrayOf(1))),outputs=setOf("Identity_1")).getValue("Identity_1")
        check(mel.size==frames*80)
        Log.i("LocalVoices","simone profile=${SimoneBackend.PROFILE.id} sourceRows=${source.rows.joinToString(",")} targetRows=${rows.joinToString(",")} phoneIds=${phones.ids.joinToString(",")} ending=${sentence.ending} frames=$frames durationScale=${100f/parameters.rate} pitchScale=${parameters.pitch/100f} neutralFeatures=${parameters.rate==100 && parameters.pitch==100} originalRuntime=false")
        if(canceled()) return null
        return SimoneVocoder.render(mel,frames,File(folder,"vocoder-h448-original.weights").path,SimoneCancelGate(canceled))
    }
}

internal class SimoneCancelGate(private val stopped: ()->Boolean) {
    @Suppress("unused") fun isCanceled(): Boolean=stopped()
}
internal object SimoneVocoder {
    init { System.loadLibrary("localvoices_simone") }
    external fun render(mel: FloatArray,frames: Int,weights: String,gate: SimoneCancelGate): ShortArray?
    external fun changeNaturalRate(pcm:FloatArray,rate:Int,gate:SimoneCancelGate):FloatArray?
    external fun renderNatural(codes:IntArray,frames:Int,folder:String,gate:SimoneCancelGate):FloatArray?
}

/** Real 24000/20000→22050 conversion, never a sample-rate relabel. Linear prototype
 * resampling is explicit; no claim of complete original Mac postprocessing.
 */
internal object SimonePcm {
    fun toServiceRate(samples: ShortArray,volume: Int,inputRate:Int=24000,maxFrames:Int=400): ByteArray {
        require(inputRate==24000 || inputRate==20000)
        require(maxFrames==400 || (maxFrames==800 && inputRate==24000))
        require(samples.isNotEmpty() && samples.size<=(if(inputRate==24000) maxFrames*240 else 1000*200) && volume in 0..100)
        val numerator=if(inputRate==24000) 147 else 441
        val denominator=if(inputRate==24000) 160 else 400
        val count=samples.size.toLong()*numerator/denominator
        val output=ByteBuffer.allocate(count.toInt()*2).order(ByteOrder.LITTLE_ENDIAN)
        for(i in 0 until count.toInt()) {
            val position=i.toLong()*denominator
            val left=(position/numerator).toInt();val fraction=(position%numerator).toInt()
            val a=samples[left].toInt();val b=samples[minOf(left+1,samples.lastIndex)].toInt()
            val value=(a.toLong()*(numerator-fraction)+b.toLong()*fraction)*volume/(numerator*100)
            output.putShort(value.toShort())
        }
        return output.array()
    }
}
