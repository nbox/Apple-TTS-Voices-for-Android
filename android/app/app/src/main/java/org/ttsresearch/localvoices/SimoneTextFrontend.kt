package org.ttsresearch.localvoices

import org.json.JSONObject
import java.io.File

/** Concrete experimental Simone1276 G2P text boundary.
 * The private ONNX graphs consume these exact zero-based model rows. This is
 * not Hydra normalization, beam search or full native prosody. The bounded
 * inline-mark association below is source-derived, not the native formatter.
 * Tables stay external/private; neither Apple code nor another G2P is used.
 */
internal class SimoneTextFrontend(private val tables: Tables) {
    data class Tables(
        val sourceRows: Map<String,Int>,
        val targetLabels: List<String>,
        val bpeRankByJoin: Map<String,Int>,
        val phoneMap: Map<String,Int>,
        val sourceEos: Int=1,
        val targetBos: Int=1,
        val targetEos: Int=1,
        val targetUnk: Int=2
    )
    data class Source(val pieces: List<String>,val rows: LongArray,val positions: LongArray)
    class UnsupportedText(message:String):IllegalArgumentException(message)
    data class Phones(val words: List<String>,val symbols: List<String>,val ids: IntArray)
    data class InlineMark(val afterSourceWord: Int,val mark: String)
    data class Sentence(val text: String,val ending: String,val inline: List<InlineMark> = emptyList())

    /** Lowercase words, internal ASCII apostrophes and bounded ASCII numbers.
     * The original-data G2P, not hand-written number expansion, handles digits.
     * Raw42 and decimal/signed examples have measured model outputs. The latter
     * differ from native normalization (minus/negative); not full Hydra TN.
     */
    fun encodePlainText(text: String): Source {
        if(!plainInput(text)) {
            throw UnsupportedText("Экспериментальный Simone frontend: слова English и ограниченные числа ASCII, без дат/сумм")
        }
        val pieces=text.split(' ').flatMap(::bpeWord)
        return encodePieces(pieces)
    }

    /** Original greedy and ONNX agree on the fixed comma/Read context.
     * Commas condition G2P and are emitted by that model, not inserted a second
     * time after it. Semicolon/colon retain their earlier bounded post path. */
    fun encodeSentence(sentence:Sentence):Source {
        val lexical=encodePlainText(sentence.text)
        val commas=sentence.inline.filter { it.mark=="," }.groupingBy { it.afterSourceWord }.eachCount()
        if(commas.isEmpty()) return lexical
        require(commas.keys.all { it in sentence.text.split(' ').indices })
        var word=0
        val pieces=buildList {
            for(piece in lexical.pieces) {
                add(piece)
                if(!piece.endsWith("@@")) {
                    repeat(commas[word] ?: 0) { add(",") }
                    word++
                }
            }
        }
        return encodePieces(pieces)
    }

    private fun encodePieces(pieces:List<String>):Source {
        if(pieces.size !in 1..99) throw UnsupportedText("Simone source sequence exceeds the bounded G2P input")
        val rows=pieces.map { piece ->
            tables.sourceRows[piece]?.toLong()
                ?: throw UnsupportedText("Unknown original Simone source piece; no substituted G2P")
        }+tables.sourceEos.toLong()
        require(rows.all { it in 0..19702 })
        return Source(pieces,rows.toLongArray(),LongArray(rows.size) { it.toLong() })
    }

    /** Actual GetPairs key is adjacent concatenation, not a tuple. Pick the
     * lowest-rank leftmost occurrence, merge it once, then recalculate pairs.
     */
    fun bpeWord(word: String): List<String> {
        val points=word.codePoints().toArray()
        if(points.size !in 1..128 || ' ' in word) throw UnsupportedText("Simone word exceeds the bounded English input")
        val symbols=points.map { String(Character.toChars(it)) }.toMutableList()
        symbols[symbols.lastIndex]+="</w>"
        repeat(points.size) {
            var chosen=-1
            var lowest=Int.MAX_VALUE
            for(i in 0 until symbols.lastIndex) {
                val rank=tables.bpeRankByJoin[symbols[i]+symbols[i+1]] ?: continue
                if(rank<lowest) { lowest=rank;chosen=i }
            }
            if(chosen>=0) {
                symbols[chosen]+=symbols[chosen+1]
                symbols.removeAt(chosen+1)
            }
        }
        val last=symbols.last()
        require(last.endsWith("</w>")) { "Original BPE word-end marker lost" }
        if(last=="</w>") symbols.removeAt(symbols.lastIndex)
        else symbols[symbols.lastIndex]=last.removeSuffix("</w>")
        require(symbols.isNotEmpty() && symbols.all { it.isNotEmpty() })
        return symbols.mapIndexed { i,s -> if(i<symbols.lastIndex) "$s@@" else s }
    }

