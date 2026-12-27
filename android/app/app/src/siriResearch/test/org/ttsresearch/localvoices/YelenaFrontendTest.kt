package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class YelenaFrontendTest {
    @Test fun exactAlekseiEncoderOutputsNeverRequestTheOldYelenaIdentity3() {
        assertEquals(setOf("Identity","Identity_1","Identity_2"),YelenaOnnxPipeline.encoderOutputs(true))
        assertFalse("Identity_3" in YelenaOnnxPipeline.encoderOutputs(true))
        assertEquals(setOf("Identity","Identity_2","Identity_3"),YelenaOnnxPipeline.encoderOutputs(false))
    }
    @Test fun alekseiKeepsItsOwnWeightsAndRemapsSharedSourceSymbols() {
        val profile=SimoneBackend.ALEKSEI
        assertEquals("siri-aleksei-source-1112",profile.id)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(100,SettingRules.fixedPitch(profile))
        val symbols=sourceSymbols.filterKeys { it!="pau" }.keys.withIndex().associate { it.value to it.index }
        assertEquals(63,symbols.size)
        assertArrayEquals(intArrayOf(62,41,54,38,55,56,58,20,47,30,4,3,6,1),
            YelenaPhones.sourceWordIds(listOf(sourcePhon("\"zdra-stvJj-T\$")),".",symbols))
        val shared=setOf("broker.hdr","clc_rur_cfg3.dat","clc_rur_milena_cfg3.dat","uselect_milena_full.dat")
        for(file in profile.files) {
            assertEquals("${if(file.name in shared) "yelena1125-source" else "aleksei1112"}/${file.name}",
                SimoneBackend.bundledAssetPath(profile,file))
            if(file.name in setOf("acoustic-encoder-dynamic.onnx","acoustic-decoder-dynamic.onnx","vocoder-h448-original.weights"))
                assertNotEquals(SimoneBackend.YELENA.files.single { it.name==file.name }.sha256,file.sha256)
        }
        val settings=LanguageSettings(profile.id,100,95,80)
        assertNotNull(SettingRules.previewParameterIssue(profile,settings))
        assertEquals(95,settings.pitch) // Never silently alter the saved language parameters.
    }
    @Test fun alekseiWaveformRateKeepsTheExistingNativeBufferBounds() {
        YelenaPhones.requireAlekseiRateFrames(800,100)
        YelenaPhones.requireAlekseiRateFrames(398,50)
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { YelenaPhones.requireAlekseiRateFrames(399,50) }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { YelenaPhones.requireAlekseiRateFrames(1,120) }
    }
    private val symbols=mapOf("~" to 1,"#" to 3,"z" to 63,"d" to 41,"r" to 55,"a" to 38)
    private val sourceSymbols=(listOf("_","~","!","#","$",",",".",":",";","?","@")+
        ('A'..'Z').map { it.toString() }+listOf("^")+('a'..'p').map { it.toString() }+
        listOf("pau")+('r'..'z').map { it.toString() }).withIndex().associate { it.value to it.index }
    private fun sourcePhon(value:String)=value.toByteArray(Charsets.US_ASCII)+byteArrayOf(0)

    @Test fun sourceColonAndSemicolonKeepDistinctOriginalPauseIdsAndEveryWord() {
        val combined="Это пример: голос готов; можно слушать. У меня 2 яблока. Сегодня 20 октября."
        assertEquals(listOf(combined),YelenaPhones.boundedInputs(combined)) // Keep native date context intact.
        // One new independent original FE-only oracle, two native source
        // packets. No punctuation matrix or normalized-input re-tokenizer.
        val first=MauiBridge.SourceChunk(sourcePhon("eto primjer: golos gotov; mohno sluwatj=."),arrayOf(
            MauiBridge.SourceWord(15,0,12,byteArrayOf()),
            MauiBridge.SourceWord(4,0,3,sourcePhon("\"E-t@")),
            MauiBridge.SourceWord(5,0,41,byteArrayOf()),
            MauiBridge.SourceWord(4,4,12,sourcePhon("pR\$-\"Mer")),
            MauiBridge.SourceWord(15,13,25,byteArrayOf()),
            MauiBridge.SourceWord(4,13,18,sourcePhon("\"go-l@z")),
            MauiBridge.SourceWord(4,19,25,sourcePhon("g^-\"tof")),
            MauiBridge.SourceWord(15,26,41,byteArrayOf()),
            MauiBridge.SourceWord(4,26,31,sourcePhon("\"moZ-n@")),
            MauiBridge.SourceWord(4,32,41,sourcePhon("\"slu-SIT"))))
        val second=MauiBridge.SourceChunk(sourcePhon("vsjo ponjatno."),arrayOf(
            MauiBridge.SourceWord(15,0,14,byteArrayOf()),
            MauiBridge.SourceWord(4,0,4,sourcePhon("fCO")),
            MauiBridge.SourceWord(5,0,14,byteArrayOf()),
            MauiBridge.SourceWord(4,5,14,sourcePhon("p^-\"NAt-n@"))))
        assertArrayEquals(intArrayOf(15,57,10,3,53,28,4,23,42,55,3,7,3,44,52,49,10,63,3,
            44,37,57,52,43,3,8,3,50,52,36,51,10,3,56,49,58,29,19,30,3,6,1),
            YelenaPhones.sourceChunkIds(first,sourceSymbols))
        assertArrayEquals(intArrayOf(43,13,25,3,53,37,24,11,57,51,10,3,6,1),
            YelenaPhones.sourceChunkIds(second,sourceSymbols))
    }

    @Test fun sourceNumberAnnotationKeepsAllExpandedWordsOnce() {
        // Actual independent number control: native expanded 2 to dva.
        val first=MauiBridge.SourceChunk(sourcePhon("u mjenja dva jabloka."),arrayOf(
            MauiBridge.SourceWord(15,0,21,byteArrayOf()),
            MauiBridge.SourceWord(4,0,1,sourcePhon("J")),
            MauiBridge.SourceWord(5,0,21,byteArrayOf()),
            MauiBridge.SourceWord(4,2,8,sourcePhon("M\$-\"NA")),
            MauiBridge.SourceWord(4,9,12,sourcePhon("\"dva")),
            MauiBridge.SourceWord(6,9,12,byteArrayOf()),
            MauiBridge.SourceWord(9,13,21,sourcePhon("\"jA-bl@-k@"))))
        assertArrayEquals(intArrayOf(20,3,23,4,24,11,3,41,59,38,3,47,11,39,49,10,48,10,3,6,1),
            YelenaPhones.sourceChunkIds(first,sourceSymbols))
        for(annotation in listOf(MauiBridge.SourceWord(6,9,11,byteArrayOf()),
                MauiBridge.SourceWord(6,9,12,sourcePhon("ra")))) {
            val bad=MauiBridge.SourceChunk(first.normalized,first.words+annotation)
            try { YelenaPhones.sourceChunkIds(bad,sourceSymbols);fail("Corrupt annotation stays critical") }
            catch(expected:IllegalStateException) { }
        }
    }
    @Test fun malformedNativeNumberAnnotationIsARecoverableTextRefusal() {
        val error=IllegalStateException("Yelena source annotation does not cover whole lexical words")
        assertTrue(ForeignTextPolicy.recoverableSourceAnnotation(error,"email@example.com"))
        assertTrue(ForeignTextPolicy.recoverableSourceAnnotation(error,"https://example.com/a"))
        assertFalse(ForeignTextPolicy.recoverableSourceAnnotation(error,"plain Russian text"))
        assertFalse(ForeignTextPolicy.recoverableSourceAnnotation(IllegalStateException("other"),"email@example.com"))
    }
    @Test fun sourceNumberLengthAndFinalBreakMatchOriginalWithoutInventingEosMetadata() {
        // Original IDs are independent of this decoder; source c: has no extra
        // neural ':' token. Numeric expansion/stress comes from native data.
        val words=listOf("C\$-\"vo-dN^","dv^-\"c:a-t@-v@","^k-T\$-\"bRA").map(::sourcePhon)
        assertArrayEquals(intArrayOf(13,4,59,52,41,24,37,3,41,59,37,40,38,57,10,59,10,3,
            37,48,30,4,39,28,11,3,6,1),YelenaPhones.sourceWordIds(words,".",sourceSymbols))
        for(value in listOf(":ra","r::a","r-:a","r\":a")) {
            try { YelenaPhones.sourceWordIds(listOf(sourcePhon(value)),".",sourceSymbols);fail("No generic punctuation eraser") }
            catch(expected:SimoneTextFrontend.UnsupportedText) { }
        }
        // Exact source gryphon.cfg end_period="." and the original final-word
        // branch add this token; no extra LINGDB/JNI EOS field is required.
        val last=MauiBridge.SourceChunk(sourcePhon("sjegodnja dvadts+atogo oktjabrja"),arrayOf(
            MauiBridge.SourceWord(4,0,9,words[0]),MauiBridge.SourceWord(4,10,22,words[1]),
            MauiBridge.SourceWord(6,10,32,byteArrayOf()),MauiBridge.SourceWord(4,23,32,words[2])))
        assertArrayEquals(intArrayOf(13,4,59,52,41,24,37,3,41,59,37,40,38,57,10,59,10,3,
            37,48,30,4,39,28,11,3,6,1),YelenaPhones.sourceChunkIds(last,sourceSymbols))
    }

    @Test fun sourceEndPeriodUsesOnlyAnOwnedLexicalTailAndKeepsExplicitQuestion() {
        for(text in listOf("ra","ra  ","ra.")) {
            val end=if(text=="ra.") 3 else 2
            val chunk=MauiBridge.SourceChunk(sourcePhon(text),arrayOf(MauiBridge.SourceWord(4,0,end,sourcePhon("ra"))))
            assertArrayEquals(intArrayOf(55,38,3,6,1),YelenaPhones.sourceChunkIds(chunk,sourceSymbols))
        }
        val question=MauiBridge.SourceChunk(sourcePhon("ra?"),arrayOf(MauiBridge.SourceWord(4,0,3,sourcePhon("ra"))))
        assertArrayEquals(intArrayOf(55,38,3,9,1),YelenaPhones.sourceChunkIds(question,sourceSymbols))
        for((text,end) in listOf("ra>" to 3,"ra lost" to 2,"ra? lost" to 2)) {
            val chunk=MauiBridge.SourceChunk(sourcePhon(text),arrayOf(MauiBridge.SourceWord(4,0,end,sourcePhon("ra"))))
            try { YelenaPhones.sourceChunkIds(chunk,sourceSymbols);fail("No unknown suffix eraser") }
            catch(expected:SimoneTextFrontend.UnsupportedText) { }
        }
    }

    @Test fun sourceCommaAndQuestionMatchNewIndependentOriginalNeuralInputs() {
        // New original FE-only oracle and separate live C LINGDB fields.
        // Native spans include the comma/ending; wrapper records aren't words.
        val first=MauiBridge.SourceChunk(sourcePhon("zdravstvuj+tje, mir!"),arrayOf(
            MauiBridge.SourceWord(15,0,15,byteArrayOf()),
            MauiBridge.SourceWord(4,0,15,sourcePhon("\"zdra-stvJj-T\$")),
            MauiBridge.SourceWord(5,0,20,byteArrayOf()),
            MauiBridge.SourceWord(15,16,20,byteArrayOf()),
            MauiBridge.SourceWord(4,16,20,sourcePhon("\"Mir"))))
        val second=MauiBridge.SourceChunk(sourcePhon("vsjo gotovo?"),arrayOf(
            MauiBridge.SourceWord(15,0,12,byteArrayOf()),
            MauiBridge.SourceWord(4,0,4,sourcePhon("fCO")),
            MauiBridge.SourceWord(5,0,12,byteArrayOf()),
            MauiBridge.SourceWord(9,5,12,sourcePhon("\\TQ\\g^-\"to-v@"))))
        assertArrayEquals(intArrayOf(63,41,55,38,56,57,59,20,47,30,4,3,5,3,23,46,55,3,2,1),
            YelenaPhones.sourceChunkIds(first,sourceSymbols))
        assertArrayEquals(intArrayOf(43,13,25,3,44,37,57,52,59,10,3,9,1),
            YelenaPhones.sourceChunkIds(second,sourceSymbols))
    }
    @Test fun sourceQuestionNotationHasOnlyItsConfirmedRoleAndNeverErasesUnknownCommands() {
        for(word in listOf("\\TN\\ra","\\TQra","ra\\TQ\\","\\TQ\\\\TQ\\ra")) {
            val chunk=MauiBridge.SourceChunk(sourcePhon("ra?"),arrayOf(MauiBridge.SourceWord(9,0,3,sourcePhon(word))))
            try { YelenaPhones.sourceChunkIds(chunk,sourceSymbols);fail("No generic command eraser") }
            catch(expected:SimoneTextFrontend.UnsupportedText) { }
        }
        for((kind,text) in listOf(4 to "ra?",9 to "ra.",9 to "ra!")) {
            val chunk=MauiBridge.SourceChunk(sourcePhon(text),arrayOf(MauiBridge.SourceWord(kind,0,3,sourcePhon("\\TQ\\ra"))))
            try { YelenaPhones.sourceChunkIds(chunk,sourceSymbols);fail("Question tag must have its native role") }
            catch(expected:SimoneTextFrontend.UnsupportedText) { }
        }
        try { YelenaPhones.sourceWordIds(listOf(sourcePhon("\\TQ\\ra")),"?",sourceSymbols);fail("No tag admission without native span/kind") }
        catch(expected:SimoneTextFrontend.UnsupportedText) { }
    }
    @Test fun sourceCommaRemainsInsideItsNativeWordSpanAndKeepsEveryPhone() {
        val first=sourcePhon("ra");val second=sourcePhon("zd")
        val firstCopy=first.clone();val secondCopy=second.clone()
        val valid=MauiBridge.SourceChunk(sourcePhon("ra, zd."),arrayOf(
            MauiBridge.SourceWord(4,0,3,first),MauiBridge.SourceWord(4,4,7,second)))
        assertArrayEquals(intArrayOf(55,38,3,5,3,63,41,3,6,1),YelenaPhones.sourceChunkIds(valid,sourceSymbols))
        assertArrayEquals(firstCopy,first);assertArrayEquals(secondCopy,second)
        val unowned=MauiBridge.SourceChunk(sourcePhon("ra, zd."),arrayOf(
            MauiBridge.SourceWord(4,0,2,first),MauiBridge.SourceWord(4,4,7,second)))
        try { YelenaPhones.sourceChunkIds(unowned,sourceSymbols);fail("Cannot guess ownership of punctuation in a gap") }
        catch(expected:SimoneTextFrontend.UnsupportedText) { }
    }

    @Test fun nativeNoSpaceBoundaryRetainsBothOwnedWordsAndOneBoundary() {
        fun packet(separator:Char)=MauiBridge.SourceChunk(sourcePhon("golosa${separator}tjest"),arrayOf(
            MauiBridge.SourceWord(15,0,12,byteArrayOf()),
            MauiBridge.SourceWord(4,0,6,sourcePhon("golosA")),
            MauiBridge.SourceWord(5,0,12,byteArrayOf()),
            MauiBridge.SourceWord(9,7,12,sourcePhon("Test"))))
        val expected=listOf(sourcePhon("golosA"),sourcePhon("Test"))
        assertArrayEquals(YelenaPhones.sourceWordIds(expected,".",sourceSymbols),YelenaPhones.sourceChunkIds(packet('_'),sourceSymbols))
        assertArrayEquals(YelenaPhones.sourceChunkIds(packet(' '),sourceSymbols),YelenaPhones.sourceChunkIds(packet('_'),sourceSymbols))
    }

    @Test fun nativeSeparatorDoesNotDiscardNeighboursOrAdmitOtherUnownedText() {
        fun packet(text:String, first:Int,last:Int) = MauiBridge.SourceChunk(sourcePhon(text),arrayOf(
            MauiBridge.SourceWord(4,first,first+2,sourcePhon("ra")),
            MauiBridge.SourceWord(4,last,last+2,sourcePhon("da"))))
        val attached=MauiBridge.SourceChunk(sourcePhon("da ra_da ra."),arrayOf(
            MauiBridge.SourceWord(4,0,2,sourcePhon("da")), MauiBridge.SourceWord(4,3,5,sourcePhon("ra")),
            MauiBridge.SourceWord(4,6,8,sourcePhon("da")), MauiBridge.SourceWord(4,9,12,sourcePhon("ra"))))
        assertArrayEquals(YelenaPhones.sourceWordIds(listOf("da","ra","da","ra").map(::sourcePhon),".",sourceSymbols),
            YelenaPhones.sourceChunkIds(attached,sourceSymbols))
        for (invalid in listOf(packet("_ra da",1,4), packet("ra da_",0,3), packet("ra__da",0,4),
                packet("ra_.da",0,4), packet("ra_2da",0,4), packet("ra.da",0,3))) {
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { YelenaPhones.sourceChunkIds(invalid,sourceSymbols) }
        }
    }

    @Test fun sourceJniPacketUsesNativeTextSpansAndOneLexicalWordNotWrappers() {
        val chunk=MauiBridge.SourceChunk(sourcePhon("zdravstvuj+tje."),arrayOf(
            MauiBridge.SourceWord(15,0,15,byteArrayOf()),
            MauiBridge.SourceWord(4,0,15,sourcePhon("\"zdra-stvJj-T\$")),
            MauiBridge.SourceWord(5,0,15,byteArrayOf())))
        assertArrayEquals(intArrayOf(63,41,55,38,56,57,59,20,47,30,4,3,6,1),
            YelenaPhones.sourceChunkIds(chunk,sourceSymbols))
        val second=MauiBridge.SourceChunk(sourcePhon("eto korotkij+ obrazjets+ russkogo golosa."),arrayOf(
            MauiBridge.SourceWord(15,0,41,byteArrayOf()),
            MauiBridge.SourceWord(4,0,3,sourcePhon("\"E-t@")),
            MauiBridge.SourceWord(5,0,41,byteArrayOf()),
            MauiBridge.SourceWord(4,4,13,sourcePhon("k^-\"rot-K\$j")),
            MauiBridge.SourceWord(9,14,24,sourcePhon("^-br^-\"wec")),
            MauiBridge.SourceWord(4,25,33,sourcePhon("\"ru-sk@-v@")),
            MauiBridge.SourceWord(4,34,41,sourcePhon("\"go-l@-s@"))))
        assertArrayEquals(intArrayOf(15,57,10,3,48,37,55,52,57,21,4,47,3,37,39,55,37,60,42,40,3,
            55,58,56,48,10,59,10,3,44,52,49,10,56,10,3,6,1),YelenaPhones.sourceChunkIds(second,sourceSymbols))
    }
    @Test fun sourcePacketDoesNotEraseUnimplementedMarkersOrInventMissingWords() {
        val word=MauiBridge.SourceWord(4,0,3,sourcePhon("ra"))
        for(chunk in listOf(
                MauiBridge.SourceChunk(sourcePhon("ra."),arrayOf(MauiBridge.SourceWord(17,0,3,byteArrayOf()),word)),
                MauiBridge.SourceChunk(sourcePhon("ra, ra."),arrayOf(MauiBridge.SourceWord(4,0,7,sourcePhon("ra")))),
                MauiBridge.SourceChunk(sourcePhon("ra>"),arrayOf(MauiBridge.SourceWord(4,0,3,sourcePhon("ra")))),
                MauiBridge.SourceChunk(sourcePhon("ra. lost"),arrayOf(word)),
                MauiBridge.SourceChunk(sourcePhon("ra."),emptyArray()))) {
            if(chunk.words.isEmpty()) {
                try { YelenaPhones.sourceChunkIds(chunk,sourceSymbols);fail("Corrupt packet stays critical") }
                catch(expected:IllegalStateException) { }
            } else {
                try { YelenaPhones.sourceChunkIds(chunk,sourceSymbols);fail("No dropped source content") }
                catch(expected:SimoneTextFrontend.UnsupportedText) { }
            }
        }
    }
    @Test fun sourceProfileSharesOnlyPinnedAcousticsAndKeepsTheOldVariant() {
        val source=Yelena1125Profile.SOURCE;val old=Yelena1125Profile.VALUE
        assertNotEquals(old.id,source.id);assertNotEquals(old.packageKey,source.packageKey)
        assertEquals(Compatibility.EXPERIMENTAL,source.compatibility)
        assertEquals(Backend.SIRI_RESEARCH,source.backend)
        assertEquals(3,source.files.count { it.name.endsWith(".dat") })
        assertFalse(source.files.any { it.name=="rur_milena_embedded-high_1-0-6.dat" })
        for(spec in source.files) {
            val path=SimoneBackend.bundledAssetPath(source,spec)
            assertEquals(if(spec.name in setOf("acoustic-decoder-dynamic.onnx","acoustic-encoder-dynamic.onnx",
                "vocoder-h448-original.weights")) "yelena1125/${spec.name}" else "yelena1125-source/${spec.name}",path)
        }
        assertTrue(old.files.any { it.name=="rur_milena_embedded-high_1-0-6.dat" })
    }
    @Test fun sourceBrokerChangesOnlyTheConfirmedRegistryComponentInMemory() {
        val broker="<BROKERSTRING>pipeline/Russian/milena/48/full_155mrf22/text/pcm</BROKERSTRING>"
        val component="<COMPONENT>monogryph/featextract</COMPONENT>"
        val text="<NUANCE>$broker<language>Russian</language>$component</NUANCE>"
        val input=text.toByteArray();val copy=input.clone()
        assertEquals(text.replace(component,"<COMPONENT>be/featextract</COMPONENT>"),
            MauiBackend.source1125Broker(input).toString(Charsets.UTF_8))
        assertArrayEquals(copy,input)
        for(invalid in listOf(text.replace(component,""),text+component,text.replace("/48/","/22/"))) {
            try { MauiBackend.source1125Broker(invalid.toByteArray());fail("Wrong source contract") }
            catch(expected:IllegalStateException) { }
        }
    }

    @Test fun sourceWordsMatchBothPreservedOriginalNeuralInputs() {
        // Actual LINGDB fields captured before LD_clear; expected arrays from
        // the separate original SiriTTS FE-only control, not our own decoder.
        val first=listOf(sourcePhon("\"zdra-stvJj-T\$"))
        val second=listOf("\"E-t@","k^-\"rot-K\$j","^-br^-\"wec","\"ru-sk@-v@","\"go-l@-s@").map(::sourcePhon)
        assertArrayEquals(intArrayOf(63,41,55,38,56,57,59,20,47,30,4,3,6,1),
            YelenaPhones.sourceWordIds(first,".",sourceSymbols))
        assertArrayEquals(intArrayOf(15,57,10,3,48,37,55,52,57,21,4,47,3,37,39,55,37,60,42,40,3,
            55,58,56,48,10,59,10,3,44,52,49,10,56,10,3,6,1),
            YelenaPhones.sourceWordIds(second,".",sourceSymbols))
    }
    @Test fun sourceLexicalAdapterKeepsEveryWordAndTheExplicitEnding() {
        val first=sourcePhon("\"ra" );val second=sourcePhon("z-d")
        val originalFirst=first.clone();val originalSecond=second.clone()
        assertArrayEquals(intArrayOf(55,38,3,63,41,3,9,1),
            YelenaPhones.sourceWordIds(listOf(first,second),"?",sourceSymbols))
        assertArrayEquals(originalFirst,first);assertArrayEquals(originalSecond,second)
    }
    @Test fun sourceLexicalAdapterDoesNotInventPhonesOrDiscardUnknownMarkup() {
        for(words in listOf(emptyList(),listOf(sourcePhon("ra*")),listOf(sourcePhon("%ra")),
                listOf(byteArrayOf(250.toByte(),0)),listOf(sourcePhon("\"--")),
                List(40) { sourcePhon("r-a-s-t-v-z") },List(41) { sourcePhon("ra") })) {
            try { YelenaPhones.sourceWordIds(words,".",sourceSymbols);fail("Strict source lexical admission") }
            catch(expected:SimoneTextFrontend.UnsupportedText) { }
        }
        try { YelenaPhones.sourceWordIds(listOf(sourcePhon("ra")),"...",sourceSymbols);fail("Do not guess ending") }
        catch(expected:SimoneTextFrontend.UnsupportedText) { }
    }
    @Test fun corruptNativeSourceFieldsStayCriticalNotTextRefusals() {
        for(word in listOf(byteArrayOf(114,97),byteArrayOf(114,0,97,0),byteArrayOf(0),ByteArray(257))) {
            try { YelenaPhones.sourceWordIds(listOf(word),".",sourceSymbols);fail("Invalid field packet") }
            catch(expected:IllegalStateException) { }
        }
        try { YelenaPhones.sourceWordIds(listOf(sourcePhon("ra")),".",sourceSymbols+mapOf("#" to 0));fail("Pin changed") }
        catch(expected:IllegalStateException) { }
    }
    @Test fun numericNativePhonesUseTheSourceMapAndOneEos() {
        assertArrayEquals(intArrayOf(3,63,41,55,38,3,1),YelenaPhones.ids(intArrayOf(35,122,100,114,97,35),symbols))
    }
    @Test fun unknownPhonesAreNotReplacedWithPaddingOrAnotherVoice() {
        for(codes in listOf(intArrayOf(0),intArrayOf(0x100),intArrayOf(126),IntArray(256) {35})) {
            try { YelenaPhones.ids(codes,symbols);fail("Unmapped/oversize phones must be refused") }
            catch(expected:SimoneTextFrontend.UnsupportedText) { assertTrue(expected.message!!.startsWith("Yelena text refusal:")) }
        }
    }
    @Test fun shortNativeSampleKeepsBothSentences() {
        val text="Здравствуйте. Это короткий образец русского голоса."
        assertEquals(listOf(text),YelenaPhones.boundedInputs(text))
        assertEquals(text,Profiles.sampleText(Yelena1125Profile.VALUE))
    }
    @Test fun boundedInputsPreserveWordsAndUnicodeWithoutDeletingText() {
        val text=("Это длинный русский текст с примером 😀. ").repeat(6)
        val parts=YelenaPhones.boundedInputs(text)
        assertEquals(text,parts.joinToString(""))
        assertTrue(parts.all { it.codePointCount(0,it.length)<=80 && !it.last().isHighSurrogate() })
        assertTrue(parts.dropLast(1).all { it.last().isWhitespace() })
    }
    @Test fun exactReportedRussianPayloadKeepsItsUnicodeAndBoundedReassembly() {
        val text="На самом деле я начинаю понимать художников, которые против, и которым важен сам творческий процесс. Мне вот нейронки сделали кучу проектов, которые я откладывал годами и наверняка никогда не сделал бы. И вроде получаешь удовольствие от их использования, но нет чувства удовлетворения."
        assertEquals(285,text.codePointCount(0,text.length))
        assertEquals(522,text.toByteArray(Charsets.UTF_8).size)
        assertEquals(text,YelenaPhones.boundedInputs(text).joinToString(""))
    }
    @Test fun profileIsExplicitlyExperimentalAndContainsItsOwnFrontendFiles() {
        val profile=Yelena1125Profile.VALUE
        assertEquals("siri-yelena-neural-1125",profile.id);assertEquals("ru-RU",profile.locale)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(Backend.SIRI_RESEARCH,profile.backend)
        assertTrue(profile.files.any { it.name=="rur_milena_embedded-high_1-0-6.dat" && it.bytes==176463924L })
        assertTrue(profile.files.none { it.name.contains("phone-sequence") || it.name.endsWith(".wav") })
        assertEquals("Этот фрагмент не удалось прочитать.",ForeignTextPolicy.textNotice("ru-RU"))
    }
    @Test fun onlyIdentifiedNativeTextRefusalsReachTheExistingSiriHandler() {
        for(message in listOf("Maui Russian G2P returned no numeric phones",
                "Maui phone sequence exceeds bounded256 symbols")) {
            val error=IllegalStateException(message)
            val refusal=MauiBackend.russianFrontendTextRefusal(error)!!
            assertSame(error,refusal.cause)
            assertTrue(ForeignTextPolicy.recoverableResearchText(Backend.SIRI_RESEARCH,refusal))
        }
        for(message in listOf("Maui phone output exceeds owned buffers",
                "Maui phone capture discarded PCM limit","Maui phone capture callback limit",
                "Maui inactive native session","Maui Russian G2P failed:0x80000014; no fallback",
                "Maui Russian G2P returned no numeric phones; marker reset failed")) {
            val error=IllegalStateException(message)
            assertNull(MauiBackend.russianFrontendTextRefusal(error))
            assertFalse(ForeignTextPolicy.recoverableResearchText(Backend.SIRI_RESEARCH,error))
        }
        assertNull(MauiBackend.russianFrontendTextRefusal(IllegalStateException(
            "Maui Russian G2P returned no numeric phones",java.io.IOException("resource failure"))))
    }
    @Test fun longWordIsNotSplitDeletedOrRefusedOutsideTheSynthesisCatch() {
        val word="я".repeat(100)
        val text="Первый фрагмент. $word Последний фрагмент."
        val parts=YelenaPhones.boundedInputs(text)
        assertEquals(text,parts.joinToString(""));assertTrue(parts.any { word in it })
        parts.forEach(YelenaPhones::admit) // Real frontend is tried before a native refusal.
    }
    @Test fun invalidNativeInputIsDeferredToTypedPerFragmentAdmission() {
        for(word in listOf("я".repeat(2100),"текст\u0000текст")) {
            val text="Начало. $word Окончание."
            val parts=YelenaPhones.boundedInputs(text)
            assertEquals(text,parts.joinToString(""))
            val rejected=parts.single { word in it }
            try { YelenaPhones.admit(rejected);fail("Native input is still bounded") }
            catch(expected:SimoneTextFrontend.UnsupportedText) {
                assertTrue(ForeignTextPolicy.recoverableResearchText(Backend.SIRI_RESEARCH,expected))
            }
        }
    }

}
