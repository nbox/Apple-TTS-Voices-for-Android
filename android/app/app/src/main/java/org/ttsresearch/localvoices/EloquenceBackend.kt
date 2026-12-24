package org.ttsresearch.localvoices

import android.content.Context
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/** Concrete pinned ECI candidates. No generic backend/plugin layer.
 * The proprietary engine/data are absent unless a private debug build opts in.
 * Native ECI is 11025 Hz; explicit 2x PCM interpolation preserves the existing
 * service/WAV contract of 22050 Hz without claiming improved voice quality.
 */
class EloquenceBackend(private val context: Context) {
    class TextRefused(message:String,cause:Throwable?=null):IllegalArgumentException(message,cause)
    private val handles=mutableMapOf<String,Long>()
    @Synchronized fun synthesize(profile: Profile,text: String,parameters: SpeechParameters,
                                canceled: ()->Boolean,sink: (ByteArray)->Boolean): Long {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.ELOQUENCE_RESEARCH) { "Eloquence отсутствует в этой сборке" }
        require(PROFILES.any { it.id==profile.id } && profile.backend==Backend.ELOQUENCE_RESEARCH)
        val isOpenEvv=profile.id==OPENEVV.id || profile.id==OPENEVV_FRENCH.id
        val dialect=when(profile.id) {
            OPENEVV.id -> 0x10000
            OPENEVV_FRENCH.id -> 0x30000
            PROFILE.id -> 0x10000
            ITALIAN.id -> 0x50000
            FRENCH_CANADIAN.id -> 0x30001
            MANDARIN.id -> 0x60000
            TAIWAN.id -> 0x60001
            else -> error("No pinned ECI dialect for this profile")
        }
        val limit=if(isOpenEvv) 500 else 2000
        if(text.isBlank() || text.length>limit || '\u0000' in text || '`' in text)
            throw TextRefused("ECI trial: до${limit}символов, без native-команд")
        // Exact dialect encoding from the pinned independent Android source.
        // Strict REPORT prevents silently replacing unsupported characters.
        // Private JNI dispatch tokens, not undocumented ECI character-set enums.
        val charsetId=when(profile.id) { MANDARIN.id -> 6; TAIWAN.id -> 7; else -> 0 }
        val charset=when(charsetId) { 6 -> "GB18030"; 7 -> "Big5"; else -> "windows-1252" }
        val encoder=Charset.forName(charset).newEncoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
        val encoded=try { encoder.encode(java.nio.CharBuffer.wrap(text)) }
            catch(e:java.nio.charset.CharacterCodingException) { throw TextRefused("Eloquence не кодирует этот фрагмент в $charset",e) }
        val input=ByteArray(encoded.remaining()).also { encoded.get(it) }
        if(canceled()) return 0
        if(isOpenEvv) {
            check(BuildConfig.OPENEVV_RESEARCH)
            val store=VoiceStore(context);store.validate(profile)
            EloquenceBridge.ensureOpenEvvLoaded(context,store.folder(profile))
            val preset=intArrayOf(0,50,65,30,0,0,50,92)
            preset[2]=(65L*parameters.pitch/100).coerceIn(0,100).toInt()
            preset[6]=(50L*parameters.rate/100).coerceIn(0,250).toInt()
            Log.i("LocalVoices","openevv profile=${profile.id} dialect=0x${dialect.toString(16)} charset=windows-1252 rate=${parameters.rate} pitch=${parameters.pitch} volume=${parameters.volume} standardECI=true nativeHz=11025 serviceHz=22050")
            return streamPcm(EloquenceBridge.nativeOpenEvvSynthesize(input,preset,dialect),parameters,canceled,sink)
        }
        var handle=handles[profile.id] ?: 0L
        if(handle==0L) {
            val store=VoiceStore(context);store.validate(profile)
            val dir=File(context.filesDir.canonicalFile,"eloquence-research");PackChecks.plain(dir)
            check(dir.exists() || dir.mkdir())
            val lib=store.folder(profile)
            val ini=File(dir,"eci.ini");PackChecks.plain(ini)
            // The ECI runtime expects the voice table even for one dialect;
            // a path-only config can leave its worker waiting before PCM.
            // ECI loads its INI once. All pinned modules are declared
            // before the first constructor, regardless of the first language.
            val moduleName=when(profile.id) {
                TAIWAN.id -> "libcht.so"
                else -> profile.files.first { it.name.startsWith("lib") &&
                    it.name !in setOf("libeci.so","libc++_shared.so","liblocalvoices_eloquence.so") }.name
            }
            val module=moduleName
            val section=when(profile.id) { ITALIAN.id -> "5.0"; FRENCH_CANADIAN.id -> "3.1"; MANDARIN.id -> "6.0"; TAIWAN.id -> "6.1"; else -> "1.0" }
            val sections=if(profile.id==MANDARIN.id) listOf("1.0" to module,section to module)
                else listOf(section to module)
            val config=sections.joinToString("\n") { (section,module) ->
                val body="""
                [$section]
                Path=${File(lib,module).path}
                Version=6.1

                Voice1=0 50 65 30 0 0 50 92
                Voice2=0 50 81 50 0 0 50 95
                Voice3=0 50 93 50 0 0 22 95
                Voice4=0 50 56 0 0 0 86 93
                Voice5=0 50 65 30 0 0 50 92
                Voice6=0 50 89 40 0 0 56 95
                Voice7=0 50 68 40 3 0 45 90
                Voice8=0 50 61 20 18 0 30 90
                Voice9=0 50 69 0 0 0 50 92
            """.trimIndent()+"\n"
                // Match the pinned reference's separate Taiwan ROM dependency.
                if(section=="6.1") body.replace("Version=6.1", "Path_Rom=${File(lib,"libchtrom.so").path}\nVersion=6.1") else body
            }
            ini.outputStream().use { it.write(config.toByteArray());it.fd.sync() }
            handle=EloquenceBridge.nativeInitEngine(dir.path,lib.path,dialect)
            check(handle!=0L) { "Native Eloquence initialize refused; no fallback" }
            handles[profile.id]=handle
        }
        // Exact Reed preset from the saved independent reference. The private
        // bridge now keeps the initialized legacy wrapper separate from ECI2.
        // Each concrete dialect owns its wrapper; never reuse another
        // language's session or route a refused profile to another module.
        val preset=intArrayOf(0,50,65,30,0,0,50,92)
        preset[2]=(65L*parameters.pitch/100).coerceIn(0,100).toInt()
        preset[6]=(50L*parameters.rate/100).coerceIn(0,250).toInt()
        preset.forEachIndexed { index,value ->
            check(EloquenceBridge.nativeSetVoiceParam(handle,0,index,value)>=0) { "Native Eloquence parameter $index refused" }
            // ECI2 may quantize the requested Chinese voice parameter. The
            // setter's native return code is the contract; unlike legacy ECI,
            // a read-back value need not equal the requested preset.
            if(profile.id!=MANDARIN.id && profile.id!=TAIWAN.id)
                check(EloquenceBridge.nativeGetVoiceParam(handle,0,index)==value) { "Native Eloquence parameter $index differs" }
        }
        Log.i("LocalVoices","eloquence profile=${profile.id} dialect=0x${dialect.toString(16)} charset=$charsetId preset=Reed rate=${parameters.rate} pitch=${parameters.pitch} volume=${parameters.volume} nativeHz=11025 serviceHz=22050")
        val pcm=EloquenceBridge.nativeSynthesize(handle,dialect,input,charsetId,"")
        return streamPcm(pcm,parameters,canceled,sink)
    }
    private fun streamPcm(pcm:ShortArray?,parameters:SpeechParameters,canceled:()->Boolean,
                          sink:(ByteArray)->Boolean):Long {
        check(pcm!=null && pcm.size<=11025*120) { "Native Eloquence PCM object/capacity failure; no fallback" }
        if(pcm.isEmpty()) throw TextRefused("Native Eloquence produced no speech for this text")
        if(canceled()) return 0
        val output=EloquencePcm.toServiceRate(pcm,parameters.volume)
        if(parameters.volume!=0 && output.all { it.toInt()==0 }) throw TextRefused("Native Eloquence produced silence for this text")
        var bytes=0L
        for(offset in output.indices step 8192) {
            if(canceled()) break
            val chunk=output.copyOfRange(offset,minOf(output.size,offset+8192))
            if(!sink(chunk)) break
            bytes+=chunk.size
        }
        return bytes
    }
    companion object {
        val PROFILE=Profile("eloquence-reed-enu-6.1","en-US","Reed · Eloquence","Classic",
            "eci-enu-6.1",listOf(
                DataFile("libeci.so",303864,"96574134899452dcca31eefc96b42e4f80f92c5969022ffd6d5a2eedcd54397d"),
                DataFile("libenu.so",1876576,"4d97e2c9f58b52422d1c0dab788c42d52220f7c32ae9318687d00cba70f689ef"),
                DataFile("libc++_shared.so",1794776,"e69496a4aeb51ebe61d0775ae9fefc76eee640f12317aa5174da67e5d4ec8fd6"),
                DataFile("liblocalvoices_eloquence.so",17408,"369bc738f8920b7a851c305990559ed75f3fa506aea060fa6da5d274ebd02ac4")
            ),Compatibility.EXPERIMENTAL,limitation="ECI/Apple ELF trial, 11025→22050 Гц; не Enhanced/нейронный голос. English Windows-1252, до2000символов. Отмена прерывает выдачу PCM, но не native worker; удаление только вместе с исследовательской сборкой. Права публичной поставки не подтверждены.",
            operatingPoint="eci-reed",backend=Backend.ELOQUENCE_RESEARCH)
        val ITALIAN=Profile("eloquence-ita-6.1","it-IT","Italiano · Eloquence","Classic",
            "eci-ita-6.1",PROFILE.files.filterNot { it.name=="libenu.so" }+
                DataFile("libita.so",1073760,"0dccc1ddf7fc54b746b69214df3c9ab5661ff785188582464caeba458b204a43"),
            Compatibility.EXPERIMENTAL,
            limitation="Итальянский ECI trial, Windows-1252, 11025→22050 Гц. Не Enhanced/нейронный голос; Vocalizer не заменяется. До2000символов; отмена не останавливает native worker. Права публичной поставки не подтверждены.",
            operatingPoint="eci-reed",backend=Backend.ELOQUENCE_RESEARCH)
        val FRENCH_CANADIAN=Profile("eloquence-frc-6.1","fr-CA","Français canadien · Eloquence","Classic",
            "eci-frc-6.1",PROFILE.files.filterNot { it.name=="libenu.so" }+
                DataFile("libfrc.so",1483360,"24fcc3fe6352cce059defda62924cd004daa32796553ff9bf5b82306ff5a54a0"),
            Compatibility.EXPERIMENTAL,
            limitation="Canadian French ECI trial, Windows-1252, 11025→22050 Гц. Не Enhanced/нейронный голос; Amelie не заменяется. До2000символов; отмена не останавливает native worker. Права публичной поставки не подтверждены.",
            operatingPoint="eci-reed",backend=Backend.ELOQUENCE_RESEARCH)
        val MANDARIN=Profile("eloquence-chs-6.1","zh-CN","中文普通话 · Eloquence","Classic",
            "eci-chs-6.1",PROFILE.files.filterNot { it.name=="libenu.so" }+
                DataFile("libchs.so",811616,"a99b01d806381275160104ce86e7a991050c27e6823b2171a3928728687b0c32"),
            Compatibility.EXPERIMENTAL,
            limitation="Mandarin ECI trial, GB18030, 11025→22050 Гц. Не Enhanced/нейронный голос; Tingting не заменяется. До2000символов; отмена не останавливает native worker. Права публичной поставки не подтверждены.",
            operatingPoint="eci-reed",backend=Backend.ELOQUENCE_RESEARCH)
        val TAIWAN=Profile("eloquence-cht-6.1","zh-TW","臺灣華語 · Eloquence","Classic",
            "eci-cht-6.1",PROFILE.files.filterNot { it.name=="libenu.so" }+listOf(
                DataFile("libcht.so",811616,"b3d3bd0acb92d5c05d96cd0e3e310ee17b441a0fe2c26e1c1456d5647696b475"),
                DataFile("libchtrom.so",942840,"0a90a66a79f10de5a0f8df1c32f9d49f4be0a73f89bbd2a46387fc65c4c1a43a")
            ),Compatibility.EXPERIMENTAL,
            limitation="Taiwan Chinese ECI trial, Big5, 11025→22050 Гц. Не Enhanced/нейронный голос; Meijia не заменяется. До2000символов; отмена не останавливает native worker. Права публичной поставки не подтверждены.",
            operatingPoint="eci-reed",backend=Backend.ELOQUENCE_RESEARCH)
        val OPENEVV=Profile("openevv-enu-source-d3bd41d","en-US","OpenEVV · English","Classic",
            "openevv-enu-d3bd41d",listOf(
                DataFile("liblocalvoices_openevv.so",6396568,"e4650c1b190690c15a70e686686dc8138a928b3d6e62bc5c3d2a4355757bd50e")
            ),Compatibility.EXPERIMENTAL,
            limitation="Экспериментальный source OpenEVV/en-US. Classic formant, не Enhanced/нейронный и не замена Apple-Eloquence. Windows-1252; сервис дробит текст до256символов, native ограничен30с PCM. Native ECI ограничивает диапазон параметров; отмена прерывает выдачу PCM после native. Точный объём проверки указан в аудиокаталоге. Данные IBM/ETI не разрешены к автоматической публикации.",
            operatingPoint="openevv-enu",backend=Backend.ELOQUENCE_RESEARCH)
        val OPENEVV_FRENCH=Profile("openevv-frfr-source-d3bd41d","fr-FR","OpenEVV · Français","Classic",
            "openevv-frfr-d3bd41d",OPENEVV.files,Compatibility.EXPERIMENTAL,
            limitation="Экспериментальный source OpenEVV/fr-FR, отдельный French dialect. Classic formant, не Enhanced/нейронный и не замена Thomas/Maui. Windows-1252; сервис дробит текст до256символов, native ограничен30с PCM. Диапазон параметров ограничен ECI; отмена прерывает выдачу PCM после native. Точный объём проверки указан в аудиокаталоге. Данные IBM/ETI не разрешены к автоматической публикации.",
            operatingPoint="openevv-frfr",backend=Backend.ELOQUENCE_RESEARCH)
        val PROFILES=listOf(PROFILE,ITALIAN,FRENCH_CANADIAN,MANDARIN,TAIWAN)+
            if(BuildConfig.OPENEVV_RESEARCH) listOf(OPENEVV,OPENEVV_FRENCH) else emptyList()
    }
}

/** Fixed 11025→22050 conversion; never just relabel native PCM's sample rate. */
object EloquencePcm {
    fun toServiceRate(samples: ShortArray,volume: Int): ByteArray {
        require(volume in 0..100 && samples.size<=11025*120)
        val output=ByteBuffer.allocate(samples.size*4).order(ByteOrder.LITTLE_ENDIAN)
        for(i in samples.indices) {
            val value=samples[i].toInt();val next=samples[minOf(i+1,samples.lastIndex)].toInt()
            output.putShort((value*volume/100).toShort())
            output.putShort(((value+next)*volume/200).toShort())
        }
        return output.array()
    }
}
