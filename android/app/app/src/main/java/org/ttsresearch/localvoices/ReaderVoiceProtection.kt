package org.ttsresearch.localvoices

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager

/** Small app-private record of reader UID + profile IDs, never reading text.
 * Private reader overrides cannot be read from tts_default_synth. Preserve every
 * observed profile for each reader (not only its last utterance/last locale).
 * onLoadVoice has no caller UID: conservatively reserve those profiles for the
 * lifetime of the service. Other clients' attributed usage is not persisted.
 */
class ReaderVoiceProtection private constructor(context: Context) {
    private val accessibility=context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private val known=Profiles.all.map { it.id }.toSet()
    private val persistence=ReaderVoiceHistory(java.io.File(context.filesDir.canonicalFile,"reader-voice-protection.properties"),known)
    private var history=emptyMap<Int,Set<String>>()
    @Volatile private var trusted=true
    @Volatile private var loaded=emptySet<String>()
    @Volatile var onChange: ()->Unit={}
    private data class Readers(val enabled: Boolean,val uids: Set<Int>,val unknown: Boolean)
    private fun readers(): Readers = try {
        val services=accessibility.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_SPOKEN)
        val enabled=accessibility.isEnabled && (accessibility.isTouchExplorationEnabled || services.isNotEmpty())
        val uids=services.mapNotNull { it.resolveInfo?.serviceInfo?.applicationInfo?.uid }.filter { it>=0 }.toSet()
        Readers(enabled,uids,enabled && (uids.isEmpty() || services.any { it.resolveInfo?.serviceInfo?.applicationInfo==null }))
    } catch(_: Exception) { Readers(true,emptySet(),true) }
    init {
        try {
            history=persistence.read()
        } catch(_: Exception) { trusted=false } // Never discard damaged protection data silently.
    }
    fun readerEnabled()=readers().enabled
    @Synchronized fun decision(profileId: String,selected: Set<String>): RemovalDecision {
        val active=readers()
        val used=history.filterKeys { active.unknown || it==-1 || it in active.uids }.values.flatten().toSet()
        return VoiceRemovalPolicy.decide(profileId,active.enabled,selected,loaded,used,trusted)
    }
    @Synchronized fun reserve(profileId: String) {
        require(profileId in known)
        if(profileId !in loaded) { loaded=loaded+profileId;onChange() }
    }
    @Synchronized fun serviceReleased() {
        if(loaded.isNotEmpty()) { loaded=emptySet();onChange() }
    }
    /** Called under the backend lock before any PCM of the resolved profiles. */
    @Synchronized fun record(callerUid: Int?,profiles: Set<String>) {
        require(profiles.all { it in known })
        // APK-owned ECI assignments have no removable voice data. Prepared
        // Siri copies do, and are recorded like DAT packs. An empty history
        // entry is invalid and must not poison trusted state.
        if(profiles.isEmpty()) return
        val active=readers()
        if(!active.enabled || !trusted) return
        val uid=VoiceRemovalPolicy.historyUid(callerUid,active.uids,active.unknown) ?: return
        val key=if(uid in history || history.size<(if(-1 in history) 64 else 63)) uid else -1
        val union=history[key].orEmpty()+profiles
        if(union==history[key]) return
        val next=history+(key to union)
        try {
            persistence.write(next)
            history=next
        } catch(_: Exception) { trusted=false }
        onChange()
    }
    companion object {
        @Volatile private var shared: ReaderVoiceProtection?=null
        fun get(context: Context): ReaderVoiceProtection=shared ?: synchronized(this) {
            shared ?: ReaderVoiceProtection(context.applicationContext).also { shared=it }
        }
    }
}
