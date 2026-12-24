package org.ttsresearch.localvoices

import java.util.Locale

data class DataFile(val name: String, val bytes: Long, val sha256: String)
enum class Compatibility(val label: String) {
    VERIFIED("Проверено: короткий синтез Android"),
    EXPERIMENTAL("Experimental · короткий синтез Android подтверждён"),
    NOT_TESTED("Не проверено"),
    BLOCKED("Заблокировано: конкретное препятствие backend"),
    BLOCKED_METADATA("Не подготовлено: нет подтверждённого runtime или mapping"),
    UNSUPPORTED("Не поддерживается")
}
enum class Backend {
    VOCALIZER, ELOQUENCE_RESEARCH, SIRI_RESEARCH, MAUI_RESEARCH;
    val usesDatPackage get() = this==VOCALIZER || this==MAUI_RESEARCH
    val usesBundledData get() = this==SIRI_RESEARCH && BuildConfig.BUNDLED_RESEARCH_MODELS
    val usesRemoteData get() = (this==SIRI_RESEARCH || this==ELOQUENCE_RESEARCH) && BuildConfig.REMOTE_RESEARCH_MODELS
    // Siri source assets stay in the APK, but their prepared copies live in
    // the same journalled app-private store as downloaded DAT packages.
    // Eloquence libraries live in PackageManager's directory and are excluded.
    val hasRemovableData get() = usesDatPackage || usesBundledData || usesRemoteData
}
data class Profile(val id: String, val locale: String, val name: String, val quality: String,
                   val packageKey: String, val files: List<DataFile>,
                   val compatibility: Compatibility = Compatibility.BLOCKED_METADATA,
                   val nativeName: String = name, val limitation: String = "",
                   /** Exact language tag stored in the package HDR. It may differ from
                    * the app/API routing locale for world/regional packages. */
                   val headerLocale: String = locale,
                   /** Exact native point: Apple's Enhanced Sinji also has an
                    * observed embedded-pro package. Never relabel it high. */
                   val operatingPoint: String = if(quality=="Enhanced") "embedded-high" else "embedded-compact",
                   val backend: Backend = Backend.VOCALIZER)