    /** Convert actual decoder rows, not inferred IPA. EOS must really have
     * been generated. Word boundaries are explicit configured markers; these
     * words are NOT a claim of original shifted source-word alignment.
     */
    fun phonesFromRows(rows: List<Int>,ending: String="",inlineTargets: Map<Int,List<String>> = emptyMap()): Phones {
        require(ending in setOf("",".","?","!"))
        require(rows.size in 2..65 && rows.last()==tables.targetEos)
        val words=targetWordsFromRows(rows)
        // Original Hydra declares .?! as phoneme punctuation and inserts
        // boundary records separately from lexical phones. This is our
        // bounded ending-metadata path, not the whole Hydra/post-rule port.
        require(inlineTargets.keys.all { it in words.indices } &&
            inlineTargets.values.flatten().all { it in setOf(",",";",":") })
        val symbols=buildList {
            words.forEachIndexed { index,text ->
                addAll(text.split('-'));add("#")
                inlineTargets[index].orEmpty().forEach { add(it);add("#") }
            }
            if(ending.isNotEmpty()) { add(ending);add("#") }
            add("~")
        }
        require(symbols.size in 1..256 && symbols.all { it.isNotEmpty() })
        val ids=symbols.map { symbol ->
            tables.phoneMap[symbol] ?: error("Unknown original Simone acoustic phone; no substitution")
        }
        return Phones(words,symbols,ids.toIntArray())
    }

    /** Same actual G2P rows; a second acoustic asset must supply its own markers/map. */
    fun targetWordsFromRows(rows:List<Int>):List<String> {
        require(rows.size in 2..65 && rows.last()==tables.targetEos)
        val words=mutableListOf<String>()
        var word=""
        for(row in rows.dropLast(1)) {
            require(row in tables.targetLabels.indices && row!=tables.targetEos && row!=tables.targetUnk)
            val piece=tables.targetLabels[row]
            require(piece.isNotEmpty() && piece !in setOf("<eps>","<s>","</s>","<unk>"))
            if(piece.endsWith("@@")) word+=piece.removeSuffix("@@")
            else { words+=word+piece;word="" }
        }
        require(word.isEmpty() && words.isNotEmpty()) { "Incomplete target BPE at EOS" }
        return words
    }

    /** Source-derived shifted/backward/FIFO alignment, not a claim of the
     * complete native formatter. Read the decoder's existing alignment output;
     * do not guess that each decoded word equals one source word (e.g. BPE).
     */
    fun alignedSourceWords(source: Source,rows: List<Int>,raw: List<FloatArray>): List<Set<Int>> {
        require(rows.size in 2..65 && rows.last()==tables.targetEos && raw.size==rows.size)
        val width=source.pieces.size
        require(width>0 && source.rows.size==width+1 && raw.all { r ->
            r.size==width+1 && r.all { it.isFinite() && it in 0f..1f }
        })
        fun winner(values: FloatArray): Int {
            var best=0f;var index=0
            for(i in 0 until width) if(values[i]>best) { best=values[i];index=i }
            return index
        }
        // Keep complete memory/EOS during inference; trim only association
        // columns, then copy record[i] alignment to record[i-1] and drop EOS.
        val scores=raw.drop(1)
        val count=rows.size-1
        val forward=scores.mapIndexed { t,r -> winner(r) to t }.toSet()
        val backward=(0 until width).map { s ->
            var best=0f;var index=0
            for(t in 0 until count) if(scores[t][s]>best) { best=scores[t][s];index=t }
            s to index
        }
        val backwardSet=backward.toSet()
        val queue=backward.filter { it in forward }.toMutableList()
        val covered=queue.map { it.second }.toMutableSet()
        var cursor=0
        while(cursor<queue.size) {
            val (s,t)=queue[cursor++]
            for(ds in -1..1) for(dt in listOf(-1,1)) {
                val ns=s+ds;val nt=t+dt;val pair=ns to nt
                if(ns in 0 until width && nt in 0 until count && nt !in covered &&
                    (pair in forward || pair in backwardSet)) {
                    queue+=pair;covered+=nt
                }
            }
        }
        val byTarget=List(count) { mutableListOf<Int>() }
        queue.forEach { (s,t) -> byTarget[t]+=s }
        var word=0
        val sourceWords=source.pieces.map { piece ->
            if(piece==",") (word-1).coerceAtLeast(0)
            else word.also { if(!piece.endsWith("@@")) word++ }
        }
        val groups=mutableListOf<Set<Int>>();val indices=mutableSetOf<Int>()
        rows.dropLast(1).forEachIndexed { t,row ->
            require(row in tables.targetLabels.indices && row!=tables.targetUnk)
            indices+=byTarget[t].map { sourceWords[it] }
            if(!tables.targetLabels[row].endsWith("@@")) { groups+=indices.toSet();indices.clear() }
        }
        require(indices.isEmpty())
        return groups
    }

