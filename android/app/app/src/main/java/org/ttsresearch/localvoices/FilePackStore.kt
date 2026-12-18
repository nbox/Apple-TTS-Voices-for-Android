package org.ttsresearch.localvoices

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties
import java.util.UUID

/** App-private, single-process store. Backend lock precedes [lock]. Journal
 * covers process interruption, not power-loss durability on all filesystems. */
class FilePackStore(directory: File, private val profiles: List<Profile> = Profiles.all) {
    val root=directory.canonicalFile
    private val transactions=File(root,".transactions")
    init { synchronized(lock) {
        require(root.exists() || root.mkdirs());PackChecks.plain(root)
        require(transactions.exists() || transactions.mkdir());PackChecks.plain(transactions)
        if(recovered.add(root.path)) try { recover() } catch(t: Throwable) { recovered.remove(root.path);throw t }
    } }
    fun folder(profile: Profile): File {
        require(profile.id.matches(Regex("[a-z0-9.-]{1,80}")));return File(root,profile.id)
    }
    fun installed(profile: Profile): Boolean = synchronized(lock) {
        val dir=folder(profile)
        dir.isDirectory && dir.absoluteFile==dir.canonicalFile && profile.files.all {
            val f=File(dir,it.name);f.isFile && f.length()==it.bytes && f.absoluteFile==f.canonicalFile
        }
    }
    fun newOperation(): File = synchronized(lock) {
        File(transactions,UUID.randomUUID().toString()).also { check(it.mkdir());PackChecks.plain(it) }
    }
    fun cleanup(operation: File) = synchronized(lock) { ownOperation(operation);removeTree(operation) }
    private fun ownOperation(operation: File) {
        PackChecks.plain(operation)
        require(operation.parentFile==transactions && operation.name.matches(Regex("[0-9a-f-]{36}")))
    }
    private fun removeTree(directory: File) {
        PackChecks.plain(directory)
        if(!directory.exists()) return
        if(directory.isDirectory) directory.listFiles().orEmpty().forEach(::removeTree)
        check(directory.delete()) { "Не удалось убрать временные данные" }
    }
    private fun writeJournal(operation: File, profile: Profile, hadActive: Boolean, state: String) {
        val props=Properties().apply { setProperty("profile",profile.id);setProperty("hadActive",hadActive.toString());setProperty("state",state) }
        val temp=File(operation,"journal.tmp")
        temp.outputStream().use { props.store(it,"Local Voices private install transaction");it.fd.sync() }
        Files.move(temp.toPath(),File(operation,"journal").toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
    }
    /** Caller already tested staged PCM while holding NativeBackend's lock. */
    fun activate(profile: Profile, operation: File, beforeCommit: ()->Unit = {}) = synchronized(lock) {
        ownOperation(operation);val stage=File(operation,"stage");PackChecks.validate(profile,stage)
        val active=folder(profile);val old=File(operation,"old");PackChecks.plain(active)
        val hadActive=active.exists()
        writeJournal(operation,profile,hadActive,"PREPARED")
        try {
            if(hadActive) Files.move(active.toPath(),old.toPath(),StandardCopyOption.ATOMIC_MOVE)
            Files.move(stage.toPath(),active.toPath(),StandardCopyOption.ATOMIC_MOVE)
            beforeCommit()
            PackChecks.validate(profile,active)
            writeJournal(operation,profile,hadActive,"COMMITTED")
        } catch(t: Throwable) { restore(profile,operation,hadActive);throw t }
        // Retain one previous working version. If post-commit housekeeping fails,
        // leave the committed journal intact for recovery, not a false rollback.
        try {
            val previous=File(root,".previous-${profile.id}")
            if(old.exists()) {
                if(previous.exists()) removeTree(previous)
                Files.move(old.toPath(),previous.toPath(),StandardCopyOption.ATOMIC_MOVE)
            }
            cleanup(operation)
        } catch(_: Exception) { /* committed active data remain usable */ }
    }
    private fun restore(profile: Profile, operation: File, hadActive: Boolean) {
        val active=folder(profile);val old=File(operation,"old");val stage=File(operation,"stage")
        if(old.exists()) {
            if(active.exists()) removeTree(active)
            Files.move(old.toPath(),active.toPath(),StandardCopyOption.ATOMIC_MOVE)
        } else if(!hadActive && !stage.exists() && active.exists()) removeTree(active)
        cleanup(operation)
    }
    /** Called with NativeBackend lock after native handles to this pack were closed. */
    fun remove(profile: Profile, beforeCommit: ()->Unit = {}) = synchronized(lock) {
        val operation=newOperation();val active=folder(profile);PackChecks.plain(active)
        val hadActive=active.exists();val old=File(operation,"old")
        writeJournal(operation,profile,hadActive,"REMOVE_PREPARED")
        try {
            if(hadActive) Files.move(active.toPath(),old.toPath(),StandardCopyOption.ATOMIC_MOVE)
            beforeCommit();writeJournal(operation,profile,hadActive,"REMOVE_COMMITTED")
        } catch(t: Throwable) { restore(profile,operation,hadActive);throw t }
        finishRemoval(profile,operation)
    }
    private fun finishRemoval(profile: Profile, operation: File) {
        val previous=File(root,".previous-${profile.id}")
        if(previous.exists()) removeTree(previous)
        cleanup(operation)
    }
    fun recover() = synchronized(lock) {
        transactions.listFiles().orEmpty().forEach { operation ->
            ownOperation(operation);require(operation.isDirectory)
            val journal=File(operation,"journal")
            if(!journal.exists()) { cleanup(operation);return@forEach }
            PackChecks.plain(journal);require(journal.length()<=4096)
            val props=Properties().apply { journal.inputStream().use { load(it) } }
            require(props.keys==setOf("profile","hadActive","state"))
            val profile=profiles.singleOrNull { it.id==props.getProperty("profile") } ?: error("Неизвестная транзакция")
            val had=props.getProperty("hadActive");require(had in listOf("true","false"))
            when(props.getProperty("state")) {
                "PREPARED" -> restore(profile,operation,had=="true")
                "REMOVE_PREPARED" -> restore(profile,operation,had=="true")
                "REMOVE_COMMITTED" -> {
                    require(!folder(profile).exists()) { "Неоднозначное восстановление удаления; данные сохранены" }
                    finishRemoval(profile,operation)
                }
                "COMMITTED" -> {
                    try { PackChecks.validate(profile,folder(profile)) }
                    catch(t: Throwable) {
                        require(File(operation,"old").exists()) { "Не удалось восстановить голос" }
                        restore(profile,operation,had=="true");return@forEach
                    }
                    val old=File(operation,"old");val previous=File(root,".previous-${profile.id}")
                    if(old.exists()) {
                        if(previous.exists()) removeTree(previous)
                        Files.move(old.toPath(),previous.toPath(),StandardCopyOption.ATOMIC_MOVE)
                    }
                    cleanup(operation)
                }
                else -> error("Неизвестное состояние транзакции; данные сохранены")
            }
        }
    }
    companion object { val lock=Any();private val recovered=HashSet<String>() }
}
