package org.ttsresearch.localvoices

import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.File
import java.nio.FloatBuffer

/** Concrete Yelena1125 path: numeric native Milena6.5 frontend -> own Yelena
 * ONNX acoustics -> existing h448 kernel with Yelena weights. Not a voice swap. */
internal object YelenaPhones {
    const val MAX_FRAMES=800 // <=192000 PCM samples; existing40s native deadline remains.
    fun requireAlekseiRateFrames(frames:Int,rate:Int) {
        require(rate in 50..400)
        // Existing waveform-rate JNI accepts480..95520 raw samples and
        // returns at most192000. Preserve those native safety limits.
        if(rate!=100 && frames !in 2..398)
            throw SimoneTextFrontend.UnsupportedText("Aleksei text refusal: сократите фрагмент для изменения скорости")
    }
    // Exact source1125 gryphon.cfg neural_adapter.end_period. Original code
    // 0x26ec962d0..0x26ec96354 applies it to the last lexical word when that
    // word has no recognized punctuation. Not language guessing or a fabricated
    // JNI EOS flag: source packets are complete native C frontend chunks.
    private const val SOURCE_END_PERIOD='.'
    fun frameCount(value:Float):Int {
        val frames=value.toInt()
        check(value.isFinite() && value==frames.toFloat() && frames>=1) { "Invalid Yelena decoder length" }
        if(frames>MAX_FRAMES)
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: fragment exceeds prototype frame bound")
        return frames
    }
    fun ids(codes:IntArray,symbols:Map<String,Int>):IntArray {
        if(codes.isEmpty() || codes.size>255)
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: unsupported phoneme count")
        check(symbols["~"]==1) { "Pinned Yelena EOS contract changed" }
        val ids=IntArray(codes.size+1)
        for(i in codes.indices) {
            val code=codes[i]
            val id=if(code in 1..127) symbols[code.toChar().toString()] else null
            if(id==null || id !in 2..63)
                throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: unmapped native phone $code")
            ids[i]=id
        }
        ids[ids.lastIndex]=1
        return ids
    }
    /** Lexical part of the separate source1125 experimental adapter.
     * Inputs are live LINGDB LD_W_PHON words, not cached phrases.
     * Source PHON is a checked one-byte, NUL-terminated field: quote and
     * hyphen are stress/syllable notation, not model phones. The source
     * Gryphon config has empty stress_marker, '#' word boundary and '~' EOS.
     * Sentence ending must already be supplied by the source segmentation;
     * do not guess language, punctuation or word spans here. Full source
     * marker/prosody handling remains pending; complex chunks are refused.
     */
    fun sourceWordIds(phoneticWords:List<ByteArray>,ending:String,symbols:Map<String,Int>):IntArray {
        check(symbols["~"]==1 && symbols["#"]==3) { "Pinned Yelena source boundary contract changed" }
        if(phoneticWords.isEmpty() || phoneticWords.size>40 || ending !in listOf("!","?",",",".",":",";"))
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: unsupported source lexical chunk")
        val codes=mutableListOf<Int>()
        for(word in phoneticWords) {
            codes+=sourcePhonCodes(word,symbols)
            codes+='#'.code
        }
        codes+=ending.single().code
        return ids(codes.toIntArray(),symbols) // Existing strict256 bound and exactly one EOS.
    }
    private fun sourcePhonCodes(word:ByteArray,symbols:Map<String,Int>,question:Boolean=false):List<Int> {
        check(word.size in 2..256 && word.last()==0.toByte() && word.dropLast(1).none { it==0.toByte() }) {
            "Yelena source PHON field has invalid termination/extent"
        }
        // Original FE-only neural IDs and the separate live LINGDB capture
        // agree: source kind9's terminal question prefix \\TQ\\ is notation,
        // not T/Q phones. Admit only this observed prefix in that exact role;
        // unknown commands, misplaced markers and extra backslashes stay strict.
        val marker=byteArrayOf(92,84,81,92)
        val tagged=word.size>marker.size && marker.indices.all { word[it]==marker[it] }
        if(tagged && !question)
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: misplaced source question marker")
        val codes=mutableListOf<Int>()
        for(index in (if(tagged) marker.size else 0) until word.lastIndex) {
            val code=word[index].toInt() and 255
            if(code=='"'.code || code=='-'.code) continue // Source stress/syllable notation only.
            if(code==':'.code) {
                // Source numeric oracle: c: in dvadts+atogo becomes the same
                // neural c, not the sentence-colon token. Admit only attached
                // lexical length notation; leading/duplicated marks stay strict.
                val previous=if(index>0) (word[index-1].toInt() and 255).toChar() else '\u0000'
                if(symbols[previous.toString()] !in 2..63 || previous in "!#.,:;?\"-\\")
                    throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: misplaced source phone length marker")
                continue
            }
            val id=if(code in 1..127) symbols[code.toChar().toString()] else null
            if(id==null || id !in 2..63)
                throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: unmapped source phone $code")
            codes+=code
        }
        if(codes.isEmpty()) throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: empty source phonetic word")
        return codes
    }
    fun sourceChunkIds(chunk:MauiBridge.SourceChunk,symbols:Map<String,Int>):IntArray {
        val bytes=chunk.normalized
        check(bytes.size in 2..512 && bytes.last()==0.toByte() &&
            bytes.dropLast(1).all { (it.toInt() and 255) in 1..127 }) { "Yelena source normalized field contract" }
        val text=bytes.copyOf(bytes.size-1).toString(Charsets.US_ASCII)
        check(chunk.words.size in 1..64 && chunk.words.all { it.begin>=0 && it.end>=it.begin && it.end<=text.length }) {
            "Yelena source word spans outside normalized text"
        }
        if(chunk.words.any { it.kind !in listOf(4,5,6,9,10,11,12,13,14,15) })
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: unsupported source event/marker")
        check(chunk.words.filter { it.kind==5 || it.kind==6 || it.kind==15 }.all { it.phon.isEmpty() }) {
            "Yelena source wrapper unexpectedly contains PHON"
        }
        val lexical=chunk.words.filter { it.kind==4 || it.kind in 9..14 }
        // Original/live number controls give kind6 as an empty-PHON annotation
        // covering whole lexical words (dva; dvadts+atogo oktjabrja). Their words
        // are already present and must be rendered exactly once, not discarded.
        check(chunk.words.filter { it.kind==6 }.all { annotation ->
            annotation.begin<annotation.end && lexical.any { it.begin==annotation.begin } &&
                lexical.any { it.end==annotation.end }
        }) { "Yelena source annotation does not cover whole lexical words" }
        val last=text.indexOfLast { !it.isWhitespace() }
        val explicitEnding=if(last>=0 && text[last] in "!?.,:;") text[last] else null
        // Preserve a native explicit ending. Otherwise transfer the original
        // end_period rule only for a complete, owned lexical tail. Unknown
        // punctuation, unowned text and unsupported source events stay strict.
        val ending=explicitEnding ?: if(last>=0 && text[last].isLetterOrDigit() &&
            lexical.lastOrNull()?.end==last+1) SOURCE_END_PERIOD else '\u0000'
        check(symbols["~"]==1 && symbols["#"]==3) { "Pinned Yelena source boundary contract changed" }
        if(ending !in "!?.,:;" || lexical.isEmpty() || lexical.size>40)
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: source punctuation adapter is limited")
        var end=0
        val codes=mutableListOf<Int>()
        for((index,word) in lexical.withIndex()) {
            check(word.begin>=end) { "Yelena source overlapping lexical spans" }
            // The source frontend can put one '_' between two lexical records.
            // Live Aleksei packets for "голоса.тест" and "голоса. тест" have
            // identical phones/spans, with '_' vs space outside the records.
            // Consume only that bounded native separator, just as whitespace;
            // the normal '#' below already represents the inter-word boundary.
            val nativeWordSeparator=index>0 && lexical[index-1].begin<end && word.begin<word.end &&
                word.begin-end==1 && text[end]=='_'
            if(!nativeWordSeparator && text.substring(end,word.begin).any { !it.isWhitespace() })
                throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: source text outside lexical spans")
            val orth=text.substring(word.begin,word.end)
            val punctuation=orth.lastOrNull()?.takeIf { it in "!?.,:;" }
            if(orth.take(if(punctuation==null) orth.length else orth.length-1).any { it in "!?.,:;" })
                throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: punctuation inside a native lexical span")
            val terminal=index==lexical.lastIndex
            if(punctuation!=null && ((terminal && punctuation!=ending) || (!terminal && punctuation !in ",:;")))
                throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: unsupported source internal punctuation")
            codes+=sourcePhonCodes(word.phon,symbols,question=word.kind==9 && terminal && punctuation=='?')
            codes+='#'.code
            // Native oracles: internal source pauses retain their own token
            // (# , # / # : # / # ; #). save_break's comma metadata is not a
            // replacement of these neural IDs. A terminal mark follows # once.
            // No guessed word segmentation or new prosody values are introduced.
            if(!terminal && punctuation!=null && punctuation in ",:;") { codes+=punctuation.code;codes+='#'.code }
            end=word.end
        }
        if((end until text.length).any { !text[it].isWhitespace() && !(it==last && text[it]==ending) })
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: source tail outside lexical spans")
        codes+=ending.code
        return ids(codes.toIntArray(),symbols)
    }
    fun admit(text:String) {
        if(text.isBlank() || '\u0000' in text || text.toByteArray(Charsets.UTF_8).size>4096)
            throw SimoneTextFrontend.UnsupportedText("Yelena text refusal: invalid native frontend input")
    }
    fun boundedInputs(text:String):List<String> {
        require(text.length<=20000) // Same outer request limit as NativeBackend.
        val parts=mutableListOf<String>();var start=0
        while(start<text.length) {
            val remaining=text.codePointCount(start,text.length)
            var end=text.offsetByCodePoints(start,minOf(80,remaining))
            if(end<text.length && !text[end].isWhitespace() && !text[end-1].isWhitespace()) {
                val boundary=(end-1 downTo start).firstOrNull { text[it].isWhitespace() }
                if(boundary!=null) end=boundary+1 else {
                    // Keep the whole word. Try the real installed frontend;
                    // its bounded refusal belongs inside the per-fragment
                    // synthesis catch, not outside NativeBackend's loop.
                    while(end<text.length && !text[end].isWhitespace())
                        end=text.offsetByCodePoints(end,1)
                }
            }
            val part=text.substring(start,end)
            if(part.isNotBlank()) parts+=part
            start=end
        }
        return parts
    }
}