    /** If association is ambiguous, keep all lexical speech and omit that
     * prosodic mark; never move it into an invented phonetic word or switch voice.
     */
    fun inlineTargets(sentence: Sentence,groups: List<Set<Int>>): Map<Int,List<String>> {
        val out=linkedMapOf<Int,MutableList<String>>()
        for(mark in sentence.inline) {
            val index=groups.indices.lastOrNull { i ->
                mark.afterSourceWord in groups[i] && groups[i].all { it<=mark.afterSourceWord }
            } ?: continue
            out.getOrPut(index) { mutableListOf() }+=mark.mark
        }
        return out
    }

    companion object {
        private const val WORD="[a-z]+(?:'[a-z]+)*"
        private const val NUMBER="-?[0-9]{1,6}(?:\\.[0-9]{1,6})?"
        private val plainSyntax=Regex("(?:$WORD|$NUMBER)(?: (?:$WORD|$NUMBER))*")
        private fun plainInput(text:String)=text.length in 1..512 && plainSyntax.matches(text)
        /** Bound each model input without relaxing grammar or dropping signs.
         * A refused sentence must not discard later sentences. This is not a
         * new abbreviation, SSML or language detector. */
        fun boundedInputs(text:String):List<String> {
            require(text.length<=20000)
            return text.trim().split(Regex("(?<=[.!?])\\s+"))
                .filter { it.isNotBlank() }.flatMap(ForeignTextPolicy::chunks)
        }
        /** Concrete portable model controls, not Apple's GlobalProperty enum.
         * Rate changes predicted duration, not WAV sample rate. Pitch uses the
         * source-confirmed channel1; energy remains1, volume is applied to PCM.
         * CPU controls measured rate120 and pitch110 separately. This does not
         * claim physical-Hz ratios or original Mac percentage equivalence.
         */
        fun acousticScales(phones: Int,rate: Int,pitch: Int): FloatArray {
            require(phones in 1..256 && rate in 50..400 && pitch in 50..200)
            return FloatArray(phones*3) { i -> when(i%3) {
                0 -> 100f/rate
                1 -> pitch/100f
                else -> 1f
            } }
        }

        /** Keep lexical G2P and punctuation metadata separate. The five ending
         * mappings are from this voice's original hydra_adapter config.
         * Original Hydra uses a default period when terminal punctuation is
         * absent (process_data 0x26ebc914c..0x26ebc91d4). Other repeated endings
         * use the last mark; no full sentence-break,
         * abbreviation, arbitrary numeric formatting, SSML or language-detector claim.
         */
        fun sentences(text: String): List<Sentence> {
            // Original Simone1276 returns the same Nashville phonemes for
            // don't/it's and don’t/it’s. Canonicalize only this measured glyph;
            // words still go through the original BPE/G2P, not expansion.
            val canonical=text.replace('\u2019','\'')
                // Measured original text keeps the same lexical phones for
                // ordinary double quotes and well-known -> well known. Its
                // word-boundary/prosody markers are NOT identical: this is
                // bounded input support, not a complete Hydra quote parser.
                .replace(Regex("[\"\u201c\u201d]")," ")
                .replace(Regex("(?<=[A-Za-z])-(?=[A-Za-z])")," ")
            if(!(text.length in 1..512 && Regex("[a-zA-Z0-9' \\t\\r\\n.!?,;:-]+").matches(canonical) &&
                !Regex("[0-9][!?,;:][0-9]").containsMatchIn(canonical) &&
                !Regex("(?<![0-9])\\.(?=[0-9])").containsMatchIn(canonical))) {
                throw UnsupportedText("Приватный Simone MVP: English и ограниченные числа ASCII, без дат/сумм/SSML")
            }
            // A dot strictly between ASCII digits belongs to the raw numeric
            // token, not an ending. The complete lexical grammar below rejects
            // multiple dots/ranges instead of silently reading another number.
            val parts=Regex("((?:[^.!?]|(?<=[0-9])\\.(?=[0-9]))+)([.!?]+|$)").findAll(canonical).mapNotNull { match ->
                val plain=match.groupValues[1].trim().lowercase(java.util.Locale.US)
                    .replace(Regex("[ \\t\\r\\n]+")," ")
                if(plain.isEmpty()) null else {
                    val marks=match.groupValues[2]
                    val ending=when(marks) {
                        "!!" -> "!"
                        "!?","?!","??","?" -> "?"
                        "" -> "."
                        else -> marks.last().toString()
                    }
                    val words=mutableListOf<String>();val inline=mutableListOf<InlineMark>()
                    Regex("[,;:]|[^,;:]+").findAll(plain).forEach { token ->
                        val value=token.value.trim()
                        if(value in setOf(",",";",":")) {
                            if(words.isNotEmpty()) inline+=InlineMark(words.lastIndex,value)
                        } else if(value.isNotEmpty()) words+=value.split(' ')
                    }
                    if(words.isEmpty()) null else {
                        val spoken=words.joinToString(" ")
                        if(!plainInput(spoken)) throw UnsupportedText("Simone: неподдержанный формат слова или числа; исходный знак не удаляется")
                        Sentence(spoken,ending,inline)
                    }
                }
            }.toList()
            if(parts.size !in 1..8) throw UnsupportedText("Simone accepts one to eight bounded English sentences")
            return parts
        }

        /** APK/backend must pin this externally prepared table's SHA. An
         * arbitrary downloaded JSON cannot change the graph/voice contract.
         */
        fun load(file: File,expectedSha256: String): SimoneTextFrontend {
            require(Regex("[0-9a-f]{64}").matches(expectedSha256))
            PackChecks.plain(file)
            require(file.isFile && file.length() in 1..2*1024*1024 && PackChecks.sha256(file)==expectedSha256)
            val json=JSONObject(file.readText(Charsets.UTF_8))
            require(json.getInt("schema")==1 && json.getString("voice")=="Simone" &&
                json.getInt("content_version")==1276 && json.getString("locale")=="en-US" &&
                json.getString("bpe_version")=="0.2" && json.getString("bpe_mode")=="keep" &&
                json.getInt("bpe_merge_count")==25000 && json.getString("word_boundary")=="#" &&
                json.getString("sentence_end")=="~")
            fun map(name: String,max: Int): Map<String,Int> {
                val objectValue=json.getJSONObject(name)
                require(objectValue.length() in 1..32769)
                return objectValue.keys().asSequence().associateWith { key ->
                    require(key.length in 1..4096)
                    objectValue.getInt(key).also { require(it in 0..max) }
                }
            }
            val source=map("source_rows",19702)
            val ranks=map("bpe_rank_by_join",24999)
            val phones=map("phone_map",511)
            val labels=json.getJSONArray("target_labels")
            require(labels.length()==10951)
            val target=List(labels.length()) { labels.getString(it).also { s -> require(s.length in 1..4096) } }
            require(source["</s>"]==1 && target[1]=="</s>" && target[2]=="<unk>" &&
                json.getInt("source_eos")==1 && json.getInt("target_bos")==1 &&
                json.getInt("target_eos")==1 && json.getInt("target_unk")==2 &&
                phones["#"]==3 && phones["~"]==1)
            return SimoneTextFrontend(Tables(source,target,ranks,phones))
        }
    }
}
