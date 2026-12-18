package org.ttsresearch.localvoices

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

data class RemovalDecision(val allowed: Boolean,val reason: String="")

/** Protect observed use, not a guessed default engine. Caller text is never needed. */
object VoiceRemovalPolicy {
    // A system/broker UID is not evidence that a reader did not originate the
    // request. An identified unrelated application UID may be ignored.
    fun historyUid(callerUid: Int?,readerUids: Set<Int>,identityUnknown: Boolean): Int? = when {
        identityUnknown || callerUid==null -> -1
        callerUid in readerUids -> callerUid
        callerUid<10000 -> -1
        else -> null
    }
    fun decide(profileId: String,readerEnabled: Boolean,selected: Set<String>,
               serviceLoaded: Set<String>,readerUsed: Set<String>,historyTrusted: Boolean=true): RemovalDecision {
        if(!readerEnabled) return RemovalDecision(true)
        if(!historyTrusted) return RemovalDecision(false,"Не удалось проверить защиту голосов диктора. Данные не будут удалены.")
        if(profileId in selected) return RemovalDecision(false,"Этот голос выбран для своего языка. При включённом дикторе сначала выберите другой установленный голос.")
        if(profileId in serviceLoaded) return RemovalDecision(false,"Этот голос открыт клиентом системного TTS-сервиса. Закройте использующее его приложение; защита снимется после освобождения сервиса.")
        if(profileId in readerUsed) return RemovalDecision(false,"Включённый экранный диктор использовал этот голос через наш сервис. Для удаления временно выключите диктор после перехода на другой рабочий движок.")
        return RemovalDecision(true)
    }
}

/** Strict tiny protection record. Malformed data must not become an empty
 * history (platform SharedPreferences may reset malformed XML to defaults). */
class ReaderVoiceHistory(private val file: File,private val known: Set<String>) {
    private val next=File(file.parentFile,file.name+".next")
    fun read(): Map<Int,Set<String>> {
        PackChecks.plain(file);PackChecks.plain(next)
        require(!next.exists()) { "Незавершённое сохранение защиты диктора" }
        if(!file.exists()) return emptyMap()
        require(file.isFile && file.length()<=1024*1024)
        val props=Properties().apply { file.inputStream().use { load(it) } }
        require(props.getProperty("version")=="1" && props.size<=65)
        return props.stringPropertyNames().filter { it!="version" }.associate { key ->
            require(key.startsWith("uid:"));val uid=key.removePrefix("uid:").toInt();require(uid>=-1 && key=="uid:$uid")
            val voices=props.getProperty(key).split(';').toSet()
            require(voices.isNotEmpty() && voices.all { it in known })
            uid to voices
        }
    }
    fun write(history: Map<Int,Set<String>>) {
        PackChecks.plain(file);PackChecks.plain(next);require(!next.exists() && history.size<=64)
        val props=Properties().apply {
            setProperty("version","1")
            history.forEach { (uid,voices) ->
                require(uid>=-1 && voices.isNotEmpty() && voices.all { it in known })
                setProperty("uid:$uid",voices.sorted().joinToString(";"))
            }
        }
        next.outputStream().use { props.store(it,"Reader profile IDs only; no reading text");it.fd.sync() }
        require(next.length()<=1024*1024)
        Files.move(next.toPath(),file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
    }
}