data class ArchiveSpec(val url: String, val bytes: Long, val sha256: String)
object Profiles {
    private const val BASE="https://updates.cdn-apple.com/2025/mobileassets/082-62626/B1B8CB34-7558-406C-9AE6-85D29312E72B/com_apple_MobileAsset_TTSAXResourceModelAssets/"
    fun sampleText(profile: Profile): String = if(profile.id=="maui-maged-high-4.0.0")
            "مرحباً. هذا صوت ماجد العربي. يمكنك ضبط السرعة ودرجة الصوت ومستوى الصوت."
        else if(profile.id=="maui-nathan-high-1.0.0")
            "Hello. This is Nathan's English voice. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-juan-high-2.0.0")
            "Hola. Esta es la voz mexicana de Juan. Puedes ajustar la velocidad, el tono y el volumen."
        else if(profile.id=="maui-marisol-high-4.0.0")
            "Hola. Esta es la voz española de Marisol. Puedes ajustar la velocidad, el tono y el volumen."
        else if(profile.id=="maui-shanshan-high-1.0.0")
            "你好。这是一段中文普通话语音示例。你可以调整语速、音高和音量。"
        else if(profile.id=="maui-shasha-high-2.0.0")
            "你好。这是一段中文普通话语音示例。你可以调整语速、音高和音量。"
        else if(profile.id=="maui-soledad-high-2.0.0")
            "Hola. Esta es la voz de Soledad en español de Colombia. Puedes ajustar la velocidad, el tono y el volumen."
        else if(profile.id=="maui-paulina-high-2.0.0")
            "Hola. Esta es la voz de Paulina en español de México. Puedes ajustar la velocidad, el tono y el volumen."
        else if(profile.id=="maui-petra-premium-2.0.0")
            "Guten Tag. Dies ist Petras deutsche Stimme. Sie können Sprechtempo, Tonhöhe und Lautstärke einstellen."
        else if(profile.id=="maui-petra-high-3.1.0")
            "Guten Tag. Dies ist Petras deutsche Stimme. Sie können Sprechtempo, Tonhöhe und Lautstärke einstellen."
        else if(profile.id=="maui-serena-premium-1.0.0")
            "Hello. This is the British English voice of Serena. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-serena-high-4.0.0")
            "Hello. This is the British English voice of Serena. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-nuri-high-1.0.0")
        "안녕하세요. 이것은 누리의 한국어 음성 예제입니다. 말하기 속도와 음높이, 음량을 조절할 수 있습니다."
        else if(profile.id=="maui-oskar-high-2.0.0")
        "Hej. Det här är Oskars svenska röst. Du kan ändra talhastighet, tonhöjd och volym."
        else if(profile.id=="maui-otoya-high-1.0.0")
        "こんにちは。これは日本語の音声サンプルです。話す速さ、声の高さ、音量を調整できます。"
        else if(profile.id=="maui-nicolas-high-2.0.0")
        "Bonjour. Ceci est la voix française de Nicolas. Vous pouvez régler la vitesse, la hauteur et le volume."
        else if(profile.id=="maui-noelle-high-1.0.0")
        "Hello. This is Noelle’s English voice. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-nora-high-4.0.0")
        "Hei. Dette er Noras norske stemme. Du kan endre talehastighet, tonehøyde og volum."
        else if(profile.id=="maui-montserrat-high-2.0.1")
        "Hola. Aquesta és la veu de Montserrat. Podeu ajustar la velocitat, el to i el volum."
        else if(profile.id=="maui-narisa-high-1.1.0")
        "สวัสดีค่ะ. นี่คือตัวอย่างเสียงภาษาไทย. คุณสามารถปรับความเร็ว ระดับเสียงสูงต่ำ และความดังได้."
        else if(profile.id=="maui-nathan-high-2.0.0")
        "Hello. This is Nathan’s English voice. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-kate-high-2.0.0")
        "Hello. This is Kate's British English voice. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-klara-high-2.0.0")
        "Hej. Det här är Klaras svenska röst. Du kan ändra talhastighet, tonhöjd och volym."
        else if(profile.id=="maui-krzysztof-high-2.0.0")
        "Dzień dobry. To jest polski głos Krzysztofa. Możesz zmieniać szybkość, wysokość i głośność mowy."
        else if(profile.id=="maui-lanlan-high-1.0.1")
        "你好。这是普通话声音的简短示例。您可以调整语速、音高和音量。"
        else if(profile.id in setOf("maui-jina-premium-1.0.0","maui-jina-high-4.0.1"))
        "안녕하세요. 이것은 한국어 음성 예제입니다. 말하기 속도와 음높이, 음량을 조절할 수 있습니다."
        else if(profile.id=="maui-joelle-high-1.0.0")
        "Hello. This is Joelle's English voice. You can adjust the rate, pitch, and volume."
        else if(profile.id=="maui-juan-high-3.0.0")
        "Hola. Esta es la voz mexicana de Juan. Puedes ajustar la velocidad, el tono y el volumen."
        else if(profile.id=="maui-fung-premium-2.0.0")
        "你好。呢段係粵語聲音示例。你可以調整語速、音高同音量。"
        else if(profile.id in setOf("maui-han-premium-1.0.0","maui-han-high-2.0.0"))
        "你好。这是普通话声音的简短示例。您可以调整语速、音高和音量。"
        else if(profile.id=="maui-isabela-high-1.0.1")
        "Hola. Esta es la voz de Isabela en español de Argentina. Podés ajustar la velocidad, el tono y el volumen."
        else if(profile.id in setOf("maui-federica-high-3.0.0","maui-federica-premium-2.0.0"))
        "Buongiorno. Questa è la voce italiana di Federica. Puoi regolare la velocità, il tono e il volume."
        else if(profile.id=="maui-felipe-high-1.0.0")
        "Olá. Esta é a voz brasileira do Felipe. Você pode ajustar a velocidade, o tom e o volume."
        else if(profile.id=="maui-fernanda-high-2.0.0")
        "Olá. Esta é a voz brasileira da Fernanda. Você pode ajustar a velocidade, o tom e o volume."
        else if(profile.id=="maui-daniel-high-2.0.0")
        "Good morning. This is Daniel speaking British English. You can change the speed, pitch and volume."
        else if(profile.id=="maui-emma-high-5.0.0")
        "Buongiorno. Questa è la voce italiana di Emma. Puoi regolare la velocità, il tono e il volume."
        else if(profile.id=="maui-emma-high-2.0.1")
        "Buongiorno. Questa è la voce italiana di Emma. Puoi regolare la velocità, il tono e il volume."
        else if(profile.id=="maui-evan-high-1.0.1")
        "Hello. This is Evan speaking American English. You can change the speed, pitch and volume."
        else if(profile.id=="maui-chantal-high-2.1.0")
        "Bonjour. Voici la voix de Chantal en français canadien. Vous pouvez régler la vitesse, la hauteur et le volume."
        else if(profile.id=="maui-claire-high-2.0.0")
        "Goedendag. Dit is de Nederlandse stem van Claire. U kunt de snelheid, toonhoogte en het volume aanpassen."
        else if(profile.id=="maui-catarina-high-2.0.0")
        "Bom dia. Esta é a voz da Catarina em português europeu. Pode ajustar a velocidade, o tom e o volume."
        else if(profile.id=="maui-bobo-high-1.1.0")
        "你好。这是波波普通话声音的简短示例。您可以调整语速、音高和音量。"
        else if(profile.id=="maui-binbin-high-2.0.1")
        "你好。这是彬彬普通话声音的简短示例。您可以调整语速、音高和音量。"
        else if(profile.id=="maui-audrey-high-2.2.0")
        "Bonjour, c'est Audrey qui parle français sur Android. Vous pouvez régler la vitesse, la hauteur et le volume de la lecture. Ce fichier audio est créé par le service de synthèse vocale de notre application."
        else if(profile.id=="maui-thomas-high-3.0.0")
        "Bonjour. Ceci est un court exemple de la voix française Thomas. Vous pouvez régler la vitesse et la hauteur de la lecture."
        else if(profile.id=="maui-yuna-high-7.1.0")
        "안녕하세요. 이것은 윤아 목소리의 짧은 예문입니다. 말하기 속도와 음높이를 조절할 수 있습니다."
        else if(profile.id=="openevv-enu-source-d3bd41d")
        "Hello. This is a short voice sample."
        else if(profile.id=="openevv-frfr-source-d3bd41d")
        "Bonjour. Ceci est un exemple de voix française. La lecture se fait sur cet appareil."
        else if(profile.backend==Backend.SIRI_RESEARCH) when(profile.locale) {
        "ru-RU"->"Здравствуйте. Это короткий образец русского голоса."
        "fr-FR"->"Bonjour. Ceci est un exemple de voix."
        "de-DE"->"Hallo. Dies ist ein Beispiel für eine Stimme."
        "it-IT"->"Ciao. Questo è un esempio di voce."
        "ja-JP"->"こんにちは。これは声のサンプルです。"
        "ko-KR"->"안녕하세요. 이것은 목소리 샘플입니다."
        "en-ZA"->"Hello. This is a voice sample."
        "es-ES"->"Hola. Este es un ejemplo de voz."
        "hi-IN"->"नमस्ते दुनिया। यह एक नमूना है।"
        "gu-IN"->"નમસ્તે દુનિયા. આ અવાજનો નમૂનો છે."
        "mr-IN"->"नमस्कार. हा मराठी आवाजाचा नमुना आहे."
        "pa-IN"->"ਸਤ ਸ੍ਰੀ ਅਕਾਲ। ਇਹ ਪੰਜਾਬੀ ਆਵਾਜ਼ ਦਾ ਨਮੂਨਾ ਹੈ।"
        "bn-IN"->"নমস্কার। এটি বাংলা কণ্ঠের নমুনা।"
        "or-IN"->"ନମସ୍କାର। ଏହା ଓଡ଼ିଆ କଣ୍ଠର ନମୁନା।"
        else->"this is a voice sample. hello world."
    }
        else if(profile.backend==Backend.ELOQUENCE_RESEARCH && profile.locale=="fr-CA")
            "Bonjour, ceci est un exemple de la voix sélectionnée. Vous pouvez régler la vitesse, la hauteur et le volume pour le français canadien."
        else if(profile.backend==Backend.ELOQUENCE_RESEARCH && profile.locale=="zh-CN")
            "你好，这是所选语音的朗读示例。你可以分别调节普通话朗读的速度、音调和音量。"
        else when(profile.locale) {
        "ta-IN" -> "வணக்கம், இது ஆண்ட்ராய்டில் வாணியின் குரல். தமிழுக்கான பேச்சு வேகம், சுருதி மற்றும் ஒலி அளவை நீங்கள் தனித்தனியாக மாற்றலாம்."
        "te-IN" -> "నమస్కారం, ఇది ఆండ్రాయిడ్‌లో గీత స్వరం. మీరు తెలుగు కోసం మాట్లాడే వేగం, స్వర స్థాయి మరియు శబ్ద స్థాయిని విడిగా మార్చవచ్చు."
        "wuu-CN" -> "侬好，这是安卓上向露露个声音。侬可以分别调节语速、音高搭音量。今朝应用个文字转语音服务生成这段音频。"
        "zh-CN-u-sd-cnln" -> "你好，这是安卓上的冬梅声音。你可以分别调节语速、音高和音量。这段音频由我们的文字转语音服务生成。"
        "zh-CN-u-sd-cnsn" -> "你好，这是陕西的昊昊声音。你可以分别调节语速、音高和音量。这段音频由我们的文字转语音服务生成。"
        "zh-CN-u-sd-cnsc" -> "你好，这是四川的芳芳声音。你可以分别调节语速、音高和音量。这段音频由我们的文字转语音服务生成。"
        "fa-IR" -> "سلام، این صدای داریوش در اندروید است. می‌توانید سرعت، زیر و بمی و بلندی صدا را برای فارسی جداگانه تنظیم کنید. این فایل با سرویس تبدیل متن به گفتار برنامه ساخته شده است."
        "mr-IN" -> "नमस्कार, हा अँड्रॉइडवरील अनन्याचा आवाज आहे. तुम्ही मराठीसाठी बोलण्याचा वेग, स्वर आणि आवाजाची पातळी स्वतंत्रपणे बदलू शकता."
        "kn-IN" -> "ನಮಸ್ಕಾರ, ಇದು ಆಂಡ್ರಾಯ್ಡ್‌ನಲ್ಲಿ ಅಲ್ಪನಾ ಅವರ ಧ್ವನಿ. ನೀವು ಕನ್ನಡಕ್ಕಾಗಿ ಮಾತಿನ ವೇಗ, ಸ್ವರ ಮತ್ತು ಧ್ವನಿಯ ಮಟ್ಟವನ್ನು ಪ್ರತ್ಯೇಕವಾಗಿ ಬದಲಾಯಿಸಬಹುದು."
        "bn-IN" -> "নমস্কার, এটি অ্যান্ড্রয়েডে পায়ার কণ্ঠস্বর। আপনি বাংলার জন্য বলার গতি, সুর এবং শব্দের মাত্রা আলাদাভাবে বদলাতে পারেন।"
        "bho-IN" -> "नमस्कार, ई एंड्रॉइड पर जया के आवाज बा। रउआ बोलाई के रफ्तार, सुर आ आवाज के जोर बदल सकत बानी।"
        "es-MX" -> "Hola, esta es la voz Angélica en Android. Puedes ajustar la velocidad, el tono y el volumen del español de México."
        "en-IN" -> "This is ${profile.name} speaking Indian English on Android. You can adjust rate, pitch, and volume separately."

        "ru-RU" -> "Это голос ${when(profile.nativeName) { "Katya", "Katya-Ml" -> "Катя"; "Yuri" -> "Юрий"; else -> "Милена" }}. Вы можете изменить скорость, высоту и громкость отдельно для русского языка."
        "en-US" -> "This is ${profile.name}. You can change rate, pitch, and volume separately for English."
        "en-GB" -> "This is ${profile.name}. You can change rate, pitch, and volume separately for British English."
        "en-GB-u-sd-gbsct" -> "This is Fiona speaking Scottish English. You can change rate, pitch, and volume separately."
        "en-AU" -> "This is ${profile.name}. You can change rate, pitch, and volume separately for Australian English."
        "en-IE" -> "This is ${profile.name}. You can change rate, pitch, and volume separately for Irish English."
        "en-ZA" -> "This is Tessa speaking South African English. You can change rate, pitch, and volume separately."
        "fr-CA" -> "Voici la voix Amelie sur Android. Vous pouvez régler la vitesse, la hauteur et le volume pour le français canadien."
        "fr-BE" -> "Voici la voix Aude sur Android. Vous pouvez régler la vitesse, la hauteur et le volume pour le français de Belgique."
        "fr-FR" -> "Voici la voix ${profile.name}. Vous pouvez régler la vitesse, la hauteur et le volume pour le français."
        "es-CL" -> "Hola, esta es la voz Francisca en Android. Puedes ajustar la velocidad, el tono y el volumen del español de Chile."
        "es-ES" -> "Esta es la voz ${profile.name}. Puede ajustar la velocidad, el tono y el volumen del español."
        "es-AR" -> "Esta es la voz ${profile.name} en Android. Puede ajustar la velocidad, el tono y el volumen del español de Argentina."
        "pt-PT" -> "Esta é a voz de Joaquim no Android. Pode ajustar a velocidade, o tom e o volume para o português de Portugal."
        "pt-BR" -> "Esta é a voz ${profile.name} no Android. Podemos ajustar a velocidade, o tom e o volume para o português."
        "pl-PL" -> "Dzień dobry, to głos ${profile.name} w systemie Android. Możemy ustawić szybkość, wysokość i głośność mowy."
        "de-DE" -> "Guten Tag, hier spricht ${profile.name} auf Android. Sie können Geschwindigkeit, Tonhöhe und Lautstärke für Deutsch einstellen."
        "it-IT" -> "Buongiorno, questa è la voce ${profile.name} su Android. Possiamo regolare la velocità, il tono e il volume per l'italiano."
        "nl-BE" -> "Goedendag, dit is de stem Ellen op Android. U kunt de snelheid, toonhoogte en het volume voor Belgisch Nederlands aanpassen."
        "nl-NL" -> "Goedendag, dit is de stem ${profile.name} op Android. U kunt de snelheid, toonhoogte en het volume voor Nederlands aanpassen."
        "da-DK" -> "Goddag, dette er stemmen ${profile.name} på Android. Du kan justere hastighed, tonehøjde og lydstyrke for dansk."
        "fi-FI" -> "Hyvää päivää, tämä on ${profile.name} Androidissa. Voit säätää suomen puheen nopeutta, korkeutta ja äänenvoimakkuutta."
        "ar-001" -> "مرحبًا، هذا صوت ${profile.name} على أندرويد. يمكنك ضبط سرعة الكلام وطبقته ومستوى صوته للغة العربية."
        "sv-SE" -> "Hej, det här är rösten ${profile.name}. Du kan ändra hastighet, tonhöjd och volym för svenska."
        "sl-SI" -> "Pozdravljeni, to je glas Tina. Hitrost, višino in glasnost govora lahko nastavite za slovenščino."
        "hr-HR" -> "Dobar dan, ovo je glas Lana. Za hrvatski možete podesiti brzinu, visinu i glasnoću govora."
        "he-IL" -> "שלום, זהו הקול של כרמית. ניתן לשנות את מהירות הדיבור, גובה הצליל ועוצמת הקול בעברית."
        "th-TH" -> "สวัสดี นี่คือเสียงกัญญาบนแอนดรอยด์. คุณสามารถปรับความเร็ว ระดับเสียง และความดังสำหรับภาษาไทยได้."
        "hi-IN" -> "नमस्ते, यह एंड्रॉइड पर लेखा की आवाज़ है। आप हिंदी के लिए बोलने की गति, स्वर और आवाज़ की तीव्रता बदल सकते हैं।"
        "ms-MY" -> "Selamat sejahtera, ini suara Amira pada Android. Anda boleh melaraskan kelajuan, nada dan kelantangan untuk bahasa Melayu."
        "vi-VN" -> "Xin chào, đây là giọng Linh trên Android. Bạn có thể điều chỉnh tốc độ, cao độ và âm lượng cho tiếng Việt."
        "tr-TR" -> "Merhaba, bu Android üzerindeki Cem sesidir. Türkçe için konuşma hızını, perdeyi ve ses düzeyini ayarlayabilirsiniz."
        "id-ID" -> "Selamat siang, ini suara Damayanti. Anda dapat mengatur kecepatan, nada, dan volume untuk bahasa Indonesia."
        "gl-ES" -> "Ola, esta é a voz Carmela. Podes axustar a velocidade, o ton e o volume para o galego."
        "eu-ES" -> "Kaixo, Miren da ahots hau. Euskararako abiadura, tonua eta bolumena alda ditzakezu."
        "sk-SK" -> "Dobrý deň, toto je hlas Laura. Rýchlosť, výšku a hlasitosť môžete nastaviť pre slovenčinu."
        "ro-RO" -> "Bună ziua, aceasta este vocea Ioana. Puteți regla viteza, înălțimea și volumul pentru limba română."
        "nb-NO" -> "Hei, dette er stemmen Henrik. Du kan justere hastighet, tonehøyde og lydstyrke for norsk bokmål."
        "hu-HU" -> "Jó napot, Mariska olvas magyarul. A beszéd sebességét, hangmagasságát és hangerejét külön állíthatja be."
        "el-GR" -> "Καλημέρα, αυτή είναι η φωνή Μελίνα στο Άντροϊντ. Μπορείτε να ρυθμίσετε την ταχύτητα, το ύψος και την ένταση για τα ελληνικά."
        "cs-CZ" -> "Dobrý den, mluví Iveta v systému Android. Můžete nastavit rychlost, výšku a hlasitost pro češtinu."
        "ca-ES-u-sd-esvc" -> "Hola, esta és la veu d'Empar en Android. Podeu ajustar la velocitat, el to i el volum per al valencià."
        "es-CO" -> "Hola, esta es la voz de Carlos en Android. Puedes ajustar la velocidad, el tono y el volumen para el español de Colombia."
        "ca-ES" -> "Hola, aquesta és la veu Jordi a Android. Pots ajustar la velocitat, el to i el volum per al català."
        "bg-BG" -> "Здравейте, това е гласът Дария на Андроид. Можете да променяте скоростта, височината и силата на звука за български език."
        "uk-UA" -> "Вітаю, це голос Лесі на Андроїді. Ви можете налаштувати швидкість, висоту та гучність українського мовлення."
        "ja-JP" -> "こんにちは、これはアンドロイド上の京子の声です。読み上げの速さ、高さ、音量をそれぞれ調整できます。この音声ファイルは私たちの文字読み上げサービスで作成されました。"
        "zh-CN" -> "你好，这是安卓系统上的婷婷声音。你可以分别调整语速、音调和音量。这段音频由我们的文字转语音服务生成。"
        "zh-HK" -> "你好，呢個係安卓上面嘅善怡聲音。你可以分別調校語速、音高同音量。呢段聲音係由我哋嘅文字轉語音服務產生嘅。"
        "zh-TW" -> "你好，這是安卓上的臺灣中文語音。你可以分別調整語速、音高和音量。這段音訊是由我們的文字轉語音服務產生的。"
        "ko-KR" -> "안녕하세요, 안드로이드에서 ${if(profile.name=="Sora") "소라" else "윤아"}의 목소리를 듣고 계십니다. 말하기 속도와 높이, 음량을 각각 조절할 수 있습니다. 이 음성 파일은 우리 앱의 텍스트 읽기 서비스에서 만들어졌습니다."
        else -> error("Нет образца для языка")
    }
    fun archive(profile: Profile): ArchiveSpec = when(profile.id) {
        "maui-kate-high-2.0.0" -> ArchiveSpec(BASE+"3f205a376d7941740efaf17d8b08e7deae901c72.zip",49937144,"b1c2cbd36d311bfe091d5f0b71e631ac9c48420423e3b6f67dcfa7a07889e05d")
        "maui-klara-high-2.0.0" -> ArchiveSpec(BASE+"c7fa8b6480baf74509e4803fc68e084741ad3479.zip",42615001,"9b93c7106529032acb2d139884442d268688c24df800a18b73193b12eaff0f1e")
        "maui-krzysztof-high-2.0.0" -> ArchiveSpec(BASE+"355196c940646d48001eefa97e4f86c0736e3673.zip",33534561,"e45f49eaab939f33e25a975510cc1638616568b82550d244ca14ea641b15b3b2")
        "maui-lanlan-high-1.0.1" -> ArchiveSpec(BASE+"db0a3e111f21a13f6b91b8036da30ff52c4bcc73.zip",35987767,"28b70a7d7f9cc2279cffffe682bb0bcf7d7e1717e01e387c4faf2a6b2326aaa5")
        "maui-jina-premium-1.0.0" -> ArchiveSpec(BASE+"2192189fff89ef665ab97696b09ab7eff3ea064d.zip",237509422,"331557e67c869bdbc1101a69971474c0680a7a713b7e4c20cc25377ee449d244")
        "maui-jina-high-4.0.1" -> ArchiveSpec(BASE+"971ccd86a48a9242e1302d1c344a85ac3fae04f6.zip",185312666,"559682894ee3bbf0a097ae9bcff0198a41e29622caaab40d8a016628b036a21d")
        "maui-joelle-high-1.0.0" -> ArchiveSpec(BASE+"7e339ac743b3cce0a5c83e31bc628d79aa079ab6.zip",128162943,"f3e6f9cb20e91ffe20724f8c7f94c12b45645283136f2c1ebfcfd3f1ad583fd0")
        "maui-juan-high-3.0.0" -> ArchiveSpec(BASE+"2342cbe93d8008981c796c3d9f231a21e0b0eeff.zip",57251094,"80e42a55c18b5fb23ff5a06823ae1f31abf31a570d9cea7b5e596addce484021")
        "maui-fung-premium-2.0.0" -> ArchiveSpec(BASE+"786875bd4d3d9cdfe73501afa5d34b33eb2d1daa.zip",46821415,"5208d86e8848a3ad228be21b40724dc90432834c7219a8051cf77331e3442012")
        "maui-han-premium-1.0.0" -> ArchiveSpec(BASE+"69b68b3eabe5e3a9d366a3f86b3d06c293c16e5b.zip",51777384,"152a791d9b51eacfc0aed3087e6ea4f27596cb47e72027a5e7f73babc1e34948")
        "maui-han-high-2.0.0" -> ArchiveSpec(BASE+"e14ed2fababc97aaed52f3232c6d5a0334ddc64e.zip",36109843,"feb396843b36a193a19475c22adb1120904365ac9511e20a9f66ff9f00d5d968")
        "maui-paulina-high-2.0.0" -> ArchiveSpec(BASE+"456242f17923a04ce5b437387b81a018bcc89e98.zip",127647239,"041bfa1e5cb6eca590d86276141df64913ebab7a76af11f79894855abc4b15a3")
        "maui-petra-premium-2.0.0" -> ArchiveSpec(BASE+"c038486de3ce599b02c4ab2e95e51c1892458c51.zip",350585723,"571361cee8f0934bf626700880ce8a90027d8a7b767290527f6a299f284b1862")
        "maui-petra-high-3.1.0" -> ArchiveSpec(BASE+"a12d36a4f535057cfffa1ca50cdceff42851689a.zip",289689512,"fd60b8ac9a5ebc22243a857618617c607d064ea68e2a86d8ed6b6094d63f6855")
        "maui-serena-premium-1.0.0" -> ArchiveSpec(BASE+"4b12fb7c5ff1818fbe8d00845941622d5fc8bb49.zip",179463179,"e5d017648df997ed5ac0e30703eb40f2806c866aa05e7c1a0dde1aeb3146beaf")
        "maui-serena-high-4.0.0" -> ArchiveSpec(BASE+"00da44b5d899548f3ff2788e3e08fa9f8693e6b2.zip",131095987,"e48afc17fc24e30d1b5098c6e8294f181c6a998e3f7d492dec8bb80ece046a6e")
        "maui-shanshan-high-1.0.0" -> ArchiveSpec(BASE+"83f892c64d27c885b9b780803031bef9830e6ea7.zip",35641312,"487762ef16034805bc304c0d3b2106672c522a494ecaa8e7dc08611e55f14bed")
        "maui-shasha-high-2.0.0" -> ArchiveSpec(BASE+"8d5e465a9e30dbd2c2c67282eda691cfab133c01.zip",35911014,"536690f71f6d783f96d45814260be4b77dbe2819200d0e3f89d0136f63aac2fb")
        "maui-soledad-high-2.0.0" -> ArchiveSpec(BASE+"0b6c05ab830be0b1e682a440ec0d2380c2d5f8a1.zip",30787105,"012a640c5482e5d3222620ebea8d9552cbb6200619468856cf9af2048ca1a409")
        "maui-nuri-high-1.0.0" -> ArchiveSpec(BASE+"8fbabc90d72c861c04e4373ea3108ba9503fa05f.zip",174095875,"3f77d4c6fcd82c7eb2cdf38e46d9f89134a65fba13c2afefd29add35f34bcc36")
        "maui-zosia-high-2.0.1" -> ArchiveSpec(BASE+"327a36e47135d5545e6ea0490d0b625432b2eeb1.zip",35922248,"ccf4fa4aa861c85c4c2b02fef98e5e10240423ca08f3021aa62a6b11ebe6c8f1")
        "maui-zuzana-premium-1.0.1" -> ArchiveSpec(BASE+"0dac24ea47b46309b5a07b28f979858358a4c2e7.zip",216158079,"fbdb222647beb516e27322261c1ac8534bee35b065f98fe3b4d7dabdfc23f75a")
        "maui-zuzana-high-1.0.2" -> ArchiveSpec(BASE+"098e01517bc60ac1c28cf7f1c2ef0c297a164839.zip",184323170,"d81d229eb6fad62eeb26b3d31497e1c773efaf0b375280bb656b4fad3ee0c96f")
        "maui-oskar-high-2.0.0" -> ArchiveSpec(BASE+"7c064574e04d413c5ce6c49f407351c0080c9e62.zip",126777399,"d584e1323a628ea61e982ba85a9406957b4f062fc066842ac868207529c5891c")
        "maui-otoya-high-1.0.0" -> ArchiveSpec(BASE+"4e3cef34a3202e51660dfc13112b39efdb08439c.zip",92466047,"b122c90d447c682bd19fe9f5478abf91aa4ecae4ed5b41458e20cff49bfad33a")
        "maui-nicolas-high-2.0.0" -> ArchiveSpec(BASE+"44ba37b0ba3a16bb35bdec6054036c5d9f6cfa10.zip",40628227,"45f0618f4d06da9f92af5c3de31779673c1c5b1f000d0ebd466d000a7eb43c08")
        "maui-noelle-high-1.0.0" -> ArchiveSpec(BASE+"2174f9b83eb8aab3c00f28e95e9d62bdcdc4e91b.zip",131007245,"534d1def5be596b04844a837910de5b85893195d174cf26596fd9f1b008d8323")
        "maui-nora-high-4.0.0" -> ArchiveSpec(BASE+"9be92f5edad77af160e80fa80761c5d2eaee1852.zip",58925111,"cce0a76f3f4ab15722415515c8c64f48a1f4a60b38b07628b39cb90f77ad4192")
        "maui-montserrat-high-2.0.1" -> ArchiveSpec(BASE+"713a64dc8a70203edbd7441feb15f336f129b16b.zip",30527114,"7c95fb6d795384ed755440e06c5b89e556bdc6f8198f938a3c23c634c95f38b3")
        "maui-narisa-high-1.1.0" -> ArchiveSpec(BASE+"5400e0cbe6de6f596c04a0bcd31d90318bcec25b.zip",106856608,"e42cc761c99017df51405b96050a03a4ba7fb940139e78f6344f46306d234d75")
        "maui-nathan-high-2.0.0" -> ArchiveSpec(BASE+"d95deadad83b8ab1b544c69a556e29aabedf1b59.zip",118557682,"7e126943139fd9c75922995ad8f52adc293af3ab52c894fba5065dec03581828")
        "maui-minsu-high-1.0.0" -> ArchiveSpec(BASE+"1ddea17acc56e28106e5792395110e0925c4322b.zip",103380454,"c0649e477b30335996b09d4daa23abb436bb27adfd467344ba635e56ae8ce79c")
        "maui-marisol-high-3.1.1" -> ArchiveSpec(BASE+"d804a1f8ac05531c9dea185379a053bc374894e2.zip",64601356,"af3689c84fd8cf53d6248e2dabf3f6f29246e585d94cde99c86b1ab1715c36c3")
        "maui-marisol-high-4.0.0" -> ArchiveSpec(BASE+"4e1c73e4629e98f3b25a858f495cf0a4d25790f6.zip",129809955,"4fee7c055926f24f0a0a3b0f6f6e88530e938be23bd6669fc686c4863f9cec1f")
        "maui-juan-high-2.0.0" -> ArchiveSpec(BASE+"5e29baa1d327d7c54aa073faeab241b0767388e5.zip",53194034,"c51b9938b522b56f380c62d5aef36bf828bb7e178b3d219dbbfd1ea99c4084dd")
        "maui-nathan-high-1.0.0" -> ArchiveSpec(BASE+"61922b69d97f00c49d2b43879f99a98be62ce263.zip",122183091,"215bc145190e07b838b3233c9b8301cf5135edc0ce89d354ab40f8085f0ec4d4")
        "maui-maged-high-4.0.0" -> ArchiveSpec(BASE+"779be19b6d960feb1c1b0f19c62222ac9eed7f20.zip",240232819,"dcbb6ce8f04bb9205a18e2d33ebd7223174953112bae87dd7d1e59ea934547c7")
        "maui-mariam-high-1.1.0" -> ArchiveSpec(BASE+"f91b1eac0c9bdac5eec3f3f7e83c64d714284759.zip",117893785,"7508c02827e20cda81138574cab3c3c4962eb1ce3f7bca254b89b1c1b301742e")
        "maui-malcolm-high-2.0.0" -> ArchiveSpec(BASE+"f2cc55ee3af66235efceae7ce41a6c50fa08c8ed.zip",115519953,"cb7f9ff74c439eb99b57aeda056780fce00fbad6594f2050cfbc404e9b98bd77")
        "maui-maged-high-4.0.1" -> ArchiveSpec(BASE+"06f918b0a7c4bb8e292c226a3ff2eefaa1d945e9.zip",243319384,"df51693b6a1a154ce4944009958893bc5b5db91be4ca12407a66697b013390b8")
        "maui-lisheng-high-1.0.1" -> ArchiveSpec(BASE+"19480f6b4a810c0ecbcb0b4fd23da2a787069ed6.zip",35765077,"4233fcd76fc12fcee4d756de27d854d128be7877eac6367dc2b9c9739994b596")
        "maui-lilian-high-4.0.2" -> ArchiveSpec(BASE+"868c2e4a994988baa6ad99530e14297bea7d8de5.zip",35740777,"29df11a612753c977498ab249f28be1c7a6940bf902d0ad45c1af8644e3cf8cb")
        "maui-lili-high-3.0.1" -> ArchiveSpec(BASE+"46bd696c408508c79e1768990151bb9bca3d1084.zip",36138512,"58d6059c9b67f1c3f16c7c83f88aaab969f069f33723c0a9e6fe2f17ef8664ec")
        "maui-lee-high-2.0.0" -> ArchiveSpec(BASE+"2e68652f2fdc8e76ab23d286c91a49d3178e09cf.zip",132726884,"56a4f38a8d2c4c7c4dcc23a1342d05f3a6ae8cda53eefd9b133071c9e1834ecd")
        "maui-isabela-high-1.0.1" -> ArchiveSpec(BASE+"51dc32f5ebd6787e163e9b1e4e939a4cb690e83f.zip",104311056,"7285ba7cdd9e33c7ea4ede9f7e1a1c3c7622c1ad9ccb71073a34712b7211e555")
        "maui-federica-premium-2.0.0" -> ArchiveSpec(BASE+"fa6767ecc76aaaab31238cc77ccdfd05357a0b41.zip",168828010,"045c143c5dba3eecd8c51ca66e32f62efe1a06d485f305dee0a4eb2079ac1310")
        "maui-federica-high-3.0.0" -> ArchiveSpec(BASE+"bcf02710b710a8c292e53a996ec6710b2f1d4113.zip",140633342,"61cb61d84875e64dc29fc1236527d5e6a8e94071503514f736a2fc56c47ef12f")
        "maui-felipe-high-1.0.0" -> ArchiveSpec(BASE+"04ffd75d8a3180728a57523a58c1440dc9ff7bce.zip",42570188,"dc1e2df0eaeaccd947e3de98cb234f255efa053762f868ca6c28a6a3023705d0")
        "maui-fernanda-high-2.0.0" -> ArchiveSpec(BASE+"3b2111eb0e43d3d5e55008749a560e42399cb366.zip",38509015,"c6a353355e883a3e3377e276baf718a27a08908d1c0bc00979124a5e0b56831a")
        "maui-daniel-high-2.0.0" -> ArchiveSpec(BASE+"029a2a987c71e72624d1843f44bb70b06a493a3c.zip",155376003,"3549ff8fc6812e4ed926095dfb262f34a80224f016c4ed105fac1a181721e470")
        "maui-emma-high-5.0.0" -> ArchiveSpec(BASE+"05c818bc784607eb0477ecc85793e7524e39943e.zip",193264804,"9a73d4dd1549bff85245ee70c71e41beb2a5b1cc4e0865d7510bed0ad68e203a")
        "maui-emma-high-2.0.1" -> ArchiveSpec(BASE+"042f974e0789bc23522484c7eea3b1094adec191.zip",192512226,"61487763991dffa0d4da5d311434792d958b6a2ed1cb0806b3ca85e935bba56c")
        "maui-evan-high-1.0.1" -> ArchiveSpec(BASE+"481f5a446298244accc9c879de9ca6cefb513a9c.zip",257574820,"f832cb065f22c2cb5dcfdc3dd952e1f17aa40b48a26ddb1587bcab2b8f610f6a")
        "maui-chantal-high-2.1.0" -> ArchiveSpec(BASE+"d4493c20551c02b0faabb5afac9ee0fbfff01ead.zip",46934027,"0338edd371e71ebe70650fd00250de17409177a4b28ca8ec655970fe1734b60a")
        "maui-claire-high-2.0.0" -> ArchiveSpec(BASE+"a64dd357bcd5a32a23ce641504fe99492ef6b450.zip",199947934,"aef785f0b0e74862e9d04f25b8fd7d8207a2ca51e5d6397fe5312b1e623f0d39")
        "maui-catarina-high-2.0.0" -> ArchiveSpec(BASE+"f95bb366cc243c6b22b08f477b59801ccf4ab6ed.zip",51795794,"5c3e802c64e23ff16823a22555b552d9fa9ff7ccd586f96bae8ac095d710b7a8")
        "maui-bobo-high-1.1.0" -> ArchiveSpec(BASE+"28bbe86e36ef0cc1e26b378d2ff3c4d011731484.zip",35617481,"3e97154dcf23657b4b98c857acfe50c2365ea07736bf4c891818b4b39306ec07")
        "maui-binbin-high-2.0.1" -> ArchiveSpec(BASE+"48cddc00ba76b1bb830462830e38f7249252e160.zip",35831430,"147d34fa18ff9181fde4115aafe03682cd65090fa3a94400606a4e2a7c858418")
        "ananya-high-1.0.1" -> ArchiveSpec(BASE+"3a1e683f0b83768176cb22595eb8386071d74bfb.zip",174334149,"cdc1805592cfb936be29dea0026053e9f0aea61a5d3a734387eec25602b7ce24")
        "alpana-high-1.1.2" -> ArchiveSpec(BASE+"c5c4c7577befa00925f628f55e4af0190353ff38.zip",155647915,"ed5f7158082eaa5499c45a26951e22414f53b4572e08874e7ebca182cfd0a1e4")
        "sangeeta-high-2.0.0" -> ArchiveSpec(BASE+"4f67eee02adccaa8d661ae9394936f610cffeea5.zip",170836656,"c0a4502fa9df796c538ff2a29743f03da0253a02c629e32ed57452501746f839")
        "paya-high-1.0.3" -> ArchiveSpec(BASE+"412f8e6b6ed7c01c674b23d81dc3182120d938dc.zip",169123709,"a650b008c1f40b4eebb5f6dc7ef3246b17d379cdc2dcfbddd048693dab810b64")
        "veena-high-3.0.0" -> ArchiveSpec(BASE+"db3beab1444f01c113700f548ce60bc0958aebf0.zip",51938949,"393c0887fe45e89bfdaf93a80e66a7ca59e11e6eb923142c01147df0c39515c7")
        "jaya-high-1.1.1" -> ArchiveSpec(BASE+"93f97abffa82ce696d43f732dd1d85bbd773a1e0.zip",105169302,"6039b4c6bb0480b2ecc9004add756be99fb7f556671f8697ee62c21f4c59a503")

        "angelica-high-2.0.0" -> ArchiveSpec(BASE+"85436759c19ba730893a096d720617fc5bd44161.zip",45587704,"c86ad63cd28afd6a123d7e489ec6fc2e15c06aeb6059921c6042f0b93be11e8c")
        "isha-pro-5.0.0" -> ArchiveSpec(BASE+"2a8a6fc12ade194e8cb204fe8a8f5df83dd28db6.zip",114190420,"ef32aec32854cfff3e8b5ad51b9aa19065df169a1ff430e3c712765c229b2315")

        "aude-high-1.0.0", "maui-aude-high-1.0.0" -> ArchiveSpec(BASE+"eabd63e0a5fc1a9cd571cc859624a1c5042c3b91.zip",184397334,"943900de3bda3e3715ca6bfbbcb50e8efa3006d6f8941de6411b891c01ec5ee3")
        "francisca-high-1.0.1" -> ArchiveSpec(BASE+"5d45d6cb0b5b9503ca367bf074c48d905870bb64.zip",30414645,"bc690ae541d3b895aafa1f14479ffe730b8ee3c8caf544291ccb49657ff52396")
        "amelie-pro-2.0.1", "maui-amelie-pro-2.0.1" -> ArchiveSpec(BASE+"58ce13c6dda9a31699259df83e084f6ab11d2f33.zip",71617610,"b050498e76df9d62a686b6305fd50ed5cb3cec65726360c1bc4c3dcab11333ee")
        "ellen-high-2.0.2" -> ArchiveSpec(BASE+"fbfea6547f44f329d5bab8caa72bd9fbef761aca.zip",49270645,"a2884222a079733218a009ed945d5aef68d34f1c1118ea2d6b43a0981db60b36")
        "amelie-high-1.1.1" -> ArchiveSpec(BASE+"ec0c98eb9d62b4ef6945962ef791ddd787702db0.zip",140380302,"7fce8d99e099a741c626a0db6d96e1d90fd425503626edfc316b7362808763e5")
        "meijia-premium-2.0.0", "maui-meijia-premium-2.0.0" -> ArchiveSpec(BASE+"63bf1359158cd394a2b9fbf7e50031a949fe3499.zip",48819875,"b71f40b86d7a7c8191182dfa9d617f680af04e3042a3c696a6e6dec10db0497f")
        "meijia-premium-1.0.0" -> ArchiveSpec(BASE+"e79478b79fac5d1df4d4976343852b66d505bce4.zip",27851402,"e9aa0f9b355ca72830e08803f0fa80aa8b6777f558748f1de8f005f729349bf6")
        "tessa-high-1.0.2" -> ArchiveSpec(BASE+"3df9185bcc69d5d3be5af21d2954afa10428c6c3.zip",118076408,"f6b4248c78fbe4336cfd4b9ba510a0a80568a380717598772eb06a8c5514de92")
        "meijia-high-1.0.0" -> ArchiveSpec(BASE+"41812f5d7e3d88cea04f58cfcde4c66075af1bb0.zip",33139276,"f9aedf5da598cd419f94e301f346c2f0a88a611ae359ac2e2ed2670c4e36ab56")
        "sora-high-5.0.1" -> ArchiveSpec(BASE+"73fa4bf17182af87c026430d0c72a88ccae3e016.zip",38306231,"dcf9591b45a2806b8b412858eca2c1bd8b818cbc86104c4eb137e996b8e72860")
        "sinji-pro-2.0.3" -> ArchiveSpec(BASE+"00c83e97c827a38b90186df8afc533fb0ceb20e7.zip",9394247,"a66db7f11da4068208164b713799b15c302309c579973925e6460c13b4089f2b")
        "yuna-high-7.0.0" -> ArchiveSpec(BASE+"6e83e240fbf522437c16b78ee3042f8fd207aad3.zip",226155767,"f65a117272436756074ca2b8a3badfee98bff84b4e0bc22ba123ff87cc4886fb")

        "sinji-high-1.0.1" -> ArchiveSpec(BASE+"1eed67d5d8f03a5f89d9952bca162ac844da4e13.zip",30854316,"e66920e9fd529cc4d8f51a516b5780f92613d1225bba85cc5c5f8d6499bc5bbe")
        "yuna-high-7.1.0", "maui-yuna-high-7.1.0" -> ArchiveSpec(BASE+"54eb2f3ca971378b2fd5ba541ebc7774a0407aec.zip",226188109,"c08e1bea3fbdfa4a139ba1f3e64acd814ec94dcb89753fc469c7bcbc69148c84")

        "kyoko-high-1.0.1" -> ArchiveSpec(BASE+"54c58e048c371152ff1cf1fcc0024045b20a0365.zip",119283862,"a3ada8656d0ff6853f05a687c8ac467a61ede88d91a18945f8b816ab1c068d91")
        "tingting-high-2.1.1", "maui-tingting-high-2.1.1" -> ArchiveSpec(BASE+"4b064c0be9560b8bb4a1940ac8c0d5168d1353ad.zip",35966277,"dfc228b4c2aae7a56d4534c12e1421f4865b0e050ae15640a29651f8b1dc0e5f")

        "aurelie-high-3.0.0", "maui-aurelie-high-3.0.0" -> ArchiveSpec(BASE+"170c6f697178f15cf70eb07ee8a274130cf8f060.zip",52473103,"c85ecdd9fde76d03663d5479081814e3cb05d24eb9b08c16d7134ce3db788547")
        "jorge-high-2.1.0" -> ArchiveSpec(BASE+"b6f8d743f4fc304165d2b9dd1ead82b4b8745d71.zip",31259187,"49141c47b7b0dc1fa4e681ec9165543f348cb99eefc0e160f8be6214a841ebe4")
        "lekha-high-1.1.3" -> ArchiveSpec(BASE+"23d9cfea59a0e6d4d8bbdec5c6e1109f022af0eb.zip",103348410,"f6c5c740ef0ed1a0ab6ed46381ba8ffa0888358284bb5443da1b6147401a5852")
        "amira-high-2.0.0" -> ArchiveSpec(BASE+"300c5845986554146dd5271d1123eafbb355f3bb.zip",91499044,"363f37cf7dfffd3d20ebd4dca461d8b9ae8909f80066dcf5dffffde946f8fd9e")
        "linh-high-1.1.1" -> ArchiveSpec(BASE+"387586e4ae10831bc43f1d87052c45181f0b6d22.zip",122320948,"8d9cb43b995d2e747c6071dea9f125d34c223a6bdd542411a774b51f713b459d")
        "cem-high-3.0.2" -> ArchiveSpec(BASE+"7cf311b9348ba7eb2c05948763e10d97c0d5365e.zip",105661621,"11a82440f37270682b8c6f3017678831087b03424076f0744419aadc7cac133a")
        "cem-high-4.0.1" -> ArchiveSpec(BASE+"3d75b505f8892b21a78f4f9b9e78096c1deba377.zip",106086840,"1c756925cc1536042dd4db0ee122fc40edc79b76af0360874b69729f985054c6")
        "kanya-high-2.0.0" -> ArchiveSpec(BASE+"9fcdb043711aabb9b0ed3d08bb7cd79031c4bcaa.zip",55523336,"0985694430bcb302c14079f01dec73a32fbb80b7b299b239d47c74a422512e9e")
        "damayanti-high-2.0.1" -> ArchiveSpec(BASE+"c16bda6f1d7424dbfa207617967c5b2c4b3dcd90.zip",121551353,"cc7523c1035e15694c62f2aa439af6c119729d15de959062d8f8b349818130ce")
        "carmit-high-2.0.1" -> ArchiveSpec(BASE+"8a07905839c5400bca8fc01b3d965b8318f78d54.zip",82651780,"2378f390e2106f2a98bffa08a95f9d014898c29bb851192a5898a543217757ab")
        "lana-high-2.0.0", "maui-lana-high-2.0.0" -> ArchiveSpec(BASE+"e29847d02f8916b7a2333dc756aae8f7d693a18e.zip",121852249,"af16d469808b9fc7e0e6e58ecb91eaa3f576ac7895a754e4f052fa1350eb197b")
        "tina-high-1.1.2", "maui-tina-high-1.1.2" -> ArchiveSpec(BASE+"56d0e6c7a688c46235c67736ba9a86ca2af6e50e.zip",84278843,"5b02f1fcf267fbf1ae2644c56bdd54ab43e7904d0e11ee85a0b78d44b17ab18a")
        "milena-high-1.0.6" -> ArchiveSpec(BASE+"a4983fb8a283bfbb02abd3755dc3f3df344ad15b.zip",158540712,"296d886551c4e7ea9d43daefa00d70491d2829f5d94077642b1de20ae3fe1701")
        "samantha-compact-1.0.2" -> ArchiveSpec(BASE+"6e4bd8a19f4a6f7fce50d699bd751d3caee0fffd.zip",8219951,"586bfde7aa1a87e2bcc89aa8d5c5d36bdc65dc841305eb2dca0d885aa814415b")
        "samantha-high-2.0.0" -> ArchiveSpec(BASE+"6564ec67056b364d97595f3833379350c0ab6d30.zip",152160544,"1d85fc1f282505a2618735d054c1ca7ee510abe6643201fd52a3884950cc1753")
        "milena-compact-1.0.5" -> ArchiveSpec(BASE+"845f18cf00b7ff69626778893f4ec2a72b53336b.zip",2528076,"11dc5521171fffc10601a01f8251354a9e5d3d58c7f9b1e3f593672dd68cce75")
        "katya-high-2.0.4" -> ArchiveSpec(BASE+"6dbd15270093acec5eadb673d504cfb7b923098f.zip",147339925,"8e979c0108588bc61a92bb3ef47f5e5e0c040af4f771a3da5b4403427b59173e")
        "maui-audrey-high-2.2.0" -> ArchiveSpec(BASE+"16b331c40cab350c8e465ea2203aed6927ad7920.zip",250174162,"683c431e8237cf4fabcfb5a442554163e4c1c4606d2ccd408d770954baa8da30")
        "thomas-high-3.0.0", "maui-thomas-high-3.0.0" -> ArchiveSpec(BASE+"c97765ebc6cb1d38d3fb48a829e88cab7703a0af.zip",131143185,"6d024ea11518a14216983a90b5054cdcddffa1e99d9e5c4be3550ed68cbd1fe3")
        "thomas-compact-1.1.1" -> ArchiveSpec(BASE+"250a85c0f2e75ac8bafa915c4a2646c077b8a291.zip",3248535,"2862e18b98500676199c12a5f83825016e098babf05a6598c3ef78703d863ac5")
        "monica-high-3.0.0", "maui-monica-high-3.0.0" -> ArchiveSpec(BASE+"08b8ecb48d0612b511e36b16834b9fc9106e7c80.zip",159409100,"cc8acbc505a6900a3b68f0df8a9ae1220b864dc0840377cfb8ccb835e29142bc")
        "monica-compact-1.0.1" -> ArchiveSpec(BASE+"765183d8f4f58eafe7b0e034e6c14e2f5d7a73f7.zip",10805452,"682d425eda34f25953b0beb76d96c11a262e6d1890576ba4d9d7342b04f8a646")
        "luciana-high-2.1.0" -> ArchiveSpec(BASE+"94d75acb128f245741fd980162e35119bd07eb31.zip",38349287,"cb1e07a1e1d34f7d0d897483d456fe10730d6ac46559062ed6865596196b0abc")
        "ewa-high-2.0.0" -> ArchiveSpec(BASE+"c4e523c79cce3ed083ff0ff7b2e7e90ffa0f91cf.zip",42817544,"1daf876fbc6ace5f4bdb32795da44d023f340c9f67f94af6db8d809a0fa12fa8")
        "markus-high-1.2.0" -> ArchiveSpec(BASE+"5ced129773eef0f906dbbaca5b9a9704bdd57d14.zip",53788671,"5decadb434843653b14202123fc3ea360c99f19564fbc4c5ba92a8019e0b2965")
        "luca-high-3.0.0", "maui-luca-high-3.0.0" -> ArchiveSpec(BASE+"5a3a6b68a89d5b78198551f4b336d743e7b33dda.zip",45699859,"c576c09d319d2441aafe4db0c7ee433dad9084b86a9f3341e8efde720c3db9fc")
        "alice-high-4.0.1" -> ArchiveSpec(BASE+"fc0361f85d9eed0adb1795ede4d3909847584bbe.zip",144671618,"afe13ddc6434ab948df611d8e3dbde5cbbb7baf546c044903fbb4c0d3d36e5d1")
        "xander-high-1.1.5" -> ArchiveSpec(BASE+"3732c8a2389e85e08416a72e8ae129783deb78cd.zip",147335372,"4c8ea397a706f78330e0a7e4032822904a8139a10c8254c6d737b228a4764867")
        "magnus-high-3.0.0" -> ArchiveSpec(BASE+"070af2c75e5db0a6ede8cae21ceb5872a748dac1.zip",34077900,"b6d3210c663949f21859b2a116d483af51fb83cc06f8e540ea3013177b0a16b6")
        "onni-high-2.0.0" -> ArchiveSpec(BASE+"5c6daaf5f752150d1047952ac5387a69c8cbb8d4.zip",27745909,"89e7f65dfeb2570dfa74402e3e3c4916e2674e27f0fc314f2974e802859964f6")
        "laila-high-2.0.1" -> ArchiveSpec(BASE+"8f601cdc217ed61a6f76450896acf348c85c6182.zip",34104437,"3f518bb36664f7941bb3009b9789a4639f3abfd3411986497241038c1b1e9e54")
        "alva-high-2.0.1" -> ArchiveSpec(BASE+"b33b69d9bd79afbc2012241b5ed3b943e9f39c40.zip",131726313,"a29e4ef347a80f5977b94e0fe59989dd524846369a7bed9223b4546fb373d90c")
        "alva-high-3.0.1" -> ArchiveSpec(BASE+"47b1b3c4443f97cfb0d79370e3a05d9661750446.zip",132399418,"58316b9bddf0b42a92be642dbc2d3d513e2794d0828a727198fd5b5b213e6f52")
        "carmela-high-2.0.0" -> ArchiveSpec(BASE+"102ba728db38c75010def529e317d2302c92f191.zip",27911071,"888651c1cd23b90dc39c779ff3f13790ae27f8832f6d7eb66483046b60e9b793")
        "miren-high-2.0.0" -> ArchiveSpec(BASE+"0e70f0d44534d6de849e17653f0b21d2407662fd.zip",35862429,"6294fccb0aca7c98c6a5b6c626a43dc9740e9b4ee52798724d883ad5f4c5cd4e")
        "laura-high-1.0.4" -> ArchiveSpec(BASE+"64f4f238bd3112a7843676ab800f42dd75494a78.zip",89700785,"44bb3438213295584237812004c8fc6226ef3aa654c84e4916f1aec75b92f2f1")
        "ioana-high-2.0.2" -> ArchiveSpec(BASE+"ad1eedb25124dd94a93c504916e6b3d1eaf3929d.zip",36613439,"e1c65478412f2281a1cce5615318c0214a13ae6bb4eec36eb395746b5f017661")
        "henrik-high-2.0.1" -> ArchiveSpec(BASE+"8bc14d72ba0fdd59d9420309b85c8e941f4a825a.zip",43970819,"cb7f86cb79e9b4f29c441409a09f85ee946443119c47e385b277e6faf02d8c25")
        "mariska-high-2.0.3" -> ArchiveSpec(BASE+"520bff95f631c766dd717402e4b9b372b84fe8cc.zip",42968290,"52a0e66b3e05ddf397fea6f7a7d1c4f05449fccb7274f1cf0938eed9f45a1429")
        "melina-high-3.0.2" -> ArchiveSpec(BASE+"bc609f0151f6f43132da8fa30eff0d58521b5812.zip",177254511,"0f6a6e4565222401e1fd298bb3c8407aee38e697ea22f7c1615af18bd6163aec")
        "iveta-high-1.1.5" -> ArchiveSpec(BASE+"ed6ec15fd680f0fe6181d4eb2b9c9952b05a3962.zip",40102782,"55bfaa18fa62e2499ec8c9877e46011d9a55d7fc102edb106fc8a24d19afdc10")
        "jordi-high-2.0.0" -> ArchiveSpec(BASE+"df52eb562fd58d410747786609ff2acd5ae6b178.zip",30710797,"190f6848cd51c2b275159502024f3c7655dcdea5147a7b097abe06cd59ec7b84")
        "daria-high-2.1.1" -> ArchiveSpec(BASE+"c9bf8893c2671bbb7041759e6958d40b31b4da17.zip",80322874,"847bf3e4d6a9a243a4f991d5a6ed9d573ecfe739e77cee5968e80adee54ecb7b")
        "lesya-high-1.0.9" -> ArchiveSpec(BASE+"c5378ee400feaef2bb4fab2c4375e523a363f90c.zip",125745205,"fbee3a0db94c48fef61797504f8e19c89dc549bb9335f7b00a36babb1eb2492d")
        "karen-high-3.0.0", "maui-karen-high-3.0.0" -> ArchiveSpec(BASE+"0485254897d91ae551fedc88313974ae14a73587.zip",157295547,"d9f8e5be344df75b54c817557f2985f0ce676e971738af36a49b058f165d963e")
        "oliver-high-2.1.4" -> ArchiveSpec(BASE+"9305c8dd550a44689da4aca18f8e4e4a45a73f18.zip",48314134,"623c88939222c8b54b15bfe7ae0e74e37279d70197b15f5d4008c838c72cc61b")
        "diego-high-2.0.0" -> ArchiveSpec(BASE+"071713c73940ba6a6850eb7511106b27fe39b4ad.zip",26530588,"5c819549cb50c7456743e4c258df9e983861baa80cf0acc3b7864fb04e3184c5")
        "moira-high-2.0.0" -> ArchiveSpec(BASE+"2c541a1005a90023f2558cce84c0eb65f559eb74.zip",121214050,"990f7b14ebcb53d91ea91546774779f37e875f61fe644270e6b2ed30014b5802")
        "fiona-high-1.0.2" -> ArchiveSpec(BASE+"86ca6c46b099b084a1d15dac526337825c37a584.zip",74927995,"e58f838ac955b8a90be243a96ad15f9690657b251b92eef68a581e0a80c42ba1")
        "joaquim-high-2.0.0" -> ArchiveSpec(BASE+"3afc843ad5cf33b169ef301c29c9e713f88d4644.zip",46796421,"e447271294aac29ddae0e28d35d9580656490a032679702e2c190388e60ac278")
        "empar-high-2.0.0" -> ArchiveSpec(BASE+"1bc78d574ad64b04d30f0ffe44e291185f50e97e.zip",38240310,"d70481117c38e457a99ac643621cdc84f79417dcb057eadab06d78a3eeabc419")
        "carlos-high-2.0.0" -> ArchiveSpec(BASE+"201d3a9a8c135973ab2d183318832e6014498f22.zip",34997512,"2b57efceb27c39a3cc626be38422d9b4afd640d72d20b1e29e296d28505e4063")
        "vani-high-2.0.0" -> ArchiveSpec(BASE+"ebe250299becff6144c6508b3bf1aa64cc61b0d6.zip",165524997,"d099b1b263c6b33e5abe20eb3eecf680dcb15002f014d2e3f0154a4e1f105a0f")
        "geeta-high-2.0.0" -> ArchiveSpec(BASE+"6f69926d6877663dddc5b85f34fe10b0fe0fdf24.zip",151851475,"33feb3f09b62079f29b057a2559f6d49f4d1c2628cb7b16cd45c39972c407ec5")
        "lulu-high-1.0.1" -> ArchiveSpec(BASE+"46c69b64ee64429382513aa9190af1065a28aaef.zip",24751714,"0d8048e4b8d0beb02ee286e752f32f2e4afaa7556510d94bd123bbe5d53721ed")
        "dongmei-high-1.0.1" -> ArchiveSpec(BASE+"2cee450246af3e90543f47eec70240bce5208302.zip",10547502,"a177fc260618c11c2e4326bc40ed1e58776925b4c2c06a78961d361f03a3fb30")
        "dariush-high-1.0.4" -> ArchiveSpec(BASE+"f22b2843ec871c4ddd9f6187e8c93755b5fb0a8e.zip",157288122,"c1c9873d064d0c0f3dd45ea88cbabe27585c8b6e466e7f27c68b5e971ec6f4a3")
        "haohao-high-1.0.0" -> ArchiveSpec(BASE+"010d81db19cbdbc34da6678eaf8abf8f490cbbb9.zip",10278940,"d8659e13713216269772e1aea6997c5a41a070971c054b01d6118ae8417e1fbb")
        "fangfang-premium-2.0.0", "maui-fangfang-premium-2.0.0" -> ArchiveSpec(BASE+"9ae200f7e4f9635efaa29f544312e3ac092fa127.zip",47765176,"daf495cbe0bd1d7d0b042febe7dc472fab7871843460cf65ea6b568715691064")
        "sara-high-3.0.0", "maui-sara-high-3.0.0" -> ArchiveSpec(BASE+"94c5f872e545fd2a9f0ba1e6a52170fa9ea916bc.zip",39102780,"d48a3229875f221d8dee4419cac820d15eb6e6999142ea0681c4a00cda0fb627")
        "satu-high-2.0.1" -> ArchiveSpec(BASE+"882caa3bcd18376457c9f369778d3da0f4f43825.zip",44902503,"61784d5b7aafc49ade8465043ee669dd20f306fa1f9f12112e1308cc224e2b6f")
        "rishi-high-2.0.1", "maui-rishi-high-2.0.1" -> ArchiveSpec(BASE+"013563e35f5b3cfcdf0f1578de632bd79cdac30c.zip",250076556,"c8a21c76701c5dfd69549259d4358f5dac0a609905089c6558bb613cba89a699")
        "paola-high-3.0.0" -> ArchiveSpec(BASE+"480e270bc93545e7cbbe680f4c3f59f84351d9cd.zip",48589717,"eacba011b342c717852cdc6f92477d5f34b0e8e1d2512bb5aac7862dfc423d3a")
        "matilda-high-1.0.0" -> ArchiveSpec(BASE+"acc692e200a2920bde1ba8823619478797e43fe7.zip",93485106,"7e08a7467c0d288d343647da5798c78345840465cc3058023165de70ad198f5e")
        "maui-yuri-high-legacy-2.0.0" -> ArchiveSpec(BASE+"1ef8e7f3e6ff9004a42f40b9f9606e4d10e9d29a.zip",47480720,"9cebb0048d7c14f19384304c674ee72d87207f7142b8735636ed637beb645105")
        "yuri-high-2.0.0", "maui-yuri-high-2.0.0" -> ArchiveSpec(BASE+"a6372640e7bb1a718c40c5a43397ee6c481a2ba0.zip",47494160,"7d3e4e9b90db3ecf4ae669d1c9934083d0e27573ea708ec1b13673e4ec59fecd")
        "nikos-high-2.0.1" -> ArchiveSpec(BASE+"734be28b39fb8b585268e834529a8ca8cd1294c3.zip",25173345,"16d6f9095daa7465fe112ca56323915ff12d85150273a6631191a3148e636c19")
        "aasing-high-1.0.0", "maui-aasing-high-1.0.0" -> ArchiveSpec(BASE+"d95da69c0183c348a31e8521f87f2a3c1757a983.zip",10282603,"9cba2f9f5f7db4ca6971d63ef5f5758585271c75b1bed233729b7887d628bcf6")
        "allison-high-2.0.0" -> ArchiveSpec(BASE+"2c07db272f862bdd9aa57b8d80de77af1209de6a.zip",37617643,"5dec67a68403d69a74bfc2777a6fb3fa0bf11800b52de5516a7588860c63577d")
        "kiyara-high-1.0.4" -> ArchiveSpec(BASE+"a910a028597a6323214e770e8836016294a726bf.zip",101950709,"3eb8dad14ede1039c308aeecfdc1236e60685b514711dfcb8ae0da064d5252bc")
        "neel-high-1.0.4" -> ArchiveSpec(BASE+"2c39167b9251a8ea390ac96e8271bb758fc4b829.zip",271054606,"940f4654de0a6872912293770e75dac142d642d0128e76eea2f28a268cb3ff19")
        "anna-high-1.2.0" -> ArchiveSpec(BASE+"180acc74f896001cda6417ad2ba94737360ca0df.zip",286959180,"af05edce8c28d1b0d68a28cbf7ac525642927d8df1c9dbbc8576b708860be2a8")
        "joana-high-4.0.0" -> ArchiveSpec(BASE+"c2698061cda608234d20d973e933396204c6bd0f.zip",128608420,"5c6cbf19b28855dd9ff8631636c5e2ac06ce4c58273b3ea53d53e9cdaabf040d")
        "maui-emma-premium-legacy-3.0.0" -> ArchiveSpec(BASE+"a4ab9a90369e208ae45dbddde2989f63838877f3.zip",269048269,"7718d83eef1b8cc6422e5f327033a4451f48edd04711d52de51fdfc6216d85b7")
        "maui-kiyara-premium-legacy-1.0.0" -> ArchiveSpec(BASE+"d75f2295f6feeb27ced0ec1995d4076836fbc59d.zip",320758025,"684d86a33f86d9da0350fba2c09a36238d84ad76fa45eeb52a5e517342e5aa8d")
        "maui-isha-premium-legacy-1.0.0" -> ArchiveSpec(BASE+"d52beb3b10581a98e9c116ff5e40b7451266e2b2.zip",336668145,"1754bce0c8ff205f49192a760573abd07aac80dbead0a18e0129f8316e43f45b")
        "maui-yuna-premium-4.0.0" -> ArchiveSpec(BASE+"de5166a41567d2cf0a3c0e0b18b07003c58364eb.zip",264090466,"56288052489f08434733462fbf433ac1668d59c29b79e7517331283b4369126f")
        "maui-matilda-premium-legacy-1.0.0" -> ArchiveSpec(BASE+"29781969dfa9cab22cdbf0107febb9032d59d73f.zip",112611231,"09a8c6ae1113713d88ff5d77f664c6f1d4b858f9912b97be148b500e0c0b690f")
        "maui-karen-high-2.0.0" -> ArchiveSpec(BASE+"79ee5400797ec5b80727c34f44a82f3f8264539d.zip",134524731,"27af7120e1dc9cdfc423b887b3c5d250ae1f32bfc0a089ca8cb4107ddb1834a2")
        "maui-karen-premium-legacy-1.0.0" -> ArchiveSpec(BASE+"82f050b2084c6e2d98f908a711c4adac3365394e.zip",182739178,"539538690b6a1bd1c9ae72335e145c2df4bde58c911e537cd742dc970743be23")
        "maui-jina-high-3.0.1" -> ArchiveSpec(BASE+"0383e8502c5c9fd23cf3279360e7e5c56d9609bb.zip",203149345,"62cf9a5cd6a8dbdb507b851dc57fa01e83370c353fd449f4707059ba1b494e6f")
        "maui-lee-high-legacy-2.0.0" -> ArchiveSpec(BASE+"96a7a49c2e980403834c579b03edc9f24f7df0f5.zip",132002949,"3b7166d911a6f75eaaacf9bed459987595fd94c1d40f36dc032ebfee840db1b1")
        "maui-mariam-high-1.0.0" -> ArchiveSpec(BASE+"87abfd5c0bbb403e76322e50c242f24bde750b0e.zip",113187892,"f69e9e193685f1a2838bc9bb725e3fbb40c0a5dd4559a542c82eda6d18c056a7")
        "maui-matilda-high-2.0.0" -> ArchiveSpec(BASE+"28edf90c8a821c828876c416909c5d480b1fb79a.zip",94208526,"bdcdaf5aebe6291794d9ef93f54113c7cc09c6a6efef5ae350bf4e68f3d8477a")
        "maui-ava-premium-1.0.0" -> ArchiveSpec(BASE+"85b298c9764218838a5a713fef967fb695f6565f.zip",280221515,"4a09add8dc2c0581b3a0221a213d3cfb66f0728666ca5b9e8e04e4e0e56eef3b")
        "maui-ava-high-6.0.0" -> ArchiveSpec(BASE+"a8e665d39743e5dee26726a76c58b682243ba481.zip",240724528,"99ff189701ab7597118fca3392e4e53a19cd1e9e519c8c0c13805c04302ed593")
        "maui-stephanie-high-1.0.0" -> ArchiveSpec(BASE+"51e4b6aba9f4f8292e1bd7832f224a4cba2cc596.zip",195138588,"097ea54573b2f03d78f11b9cc5c84da589edcd5c0f5ef67b696a5da4be5336ff")
        "maui-susan-high-2.0.0" -> ArchiveSpec(BASE+"f4d438f0ed9abc37faef20296f0c6459bb6aebea.zip",48811489,"4f42c638f64c008b5093b8a10e9d6a1b0c993df0cdc22c596fe991e6da51bf05")
        "maui-taotao-high-1.0.0" -> ArchiveSpec(BASE+"759b53851c18b63458fa85a4d805b98b310452b7.zip",35613747,"82a685eea758c7708ec5a28879408585067db2eaaf83f83cd418577180c413b5")
        "maui-tarik-high-2.1.0" -> ArchiveSpec(BASE+"be13e1f8829c58dafe85f8b459cfebba2bf29b3f.zip",33446035,"81e3b1d3819ab8effbd0ef2c4cff3dc26031ce9ed9e005af6722cbbb40b9d45d")
        "maui-tiantian-high-1.0.0" -> ArchiveSpec(BASE+"81d1dd8bebc2b7fe9de5bc72b49f8f09362e2542.zip",35613756,"ed576c5ca8d2961cf1d18926d3796e1d7568756898ab46ac803c646f9c7553d8")
        "maui-tom-high-3.0.1" -> ArchiveSpec(BASE+"5e3e41b0eec59473e3e23ff143217783f1c147d4.zip",218506258,"bd4b5a390b692fb679e0cb040b2b6dc78789512e6e05a0e161a0b42621ac59e7")
        "maui-viktor-high-2.0.0" -> ArchiveSpec(BASE+"5c7f6ffdfde41d41b157fc8ff8ce3710846a03ae.zip",150049776,"783dd5e51fadfd4286cc1b88a85b3616dbd92b36d72624331f50b6eb495ad904")
        "maui-wing-premium-1.0.0" -> ArchiveSpec(BASE+"2a16ec5ea280e6a64e45c057b3cbcb9d92a640b0.zip",46499563,"020cbafa68ba4d4d662fde3e1203af0b5c6866f347d4098e2dc732c025a68f47")
        "maui-ximena-high-1.0.0" -> ArchiveSpec(BASE+"132eea32ce8c81dd0bc131d5355926dd51f48588.zip",31104910,"c0501a612bd04b9abf87fb01a4020c996db1331a46a8fad65abe84b8853874ec")
        "maui-yannick-high-2.0.0" -> ArchiveSpec(BASE+"ffe1ff2faa01e469d894df3a9cb9e8d772ed39b1.zip",219152967,"3fa1099e6de48b74a3c535d5f4677c6faa67e2853f1a42066a4ae4243cec7513")
        "maui-yelda-high-2.0.2" -> ArchiveSpec(BASE+"b8f09d88e969fabf144efd91cc9d445431256d08.zip",159492969,"1a1fe0bd82e45ac2f1b5bfd7c67023d213b98ca7d785bc1cfc49351890156211")
        "maui-yue-premium-2.1.0" -> ArchiveSpec(BASE+"60535765fa51f7f0fd8b30f443b1cad4969e5f3e.zip",51855799,"3dd3bb3bfe97356d2e999a2c67125a47b6bd00ccc330cc85ee886d8087fb1dfd")
        "maui-yun-premium-1.0.0" -> ArchiveSpec(BASE+"6237efdff7dba3c5f48e028b32ea5fbee9f190e9.zip",51850672,"c433640d6b671be4664cd6204237f5a54b12c73d9cdd3c102c37721c940838c8")
        "maui-zoe-premium-2.0.0" -> ArchiveSpec(BASE+"bfd30aa4e273c87eed82139b4fa46150ee8fe718.zip",431612973,"4c6e2ab39b4d04836ad1ed9999708fa752ebaab1d1f43f2943951d487d0206bd")
        "maui-zoe-high-3.0.0" -> ArchiveSpec(BASE+"004125e773ba2cb9c06d699aaf93b913d57451fa.zip",282640454,"60f2fb5b53f62f28eca689789c86e947ff858173bbb0102605fbaa56c4071229")
        "maui-oskar-high-1.0.0" -> ArchiveSpec(BASE+"8e37e8450f944083be6aee82792ca2833ed1a77d.zip",125958537,"194e9bc981f05b13478b39c5d899cb7c6e1634c73d16e433f5afe43be3ee3f08")
        "maui-alice-high-4.0.1" -> ArchiveSpec(BASE+"fc0361f85d9eed0adb1795ede4d3909847584bbe.zip",144671618,"afe13ddc6434ab948df611d8e3dbde5cbbb7baf546c044903fbb4c0d3d36e5d1")
        "maui-paola-high-3.0.0" -> ArchiveSpec(BASE+"480e270bc93545e7cbbe680f4c3f59f84351d9cd.zip",48589717,"eacba011b342c717852cdc6f92477d5f34b0e8e1d2512bb5aac7862dfc423d3a")
        "maui-matilda-high-1.0.0" -> ArchiveSpec(BASE+"acc692e200a2920bde1ba8823619478797e43fe7.zip",93485106,"7e08a7467c0d288d343647da5798c78345840465cc3058023165de70ad198f5e")
        "maui-isha-pro-5.0.0" -> ArchiveSpec(BASE+"2a8a6fc12ade194e8cb204fe8a8f5df83dd28db6.zip",114190420,"ef32aec32854cfff3e8b5ad51b9aa19065df169a1ff430e3c712765c229b2315")
        "maui-veena-high-3.0.0" -> ArchiveSpec(BASE+"db3beab1444f01c113700f548ce60bc0958aebf0.zip",51938949,"393c0887fe45e89bfdaf93a80e66a7ca59e11e6eb923142c01147df0c39515c7")
        "maui-sangeeta-high-2.0.0" -> ArchiveSpec(BASE+"4f67eee02adccaa8d661ae9394936f610cffeea5.zip",170836656,"c0a4502fa9df796c538ff2a29743f03da0253a02c629e32ed57452501746f839")
        "maui-joana-high-4.0.0" -> ArchiveSpec(BASE+"c2698061cda608234d20d973e933396204c6bd0f.zip",128608420,"5c6cbf19b28855dd9ff8631636c5e2ac06ce4c58273b3ea53d53e9cdaabf040d")
        "maui-fernanda-high-legacy-1.0.0" -> ArchiveSpec(BASE+"f9f95c192b714b1aa1d1452bcc157573a5d70087.zip",41970917,"5db0cf8658f7557109430942750f728ce2ea26e90e834eabb13361b715c92170")
        "maui-isha-high-legacy-2.0.0" -> ArchiveSpec(BASE+"f1233ba505b3a43c2f0b9384a711730f652af9dd.zip",294030542,"83d902e340d07192c53815270d15a434a88764329d4143763abb805acd688add")
        "maui-sara-high-legacy-3.0.0" -> ArchiveSpec(BASE+"e9ae893a0be22277c9d2be21d0b02b6b086a70a6.zip",38424585,"fcbcaa9f77b45b90be68a6f427248eb289fb58e784a97bdb7a101ffa36e71eb9")
        "maui-kiyara-high-legacy-1.0.4" -> ArchiveSpec(BASE+"b7658ff33559157884240acafa9e9f4ec46f4332.zip",278854232,"4f934c4effdecf8e071a9d5673c995be46e6e8cac74a3410b3676038d65496cd")
        "maui-kiyara-high-1.0.4" -> ArchiveSpec(BASE+"a910a028597a6323214e770e8836016294a726bf.zip",101950709,"3eb8dad14ede1039c308aeecfdc1236e60685b514711dfcb8ae0da064d5252bc")
        "maui-cem-high-4.0.1" -> ArchiveSpec(BASE+"3d75b505f8892b21a78f4f9b9e78096c1deba377.zip",106086840,"1c756925cc1536042dd4db0ee122fc40edc79b76af0360874b69729f985054c6")
        "maui-alva-high-3.0.1" -> ArchiveSpec(BASE+"47b1b3c4443f97cfb0d79370e3a05d9661750446.zip",132399418,"58316b9bddf0b42a92be642dbc2d3d513e2794d0828a727198fd5b5b213e6f52")
        "maui-amelie-high-1.1.1" -> ArchiveSpec(BASE+"ec0c98eb9d62b4ef6945962ef791ddd787702db0.zip",140380302,"7fce8d99e099a741c626a0db6d96e1d90fd425503626edfc316b7362808763e5")
        "maui-meijia-high-1.0.0" -> ArchiveSpec(BASE+"41812f5d7e3d88cea04f58cfcde4c66075af1bb0.zip",33139276,"f9aedf5da598cd419f94e301f346c2f0a88a611ae359ac2e2ed2670c4e36ab56")
        "maui-meijia-premium-1.0.0" -> ArchiveSpec(BASE+"e79478b79fac5d1df4d4976343852b66d505bce4.zip",27851402,"e9aa0f9b355ca72830e08803f0fa80aa8b6777f558748f1de8f005f729349bf6")
        "maui-sinji-high-1.0.1" -> ArchiveSpec(BASE+"1eed67d5d8f03a5f89d9952bca162ac844da4e13.zip",30854316,"e66920e9fd529cc4d8f51a516b5780f92613d1225bba85cc5c5f8d6499bc5bbe")
        "maui-audrey-premium-3.1.0" -> ArchiveSpec(BASE+"00363d5dce1ace09a73b2fbac3e9dac0a5125e6f.zip",363731802,"4477ba9307a6aa14a6c99eddbe7bf06b46d9ccb3a5f0f15bcd46aa3d846059ce")
        "maui-audrey-premium-legacy-3.1.0" -> ArchiveSpec(BASE+"00484d39d3755ce7c8fb176a203ab069d9153b60.zip",351116510,"d7e66923c1ea0b643b87e4565fbf224bbef1f1b254f07dc9f6f73e965b38699b")
        "maui-amelie-premium-legacy-1.0.0" -> ArchiveSpec(BASE+"23a0df6190cb80b3ff5f5a6ed941ec64a5095619.zip",165919230,"98c1cbecfc3e8386f844ccc921422fe4171907f012cde9e52c3629af5ae88fa6")
        "maui-karen-premium-1.0.0" -> ArchiveSpec(BASE+"06db3b5c826ce0a4ce946433b741b763af9eb133.zip",183461531,"65918211d8dcff0b04833453db7400429680cfa773c7c3719fe7510912bd95f3")
        "maui-lee-premium-1.0.0" -> ArchiveSpec(BASE+"7fd0bd73d03e8db6285ac65f1b15e311d3934f62.zip",165357673,"86730fc9cc22913a262f597a971c299b5337e5f50a1b03d53c7fd60e6bede173")
        "maui-emma-premium-5.0.1" -> ArchiveSpec(BASE+"c3ecd8b4e729f825051840214c6a1ae627ce2206.zip",282299393,"995a5d4709d5f4dce4b4e3ff3e5ec7bf4ad8c88a3a83e68882ba1d85f2218b4e")
        "maui-marisol-premium-2.0.1" -> ArchiveSpec(BASE+"a87f58a49f88084321409a2fb88d1bf3e4644ea3.zip",159405920,"496a451c72317f38e7516f2f2059eaed510c705e2847728ddc582d513d5d957c")
        "maui-anna-premium-1.0.0" -> ArchiveSpec(BASE+"d5d04afe5518c23b8afec5cbef5141629407f208.zip",345737572,"189a9fb52bec39d43129fa0ac457cc41a9488c3e169c8c5588cd96aa733e97a3")
        "maui-lilian-premium-3.0.0" -> ArchiveSpec(BASE+"14562a339c8c07430e51da836107a1a8f33581de.zip",51590923,"1d5ad8ebb769fdfed713a496c19e3a2916fe419779dde3180664cf20515b7242")
        "maui-lili-premium-1.0.0" -> ArchiveSpec(BASE+"783d267c3c0fe8a72853f89692d5e463e3f0c727.zip",51804243,"13bd17305fbac874f904c73f67f07fde04d83085e2a51adff1fafd2e2031d184")
        "maui-sinji-premium-1.1.0" -> ArchiveSpec(BASE+"581297a9e9cc0e28434f6d32cb746c91911e302b.zip",46482321,"f89a29c28ebdd079ea576999b97670de38b767b8d38f25f2d79a12d94575d7ea")
        "maui-kiyara-premium-1.0.1" -> ArchiveSpec(BASE+"7578ddec36b65da3a4d1ce14496bd152f6d0e4fa.zip",321820229,"c6eafc19e5aeae93cdcb3d55f0c6e1264a8160ce21efcef184d09a6213218344")
        "maui-isha-premium-2.0.0" -> ArchiveSpec(BASE+"90947fd34fe23dffec14db37672e723a1408ff2e.zip",270229924,"242c2bd963570268f1882c1c582c4ebe944ff96c1fbe396e27c3a4a78ea87766")
        "maui-maged-premium-1.0.0" -> ArchiveSpec(BASE+"f9182c846006c51b66a9cc41d14a3c0a905e0b72.zip",280139488,"113b72fa9345b533875df78375ca3db7a648b30bb68abffdded24d4914efeca1")
        "maui-maged-premium-legacy-1.0.0" -> ArchiveSpec(BASE+"0724cb2bce5059285c2a6897eb7bddd5c81dc9d4.zip",277105843,"c881647d14f197dff59fe824c722afd11bddd5e2260d62f82486fc64ac3adc82")
        "maui-alva-premium-1.0.0" -> ArchiveSpec(BASE+"991bd0755e778e417b48008bbfa9d5f5010da719.zip",287246754,"60f62f2497a92a4a3ddf370573be4094a1e2e9c70f2e6946d4b11208851cb58f")
        "maui-matilda-premium-1.0.0" -> ArchiveSpec(BASE+"ad5372875589443b7ab69c84d96ea3ccb1a25f42.zip",113335028,"fc8332a6eebecd0b5b77eb3d1c535c5ab89b55c9f1ed0321a1530cdbc3f9b11c")
        "maui-ewa-premium-1.0.0" -> ArchiveSpec(BASE+"13a3cb305030b057250f18638e00edf658e7ae5d.zip",56154973,"e7bb726618b783a531fecf52aff5e8dc72b25a2533df86a85e8e3777bc4349ee")
        "maui-mariska-premium-1.0.0" -> ArchiveSpec(BASE+"7b5b0cf033b2e36326ca2756acc0f4b77625bb7c.zip",54753349,"9d7009a6fba6bb67f992b25dc15e726bec9d086fc2b23c1b30545ec2511da551")
        "maui-malcolm-premium-1.0.0" -> ArchiveSpec(BASE+"9c98aabc1e71ddb6415c8238303c1a07cdf7cb38.zip",137412253,"5065059781b25b6d5478ea404070d23ac109738cff6c112ca17c9cc2138a78d9")
        "maui-magnus-high-4.0.0" -> ArchiveSpec(BASE+"8711d6d4ee04c2e9968b9df09ae346bd6f16587d.zip",34758936,"3c9a5305539ebc5117a5676d4b1f829a7a5f71eabd2f8db0c5a528752344dc91")
        "maui-henrik-high-3.0.0" -> ArchiveSpec(BASE+"f6aa3c3a54a802048f9b1ccecdcdd5058989e440.zip",59751117,"356314c00bf08a3f7d28252b568ccea66af86c318ceb193f3f7e85b9632ddbaf")
        "maui-fangfang-premium-1.0.1" -> ArchiveSpec(BASE+"583a4d05c1cbfb91be23d20b1551989d956412c6.zip",26160598,"e2282481382bde2e20af2c1a8bd1787b59596730240009acacef3aa2636f171b")
        "maui-lilian-premium-1.2.2" -> ArchiveSpec(BASE+"3001dbeaffed2534f0cc4d1c0e8f2b958150888e.zip",51467050,"b981a6fe9cb86445cf1a68bfbf29b300c0018cb51578ad3effddd5d4d87af783")
        "maui-sinji-premium-2.0.1" -> ArchiveSpec(BASE+"a1c5ad4394642b7b9aea30028e274443c166d201.zip",25012426,"5a7a09fff1e2b5e96e2d0b4f1f7ff56c8bbe98c7724eff1eae8d1bf867b6ec9a")
        "maui-rishi-high-3.0.0" -> ArchiveSpec(BASE+"0286be57cbe5106f7e01a26beb47e0224b447621.zip",250829191,"1e97e397fed34d5436e12fe8f4ab5b9d6087580786cd376c0b1a94401f295de8")
        "maui-nora-high-2.1.0" -> ArchiveSpec(BASE+"0dab6d2a35d4780dce975fda9d8f344d14e3df2d.zip",42380253,"bfd52e8b4a99bd0015bef61b73545787ca40ce8f78869399dfb8f150e536a41a")
        "maui-joana-high-3.0.0" -> ArchiveSpec(BASE+"87d61489921c2f4448f514bbd05dfc1d02a8a093.zip",128610577,"e87eb0090e252f27ab7ce9e7fb8e4c9aba66b1c4833401662f0065e1bb031785")
        else -> error("Неподдержанный профиль")
    }
    private val verified = listOf(
        Profile("milena-high-1.0.6", "ru-RU", "Milena", "Enhanced", "rur/milena/embedded-high/1-0-6", listOf(
            DataFile("rur_milena_embedded-high_1-0-6.dat",176463924,"a3904a4b02530ac7f6f436674aa29c97f659823fb2fab4f6c904ad7dc68fc0bf"),
            DataFile("ve_pipeline_rur_milena_22_embedded-high_1-0-6.hdr",3601,"fb4bebde9f449410fefa206fd8abd51a52969875137696283aeb175ce12fb5d7")), Compatibility.VERIFIED),
        Profile("samantha-compact-1.0.2", "en-US", "Samantha", "Compact", "enu/samantha/embedded-compact/1-0-2", listOf(
            DataFile("enu_samantha_embedded-compact_1-0-2.dat",10957608,"b6bf59e6885c668291403a3f908cd56fc52602f4399ce707a855586233f6ca9e"),
            DataFile("ve_pipeline_enu_samantha_22_embedded-compact_1-0-2.hdr",3508,"915bc3149322ab24fedb446a2d4c59e608cce6e5905118d9b44d0c294f9a3246")), Compatibility.VERIFIED),
        Profile("samantha-high-2.0.0", "en-US", "Samantha", "Enhanced", "enu/samantha/embedded-high/2-0-0", listOf(
            DataFile("enu_samantha_embedded-high_2-0-0.dat",167261679,"71cbf538c46ede801851b46d40280fe499a7f08175255551e9a35bc11a90765f"),
            DataFile("ve_pipeline_enu_samantha_22_embedded-high_2-0-0.hdr",3606,"581170fb97586644008e9312cc331055b670aa618244d22cbdcabd1147324d03")), Compatibility.VERIFIED),
        Profile("milena-compact-1.0.5", "ru-RU", "Milena", "Compact", "rur/milena/embedded-compact/1-0-5", listOf(
            DataFile("rur_milena_embedded-compact_1-0-5.dat",3787578,"01b83dd798591e30eae29d219033adb76f83610fcdadecde215bc1a2363b38b5"),
            DataFile("ve_pipeline_rur_milena_22_embedded-compact_1-0-5.hdr",3412,"004aa65d7ba7c07a5fa8ca355dbbf1445fb362041992cf4b85e0164470b5705f")), Compatibility.VERIFIED),
        Profile("katya-high-2.0.4", "ru-RU", "Katya", "Enhanced", "rur/katya-ml/embedded-high/2-0-4", listOf(
            DataFile("rur_katya-ml_embedded-high_2-0-4.dat",162272206,"328034d3ee1e8059cbf66357816e2dc084e0244e5e2c83f3481408691b7ac91b"),
            DataFile("ve_pipeline_rur_katya-ml_22_embedded-high_2-0-4.hdr",3633,"c75cfe917913780adf41123c8846f86daef20ff95a430a8ad9ac54a17ee5e54d")), Compatibility.VERIFIED, nativeName="Katya-Ml"),
        Profile("thomas-compact-1.1.1", "fr-FR", "Thomas", "Compact", "frf/thomas/embedded-compact/1-1-1", listOf(
            DataFile("frf_thomas_embedded-compact_1-1-1.dat",4538087,"7e7d3e0448bda70d8dfa498382a9d3366af6d86f58a2b045eeed267a669eb6ec"),
            DataFile("ve_pipeline_frf_thomas_22_embedded-compact_1-1-1.hdr",3738,"a34f1de682577b480d5d6324c33a1770fc34eb1ece5d004ef54b804bf3bf93f2")), Compatibility.VERIFIED),
        Profile("monica-compact-1.0.1", "es-ES", "Monica", "Compact", "spe/monica/embedded-compact/1-0-1", listOf(
            DataFile("spe_monica_embedded-compact_1-0-1.dat",14180704,"23c09a9b87615c327d9dd3a97acedd3412aa54308ae2c911f518d1b2514851c5"),
            DataFile("ve_pipeline_spe_monica_22_embedded-compact_1-0-1.hdr",3526,"924d506932ba54415d3d44864c776a096af93f6685c64c256044b0145d60f948")), Compatibility.VERIFIED)
    )

    /** Audited candidates remain explicitly experimental while their exact
     * installed profile is tested through the Android system service. */
    val experimentalCandidates = listOf(
        Profile("yuri-high-2.0.0", "ru-RU", "Yuri", "Enhanced", "rur/yuri/embedded-high/3-0-0", listOf(
            DataFile("rur_yuri_embedded-high_3-0-0.dat",52512036,"aa30c5353d92c795a8a36c803ab164497ea778d679775ae1833b9cc73b7d8c8c"),
            DataFile("ve_pipeline_rur_yuri_22_embedded-high_3-0-0.hdr",3589,"023ac9caa04727c6f2fe486858350ed5b8e45da9c229e3c5a6be1e90cb135c55")), Compatibility.BLOCKED,
            limitation="Code252: ZIP/DAT/HDR проверены; Vocalizer отказал fe/fe_dctlkp8c102004 / LoadVoice80000004 до активации. WAV нет. Другой backend требует отдельной проверки.",nativeName="Yuri",headerLocale="ru-RU",operatingPoint="embedded-high"),
        Profile("monica-high-3.0.0", "es-ES", "Monica", "Enhanced", "spe/monica-ml/embedded-high/3-0-0", listOf(
            DataFile("spe_monica-ml_embedded-high_3-0-0.dat",183042396,"ec38f7ff4eb1e5c496c65a5d41c1e8491a1b0866a02c387ae9651df7b0d35185"),
            DataFile("ve_pipeline_spe_monica-ml_22_embedded-high_3-0-0.hdr",3723,"e6b957300fd5fde16cd0802857a21be75ed77ccc6cad4dc282581a862256f873")), Compatibility.BLOCKED, nativeName="Monica-Ml",
            limitation="Пакет проверен, но runtime отклонил загрузку: fe/fe_dctlkp, 8c102004. Голос не активирован; Compact не подставляется вместо Enhanced.")
    )
    private val extensions=listOf(
        Profile("nikos-high-2.0.1", "el-GR", "Nikos", "Enhanced", "grg/nikos/embedded-high/2-0-1", listOf(
            DataFile("grg_nikos_embedded-high_2-0-1.dat",28100981,"f4f11bb6bd6899ea239e49b6c87ae1a10bab4ac1e13eb903d84bdb257e0cc6ea"),
            DataFile("ve_pipeline_grg_nikos_22_embedded-high_2-0-1.hdr",3589,"9768b17b8a5721124f2e89134ffe1a45fe7cf425e76e13bd1098c7800bfa5995")), Compatibility.VERIFIED,
            limitation="Nikos Enhanced2.0.0/VOP2.0.1: exact own-service WAV7,395с, playback и persisted choice100/100/80 подтверждены на API37; телефоны и все устройства не подтверждены.",nativeName="Nikos",headerLocale="el-GR",operatingPoint="embedded-high"),
        Profile("luciana-high-2.1.0", "pt-BR", "Luciana", "Enhanced", "ptb/luciana/embedded-high/2-1-0", listOf(
            DataFile("ptb_luciana_embedded-high_2-1-0.dat",42631723,"ff557558e88226ea1bb59164dbaf09eda4311b90fd35b6703f89a97619b6596c"),
            DataFile("ve_pipeline_ptb_luciana_22_embedded-high_2-1-0.hdr",3631,"ae6d5d18227ff8b2939f0eede4d19f42edb53f255b8b8165a154ec28d39e9481")), Compatibility.VERIFIED),
        Profile("ewa-high-2.0.0", "pl-PL", "Ewa", "Enhanced", "plp/ewa/embedded-high/2-0-0", listOf(
            DataFile("plp_ewa_embedded-high_2-0-0.dat",47590371,"d9ef71ec15bfe06df67fc107d78745cfe3aabbd513cb1b8bd4b58afd3cbcfd08"),
            DataFile("ve_pipeline_plp_ewa_22_embedded-high_2-0-0.hdr",3583,"d2f072ad26862bad3cb6a5e9e63cb856dea5eef5e7bbac803f34073ff933854c")), Compatibility.VERIFIED),
        Profile("markus-high-1.2.0", "de-DE", "Markus", "Enhanced", "ged/markus/embedded-high/1-2-0", listOf(
            DataFile("ged_markus_embedded-high_1-2-0.dat",66268065,"43178c5b236fd173be5baaf0c9c4fa1b6098afcdd79eb5a450889f1affa92d6d"),
            DataFile("ve_pipeline_ged_markus_22_embedded-high_1-2-0.hdr",3971,"5b6c4e83a7095dbec201a31e932b4a887b568c9a0994f631ccad6c5d7f87a76e")), Compatibility.VERIFIED),
        Profile("luca-high-3.0.0", "it-IT", "Luca", "Enhanced", "iti/luca/embedded-high/3-0-0", listOf(
            DataFile("iti_luca_embedded-high_3-0-0.dat",54998456,"af8c53751c73a02fe7dd4c07b6e78323ab76b796c6dae51293deae54442bf3fa"),
            DataFile("ve_pipeline_iti_luca_22_embedded-high_3-0-0.hdr",3821,"09e35787c53e8aae8086ea6a122e26da4265454ab5ccc1d75740d0b94080d420")), Compatibility.BLOCKED,
            limitation="Android: ZIP/DAT/HDR хеши совпали, но текущий backend не загрузил Luca3.0.0: fe/fe_dctlkp 8c102004. Пакет не активирован; системного WAV нет. Это препятствие этой версии, не всех итальянских голосов; подмены нет."),
        Profile("alice-high-4.0.1", "it-IT", "Alice", "Enhanced", "iti/alice-ml/embedded-high/4-0-1", listOf(
            DataFile("iti_alice-ml_embedded-high_4-0-1.dat",162290226,"7fc0c8f9ce3fe806d0299c15d03ca19179eb64d7701482fdaff803c00f162049"),
            DataFile("ve_pipeline_iti_alice-ml_22_embedded-high_4-0-1.hdr",3959,"eb91c00189ef002529da383589aeda172b6b1ffdd11ac2df4b4c4a9d09b342c1")), Compatibility.BLOCKED,nativeName="Alice-Ml",
            limitation="Android: ZIP/DAT/HDR хеши совпали, но текущий backend не загрузил Alice-Ml4.0.1: fe/fe_dctlkp 8c102004. Пакет не активирован; системного WAV нет. Другие итальянские пакеты ещё не проверены; подмены нет."),
        Profile("xander-high-1.1.5", "nl-NL", "Xander", "Enhanced", "dun/xander/embedded-high/1-1-5", listOf(
            DataFile("dun_xander_embedded-high_1-1-5.dat",163322715,"cd0289c11972fdfb11ac3b4b52d88fadd5c6326cc9c3eadb5a5fc04af24a38a8"),
            DataFile("ve_pipeline_dun_xander_22_embedded-high_1-1-5.hdr",3687,"331483c0964268f92dfeb8f0349b1a7005c8b97d281f362a337ea285c2491724")), Compatibility.VERIFIED),
        Profile("magnus-high-3.0.0", "da-DK", "Magnus", "Enhanced", "dad/magnus/embedded-high/3-0-0", listOf(
            DataFile("dad_magnus_embedded-high_3-0-0.dat",38457108,"6157e72ce65d73b254de4e4a9d7f46524ca0c69dfd0916d3ed22f192547362bc"),
            DataFile("ve_pipeline_dad_magnus_22_embedded-high_3-0-0.hdr",3596,"d1980179859a9245321323df55d1c39506723073d75cafaec2017b58e9e0f465")), Compatibility.VERIFIED)
        ,Profile("onni-high-2.0.0", "fi-FI", "Onni", "Enhanced", "fif/onni/embedded-high/2-0-0", listOf(
            DataFile("fif_onni_embedded-high_2-0-0.dat",31100245,"4d29557d9d00ea7e8353e881fbd88d44ba210ff650ea3e377581f945ab45c7df"),
            DataFile("ve_pipeline_fif_onni_22_embedded-high_2-0-0.hdr",3588,"e66d62fcbb062f081abbc4169d86a6f7d066c3db7e4c5a3b7b1143abdbe97f33")), Compatibility.VERIFIED)
        ,Profile("laila-high-2.0.1", "ar-001", "Laila", "Enhanced", "arw/laila/embedded-high/2-0-1", listOf(
            DataFile("arw_laila_embedded-high_2-0-1.dat",39028073,"93b3a57f3903a456d9d08a8cce1727c681979e8996f7135552f36ec05c2c2b4c"),
            DataFile("ve_pipeline_arw_laila_22_embedded-high_2-0-1.hdr",3636,"ab347687e25e8133128d2fdebd6000890433eb6577feb9b09f3bf1c570236c20")), Compatibility.VERIFIED,
            headerLocale="ar-WW")
        ,Profile("daria-high-2.1.1", "bg-BG", "Daria", "Enhanced", "bgb/daria/embedded-high/2-1-1", listOf(
            DataFile("bgb_daria_embedded-high_2-1-1.dat",88771972,"4319712a0479cfcfc96fd84277f8bcb140d13898ede8712c4e66d767bd6a4e6e"),
            DataFile("ve_pipeline_bgb_daria_22_embedded-high_2-1-1.hdr",3599,"df03132ac88ff777208cb5e10c06f105a0a2d5f6cf9f5f2b81435b87e500421b")), Compatibility.VERIFIED)
        ,Profile("jordi-high-2.0.0", "ca-ES", "Jordi", "Enhanced", "cae/jordi/embedded-high/2-0-0", listOf(
            DataFile("cae_jordi_embedded-high_2-0-0.dat",34164145,"a55a109eac35ce9652249e978026656aa9a8985da37890906fbe40239692e6eb"),
            DataFile("ve_pipeline_cae_jordi_22_embedded-high_2-0-0.hdr",3593,"299981caea96c07abad9188417ac7aafbad52f164dbee596414b1722d9914b8d")
        ), compatibility=Compatibility.VERIFIED),
        Profile("cem-high-4.0.1", "tr-TR", "Cem", "Enhanced", "trt/cem-ml/embedded-high/4-0-1", listOf(
            DataFile("trt_cem-ml_embedded-high_4-0-1.dat",116573581,"e653e1cff2f2deb2ce89b7b56aaaab15d83bfea4a021a8260a3d24009e025abc"),
            DataFile("ve_pipeline_trt_cem-ml_22_embedded-high_4-0-1.hdr",3792,"155fc569686283e74b3cae4573c7f74e39c33e21a72d87b88cba8bb09ab6a89c")
        ), compatibility=Compatibility.BLOCKED, nativeName="Cem-Ml",
            limitation="Android: ZIP/DAT/HDR хеши совпали, но backend не загрузил Cem-Ml VOP4.0.1: fe/fe_dctlkp 8c102004. Голос не активирован, системного WAV нет. Отдельный Enhanced3.0.2 работает; автоматически вместо4.0.1 не подставляется.")
        ,Profile("cem-high-3.0.2", "tr-TR", "Cem", "Enhanced", "trt/cem-ml/embedded-high/3-0-2", listOf(
            DataFile("trt_cem-ml_embedded-high_3-0-2.dat",116035571,"e992a3b887f1656eeaf59def06e4568669deb77273ebf3a243b1a51158e05ddc"),
            DataFile("ve_pipeline_trt_cem-ml_22_embedded-high_3-0-2.hdr",3624,"8786118209d9590e0263c8ed81f61fa50764b0ab575a9597f36fefbcf0accf4c")
        ), compatibility=Compatibility.VERIFIED, nativeName="Cem-Ml")
        ,Profile("iveta-high-1.1.5", "cs-CZ", "Iveta", "Enhanced", "czc/iveta/embedded-high/1-1-5", listOf(
            DataFile("czc_iveta_embedded-high_1-1-5.dat",44644911,"f644d48def5cbbd61a2499765adcae775fb4a3e9fc8171994a18fde219bc27b0"),
            DataFile("ve_pipeline_czc_iveta_22_embedded-high_1-1-5.hdr",3591,"026d6ff96301641e899e6094801e864aa7b6ed02ff2c85abe4f51921ea44ca2b")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("melina-high-3.0.2", "el-GR", "Melina", "Enhanced", "grg/melina/embedded-high/3-0-2", listOf(
            DataFile("grg_melina_embedded-high_3-0-2.dat",198658180,"5249479080a15bdaa3cacce943761fe3f27b2565a0dd82f11c59ce7fbdd945bb"),
            DataFile("ve_pipeline_grg_melina_22_embedded-high_3-0-2.hdr",3618,"3ee7d5a68609123b566f86b367686b1d5c22a9545b302cc02794b68f9a85b42b")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("thomas-high-3.0.0", "fr-FR", "Thomas", "Enhanced", "frf/thomas/embedded-high/3-0-0", listOf(
            DataFile("frf_thomas_embedded-high_3-0-0.dat",146125455,"82c5b449283816dedd364f1ac3db17b3cbdf9bfbc7cbaaa38ffe3e15e3da2433"),
            DataFile("ve_pipeline_frf_thomas_22_embedded-high_3-0-0.hdr",3833,"92fdb25841f90613b52832986f63a93d2b29526504f793b0c4381784e1f5fbbf")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Android: ZIP/DAT/HDR хеши совпали, но текущий backend не загрузил Thomas Enhanced3.0.0: fe/fe_dctlkp 8c102004. Пакет не активирован; Enhanced WAV нет. Рабочий Compact сохранён, но не подставляется вместо Enhanced.")
        ,Profile("mariska-high-2.0.3", "hu-HU", "Mariska", "Enhanced", "huh/mariska/embedded-high/2-0-3", listOf(
            DataFile("huh_mariska_embedded-high_2-0-3.dat",47337102,"e59080092415797205a163fd5aca0574bb0c2976119b1fbd37dd0d2996f74b6d"),
            DataFile("ve_pipeline_huh_mariska_22_embedded-high_2-0-3.hdr",3609,"bfe6192f25775020544cb9a140aaa81c673277d7b80d7117b7493a2e99980009")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("henrik-high-2.0.1", "nb-NO", "Henrik", "Enhanced", "non/henrik/embedded-high/2-0-1", listOf(
            DataFile("non_henrik_embedded-high_2-0-1.dat",48696568,"527f86a96ccd5153e70795030c841c67c3774426c8c9daed464a875889b9a98c"),
            DataFile("ve_pipeline_non_henrik_22_embedded-high_2-0-1.hdr",3602,"2884db5013a19f185e3787c5d38084acae5ed4aa61d5664bb51295ee529111ee")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("ioana-high-2.0.2", "ro-RO", "Ioana", "Enhanced", "ror/ioana/embedded-high/2-0-2", listOf(
            DataFile("ror_ioana_embedded-high_2-0-2.dat",40565202,"b6792dddef13fa05753294b46bd1a897b415cec80cbdb311b4cb4a7ba7ed4b83"),
            DataFile("ve_pipeline_ror_ioana_22_embedded-high_2-0-2.hdr",3597,"5e77877d5aa3abcc804d7b75c12691c5c53c070483fc5ff2ef1c4c8e3b7ecdb1")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("laura-high-1.0.4", "sk-SK", "Laura", "Enhanced", "sks/laura/embedded-high/1-0-4", listOf(
            DataFile("sks_laura_embedded-high_1-0-4.dat",97594531,"0392535770ed185818859346cd5041880630f86af3c5679f3b94af582da9d67e"),
            DataFile("ve_pipeline_sks_laura_22_embedded-high_1-0-4.hdr",3594,"8363c08d3fb66a3c55047119b6af11087d5efcad6f31282c46c80d5543028e71")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("miren-high-2.0.0", "eu-ES", "Miren", "Enhanced", "bae/miren/embedded-high/2-0-0", listOf(
            DataFile("bae_miren_embedded-high_2-0-0.dat",39726513,"9be390b3a31a2090756ace42b838e7b25b9aa7bd807fce8e589a4a3196bdd7ea"),
            DataFile("ve_pipeline_bae_miren_22_embedded-high_2-0-0.hdr",3593,"f5f456c0999e92f722ec944d343898d1d4cfcbe983d84a54e44477032489bdd0")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("carmela-high-2.0.0", "gl-ES", "Carmela", "Enhanced", "gle/carmela/embedded-high/2-0-0", listOf(
            DataFile("gle_carmela_embedded-high_2-0-0.dat",31087338,"157e95efbdb129240a3d8c04c8ec30dd746f2cfad8be24177709a2b6bd41721a"),
            DataFile("ve_pipeline_gle_carmela_22_embedded-high_2-0-0.hdr",3607,"4aa9179fb34c38b76441383746eb5d74e6b1b8c1b5e8febb64b5e6d8fd4e9762")
        ), compatibility=Compatibility.VERIFIED)
        ,Profile("alva-high-3.0.1", "sv-SE", "Alva", "Enhanced", "sws/alva/embedded-high/3-0-1", listOf(
            DataFile("sws_alva_embedded-high_3-0-1.dat",143460361,"41069adc64d5cc3491d13dd1afb95ac3272e538b06b0fb7c58d1a8ca15c25481"),
            DataFile("ve_pipeline_sws_alva_22_embedded-high_3-0-1.hdr",3941,"2e8d0405c58c00a057fea69827ef2c522049c6cb14769c8825f3c4a745a6fab5")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Android: ZIP/DAT/HDR хеши совпали, но backend не загрузил Alva VOP3.0.1: fe/fe_dctlkp 8c102004. Пакет не активирован. Отдельная Enhanced2.0.1 не подставляется под3.0.1; Compact не используется.")
        ,Profile("alva-high-2.0.1", "sv-SE", "Alva", "Enhanced", "sws/alva/embedded-high/2-0-1", listOf(
            DataFile("sws_alva_embedded-high_2-0-1.dat",142498176,"9fd3e44d694703c62c097ab85d607bed04307db2f1b1a4a971a64f503e45c161"),
            DataFile("ve_pipeline_sws_alva_22_embedded-high_2-0-1.hdr",3590,"56770faba9e64aaacc3f85e6b9195b30f120048de7065c51d7056aab86dc176d")
        ), compatibility=Compatibility.VERIFIED),
        Profile("tina-high-1.1.2", "sl-SI", "Tina", "Enhanced", "sls/tina/embedded-high/1-1-2", listOf(
            DataFile("sls_tina_embedded-high_1-1-2.dat",93608241,"9033b78915a7955ef0dd24a0eacf1b19841d4e204f52f60dfd653be730c36a71"),
            DataFile("ve_pipeline_sls_tina_22_embedded-high_1-1-2.hdr",3594,"a949c86b370d8dad5ff1b9f6db9bd52d4ec46c6cf29b7294e1227b0c8ef940a8")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Android: ZIP/DAT/HDR хеши совпали, но backend отказал при инициализации языковых данных: fe/fe_initlingdb 8bf03e89. Tina1.1.2 не активирована, системного WAV нет. Другие пакеты/семейства не признаны несовместимыми."),
        Profile("lana-high-2.0.0", "hr-HR", "Lana", "Enhanced", "hrh/lana/embedded-high/2-0-0", listOf(
            DataFile("hrh_lana_embedded-high_2-0-0.dat",135223712,"f1c63554a4cc600b0ad5c8a9e38bbba71acdd176384192fbea52701d8e3f6644"),
            DataFile("ve_pipeline_hrh_lana_22_embedded-high_2-0-0.hdr",3633,"e9448792f3b2a95422882a4cf9e520a42128b077fd2079d3062bc3e9893dfa5d")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Android: ZIP/DAT/HDR хеши совпали, но backend отказал на frontend fe/fe_nn_g2p 8150600d. Lana2.0.0 не активирована, системного WAV нет. Это препятствие текущего runtime, не доказанная несовместимость всех хорватских голосов."),
        Profile("carmit-high-2.0.1", "he-IL", "Carmit", "Enhanced", "hei/carmit/embedded-high/2-0-1", listOf(
            DataFile("hei_carmit_embedded-high_2-0-1.dat",91698264,"e29343b1b45b5aa2d88bdd2ead698c7c49c0a3bc202fb9f0faf17bc7b3418ed3"),
            DataFile("ve_pipeline_hei_carmit_22_embedded-high_2-0-1.hdr",3641,"77feecb485647bcff28ca5f16c221abdd784d008d64dd5c667503a4a370ff135")
        ), compatibility=Compatibility.VERIFIED),
        Profile("damayanti-high-2.0.1", "id-ID", "Damayanti", "Enhanced", "idi/damayanti/embedded-high/2-0-1", listOf(
            DataFile("idi_damayanti_embedded-high_2-0-1.dat",131744105,"e77bd235e3f801f38e15b18706672ff76fde369fb5d7cfa2de34348806a144ee"),
            DataFile("ve_pipeline_idi_damayanti_22_embedded-high_2-0-1.hdr",3621,"3b4e1f55a089d52595cf61bbf3e9db8b96cada4d373972f44a4dc090e4acd595")
        ), compatibility=Compatibility.VERIFIED),
        Profile("kanya-high-2.0.0", "th-TH", "Kanya", "Enhanced", "tht/kanya/embedded-high/2-0-0", listOf(
            DataFile("tht_kanya_embedded-high_2-0-0.dat",61166984,"3d1e2172ad46d6feca740c12b95ea00182a2cb21b9d2548a6798f04f30614c45"),
            DataFile("ve_pipeline_tht_kanya_22_embedded-high_2-0-0.hdr",3497,"48262cf5d736a332e6e68f0341214f94ae4fefba4a14cdf51f8cda7a1840b6d4")
        ), compatibility=Compatibility.VERIFIED),
        Profile("linh-high-1.1.1", "vi-VN", "Linh", "Enhanced", "viv/linh/embedded-high/1-1-1", listOf(
            DataFile("viv_linh_embedded-high_1-1-1.dat",133524611,"c9a9a19355d2438394b06c7d7adbc22bc50190f8f08427c2f9d5160cc299bbd9"),
            DataFile("ve_pipeline_viv_linh_22_embedded-high_1-1-1.hdr",3596,"b69d88b8c52af1b330384f4744026f7572bf2c918da57b3c51657a5861d08a1e")
        ), compatibility=Compatibility.VERIFIED),
        Profile("amira-high-2.0.0", "ms-MY", "Amira", "Enhanced", "msm/amira/embedded-high/2-0-0", listOf(
            DataFile("msm_amira_embedded-high_2-0-0.dat",101367856,"f139a9a00106a08db71e521fff703d937b3aa2c3e5bb1287712ecc36ce0ff0d6"),
            DataFile("ve_pipeline_msm_amira_22_embedded-high_2-0-0.hdr",3592,"623fe2a038b3829bb908dcd068ee3e7eebe052cb8e54790f06c08f8722b21314")
        ), compatibility=Compatibility.VERIFIED, headerLocale="zlm-MY"),
        Profile("lekha-high-1.1.3", "hi-IN", "Lekha", "Enhanced", "hii/lekha/embedded-high/1-1-3", listOf(
            DataFile("hii_lekha_embedded-high_1-1-3.dat",115674662,"f6d8ca437f92f990f53bc35a47029c8973f4305a504286d43855636d2c96f85f"),
            DataFile("ve_pipeline_hii_lekha_22_embedded-high_1-1-3.hdr",3591,"05d2046c5f2c908ec8c6b54cafac1f7c0bf44eb234fdcc9ddae3d5e4e22cf0a3")
        ), compatibility=Compatibility.VERIFIED),
        Profile("aurelie-high-3.0.0", "fr-FR", "Aurelie", "Enhanced", "frf/aurelie/embedded-high/3-0-0", listOf(
            DataFile("frf_aurelie_embedded-high_3-0-0.dat",62125762,"f6dd810868cc94cae0a9445b73e2bef284bae099aa0704a54a1aff4b122bbe47"),
            DataFile("ve_pipeline_frf_aurelie_22_embedded-high_3-0-0.hdr",3842,"192920d668e5bf657d32289ba610e29ea7a4acc426851d6592739214952930e3")
        ), compatibility=Compatibility.BLOCKED, limitation="Пакет скачан по TLS и staged native load проверен, но текущий backend отклонил Aurelie3.0.0: fe/fe_dctlkp, 8c102004; голос не активирован, системного WAV нет. Host metainfo также содержит байты, которые ограниченный XML-аудит не интерпретировал. Это blocker данной версии, не доказанная несовместимость французского языка или всех Aurelie."),
        Profile("jorge-high-2.1.0", "es-ES", "Jorge", "Enhanced", "spe/jorge/embedded-high/2-1-0", listOf(
            DataFile("spe_jorge_embedded-high_2-1-0.dat",36761381,"9ca89505e82fd00ec52abbcf1756c29dde5598ef05d38e7edafb28a74dd56c6a"),
            DataFile("ve_pipeline_spe_jorge_22_embedded-high_2-1-0.hdr",3662,"2d6d4ad19c2369727e9155ecf3b91642b6a3efb05cc98a74fbe0d011b29f64dc")
        ), compatibility=Compatibility.VERIFIED),
        Profile("lesya-high-1.0.9", "uk-UA", "Lesya", "Enhanced", "uku/lesya/embedded-high/1-0-9", listOf(
            DataFile("uku_lesya_embedded-high_1-0-9.dat",137787709,"11c13f5a69acf864df9df7cadeb1780149ac31f002c7759be38c705898c4b6be"),
            DataFile("ve_pipeline_uku_lesya_22_embedded-high_1-0-9.hdr",3599,"5cf6fc5fc780e80260e2ea3b4b5f44548e9e252ca13047ff3595f736fd35b11c")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.")

        ,Profile("karen-high-3.0.0", "en-AU", "Karen", "Enhanced", "ena/karen/embedded-high/3-0-0", listOf(
            DataFile("ena_karen_embedded-high_3-0-0.dat",173079115,"19cfdcfedb68a0eee4719308edf9c39f463b61b631c6af26b2064f7a95dc5fc5"),
            DataFile("ve_pipeline_ena_karen_22_embedded-high_3-0-0.hdr",3523,"959a450430a6431ab310128262a5a244b4ade5f8aa40fb9e794229a2d519871f")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Karen Enhanced3.0.0: текущий backend отказал fe/fe_dctlkp8c102004 до активации. Другие версии и весь en-AU не признаны несовместимыми; подмены нет.")
        ,Profile("oliver-high-2.1.4", "en-GB", "Oliver", "Enhanced", "eng/oliver/embedded-high/2-1-4", listOf(
            DataFile("eng_oliver_embedded-high_2-1-4.dat",55036290,"5be6317f4676da20123c818432f48dc20f58ebd5578b55fa5c6842c6ddcfa999"),
            DataFile("ve_pipeline_eng_oliver_22_embedded-high_2-1-4.hdr",3638,"4b1d07083d4c790a9b9861cab5891ca674e667b750cc0243480645fabeb9c949")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.")
        ,Profile("diego-high-2.0.0", "es-AR", "Diego", "Enhanced", "spa/diego/embedded-high/2-0-0", listOf(
            DataFile("spa_diego_embedded-high_2-0-0.dat",29722306,"ec5e046b3d0ddbeaa40872e284d74c161500f39e83165954f0f2457e82d237b0"),
            DataFile("ve_pipeline_spa_diego_22_embedded-high_2-0-0.hdr",3617,"978799fd8294b502656fb85df564b8ea7fa44d21e9a41b5540aa78c2ef65f745")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.")
        ,Profile("moira-high-2.0.0", "en-IE", "Moira", "Enhanced", "ene/moira/embedded-high/2-0-0", listOf(
            DataFile("ene_moira_embedded-high_2-0-0.dat",132675250,"a3e1bc5112baafc3a15d0469ba9e9f6a490b3d288858853b0f00bf982953e974"),
            DataFile("ve_pipeline_ene_moira_22_embedded-high_2-0-0.hdr",3512,"e89dd59c1382511239494311da27f3e8d67b750841470fc5ac6ba7b3a4274ee6")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.")
        ,Profile("fiona-high-1.0.2", "en-GB-u-sd-gbsct", "Fiona", "Enhanced", "ens/fiona/embedded-high/1-0-2", listOf(
            DataFile("ens_fiona_embedded-high_1-0-2.dat",83197665,"fd425f81ae3657f5dd8b294e4e51de55fd03ac096b4870968ca519ac665bd87d"),
            DataFile("ve_pipeline_ens_fiona_22_embedded-high_1-0-2.hdr",3519,"1f838f6332afd2fd9b9b5b6d5178cec50a0c9f173617b73cedb2d8ce457f0021")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.",headerLocale="en-SC")
        ,Profile("joaquim-high-2.0.0", "pt-PT", "Joaquim", "Enhanced", "ptp/joaquim/embedded-high/2-0-0", listOf(
            DataFile("ptp_joaquim_embedded-high_2-0-0.dat",51734199,"6f30504f8371f02770e6137ae454595dce8db497695cbbb226e2c47f289920c9"),
            DataFile("ve_pipeline_ptp_joaquim_22_embedded-high_2-0-0.hdr",3609,"c54cd9fdaa4f13d5e3f4dcc2e9bfa71bb008397cfb0a7febd55c8110454e5f9c")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.")
        ,Profile("empar-high-2.0.0", "ca-ES-u-sd-esvc", "Empar", "Enhanced", "vae/empar/embedded-high/2-0-0", listOf(
            DataFile("vae_empar_embedded-high_2-0-0.dat",41989447,"e8171981876e72636207a361b56dd74ff8a5938d3898f97531d4f793125f8e00"),
            DataFile("ve_pipeline_vae_empar_22_embedded-high_2-0-0.hdr",3599,"3cc7764e760d8607db8c2e2ee571ac6808417a9425dbe89c82d5e87addcc5503")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.",headerLocale="va-ES")
        ,Profile("carlos-high-2.0.0", "es-CO", "Carlos", "Enhanced", "spc/carlos/embedded-high/2-0-0", listOf(
            DataFile("spc_carlos_embedded-high_2-0-0.dat",38793403,"094c04cee2e9fdc12776fa06661512b3383ec1e4d6568a1a645c5e767bc544e2"),
            DataFile("ve_pipeline_spc_carlos_22_embedded-high_2-0-0.hdr",3618,"f4416ea512053af9fb1c39907cb8198b506f93a91c5a76df59760c0b3d50d58c")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; не все телефоны и читалки.")
        ,Profile("kyoko-high-1.0.1", "ja-JP", "Kyoko", "Enhanced", "jpj/kyoko/embedded-high/1-0-1", listOf(
            DataFile("jpj_kyoko_embedded-high_1-0-1.dat",130542519,"eac88715517cd1ef3f9f6808b817ae83f550afdaaca8adc7f20e4500a832808b"),
            DataFile("ve_pipeline_jpj_kyoko_22_embedded-high_1-0-1.hdr",3266,"26d8cd5479e2890baf1b38567ca26ab8c7d7cd372541cce828090d97cb1b3400")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез и воспроизведение WAV проверены; японский выбирается явно, не угадывается по иероглифам. Не все телефоны и читалки.")
        ,Profile("tingting-high-2.1.1", "zh-CN", "Tingting", "Enhanced", "mnc/tingting-ml/embedded-high/2-1-1", listOf(
            DataFile("mnc_tingting-ml_embedded-high_2-1-1.dat",43563016,"8cc26d630066efeb05f5ab4ba5f631320fe3c237db96cb2dcfd866819ed90d65"),
            DataFile("ve_pipeline_mnc_tingting-ml_22_embedded-high_2-1-1.hdr",3675,"860d918c2184d692c3fc6c87ef81a5ec7e3a63201348829638141d33c3e34217")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Tingting Enhanced2.1.1: текущий backend отказал fe/fe_dctlkp8c102004 / LoadVoice80000004 после полного hash. Не активирован; подмены нет, другие китайские пакеты не признаны несовместимыми.",nativeName="Tingting-Ml",headerLocale="cmn-CN")
        ,Profile("sinji-high-1.0.1", "zh-HK", "Sinji", "Enhanced", "cah/sinji-ml/embedded-high/1-0-1", listOf(
            DataFile("cah_sinji-ml_embedded-high_1-0-1.dat",37674987,"6db87bd2ce6707d317ae00a6de701eca4c41f3200bb99f835552445e6e68dc32"),
            DataFile("ve_pipeline_cah_sinji-ml_22_embedded-high_1-0-1.hdr",3523,"161204e51f4656e9fbad73c7b17c818a4e1dcb94580c14b22b82ecbdae4b92eb")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Sinji 1.0.1: полный hash прошёл, staged fe/fe_dctlkp8c102004 / LoadVoice80000004 отказал до активации. Подмены нет; отдельный оригинальный Enhanced-вариант проверяется независимо.",nativeName="Sinji-Ml",headerLocale="yue-HK")
        ,Profile("yuna-high-7.1.0", "ko-KR", "Yuna", "Enhanced", "kok/yuna-ml/embedded-high/7-1-0", listOf(
            DataFile("kok_yuna-ml_embedded-high_7-1-0.dat",250278904,"6871c118bd5b6bf4ab0a329748697deda61f70c7c574654eebae9e9bd453b8b9"),
            DataFile("ve_pipeline_kok_yuna-ml_22_embedded-high_7-1-0.hdr",3627,"7c7f945e8015d1fc463944c9ab9f45e522cbfc5b96b866df132713a97347404b")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Yuna 7.1.0: полный hash прошёл, staged fe/fe_dctlkp8c102004 / LoadVoice80000004 отказал до активации. Подмены нет; отдельный оригинальный Enhanced-вариант проверяется независимо.",nativeName="Yuna-Ml")
        ,Profile("sinji-pro-2.0.3", "zh-HK", "Sinji", "Enhanced", "cah/sinji-ml/embedded-pro/2-0-3", listOf(
            DataFile("cah_sinji-ml_embedded-pro_2-0-3.dat",14307411,"e2a2525c754802ca391b2b0bc80a9b0eb86a8d5454d37c9eb70d464f3d4bd739"),
            DataFile("ve_pipeline_cah_sinji-ml_22_embedded-pro_2-0-3.hdr",3572,"46d698aecb90d3e284f1ffb1a7a40404827fca89ef6ec390b32318e07ccb2af4")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Оригинальный Enhanced из каталога, backend embedded-pro2.0.3. Короткий системный Android-синтез/WAV и явный выбор проверены; high1.0.1 остаётся отдельно заблокированным, подмены нет.",nativeName="Sinji-Ml",headerLocale="yue-HK",operatingPoint="embedded-pro")
        ,Profile("yuna-high-7.0.0", "ko-KR", "Yuna", "Enhanced", "kok/yuna-ml/embedded-high/7-0-0", listOf(
            DataFile("kok_yuna-ml_embedded-high_7-0-0.dat",250193171,"45b3c5fed3bdcf0316f11b06469e1f7d71ce75053e53fedaae1f15777a03ecc9"),
            DataFile("ve_pipeline_kok_yuna-ml_22_embedded-high_7-0-0.hdr",3627,"3c49eac6dda51bfd365251b60bf5110f294c1dd1b00e19c961e109b97e4685a2")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Yuna7.0.0: полный hash прошёл; staged fe/fe_dctlkp8c102004 / LoadVoice80000004 отказал до активации. WAV нет, подмены другим корейским голосом нет.",nativeName="Yuna-Ml")
        ,Profile("meijia-high-1.0.0", "zh-TW", "Meijia", "Enhanced", "mnt/meijia-ml/embedded-high/1-0-0", listOf(
            DataFile("mnt_meijia-ml_embedded-high_1-0-0.dat",40475338,"fbc2654544b2bc153a80bcf71fe8e605b6b99e6cf2bf7d9be73462143e81c2cc"),
            DataFile("ve_pipeline_mnt_meijia-ml_22_embedded-high_1-0-0.hdr",3387,"da6cc1409fc15496bb9e865ad012259f9784f7db041835f392a1a89ac6e73129")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend отказал до активации. WAV нет, подмены другой китайской моделью нет.",nativeName="Meijia-Ml",headerLocale="cmn-TW")
        ,Profile("sora-high-5.0.1", "ko-KR", "Sora", "Enhanced", "kok/sora/embedded-high/5-0-1", listOf(
            DataFile("kok_sora_embedded-high_5-0-1.dat",45559300,"47c6712d3e31c6f28cf7ea1da5f7e09a94790552e8f75479bfae1a6f570c186b"),
            DataFile("ve_pipeline_kok_sora_22_embedded-high_5-0-1.hdr",3471,"f651699c64fdde0521102126cdfd365c04adc5ff94b1ca8acee3c30ff19aedfb")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез/WAV, воспроизведение и явный сохранённый выбор Sora5.0.1 проверены; это отдельный исходный Enhanced, не замена Yuna.",nativeName="Sora",headerLocale="ko-KR")
        ,Profile("meijia-premium-1.0.0", "zh-TW", "Meijia", "Premium", "mnt/meijia-ml/embedded-premium/1-0-0", listOf(
            DataFile("mnt_meijia-ml_embedded-premium_1-0-0.dat",35527923,"769573f9a3f1184b50f321ed148c3b179af5830a782bbe622a79b2aa0e9a28d3"),
            DataFile("ve_pipeline_mnt_meijia-ml_22_embedded-premium_1-0-0.hdr",3632,"2b1b4516efecb372e9d2a19a1c87916094d7fe51596e04e0e1983f758707798e")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android hash прошёл; staged select/bet6 lherror84e02004 / LoadVoice80000004 отказал до активации. Premium не подменён Enhanced/Compact, WAV нет.",nativeName="Meijia-Ml",headerLocale="cmn-TW",operatingPoint="embedded-premium")
        ,Profile("tessa-high-1.0.2", "en-ZA", "Tessa", "Enhanced", "enz/tessa/embedded-high/1-0-2", listOf(
            DataFile("enz_tessa_embedded-high_1-0-2.dat",127760621,"df417b55490004c7b569ff0cc7eccfc4ba49702ff8a562933064eb71bb63df66"),
            DataFile("ve_pipeline_enz_tessa_22_embedded-high_1-0-2.hdr",3529,"2be39d6b6cf0ace3aa68a332c6b00241f914bcb4e038494ed8d9a607347726a0")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий системный Android-синтез/WAV, воспроизведение и сохранённый точный выбор Tessa1.0.2 проверены; не гарантия всех телефонов/читалок.",nativeName="Tessa",headerLocale="en-ZA",operatingPoint="embedded-high")
        ,Profile("amelie-high-1.1.1", "fr-CA", "Amelie", "Enhanced", "frc/amelie-ml/embedded-high/1-1-1", listOf(
            DataFile("frc_amelie-ml_embedded-high_1-1-1.dat",156017153,"c08e1231030288b6be653841f59d06571b73192b9fa102b5676b5f6d77ae2111"),
            DataFile("ve_pipeline_frc_amelie-ml_22_embedded-high_1-1-1.hdr",3689,"a45fb9f5e79a8fe5959c8c32b5353153bcea18ba973ef18f1aa431d59e2fec98")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_dctlkp8c102004 отказал до активации. WAV нет, другой французский голос не подставляется.",nativeName="Amelie-Ml",headerLocale="fr-CA",operatingPoint="embedded-high")
        ,Profile("meijia-premium-2.0.0", "zh-TW", "Meijia", "Premium", "mnt/meijia-ml/embedded-premium/2-0-0", listOf(
            DataFile("mnt_meijia-ml_embedded-premium_2-0-0.dat",56991480,"cd16f823c532b9f20417b9bda72e923ffba841dccbfbdef8eb4ceea126c9479f"),
            DataFile("ve_pipeline_mnt_meijia-ml_22_embedded-premium_2-0-0.hdr",3425,"8cf132e015c03d26d080e444fd97cf7f70cccbf67ff16569d6286de8f5c3bcd2")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_dctlkp8c102004 отказал до активации. Отдельный исходный Premium2.0.0, не select/bet6 отказ1.0.0; WAV нет.",nativeName="Meijia-Ml",headerLocale="cmn-TW",operatingPoint="embedded-premium")
        ,Profile("amelie-pro-2.0.1", "fr-CA", "Amelie", "Enhanced", "frc/amelie-ml/embedded-pro/2-0-1", listOf(
            DataFile("frc_amelie-ml_embedded-pro_2-0-1.dat",81500850,"f18882a59b8459c6c87601b4f865f3e8af47793a9cb562fe0c3f0da65c10bccc"),
            DataFile("ve_pipeline_frc_amelie-ml_22_embedded-pro_2-0-1.hdr",4184,"bb8f1c8c67d2c284826843c57955a804c8a5a71a8c84a279473040a7f3362ff9")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Исходный Enhanced embedded-pro2.0.1: Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_dctlkp8c102004 отказал до активации. Host metainfo audit ограничен; WAV/подмены нет.",nativeName="Amelie-Ml",headerLocale="fr-CA",operatingPoint="embedded-pro")
        ,Profile("ellen-high-2.0.2", "nl-BE", "Ellen", "Enhanced", "dub/ellen/embedded-high/2-0-2", listOf(
            DataFile("dub_ellen_embedded-high_2-0-2.dat",54871700,"938d4885401098522942f1a897cbc87fb4996144623d652fe9ffd4f083cc9528"),
            DataFile("ve_pipeline_dub_ellen_22_embedded-high_2-0-2.hdr",3607,"585be0a431bc792fa7a85c482054717a96157b7931a65888e143ae0c02b4c9ff")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез/WAV, воспроизведение и сохранённый выбор Ellen2.0.2 проверены; исходный Enhanced, не все телефоны/читалки.",nativeName="Ellen",headerLocale="nl-BE",operatingPoint="embedded-high")
        ,Profile("aude-high-1.0.0", "fr-BE", "Aude", "Enhanced", "frb/aude/embedded-high/1-0-0", listOf(
            DataFile("frb_aude_embedded-high_1-0-0.dat",204124306,"702935cddeef3e8cc4cadd7b7445488a4211698f270e0ad33c7cd38de008f58f"),
            DataFile("ve_pipeline_frb_aude_22_embedded-high_1-0-0.hdr",3674,"549e5f7a4a286f7c6b6ec128278dde5284b36ae3aaa6831718c165f39e4e05f1")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_initlingdb8bf03e89 / LoadVoice80000000 отказал до активации. WAV нет, другим французским голосом не заменяется.",nativeName="Aude",headerLocale="fr-BE",operatingPoint="embedded-high")
        ,Profile("francisca-high-1.0.1", "es-CL", "Francisca", "Enhanced", "spl/francisca/embedded-high/1-0-1", listOf(
            DataFile("spl_francisca_embedded-high_1-0-1.dat",34575872,"15d2ce2232300559e3c5355b11b0c59f06f19deec41d06f93cd786f98a897dde"),
            DataFile("ve_pipeline_spl_francisca_22_embedded-high_1-0-1.hdr",3632,"4bc3b7c35db7d0ec5e6a4f3059e5dc1d024d33cb028cdab23e622da6d33ca9c5")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, воспроизведение WAV и сохранённый выбор проверены; не все телефоны и читалки.",nativeName="Francisca",headerLocale="es-CL",operatingPoint="embedded-high")
        ,Profile("angelica-high-2.0.0", "es-MX", "Angelica", "Enhanced", "spm/angelica/embedded-high/2-0-0", listOf(
            DataFile("spm_angelica_embedded-high_2-0-0.dat",51167242,"74b3991c96d85fac496f2d84cb055cd2a22a4aec5272bd52215f6aa2488be23d"),
            DataFile("ve_pipeline_spm_angelica_22_embedded-high_2-0-0.hdr",3649,"1152496901d685b21f1aa2dec8923897c04ad11430aaaa4842a40957721bf2cb")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, воспроизведение WAV и сохранённый выбор проверены; не все телефоны и читалки.",nativeName="Angelica",headerLocale="es-MX",operatingPoint="embedded-high")
        ,Profile("isha-pro-5.0.0", "en-IN", "Isha", "Enhanced", "eni/isha-ml/embedded-pro/5-0-0", listOf(
            DataFile("eni_isha-ml_embedded-pro_5-0-0.dat",128449007,"7aa0f2785debb181f80dcf29bd1fd1c8948b64d79481bf27c845833584b562fe"),
            DataFile("ve_pipeline_eni_isha-ml_22_embedded-pro_5-0-0.hdr",3670,"24165c591c89b3af9ce45ce7f28aa3f291949f3d79c142035e9974f9e7a5684b")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_dctlkp8c102004 / LoadVoice80000004 отказал до активации. WAV нет, другим английским голосом не заменяется.",nativeName="Isha-Ml",headerLocale="en-IN",operatingPoint="embedded-pro")
        ,Profile("veena-high-3.0.0", "en-IN", "Veena", "Enhanced", "eni/veena/embedded-high/3-0-0", listOf(
            DataFile("eni_veena_embedded-high_3-0-0.dat",60625743,"70b6065792278072de135ec582d2664984d7c57b8f4b47c5a41d816cb39daca5"),
            DataFile("ve_pipeline_eni_veena_22_embedded-high_3-0-0.hdr",3639,"aa6037df4908d4e8006b77d1b77680b94a43beac5741830532186adbaaea82c8")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_dctlkp8c102004 / LoadVoice80000004 отказал до активации. WAV нет, другим английским голосом не заменяется.",nativeName="Veena",headerLocale="en-IN",operatingPoint="embedded-high")
        ,Profile("jaya-high-1.1.1", "bho-IN", "Jaya", "Enhanced", "bhi/jaya/embedded-high/1-1-1", listOf(
            DataFile("bhi_jaya_embedded-high_1-1-1.dat",114673274,"9ba1c644cd4d5b01698a1ef07ea317762ea20e17123a453f56984ca85b46a8ea"),
            DataFile("ve_pipeline_bhi_jaya_22_embedded-high_1-1-1.hdr",3606,"fed0f08f3b8a96eeea6d52fad9175e3776bace4172aab1734528bd83120e651e")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, WAV playback и сохранённый выбор проверены; один явный Bhojpuri/English маршрут, не все телефоны и читалки.",nativeName="Jaya",headerLocale="bho-IN",operatingPoint="embedded-high")
        ,Profile("sangeeta-high-2.0.0", "en-IN", "Sangeeta", "Enhanced", "eni/sangeeta/embedded-high/2-0-0", listOf(
            DataFile("eni_sangeeta_embedded-high_2-0-0.dat",191352274,"a8ee82f46f576e856161daf8dfb47a409d66c5270a59b70c5ab1587c224f6ecd"),
            DataFile("ve_pipeline_eni_sangeeta_22_embedded-high_2-0-0.hdr",3617,"520da5b61b1a80f4ac35b9d687bc12f59c59aee0c7b19eeac316b548eff8a115")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Полный Android ZIP/DAT/HDR hash прошёл; staged frontend fe/fe_dctlkp8c102004 / LoadVoice80000004 отказал до активации. WAV нет, другим английским голосом не заменяется.",nativeName="Sangeeta",headerLocale="en-IN",operatingPoint="embedded-high")
        ,Profile("paya-high-1.0.3", "bn-IN", "Paya", "Enhanced", "bei/paya/embedded-high/1-0-3", listOf(
            DataFile("bei_paya_embedded-high_1-0-3.dat",181974819,"3f100f5f8450e046e83f36314b4eb47ddbe25d54a27fdaeeb89aa2e1f75e77ac"),
            DataFile("ve_pipeline_bei_paya_22_embedded-high_1-0-3.hdr",3605,"18f4e710d2ea7f396695c3f3eb1da20941e7f180fed6a4478d1c0f086c317bc0")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, WAV playback и сохранённый выбор проверены; один явный Bengali/English маршрут, не все телефоны и читалки.",nativeName="Paya",headerLocale="bn-IN",operatingPoint="embedded-high")
        ,Profile("ananya-high-1.0.1", "mr-IN", "Ananya", "Enhanced", "mai/ananya/embedded-high/1-0-1", listOf(
            DataFile("mai_ananya_embedded-high_1-0-1.dat",190859121,"9bf5e0c512d196adb564a5892bb1109ee6e349d5f8093a4cc69338bd9dac4ff6"),
            DataFile("ve_pipeline_mai_ananya_22_embedded-high_1-0-1.hdr",3483,"48fb537c44727b4d3fffc0c4c69e323be08bf1e608f20de3d5e6736c5d7617b4")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, WAV playback и сохранённый выбор проверены; не все телефоны и читалки.",nativeName="Ananya",headerLocale="mr-IN",operatingPoint="embedded-high")
        ,Profile("alpana-high-1.1.2", "kn-IN", "Alpana", "Enhanced", "kai/alpana/embedded-high/1-1-2", listOf(
            DataFile("kai_alpana_embedded-high_1-1-2.dat",170572091,"01e50e78cea91d11dd2b1a84fb2d1ee0a2b9c2e51007b8f27f43c398e18f3771"),
            DataFile("ve_pipeline_kai_alpana_22_embedded-high_1-1-2.hdr",3601,"f995aec6a39be2f8320fc9be5d64f47ddf90b9b2999935e126ecb03e59fccdd8")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, WAV playback и сохранённый выбор проверены; один явный Kannada/English маршрут, не все телефоны и читалки.",nativeName="Alpana",headerLocale="kn-IN",operatingPoint="embedded-high")
        ,Profile("vani-high-2.0.0", "ta-IN", "Vani", "Enhanced", "tai/vani/embedded-high/2-0-0", listOf(
            DataFile("tai_vani_embedded-high_2-0-0.dat",181981247,"31c26c918df48049a5c2fa0badd1fab55c515e22613ed4a21d7d858e502cde5c"),
            DataFile("ve_pipeline_tai_vani_22_embedded-high_2-0-0.hdr",3586,"5d66dfb8bd6b01f1c55413ee05e34ad4930720fef6c50b34e39fc009f4bb7ea4")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, WAV playback и сохранённый выбор123 проверены; не все телефоны и читалки.",nativeName="Vani",headerLocale="ta-IN",operatingPoint="embedded-high")
        ,Profile("geeta-high-2.0.0", "te-IN", "Geeta", "Enhanced", "tei/geeta/embedded-high/2-0-0", listOf(
            DataFile("tei_geeta_embedded-high_2-0-0.dat",166457813,"a7c97d466825ce762438584828bb53d24472a1dde5d53701423af7cd6b0c4ea7"),
            DataFile("ve_pipeline_tei_geeta_22_embedded-high_2-0-0.hdr",3593,"2a58579b1118c9dc3443df46d13fd0abea983733b63f1a09fed31695140fea10")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, WAV playback и сохранённый выбор123 проверены; не все телефоны и читалки.",nativeName="Geeta",headerLocale="te-IN",operatingPoint="embedded-high")
        ,Profile("lulu-high-1.0.1", "wuu-CN", "Lulu", "Enhanced", "shc/lulu-ml/embedded-high/1-0-1", listOf(
            DataFile("shc_lulu-ml_embedded-high_1-0-1.dat",46255178,"62e101589481896482807119a0dc6923866ed0b5b2aa7da550a9075dab45f724"),
            DataFile("ve_pipeline_shc_lulu-ml_22_embedded-high_1-0-1.hdr",3550,"e77303fb24fbab0e3b220d518ed69d42f2d63e29f3d3fdf21716fe694d510647")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий точный системный Android-синтез, воспроизведение WAV и сохранённый выбор проверены; не все телефоны и читалки.",nativeName="Lulu-Ml",headerLocale="sh-CN",operatingPoint="embedded-high")
        ,Profile("dongmei-high-1.0.1", "zh-CN-u-sd-cnln", "Dongmei", "Enhanced", "doc/dongmei-ml/embedded-pro/1-0-1", listOf(
            DataFile("doc_dongmei-ml_embedded-pro_1-0-1.dat",16968438,"84c7677f2234817af95410c1740363e1667a6a103f0a908dd2898783c6e10432"),
            DataFile("ve_pipeline_doc_dongmei-ml_22_embedded-pro_1-0-1.hdr",3523,"c3e112be880e607fca18fc05e12e9496a1fc14693f454b730fefd123d03aefc1")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий exact-profile системный Android-синтез, WAV/playback и сохранённый выбор проверены на API37/code130; не все телефоны.",nativeName="Dongmei-Ml",headerLocale="db-CN",operatingPoint="embedded-pro")
        ,Profile("dariush-high-1.0.4", "fa-IR", "Dariush", "Enhanced", "fai/dariush/embedded-high/1-0-4", listOf(
            DataFile("fai_dariush_embedded-high_1-0-4.dat",173005291,"3edd8b78d657a6dd94d6ae1d64d3355b6c80f4e84263eef3ff1c02f85e49e8c8"),
            DataFile("ve_pipeline_fai_dariush_22_embedded-high_1-0-4.hdr",3642,"3485486367df4d1f30327500c2340c5e9d3dbc4211a1539e724d2e356dbbdf6e")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий exact-profile fa-IR системный WAV/playback и сохранённый выбор проверены на API37/code130; не все телефоны.",nativeName="Dariush",headerLocale="fa-IR",operatingPoint="embedded-high")
        ,Profile("haohao-high-1.0.0", "zh-CN-u-sd-cnsn", "Haohao", "Enhanced", "sxc/haohao-ml/embedded-pro/1-0-0", listOf(
            DataFile("sxc_haohao-ml_embedded-pro_1-0-0.dat",16547775,"1bab233b22e47c4941c81b1da8d2b1c0f3ee95e17c7914f75d85901a2fb4fd1d"),
            DataFile("ve_pipeline_sxc_haohao-ml_22_embedded-pro_1-0-0.hdr",3516,"4e6002ab296b129a2a9abcdfd92110bda91eb02a2c660d6771d77b27fb3e6b63")
        ), compatibility=Compatibility.VERIFIED,
            limitation="Короткий exact-profile системный Android-синтез после исправления headerLocale, WAV/playback и сохранённый выбор проверены на API37/code130.",nativeName="Haohao-Ml",headerLocale="sx-CN",operatingPoint="embedded-pro")
        ,Profile("fangfang-premium-2.0.0", "zh-CN-u-sd-cnsc", "Fangfang", "Premium", "sic/fangfang-ml/embedded-premium/2-0-0", listOf(
            DataFile("sic_fangfang-ml_embedded-premium_2-0-0.dat",55737919,"11bc65b0d049cf5cc3027e6446de97fc5974f326917dda36796c4135c5e6afa9"),
            DataFile("ve_pipeline_sic_fangfang-ml_22_embedded-premium_2-0-0.hdr",3486,"3e4102985216b5fe0dbf6a8d8004de430f4d8a55ed97c343407693f1de0e3aa7")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Архив/DAT/HDR проверены; текущий frontend fe/fe_dctlkp8c102004, LoadVoice80000004 отказал активации; WAV нет, подмены нет.",nativeName="Fangfang-Ml",headerLocale="sz-CN",operatingPoint="embedded-premium"),
        Profile("sara-high-3.0.0", "da-DK", "Sara", "Enhanced", "dad/sara/embedded-high/3-0-0", listOf(
            DataFile("dad_sara_embedded-high_3-0-0.dat",43891518,"08fabb140f277192aa801d50e06d18cc3feedc149f387fc9d8fdff09d24f9be3"),
            DataFile("ve_pipeline_dad_sara_22_embedded-high_3-0-0.hdr",3939,"fdf8578cc10017d041c06e97abb509a0ee0f600b3e343f3f310eb1f2c4d045c0")
        ), compatibility=Compatibility.BLOCKED, limitation="Пакет и HDR/DAT проверены; текущий native backend отказал активации: fe/fe_dctlkp8c102004 / LoadVoice80000004. Системного WAV нет; повтор без исправления backend не предлагается.",nativeName="Sara",headerLocale="da-DK",operatingPoint="embedded-high"),
        Profile("satu-high-2.0.1", "fi-FI", "Satu", "Enhanced", "fif/satu/embedded-high/2-0-1", listOf(
            DataFile("fif_satu_embedded-high_2-0-1.dat",49926297,"04715864b20f3c14f91d39643ecc3bc2d8dc70f0cd01aded7857a6eb897eceaf"),
            DataFile("ve_pipeline_fif_satu_22_embedded-high_2-0-1.hdr",3590,"54d9e0a0201e52d84f301de423af6b51e8ee251fec8e6fbd19dfb5a345a1e747")
        ), compatibility=Compatibility.VERIFIED, limitation="Короткий exact-profile системный Android-синтез, WAV playback и сохранённый выбор проверены на API37/private ADB. Это не гарантия всех телефонов или читалок.",nativeName="Satu",headerLocale="fi-FI",operatingPoint="embedded-high")
        ,Profile("paola-high-3.0.0", "it-IT", "Paola", "Enhanced", "iti/paola/embedded-high/3-0-0", listOf(
            DataFile("iti_paola_embedded-high_3-0-0.dat",58019227,"7e04a221ac8d14e7d50a0bc0f3618663685b6f59ebd5416eabfa2f7279cf93e3"),
            DataFile("ve_pipeline_iti_paola_22_embedded-high_3-0-0.hdr",3830,"6ed2fda1d7d2aacebe37613702b6f1ab00319b335f84ff0a32c4d3da34dd5c89")
        ), compatibility=Compatibility.BLOCKED, limitation="Code131: полный ZIP/DAT/HDR проверен; текущий backend отказал fe/fe_dctlkp8c102004 / LoadVoice80000004 до активации. Системного WAV нет.",nativeName="Paola",headerLocale="it-IT",operatingPoint="embedded-high")
        ,Profile("matilda-high-1.0.0", "en-AU", "Matilda", "Enhanced", "ena/matilda/embedded-high/1-0-0", listOf(
            DataFile("ena_matilda_embedded-high_1-0-0.dat",103252981,"0da1998fe586565c38c567802f064beae5ccd0674709771eb0b072a57f08bd11"),
            DataFile("ve_pipeline_ena_matilda_22_embedded-high_1-0-0.hdr",3533,"5e4696cfc5304835083a55131e72599e995ffe9770143aeb5cfd2a9eec4018c6")
        ), compatibility=Compatibility.BLOCKED, limitation="Code131: полный ZIP/DAT/HDR проверен; текущий backend отказал fe/fe_dctlkp8c102004 / LoadVoice80000004 до активации. Системного WAV нет.",nativeName="Matilda",headerLocale="en-AU",operatingPoint="embedded-high")
        ,Profile("rishi-high-2.0.1", "en-IN", "Rishi", "Enhanced", "eni/rishi-ml/embedded-high/2-0-1", listOf(
            DataFile("eni_rishi-ml_embedded-high_2-0-1.dat",277814294,"df86c18b64cb41829ab158df0fd81d73d660bae5d66c14f54abc5f83d47721a0"),
            DataFile("ve_pipeline_eni_rishi-ml_22_embedded-high_2-0-1.hdr",3645,"1485732eda107e4f87464ec8134b082942def0b41a0a1ddf054aa92bc9c12662")
        ), compatibility=Compatibility.BLOCKED,
            limitation="Исходный Enhanced CompatibilityVersion1/VOP2.0.1: ZIP/DAT/HDR и ресурсный допуск проверены; текущий native backend отказал активации: fe/fe_dctlkp8c102004 / LoadVoice80000004. Системного WAV нет; это blocker профиля, не всего en-IN.",nativeName="Rishi-Ml",headerLocale="en-IN",operatingPoint="embedded-high")
        ,Profile("joana-high-4.0.0", "pt-PT", "Joana", "Enhanced", "ptp/joana/embedded-high/4-0-0", listOf(
            DataFile("ptp_joana_embedded-high_4-0-0.dat",140209043,"2ab340dd798a1e48247ee2583867588b2c1927f5ff2ceac1c5e5ce77aee375f7"),
            DataFile("ve_pipeline_ptp_joana_22_embedded-high_4-0-0.hdr",3602,"90e83e6816603cce3771d909b3149f29fb550bd9d7db2ce46ffe06359aae6aed")), Compatibility.BLOCKED,
            limitation="Joana Enhanced2.0.0/VOP4.0.0: архив, DAT и HDR прошли TLS/SHA/безопасную распаковку; текущий backend не активировал профиль до WAV.",nativeName="Joana",headerLocale="pt-PT",operatingPoint="embedded-high")
        ,Profile("anna-high-1.2.0", "de-DE", "Anna", "Enhanced", "ged/anna-ml/embedded-high/1-2-0", listOf(
            DataFile("ged_anna-ml_embedded-high_1-2-0.dat",320368383,"21437559cd59e4368e4d62eaf0dcbec0dc7889ee18baf40c428c54d5bcbba89f"),
            DataFile("ve_pipeline_ged_anna-ml_22_embedded-high_1-2-0.hdr",4112,"0d233a7d78475988b705946a5fa5a152060fbcc220f70cd5e8621a9ba61f1ec5")), Compatibility.VERIFIED,
            limitation="Anna Enhanced3.0.0/VOP1.2.0: exact own-service WAV6,969с, playback и persisted choice100/100/80 подтверждены на API37; телефоны и все устройства не подтверждены.",nativeName="Anna-Ml",headerLocale="de-DE",operatingPoint="embedded-high")
        ,Profile("neel-high-1.0.4", "hi-IN", "Neel", "Enhanced", "hii/neel-ml/embedded-high/1-0-4", listOf(
            DataFile("hii_neel-ml_embedded-high_1-0-4.dat",296277731,"06f7b20e9ce342fa2e5d4d91ac83e0cf064efb74be4fa178c1877ef86ade283b"),
            DataFile("ve_pipeline_hii_neel-ml_22_embedded-high_1-0-4.hdr",3621,"d7cc8a47ef99981d1bb42fc24c9f6d54842ef4dfe380bb395eab6876f0c5c02e")), Compatibility.VERIFIED,
            limitation="Neel Enhanced1.0.4/VOP1.0.4: exact own-service WAV6,815с, playback и persisted choice100/100/80 подтверждены на API37; телефоны и все устройства не подтверждены.",nativeName="Neel-Ml",headerLocale="hi-IN",operatingPoint="embedded-high")
        ,Profile("kiyara-high-1.0.4", "hi-IN", "Kiyara", "Enhanced", "hii/kiyara-ml/embedded-pro/3-0-0", listOf(
            DataFile("hii_kiyara-ml_embedded-pro_3-0-0.dat",111113044,"8ec9452594eb0f6d3d2e3abc9ba19bfa7f69b5dc24a31f6c3afa908659df37fc"),
            DataFile("ve_pipeline_hii_kiyara-ml_22_embedded-pro_3-0-0.hdr",4092,"97b966ecd160ad156b3739264926af99170a4605c0cffd2b59c9a9287153053a")), Compatibility.BLOCKED,
            limitation="Kiyara Enhanced1.0.4/VOP3.0.0: архив/DAT/HDR прошли TLS/SHA/безопасную распаковку; текущий backend не активировал профиль до WAV.",nativeName="Kiyara-Ml",headerLocale="hi-IN",operatingPoint="embedded-pro")
        ,Profile("allison-high-2.0.0", "en-US", "Allison", "Enhanced", "enu/allison/embedded-high/2-0-0", listOf(
            DataFile("enu_allison_embedded-high_2-0-0.dat",42665408,"8fda0b20848a7a22ee2d3103cf77da1639b2729f4fbcaf92a134c9c4ad6d0676"),
            DataFile("ve_pipeline_enu_allison_22_embedded-high_2-0-0.hdr",3601,"ddfb4bb5858267cecc143752414916275771375f1a0959d0e36e368674e69571")), Compatibility.VERIFIED,
            limitation="Allison Enhanced2.0.0: exact own-service WAV6,555с, playback и persisted choice100/100/80 подтверждены на API37; телефоны и все устройства не подтверждены.",nativeName="Allison",headerLocale="en-US",operatingPoint="embedded-high")
        ,Profile("aasing-high-1.0.0", "zh-HK", "Aasing", "Enhanced", "cah/aasing-ml/embedded-pro/1-0-0", listOf(
            DataFile("cah_aasing-ml_embedded-pro_1-0-0.dat",14887571,"b54eb42b14c0d3f7ee33c60a68f44a7132f9749cccaedcba28be5651f636f46c"),
            DataFile("ve_pipeline_cah_aasing-ml_22_embedded-pro_1-0-0.hdr",3590,"fa219ad3394677a73e7487bd3ff8f9dcdbb9f9e99f51242986f193932878ddc9")), Compatibility.BLOCKED_METADATA,
            limitation="Этот отдельный Vocalizer-путь не имеет завершённого Android runtime/mapping. Системный WAV8,382с/playback и сохранённый выбор подтверждены только для отдельного maui-aasing-high-1.0.0; backend не подменяется.",nativeName="Aasing-Ml",headerLocale="zh-HK",operatingPoint="embedded-pro")
    )
    // Append candidates without changing existing saved/default voice choices.
    @Volatile private var eloquenceResearch: List<Profile> = emptyList()
    @Volatile private var simoneResearch: List<Profile> = emptyList()
    @Volatile private var mauiResearch: List<Profile> = emptyList()
    val all get() = verified + experimentalCandidates + extensions + eloquenceResearch + simoneResearch + mauiResearch
    /** Keep the inventory available to existing exact-profile trials, but ship
     * only Android-confirmed paths in the unified private candidate's picker.
     * A legacy Vocalizer refusal must not hide a working Maui profile. */
    internal fun confirmedCatalog(profiles: List<Profile>): List<Profile> = profiles.filter {
        it.compatibility==Compatibility.VERIFIED || it.compatibility==Compatibility.EXPERIMENTAL
    }
    // Keep every exact Android-confirmed profile in the private picker,
    // including the legacy Yuri VOP 2.0.1 result recorded in the catalog.
    // confirmedCatalog and existing language defaults remain unchanged.
    val catalog get() = all.let { profiles ->
        if(BuildConfig.PRIVATE_RESEARCH && !BuildConfig.DEBUG) confirmedCatalog(profiles) else profiles
    }
    internal fun enableEloquenceResearch(profiles: List<Profile>) {
        val expected=setOf("eloquence-reed-enu-6.1","eloquence-ita-6.1","eloquence-frc-6.1","eloquence-chs-6.1","eloquence-cht-6.1")+
            if(BuildConfig.OPENEVV_RESEARCH) setOf("openevv-enu-source-d3bd41d","openevv-frfr-source-d3bd41d") else emptySet()
        require(profiles.map { it.id }.toSet()==expected &&
            profiles.size==expected.size && profiles.all { it.backend==Backend.ELOQUENCE_RESEARCH })
        eloquenceResearch=profiles // concrete private candidates; no plugin registry
    }
    internal fun enableSiriResearch(profiles:List<Profile>) {
        val xander=if(BuildConfig.MAUI_RESEARCH) mapOf("siri-xander-neural-1045" to "en-ZA") else emptyMap()
        require(profiles.size==20+xander.size && profiles.all { it.backend==Backend.SIRI_RESEARCH } &&
            profiles.associate { it.id to it.locale }==mapOf("siri-simone-neural-1276" to "en-US",
                "siri-yelena-neural-1125" to "ru-RU","siri-yelena-source-1125" to "ru-RU","siri-simone-natural-5029" to "en-US","siri-aaron-natural-5030" to "en-US",
                "siri-aleksei-source-1112" to "ru-RU",
                "siri-tara-neuralax-1029" to "en-IN","siri-tara-hi-neuralax-1029" to "hi-IN",
                "siri-tara-gu-neuralax-1029" to "gu-IN","siri-tara-mr-neuralax-1029" to "mr-IN",
                "siri-tara-pa-neuralax-1029" to "pa-IN","siri-tara-bn-neuralax-1029" to "bn-IN",
                "siri-tara-or-neuralax-1029" to "or-IN","siri-aman-neuralax-1027" to "en-IN",
                "siri-marie-neural-1076" to "fr-FR","siri-helena-neural-1068" to "de-DE","siri-luisa-neural-1011" to "es-ES","siri-francesca-neural-1061" to "it-IT","siri-oren-neural-1033" to "ja-JP","siri-minji-neural-1039" to "ko-KR")+xander)
        simoneResearch=profiles // concrete private profiles, not a plugin registry
    }
    internal fun enableMauiResearch(profiles: List<Profile>) {
        require(profiles.map { it.id }.distinct().size==profiles.size && profiles.all { it.backend==Backend.MAUI_RESEARCH } &&
            profiles.associate { it.id to it.locale }==mapOf(
                "maui-emma-premium-legacy-3.0.0" to "it-IT",
                "maui-kiyara-premium-legacy-1.0.0" to "hi-IN",
                "maui-isha-premium-legacy-1.0.0" to "en-IN",
                "maui-yuna-premium-4.0.0" to "ko-KR",
                "maui-matilda-premium-legacy-1.0.0" to "en-AU",
                "maui-sara-high-3.0.0" to "da-DK","maui-rishi-high-2.0.1" to "en-IN",
                "maui-karen-high-3.0.0" to "en-AU","maui-karen-high-2.0.0" to "en-AU","maui-karen-premium-legacy-1.0.0" to "en-AU","maui-tina-high-1.1.2" to "sl-SI",
                "maui-tingting-high-2.1.1" to "zh-CN","maui-lana-high-2.0.0" to "hr-HR",
                "maui-aurelie-high-3.0.0" to "fr-FR","maui-aude-high-1.0.0" to "fr-BE",
                "maui-meijia-premium-2.0.0" to "zh-TW","maui-amelie-pro-2.0.1" to "fr-CA",
                "maui-luca-high-3.0.0" to "it-IT","maui-fangfang-premium-2.0.0" to "zh-CN-u-sd-cnsc",
                "maui-yuna-high-7.1.0" to "ko-KR","maui-thomas-high-3.0.0" to "fr-FR","maui-audrey-high-2.2.0" to "fr-FR",
                "maui-yuri-high-2.0.0" to "ru-RU","maui-yuri-high-legacy-2.0.0" to "ru-RU","maui-monica-high-3.0.0" to "es-ES",
                "maui-aasing-high-1.0.0" to "zh-HK","maui-binbin-high-2.0.1" to "zh-CN",
                "maui-bobo-high-1.1.0" to "zh-CN","maui-catarina-high-2.0.0" to "pt-PT",
                "maui-chantal-high-2.1.0" to "fr-CA","maui-claire-high-2.0.0" to "nl-NL",
                "maui-daniel-high-2.0.0" to "en-GB","maui-emma-high-5.0.0" to "it-IT","maui-emma-high-2.0.1" to "it-IT",
                "maui-evan-high-1.0.1" to "en-US",
                "maui-federica-high-3.0.0" to "it-IT","maui-federica-premium-2.0.0" to "it-IT",
                "maui-felipe-high-1.0.0" to "pt-BR","maui-fernanda-high-2.0.0" to "pt-BR",
                "maui-fung-premium-2.0.0" to "zh-HK","maui-han-premium-1.0.0" to "zh-CN",
                "maui-han-high-2.0.0" to "zh-CN","maui-isabela-high-1.0.1" to "es-AR",
                "maui-jina-premium-1.0.0" to "ko-KR","maui-jina-high-3.0.1" to "ko-KR","maui-jina-high-4.0.1" to "ko-KR","maui-joelle-high-1.0.0" to "en-US","maui-juan-high-3.0.0" to "es-MX","maui-juan-high-2.0.0" to "es-MX",
                "maui-kate-high-2.0.0" to "en-GB","maui-lee-high-legacy-2.0.0" to "en-AU","maui-lee-high-2.0.0" to "en-AU","maui-lili-high-3.0.1" to "zh-CN","maui-lilian-high-4.0.2" to "zh-CN","maui-lisheng-high-1.0.1" to "zh-CN","maui-maged-high-4.0.1" to "ar-001","maui-maged-high-4.0.0" to "ar-001","maui-malcolm-high-2.0.0" to "en-GB","maui-mariam-high-1.0.0" to "ar-001","maui-mariam-high-1.1.0" to "ar-001","maui-marisol-high-3.1.1" to "es-ES","maui-marisol-high-4.0.0" to "es-ES","maui-minsu-high-1.0.0" to "ko-KR",
                "maui-montserrat-high-2.0.1" to "ca-ES","maui-narisa-high-1.1.0" to "th-TH","maui-nathan-high-2.0.0" to "en-US","maui-nathan-high-1.0.0" to "en-US",
                "maui-nicolas-high-2.0.0" to "fr-CA","maui-noelle-high-1.0.0" to "en-US","maui-nora-high-4.0.0" to "nb-NO",
                "maui-paulina-high-2.0.0" to "es-MX","maui-matilda-high-2.0.0" to "en-AU","maui-petra-premium-2.0.0" to "de-DE","maui-petra-high-3.1.0" to "de-DE","maui-serena-premium-1.0.0" to "en-GB","maui-serena-high-4.0.0" to "en-GB","maui-shanshan-high-1.0.0" to "zh-CN","maui-shasha-high-2.0.0" to "zh-CN","maui-soledad-high-2.0.0" to "es-CO","maui-ava-premium-1.0.0" to "en-US","maui-ava-high-6.0.0" to "en-US","maui-stephanie-high-1.0.0" to "en-GB","maui-susan-high-2.0.0" to "en-US","maui-taotao-high-1.0.0" to "zh-CN","maui-tarik-high-2.1.0" to "ar-001","maui-tiantian-high-1.0.0" to "zh-CN","maui-tom-high-3.0.1" to "en-US","maui-viktor-high-2.0.0" to "de-DE","maui-wing-premium-1.0.0" to "zh-HK","maui-ximena-high-1.0.0" to "es-CO","maui-yannick-high-2.0.0" to "de-DE","maui-yelda-high-2.0.2" to "tr-TR","maui-yue-premium-2.1.0" to "zh-CN","maui-yun-premium-1.0.0" to "zh-CN","maui-zoe-premium-2.0.0" to "en-US","maui-zoe-high-3.0.0" to "en-US","maui-nuri-high-1.0.0" to "ko-KR","maui-oskar-high-1.0.0" to "sv-SE","maui-oskar-high-2.0.0" to "sv-SE","maui-otoya-high-1.0.0" to "ja-JP","maui-klara-high-2.0.0" to "sv-SE","maui-krzysztof-high-2.0.0" to "pl-PL","maui-lanlan-high-1.0.1" to "zh-CN","maui-zosia-high-2.0.1" to "pl-PL","maui-zuzana-premium-1.0.1" to "cs-CZ","maui-zuzana-high-1.0.2" to "cs-CZ","maui-alice-high-4.0.1" to "it-IT","maui-paola-high-3.0.0" to "it-IT","maui-matilda-high-1.0.0" to "en-AU","maui-isha-pro-5.0.0" to "en-IN","maui-veena-high-3.0.0" to "en-IN","maui-sangeeta-high-2.0.0" to "en-IN","maui-joana-high-4.0.0" to "pt-PT","maui-fernanda-high-legacy-1.0.0" to "pt-BR","maui-isha-high-legacy-2.0.0" to "en-IN","maui-sara-high-legacy-3.0.0" to "da-DK","maui-kiyara-high-legacy-1.0.4" to "hi-IN","maui-kiyara-high-1.0.4" to "hi-IN","maui-cem-high-4.0.1" to "tr-TR","maui-alva-high-3.0.1" to "sv-SE","maui-amelie-high-1.1.1" to "fr-CA","maui-meijia-high-1.0.0" to "zh-TW","maui-meijia-premium-1.0.0" to "zh-TW","maui-sinji-high-1.0.1" to "zh-HK","maui-audrey-premium-3.1.0" to "fr-FR","maui-audrey-premium-legacy-3.1.0" to "fr-FR","maui-amelie-premium-legacy-1.0.0" to "fr-CA","maui-karen-premium-1.0.0" to "en-AU","maui-lee-premium-1.0.0" to "en-AU","maui-emma-premium-5.0.1" to "it-IT","maui-marisol-premium-2.0.1" to "es-ES","maui-anna-premium-1.0.0" to "de-DE","maui-lilian-premium-3.0.0" to "zh-CN","maui-lili-premium-1.0.0" to "zh-CN","maui-sinji-premium-1.1.0" to "zh-HK","maui-kiyara-premium-1.0.1" to "hi-IN","maui-isha-premium-2.0.0" to "en-IN","maui-maged-premium-1.0.0" to "ar-001","maui-maged-premium-legacy-1.0.0" to "ar-001","maui-alva-premium-1.0.0" to "sv-SE","maui-matilda-premium-1.0.0" to "en-AU","maui-ewa-premium-1.0.0" to "pl-PL","maui-mariska-premium-1.0.0" to "hu-HU","maui-malcolm-premium-1.0.0" to "en-GB","maui-magnus-high-4.0.0" to "da-DK","maui-henrik-high-3.0.0" to "nb-NO","maui-fangfang-premium-1.0.1" to "zh-CN-u-sd-cnsc","maui-lilian-premium-1.2.2" to "zh-CN","maui-sinji-premium-2.0.1" to "zh-HK","maui-rishi-high-3.0.0" to "en-IN","maui-nora-high-2.1.0" to "nb-NO","maui-joana-high-3.0.0" to "pt-PT"))
        mauiResearch=profiles // fixed existing packages, no plugin registry
    }

    /** The framework's language/country fields omit a Voice's Unicode region
     * extension. Restore it only from an explicitly named, matching profile;
     * never guess Scotland or substitute the generic British voice. */
    fun apiLocale(tag: String): String = Locale.forLanguageTag(tag).stripExtensions().toLanguageTag()
    fun requestLocale(apiTag: String, voiceId: String?, explicitCountry: Boolean=true,
                      preferredRegions: Map<String,String> = emptyMap()): String {
        if(voiceId==null) return if(explicitCountry) apiTag
            else preferredRegions[CatalogLanguages.base(apiTag)] ?: apiTag
        val profile=all.singleOrNull { it.id==voiceId } ?: error("Неизвестный голос; подмены нет")
        require(if(explicitCountry) apiLocale(profile.locale)==apiTag
            else CatalogLanguages.base(profile.locale)==CatalogLanguages.base(apiTag)) {
            "Голос не соответствует языку запроса"
        }
        return profile.locale // Named profile always wins over a language-level preference.
    }

    /** Disambiguate actual same-name/quality versions, without adding visual
     * noise to every voice or silently changing a previously saved profile. */
    /** Version of the actual package, not the catalog/profile identity suffix.
     * Legacy and current profiles can share an identity suffix while pointing
     * at different package revisions (for example Maui Audrey 2-0-2 vs 2-1-2).
     */
    fun packageVersion(profile: Profile): String = profile.packageKey.substringAfterLast('/')
        .takeIf { it.isNotBlank() && it != profile.packageKey }
        ?.replace('-', '.')
        ?: profile.id.substringAfterLast('-')

    /** Exact version token used by the remote package manifest.  Manifest
     * versions are transport identifiers (for example `tara-1029` or
     * `eci-enu-6.1`), whereas packageVersion() is the dotted human-facing
     * value used by the UI and WAV metadata. */
    fun manifestPackageVersion(profile: Profile): String = profile.packageKey
        .takeIf { it.isNotBlank() }
        ?: profile.id.substringAfterLast('-')

    fun versionQualifier(profile: Profile): String =
        if(all.count { it.locale==profile.locale && it.name==profile.name && it.quality==profile.quality }>1)
            ", версия ${packageVersion(profile)}" else ""
    fun actionName(profile: Profile) = "${profile.name} ${profile.quality}${versionQualifier(profile)}"
    fun displayName(profile: Profile) = "${profile.name} · ${profile.quality}${versionQualifier(profile)}"
}
