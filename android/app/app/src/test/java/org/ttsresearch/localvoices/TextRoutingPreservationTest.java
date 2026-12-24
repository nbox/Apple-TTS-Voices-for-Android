package org.ttsresearch.localvoices;

import static org.junit.Assert.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.Test;

/** Routing is not text normalization. Backend input changes must not rewrite
 * the original script decision or lose a neighbouring lexical fragment. */
public class TextRoutingPreservationTest {
    private static List<Segment> route(String locale, String text) {
        return ScriptRouter.INSTANCE.split(text, locale, "en-US", Map.of(), true);
    }

    private static void oneExactRoute(String locale, String text) {
        List<Segment> segments = route(locale, text);
        assertEquals(text, 1, segments.size());
        Segment segment = segments.get(0);
        assertEquals(text, locale, segment.getLocale());
        assertEquals(text, text, segment.getText());
        assertFalse(text, segment.getUnresolvedScript());
    }

    @Test public void russianReproductionIsOneUnmodifiedNativeSegment() {
        for (String text : List.of("голоса.тест", " голоса.тест", "голоса. тест",
                "Проверяем фрагмент голоса.тест в предложении.")) {
            oneExactRoute("ru-RU", text);
        }
    }

    @Test public void periodsAndPunctuationRetainTheirContext() {
        oneExactRoute("en-US", "Dr. Smith tested v2.10.3 at 3.14. Email user@example.test.");
        oneExactRoute("en-US", "Visit https://example.test/a?x=3.14. (Read it again!)");
        oneExactRoute("ru-RU", "А. С. Пушкин. Версия 2.10.3 стоит 3,14 рубля.");
        oneExactRoute("fr-FR", "C’est l’heure. « Bonjour\u202f! » On continue…");
        oneExactRoute("ar-001", "هذا اختبار، هل تسمعني؟ نعم، الرقم ٣٫١٤.");
        oneExactRoute("hi-IN", "यह एक आवाज़ है।यह एक परीक्षण है॥ अब सुनिए।");
        oneExactRoute("ja-JP", "「聞こえますか？」はい。次も聞こえます。");
        oneExactRoute("zh-TW", "「聽得到嗎？」聽得到！（再試一次。）");
        oneExactRoute("th-TH", "สวัสดีค่ะ!ได้ยินชัดไหม? ลองฟังอีกครั้ง");
    }

    @Test public void mixedScriptPreservesWordOrderAndCombiningMarks() {
        String text = "🔻 Привет\u00a0мир. The e\u0301cho works.\r\n🙂 Дальше\u200b читаем.\t";
        List<Segment> spoken = route("ru-RU", text).stream()
                .filter(segment -> ScriptRouter.INSTANCE.hasSpeechContent(segment.getText()))
                .collect(Collectors.toList());
        assertEquals(List.of("ru-RU", "en-US", "ru-RU"), spoken.stream()
                .map(Segment::getLocale).collect(Collectors.toList()));
        String joined = spoken.stream().map(Segment::getText).collect(Collectors.joining());
        assertArrayEquals(lexicalCodePoints(text), lexicalCodePoints(joined));
    }

    private static int[] lexicalCodePoints(String text) {
        return text.codePoints().filter(cp -> Character.isLetterOrDigit(cp)
                || Character.getType(cp) == Character.NON_SPACING_MARK
                || Character.getType(cp) == Character.COMBINING_SPACING_MARK).toArray();
    }
}
