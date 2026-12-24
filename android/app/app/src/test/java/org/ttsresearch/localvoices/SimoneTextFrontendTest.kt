package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class SimoneTextFrontendTest {
    @Test fun boundedInputsKeepGoodSentencesAroundAnUnsupportedFragment() {
        val text="This is a voice. This_part_is_not_supported. This is a sample."
        val chunks=SimoneTextFrontend.boundedInputs(text)
        assertEquals(listOf("This is a voice.","This_part_is_not_supported.","This is a sample."),chunks)
        val frontend=SimoneTextFrontend(tables())
        frontend.encodeSentence(SimoneTextFrontend.sentences(chunks.first()).single())
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { SimoneTextFrontend.sentences(chunks[1]) }
        frontend.encodeSentence(SimoneTextFrontend.sentences(chunks.last()).single())
        val long="This is a voice. ".repeat(50)
        val bounded=SimoneTextFrontend.boundedInputs(long)
        assertTrue(bounded.all { it.length<=256 })
        assertEquals(long.trim(),bounded.joinToString(" "))
        val signed=SimoneTextFrontend.boundedInputs("-42. This is a voice.")
        assertEquals("-42.",signed.first())
        assertEquals(SimoneTextFrontend.Sentence("-42","."),SimoneTextFrontend.sentences(signed.first()).single())
        assertEquals(SimoneTextFrontend.Sentence("1.5","."),SimoneTextFrontend.sentences("1.5.").single())
    }
    @Test fun commaConditionsSourceAndModelEmitsOnlyOneAcousticComma() {
        val base=tables()
        val labels=base.targetLabels.toMutableList().also { it[23]="," }
        val frontend=SimoneTextFrontend(base.copy(sourceRows=base.sourceRows+("," to 28),targetLabels=labels))
        val source=frontend.encodeSentence(SimoneTextFrontend.sentences("This, is.").single())
        assertEquals(listOf("this",",","is"),source.pieces)
        assertArrayEquals(longArrayOf(34,28,9,1),source.rows)
        assertArrayEquals(longArrayOf(0,1,2,3),source.positions)
        val phones=frontend.phonesFromRows(listOf(31,23,11,1),".")
        assertEquals(1,phones.symbols.count { it=="," })
        assertThrows(IllegalArgumentException::class.java) {
            frontend.encodeSentence(SimoneTextFrontend.Sentence("this is",".",listOf(SimoneTextFrontend.InlineMark(9,","))))
        }
    }
    @Test fun sourceCommaDoesNotShiftLaterLexicalWordAssociation() {
        val base=tables()
        val labels=base.targetLabels.toMutableList().also { it[23]="," }
        val frontend=SimoneTextFrontend(base.copy(sourceRows=base.sourceRows+("," to 28),targetLabels=labels))
        val sentence=SimoneTextFrontend.sentences("This, is;").single()
        val source=frontend.encodeSentence(sentence)
        val raw=listOf(floatArrayOf(1f,0f,0f,0f),floatArrayOf(1f,0f,0f,0f),
            floatArrayOf(0f,1f,0f,0f),floatArrayOf(0f,0f,1f,0f))
        val groups=frontend.alignedSourceWords(source,listOf(31,23,11,1),raw)
        assertEquals(listOf(setOf(0),setOf(0),setOf(1)),groups)
        val marks=frontend.inlineTargets(sentence.copy(inline=sentence.inline.filter { it.mark!="," }),groups)
        assertEquals(mapOf(2 to listOf(";")),marks)
    }
    // Small fixtures test orchestration, not a replacement for native/ONNX
    // evidence. Row/phone IDs below are from the preserved five-word control.
    private fun tables(): SimoneTextFrontend.Tables {
        val target=MutableList(10951) { "unused" }
        target[1]="</s>";target[2]="<unk>"
        for((row,label) in mapOf(31 to "D-I-s",11 to "I-z",10 to "$",206 to "v-y:-s",
            485 to "s-145:-@@",6964 to "m-P-L")) target[row]=label
        return SimoneTextFrontend.Tables(
            mapOf("this" to 34,"is" to 9,"a" to 5,"voice" to 2389,"sam@@" to 4595,"ple" to 2384),
            target,
            listOf("sa","sam","pl","ple</w>","th","thi","this</w>","is</w>",
                "vo","voi","voic","voice</w>").mapIndexed { rank,key -> key to rank }.toMap(),
            mapOf("D" to 27,"I" to 31,"s" to 74,"#" to 3,"z" to 83,"$" to 4,
                "v" to 78,"y:" to 82,"145:" to 10,"m" to 67,"P" to 40,"L" to 36,"~" to 1,
                "?" to 21,"!" to 2,"." to 6,"," to 5,";" to 20,":" to 19))
    }
    @Test fun pinnedRowContractIncludesSourceEosButNoSourceBos() {
        val source=SimoneTextFrontend(tables()).encodePlainText("this is a voice sample")
        assertEquals(listOf("this","is","a","voice","sam@@","ple"),source.pieces)
        assertArrayEquals(longArrayOf(34,9,5,2389,4595,2384,1),source.rows)
        assertArrayEquals(longArrayOf(0,1,2,3,4,5,6),source.positions)
    }
    @Test fun targetBpeAndExactPhonesPreserveStressMarkers() {
        val phones=SimoneTextFrontend(tables()).phonesFromRows(listOf(31,11,10,206,485,6964,1))
        assertEquals(listOf("D-I-s","I-z","$","v-y:-s","s-145:-m-P-L"),phones.words)
        assertArrayEquals(intArrayOf(27,31,74,3,31,83,3,4,3,78,82,74,3,74,10,67,40,36,3,1),phones.ids)
    }
    @Test fun equalRankChoosesLeftmostConcatenation() {
        val frontend=SimoneTextFrontend(tables().copy(bpeRankByJoin=mapOf("aa" to 0,"aa</w>" to 0)))
        assertEquals(listOf("aa@@","a"),frontend.bpeWord("aaa"))
    }
    @Test fun originalDeclaredEndingMappingsStaySeparateFromLexicalG2P() {
        assertEquals(listOf(SimoneTextFrontend.Sentence("is this ready","?"),
            SimoneTextFrontend.Sentence("it is ready","!")),
            SimoneTextFrontend.sentences("Is this ready?! It is ready!!"))
        assertEquals(listOf(SimoneTextFrontend.Sentence("this","."),
            SimoneTextFrontend.Sentence("is",".")),SimoneTextFrontend.sentences("This... Is"))
        assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.sentences(".5") }
    }
    @Test fun endingUsesTheExactOriginalPhoneAndBoundaryIds() {
        val frontend=SimoneTextFrontend(tables())
        val plain=frontend.phonesFromRows(listOf(31,1))
        val question=frontend.phonesFromRows(listOf(31,1),"?")
        assertArrayEquals(plain.ids.dropLast(1).toIntArray()+intArrayOf(21,3,1),question.ids)
        assertArrayEquals(intArrayOf(27,31,74,3,2,3,1),frontend.phonesFromRows(listOf(31,1),"!").ids)
        assertThrows(IllegalArgumentException::class.java) { frontend.phonesFromRows(listOf(31,1),";") }
    }
    @Test fun noSilentAlternateG2POrFalseEos() {
        val frontend=SimoneTextFrontend(tables())
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { frontend.encodePlainText("unknown") }
        assertThrows(IllegalArgumentException::class.java) { frontend.phonesFromRows(listOf(31,11)) }
        assertThrows(IllegalArgumentException::class.java) { frontend.phonesFromRows(listOf(485,1)) }
    }
    @Test fun normalizationIsNotFalselyClaimed() {
        val frontend=SimoneTextFrontend(tables())
        assertThrows(IllegalArgumentException::class.java) { frontend.encodePlainText("Hello world.") }
        for(text in listOf("1.2.3","--42","42apples","1234567","10/14/2026","$42","1,5","+42",".5","1e5")) {
            assertThrows(IllegalArgumentException::class.java) { frontend.encodePlainText(text) }
        }
    }
    @Test fun foreignScriptIsAnIdentifiedAdmissionRefusalNotAModelFailure() {
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { SimoneTextFrontend.sentences("Русский фрагмент.") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { SimoneTextFrontend.sentences("普通话。") }
        val frontend=SimoneTextFrontend(tables())
        val invalid=assertThrows(IllegalArgumentException::class.java) { frontend.phonesFromRows(listOf(31,11)) }
        assertFalse(invalid is SimoneTextFrontend.UnsupportedText)
    }
    @Test fun rawIntegerUsesOriginalSourceRowsWithoutNumberExpansion() {
        // Preserved own G2P input: i have42 apples; no Apple oracle rerun.
        val fixture=tables().copy(
            sourceRows=mapOf("i" to 111,"have" to 55,"42" to 3727,"ap@@" to 439,"ples" to 3325),
            bpeRankByJoin=listOf("ha","hav","have</w>","42</w>","ap","pl","ple","ples</w>")
                .mapIndexed { rank,key -> key to rank }.toMap())
        val source=SimoneTextFrontend(fixture).encodePlainText("i have 42 apples")
        assertEquals(listOf("i","have","42","ap@@","ples"),source.pieces)
        assertArrayEquals(longArrayOf(111,55,3727,439,3325,1),source.rows)
    }
    @Test fun measuredNumericTokensPreserveSignAndDecimalInOriginalBpe() {
        val fixture=tables().copy(sourceRows=mapOf("1.5" to 11808,"-@@" to 251,"42" to 3727),
            bpeRankByJoin=listOf("1.","1.5</w>","42</w>")
                .mapIndexed { rank,key -> key to rank }.toMap())
        val encoded=SimoneTextFrontend(fixture).encodePlainText("1.5 -42")
        assertEquals(listOf("1.5","-@@","42"),encoded.pieces)
        assertArrayEquals(longArrayOf(11808,251,3727,1),encoded.rows)
        assertEquals(listOf(SimoneTextFrontend.Sentence("i have 1.5 apples","."),
            SimoneTextFrontend.Sentence("it is -42 degrees",".")),
            SimoneTextFrontend.sentences("I have 1.5 apples. It is -42 degrees."))
        assertEquals(SimoneTextFrontend.Sentence("1.5","?"),SimoneTextFrontend.sentences("1.5?").single())
        for(value in listOf("1.2.3","1-2","--42","- 42","+42","1,5","1:5","10/14/2026","1234567","1.1234567","\u221242")) {
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { SimoneTextFrontend.sentences(value) }
        }
    }
    @Test fun internalAsciiApostropheUsesOriginalG2PWithoutManualExpansion() {
        // Source IDs234/494 exist in the pinned original-derived tables.
        // Small merge ranks here exercise orchestration, not a native oracle.
        val fixture=tables().copy(sourceRows=mapOf("don't" to 234,"it's" to 494),
            bpeRankByJoin=listOf("do","don","don'","don't</w>","it","it'","it's</w>")
                .mapIndexed { rank,key -> key to rank }.toMap())
        val frontend=SimoneTextFrontend(fixture)
        val sentence=SimoneTextFrontend.sentences("Don't it's").single()
        assertEquals(SimoneTextFrontend.Sentence("don't it's","."),sentence)
        assertArrayEquals(longArrayOf(234,494,1),frontend.encodePlainText(sentence.text).rows)
        for(text in listOf("'don't","it's'","don''t")) {
            assertThrows(IllegalArgumentException::class.java) { frontend.encodePlainText(text) }
        }
    }
    @Test fun acousticControlsPreserveSettingsAndNeutralInputExactly() {
        val regular=Profiles.all.first { it.backend==Backend.VOCALIZER }
        val saved=LanguageSettings(regular.id,rate=110,pitch=120,volume=75)
        assertArrayEquals(floatArrayOf(1f,1f,1f,1f,1f,1f),
            SimoneTextFrontend.acousticScales(2,100,100),0f)
        assertArrayEquals(floatArrayOf(100f/110,1.2f,1f),
            SimoneTextFrontend.acousticScales(1,saved.rate,saved.pitch),0f)
        assertEquals(110,saved.rate)
        assertEquals(120,saved.pitch)
        assertEquals(75,saved.volume)
        assertEquals(regular.id,saved.voiceId)
    }
    @Test fun measuredCpuControlsUseTheirExactChannelsAndKeepBounds() {
        assertArrayEquals(floatArrayOf(5f/6f,1.1f,1f,5f/6f,1.1f,1f),
            SimoneTextFrontend.acousticScales(2,120,110),0f)
        assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.acousticScales(0,100,100) }
        assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.acousticScales(1,0,100) }
    }
    @Test fun measuredSmartApostropheKeepsAsciiSourceRowsAndSyntaxGuards() {
        val fixture=tables().copy(sourceRows=mapOf("don't" to 234,"it's" to 494),
            bpeRankByJoin=listOf("do","don","don'","don't</w>","it","it'","it's</w>")
                .mapIndexed { rank,key -> key to rank }.toMap())
        val frontend=SimoneTextFrontend(fixture)
        val ascii=SimoneTextFrontend.sentences("Don't it's").single()
        val smart=SimoneTextFrontend.sentences("Don’t it’s").single()
        assertEquals(ascii,smart)
        assertArrayEquals(frontend.encodePlainText(ascii.text).rows,
            frontend.encodePlainText(smart.text).rows)
        for(text in listOf("‘don't","it‘s")) {
            assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.sentences(text) }
        }
        for(text in listOf("’don't","it's’","don’’t")) {
            assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.sentences(text) }
        }
    }
    @Test fun measuredTypographyKeepsWordsAndDoesNotEraseNumericSigns() {
        val text="\u201cA well-known voice is ready.\u201d She said, \"Read this short text.\""
        assertEquals(listOf(
            SimoneTextFrontend.Sentence("a well known voice is ready","."),
            SimoneTextFrontend.Sentence("she said read this short text",".",
                listOf(SimoneTextFrontend.InlineMark(1,",")))),
            SimoneTextFrontend.sentences(text))
        for(unsupported in listOf("1-2","10-14-2026","well--known")) {
            assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.sentences(unsupported) }
        }
    }
    @Test fun inlineMarksStayOutsideLexicalSourceWords() {
        val sentence=SimoneTextFrontend.sentences("Hello, world; it is clear: yes.").single()
        assertEquals("hello world it is clear yes",sentence.text)
        assertEquals(".",sentence.ending)
        assertEquals(listOf(SimoneTextFrontend.InlineMark(0,","),
            SimoneTextFrontend.InlineMark(1,";"),SimoneTextFrontend.InlineMark(4,":")),sentence.inline)
        assertThrows(IllegalArgumentException::class.java) { SimoneTextFrontend.sentences("1,5") }
    }
    @Test fun shiftedAssociationPreservesSourceAndTargetBpeWordBoundaries() {
        val frontend=SimoneTextFrontend(tables())
        val raw=listOf(floatArrayOf(1f,0f,0f),floatArrayOf(1f,0f,0f),floatArrayOf(0f,1f,0f))
        assertEquals(listOf(setOf(0),setOf(1)),frontend.alignedSourceWords(
            frontend.encodePlainText("this is"),listOf(31,11,1),raw))
        assertEquals(listOf(setOf(0)),frontend.alignedSourceWords(
            frontend.encodePlainText("sample"),listOf(485,6964,1),raw))
        assertThrows(IllegalArgumentException::class.java) {
            frontend.alignedSourceWords(frontend.encodePlainText("this is"),listOf(31,11,1),
                raw.map { it.copyOf().also { r -> r[0]=Float.NaN } })
        }
    }
    @Test fun inlineMarkUsesAlignedWordAndOriginalPhoneWithoutChangingLexicalPhones() {
        val frontend=SimoneTextFrontend(tables())
        val sentence=SimoneTextFrontend.sentences("This, is.").single()
        val marks=frontend.inlineTargets(sentence,listOf(setOf(0),setOf(1)))
        assertEquals(mapOf(0 to listOf(",")),marks)
        assertArrayEquals(intArrayOf(27,31,74,3,5,3,31,83,3,6,3,1),
            frontend.phonesFromRows(listOf(31,11,1),".",marks).ids)
        assertEquals(emptyMap<Int,List<String>>(),
            frontend.inlineTargets(sentence,listOf(setOf(0,1))))
        for((mark,id) in mapOf(";" to 20,":" to 19)) {
            assertArrayEquals(intArrayOf(27,31,74,3,id,3,1),
                frontend.phonesFromRows(listOf(31,1),inlineTargets=mapOf(0 to listOf(mark))).ids)
        }
    }
}