internal class YelenaOnnxPipeline(private val folder:File,private val sourceFrontend:Boolean=false,
                                private val aleksei:Boolean=false):AutoCloseable {
    companion object {
        // The two original encoder contracts have different output names.
        // Never request Yelena's Identity_3 from Aleksei's three-output graph.
        fun encoderOutputs(aleksei:Boolean):Set<String> = if(aleksei)
            setOf("Identity","Identity_1","Identity_2") else setOf("Identity","Identity_2","Identity_3")
    }
    private val env=OrtEnvironment.getEnvironment().also { it.setTelemetry(false) }
    private val sessions=mutableMapOf<String,OrtSession>()
    private val config=JSONObject(File(folder,if(aleksei) "aleksei-config-private.json" else if(sourceFrontend) "yelena-source-config-private.json" else "yelena-config-private.json").readText(Charsets.UTF_8))
    private val symbols=config.getJSONObject("phone_map").let { map -> map.keys().asSequence().associateWith { map.getInt(it) } }
    private val lengthOutput=if(aleksei) "Identity" else "Identity_2"
    private val featuresOutput=if(aleksei) "Identity_1" else "Identity_3"
    private val alignmentOutput=if(aleksei) "Identity_2" else "Identity"
    private val melOutput=if(aleksei) "Identity_3" else "Identity_1"
    init {
        check(!aleksei || sourceFrontend)
        check(config.getString("voice")==if(aleksei) "Aleksei" else "Yelena")
        check(config.getInt("content_version")==if(aleksei) 1112 else 1125)
        check(symbols.size==(if(aleksei) 63 else 64) && symbols.values.toSet()==(0..(if(aleksei) 62 else 63)).toSet() && symbols["~"]==1 &&
            config.getInt("maximum_frames")==YelenaPhones.MAX_FRAMES && config.getInt("frame_capacity_revision")==2)
        check(config.getString("frontend_version")==if(sourceFrontend) "5.2.4.14345" else "6.5.000003")
        check(!aleksei || config.getInt("raw_sample_rate")==24000)
        try {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(1);options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT)
                for(component in listOf("encoder","decoder"))
                    sessions[component]=env.createSession(File(folder,"acoustic-$component-dynamic.onnx").path,options)
            }
        } catch(t:Throwable) { close();throw t }
    }
    override fun close() { sessions.values.forEach { it.close() };sessions.clear() }
    private data class Buffer(val values:FloatArray,val shape:LongArray)
    private fun run(component:String,feeds:Map<String,Pair<FloatArray,LongArray>>,wanted:Set<String>):Map<String,Buffer> {
        val inputs=mutableMapOf<String,OnnxTensor>()
        try {
            for((name,data) in feeds) inputs[name]=OnnxTensor.createTensor(env,FloatBuffer.wrap(data.first),data.second)
            val session=sessions.getValue(component)
            check(inputs.keys==session.inputNames) { "Pinned Yelena graph inputs changed" }
            return session.run(inputs,wanted).use { result ->
                if(component=="encoder") {
                    // Refuse an overlong *text* result before copying its
                    // larger alignment/features. Invalid scalar shape/value
                    // and every unrelated tensor-capacity error stay fatal.
                    val length=result.get(lengthOutput).orElseThrow {
                        IllegalStateException("Missing Yelena decoder length")
                    } as OnnxTensor
                    val scalar=length.floatBuffer
                    check(length.info.shape.contentEquals(longArrayOf(1)) && scalar.remaining()==1)
                    YelenaPhones.frameCount(scalar.get(0))
                }
                wanted.associateWith { name ->
                    val tensor=result.get(name).orElseThrow { IllegalStateException("Missing Yelena output $name") } as OnnxTensor
                    val raw=tensor.floatBuffer
                    check(raw.remaining() in 1..262144) { "Yelena output capacity exceeded" }
                    val values=FloatArray(raw.remaining());raw.get(values)
                    check(values.all { it.isFinite() }) { "Nonfinite Yelena output" }
                    Buffer(values,tensor.info.shape.copyOf())
                }
            }
        } finally { inputs.values.forEach { it.close() } }
    }
    fun synthesize(text:String,parameters:SpeechParameters,canceled:()->Boolean,frontend:(String)->IntArray):ShortArray? {
        if(canceled()) return null
        YelenaPhones.admit(text) // Deliberately inside the caller's existing synthesis catch.
        val codes=frontend(text)
        if(canceled()) return null
        val phones=YelenaPhones.ids(codes,symbols)
        return render(phones,parameters,canceled)
    }
    fun synthesizeSource(chunk:MauiBridge.SourceChunk,parameters:SpeechParameters,canceled:()->Boolean):ShortArray? {
        check(sourceFrontend) { "Yelena source requires its explicit model configuration" }
        if(canceled()) return null
        return render(YelenaPhones.sourceChunkIds(chunk,symbols),parameters,canceled)
    }
    private fun render(phones:IntArray,parameters:SpeechParameters,canceled:()->Boolean):ShortArray? {
        if(canceled()) return null
        if(aleksei && parameters.pitch!=100)
            throw SimoneTextFrontend.UnsupportedText("Aleksei text refusal: высота поддерживается только100%")
        val p=phones.size.toLong()
        val inputs=linkedMapOf(
            "input" to (phones.map { it.toFloat() }.toFloatArray() to longArrayOf(1,p)),
            "input_length" to (floatArrayOf(p.toFloat()) to longArrayOf(1)))
        if(!aleksei) inputs.putAll(mapOf(
            "input_feature_scale" to (SimoneTextFrontend.acousticScales(p.toInt(),parameters.rate,parameters.pitch) to longArrayOf(1,p,3)),
            "input_feature_bias" to (FloatArray((p*3).toInt()) to longArrayOf(1,p,3)),
            "input_feature_variance_scale_switch" to (FloatArray((p*3).toInt()) to longArrayOf(1,p,3))))
        val encoded=run("encoder",inputs,encoderOutputs(aleksei))
        val length=encoded.getValue(lengthOutput)
        check(length.shape.contentEquals(longArrayOf(1)) && length.values.size==1)
        val frames=YelenaPhones.frameCount(length.values[0])
        val alignment=encoded.getValue(alignmentOutput)
        check(alignment.shape.contentEquals(longArrayOf(1,p,frames.toLong()))) { "Yelena alignment matrix shape changed" }
        val features=encoded.getValue(featuresOutput)
        check(features.shape.size==3 && features.shape[0]==1L && features.shape[2]==256L &&
            features.shape[1] in frames.toLong()..1024L && features.values.size.toLong()==features.shape[1]*256L) {
            "Invalid Yelena padded feature extent"
        }
        if(canceled()) return null
        // Native Yelena returns feature_rows != decoder_length (305 vs265 in
        // the saved control). Keep both; do not crop/zero-pad into agreement.
        val mel=run("decoder",mapOf("input_decoder_input" to (features.values to features.shape),
            "input_decoder_length" to (length.values to longArrayOf(1))),setOf(melOutput)).getValue(melOutput)
        check(mel.shape.contentEquals(longArrayOf(1,frames.toLong(),80)) && mel.values.size==frames*80)
        val frontend=if(sourceFrontend) "live-source5.2-LINGDB" else "live-Maui6.5"
        val profile=if(aleksei) Aleksei1112Profile.VALUE else if(sourceFrontend) Yelena1125Profile.SOURCE else Yelena1125Profile.VALUE
        Log.i("LocalVoices","${if(aleksei) "aleksei" else "yelena"} profile=${profile.id} frontend=$frontend phoneCount=${phones.size-1} featureRows=${features.shape[1]} frames=$frames cachedPhones=false originalEspresso=false")
        if(canceled()) return null
        if(aleksei) YelenaPhones.requireAlekseiRateFrames(frames,parameters.rate)
        val pcm=SimoneVocoder.render(mel.values,frames,File(folder,"vocoder-h448-original.weights").path,SimoneCancelGate(canceled)) ?: return null
        if(!aleksei || parameters.rate==100) return pcm
        if(canceled()) return null
        val changed=SimoneVocoder.changeNaturalRate(FloatArray(pcm.size) { pcm[it]/32768f },parameters.rate,SimoneCancelGate(canceled)) ?: return null
        check(changed.isNotEmpty() && changed.size<=YelenaPhones.MAX_FRAMES*240 && changed.all { it.isFinite() })
        return ShortArray(changed.size) { (changed[it]*32768.0).toInt().coerceIn(-32768,32767).toShort() }
    }
}
