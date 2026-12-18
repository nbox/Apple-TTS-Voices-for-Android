package org.ttsresearch.localvoices

import android.content.Context
import android.util.Log
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicLong

/** Fixed opt-in Maui2303 candidates, not a plugin system or Vocalizer replacement. */
class MauiBackend(private val context: Context) {
    private val handle=AtomicLong(0)
    private var signature:String?=null
    private fun commonAsset(name:String): InputStream = if(BuildConfig.REMOTE_RESEARCH_MODELS)
        VoiceStore(context).mauiCommonFile(name).inputStream()
        else context.assets.open("maui-common/$name")

    @Synchronized fun synthesize(profile:Profile,text:String,parameters:SpeechParameters,
                                 canceled:()->Boolean,sink:(ByteArray)->Boolean):Long {
        val store=VoiceStore(context)
        if(signature!=profile.id+store.folder(profile).canonicalPath) store.validate(profile)
        return synthesizeValidated(profile,store.folder(profile),text,parameters,canceled,sink)
    }

    /** Caller already ran existing package checks on the inactive/installed files. */
    @Synchronized internal fun synthesizeValidated(profile:Profile,folder:File,text:String,
            parameters:SpeechParameters,canceled:()->Boolean,sink:(ByteArray)->Boolean):Long {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) { "Maui отсутствует в этой сборке" }
        check(VoiceStore(context).mauiCommonReady()) { "Maui common package is not installed" }
        require(profile.backend==Backend.MAUI_RESEARCH && PROFILES.any { it.id==profile.id })
        require(text.isNotBlank() && text.length<=20000 && '\u0000' !in text)
        if(canceled()) return 0
        prepare(profile,folder)
        if(canceled()) return 0
        val samples=MauiBridge.nativeSynthesize(handle.get(),text.toByteArray(Charsets.UTF_8),
            parameters.rate,parameters.pitch,parameters.volume)
        if(canceled()) return 0
        check(samples.isNotEmpty()) { "Maui не вернул PCM; подмены нет" }
        Log.i("LocalVoices","maui PCM profile=${profile.id} samples=${samples.size} rate=${parameters.rate} pitch=${parameters.pitch} volume=${parameters.volume}")
        var offset=0;var accepted=0L
        while(offset<samples.size && !canceled()) {
            val count=minOf(2048,samples.size-offset)
            val pcm=ByteArray(count*2)
            repeat(count) { i -> val sample=samples[offset+i].toInt();pcm[i*2]=sample.toByte();pcm[i*2+1]=(sample shr 8).toByte() }
            if(!sink(pcm)) break
            accepted+=pcm.size;offset+=count
        }
        return accepted
    }

    /** Same exact-name SDK setup; only Yelena G2P selects the newer common clm. */
    private fun prepare(profile:Profile,folder:File,russianFrontend:Boolean=false,sourceFrontend:Boolean=false) {
        val helena=profile.id=="siri-helena-neural-1068"
        val luisa=profile.id=="siri-luisa-neural-1011"
        val francesca=profile.id=="siri-francesca-neural-1061"
        val oren=profile.id=="siri-oren-neural-1033"
        val minji=profile.id=="siri-minji-neural-1039"
        val xander=profile.id=="siri-xander-neural-1045"
        val legacyPremiumCommon=profile.id in setOf("maui-kiyara-premium-legacy-1.0.0",
            "maui-isha-premium-legacy-1.0.0","maui-yuna-premium-4.0.0","maui-matilda-premium-legacy-1.0.0")
        check(!sourceFrontend || (profile.backend==Backend.SIRI_RESEARCH &&
            ((profile.nativeName=="Milena" &&
             ((profile.id=="siri-yelena-source-1125" && profile.operatingPoint=="siri-source-1125") ||
              (profile.id=="siri-aleksei-source-1112" && profile.operatingPoint=="siri-source-1112"))) ||
             (helena && profile.nativeName=="Helena" && profile.locale=="de-DE" && profile.operatingPoint=="siri-source-1068") ||
             (luisa && profile.nativeName=="Monica" && profile.locale=="es-ES" && profile.operatingPoint=="siri-source-1011") ||
             (francesca && profile.nativeName=="Alice" && profile.locale=="it-IT" && profile.operatingPoint=="siri-source-1061") ||
             (oren && profile.nativeName=="O-Ren" && profile.locale=="ja-JP" && profile.operatingPoint=="siri-source-1033") ||
             (minji && profile.nativeName=="Yuna" && profile.locale=="ko-KR" && profile.operatingPoint=="siri-source-1039") ||
             (xander && profile.nativeName=="Tessa" && profile.locale=="en-ZA" && profile.operatingPoint=="siri-source-1045"))))
        val wanted=(if(sourceFrontend) "source1125:" else if(russianFrontend) "g2p:" else "")+profile.id+folder.canonicalPath
        if(signature!=wanted || handle.get()==0L) {
            close()
            val store=VoiceStore(context)
            val map=linkedMapOf<String,File>()
            store.runtimeFiles().forEach { file ->
                for(key in listOf(file.name,"vocalizer/${file.name}",file.name.removeSuffix(".xmf"))) map[key]=file
            }
            // Maui initializes its language-code converter from sysdct/langcode.
            // The older Vocalizer dictionary has no such record. Override only
            // this backend's map, never the working Vocalizer runtime files.
            val dictionary=systemDictionary(File(context.filesDir.canonicalFile,"maui-runtime")) {
                commonAsset("sysdct.dat")
            }
            for(key in listOf("sysdct","sysdct.xmf","vocalizer/sysdct.xmf",
                    "sysdct.dat","vocalizer/sysdct.dat")) map[key]=dictionary
            // Separate original-Mac controls reproduced Tina/Aude refusal with
            // the old clm; changing only this resource fixed exact selection.
            // Do not change the working Vocalizer or other Maui profiles.
            if(profile.id!="maui-emma-premium-5.0.1" && (sourceFrontend || russianFrontend || legacyPremiumCommon || profile.id=="maui-karen-high-2.0.0" || profile.id=="maui-karen-premium-legacy-1.0.0" || profile.id=="maui-tina-high-1.1.2" || profile.id=="maui-aude-high-1.0.0" || profile.id=="maui-yuna-high-7.1.0" || profile.id=="maui-thomas-high-3.0.0" || profile.id=="maui-audrey-high-2.2.0" || profile.id=="maui-yuri-high-2.0.0" || profile.id=="maui-yuri-high-legacy-2.0.0" || profile.id=="maui-monica-high-3.0.0" || profile.id=="maui-binbin-high-2.0.1" || profile.id=="maui-bobo-high-1.1.0" || profile.id=="maui-chantal-high-2.1.0" || profile.id=="maui-claire-high-2.0.0" || profile.id=="maui-daniel-high-2.0.0" || profile.id=="maui-emma-high-5.0.0" || profile.id=="maui-emma-high-2.0.1" || profile.id=="maui-evan-high-1.0.1" || profile.id=="maui-federica-premium-2.0.0" || profile.id=="maui-federica-high-3.0.0" || profile.id=="maui-felipe-high-1.0.0" || profile.id=="maui-fernanda-high-2.0.0" || profile.id=="maui-fung-premium-2.0.0" || profile.id=="maui-han-premium-1.0.0" || profile.id=="maui-han-high-2.0.0" || profile.id=="maui-isabela-high-1.0.1" || profile.id=="maui-jina-premium-1.0.0" || profile.id=="maui-jina-high-3.0.1" || profile.id=="maui-jina-high-4.0.1" || profile.id=="maui-joelle-high-1.0.0" || profile.id=="maui-juan-high-3.0.0" || profile.id=="maui-juan-high-2.0.0" || profile.id=="maui-kate-high-2.0.0" || profile.id=="maui-klara-high-2.0.0" || profile.id=="maui-krzysztof-high-2.0.0" || profile.id=="maui-lanlan-high-1.0.1" || profile.id=="maui-lee-high-legacy-2.0.0" || profile.id=="maui-lee-high-2.0.0" || profile.id=="maui-lili-high-3.0.1" || profile.id=="maui-lilian-high-4.0.2" || profile.id=="maui-lisheng-high-1.0.1" || profile.id=="maui-maged-high-4.0.1" || profile.id=="maui-maged-high-4.0.0" || profile.id=="maui-malcolm-high-2.0.0" || profile.id=="maui-mariam-high-1.0.0" || profile.id=="maui-mariam-high-1.1.0" || profile.id=="maui-marisol-high-3.1.1" || profile.id=="maui-marisol-high-4.0.0" || profile.id=="maui-minsu-high-1.0.0" || profile.id=="maui-montserrat-high-2.0.1" || profile.id=="maui-narisa-high-1.1.0" || profile.id=="maui-nathan-high-2.0.0" || profile.id=="maui-nathan-high-1.0.0" || profile.id=="maui-nicolas-high-2.0.0" || profile.id=="maui-noelle-high-1.0.0" || profile.id=="maui-nora-high-4.0.0" || profile.id=="maui-nuri-high-1.0.0" || profile.id=="maui-yue-premium-2.1.0" || profile.id=="maui-yun-premium-1.0.0" || profile.id=="maui-zoe-premium-2.0.0" || profile.id=="maui-zoe-high-3.0.0" || profile.id=="maui-ximena-high-1.0.0" || profile.id=="maui-yannick-high-2.0.0" || profile.id=="maui-yelda-high-2.0.2" || profile.id=="maui-tom-high-3.0.1" || profile.id=="maui-viktor-high-2.0.0" || profile.id=="maui-wing-premium-1.0.0" || profile.id=="maui-taotao-high-1.0.0" || profile.id=="maui-tarik-high-2.1.0" || profile.id=="maui-tiantian-high-1.0.0" || profile.id=="maui-ava-premium-1.0.0" || profile.id=="maui-ava-high-6.0.0" || profile.id=="maui-stephanie-high-1.0.0" || profile.id=="maui-susan-high-2.0.0" || profile.id=="maui-shanshan-high-1.0.0" || profile.id=="maui-shasha-high-2.0.0" || profile.id=="maui-soledad-high-2.0.0" || profile.id=="maui-paulina-high-2.0.0" || profile.id=="maui-petra-premium-2.0.0" || profile.id=="maui-petra-high-3.1.0" || profile.id=="maui-serena-premium-1.0.0" || profile.id=="maui-serena-high-4.0.0" || profile.id=="maui-oskar-high-2.0.0" || profile.id=="maui-otoya-high-1.0.0" || profile.id=="maui-alice-high-4.0.1" || profile.id=="maui-paola-high-3.0.0" || profile.id=="maui-matilda-high-1.0.0" || profile.id=="maui-matilda-high-2.0.0" || profile.id=="maui-isha-pro-5.0.0" || profile.id=="maui-veena-high-3.0.0" || profile.id=="maui-sangeeta-high-2.0.0" || profile.id=="maui-joana-high-4.0.0" || profile.id=="maui-fernanda-high-legacy-1.0.0" || profile.id=="maui-isha-high-legacy-2.0.0" || profile.id=="maui-sara-high-legacy-3.0.0" || profile.id=="maui-kiyara-high-legacy-1.0.4" || profile.id=="maui-kiyara-high-1.0.4" || profile.id=="maui-cem-high-4.0.1" || profile.id=="maui-alva-high-3.0.1" || profile.id=="maui-amelie-high-1.1.1" || profile.id=="maui-meijia-high-1.0.0" || profile.id=="maui-meijia-premium-1.0.0" || profile.id=="maui-sinji-high-1.0.1" || profile.id=="maui-audrey-premium-3.1.0" || profile.id=="maui-audrey-premium-legacy-3.1.0" || profile.id=="maui-amelie-premium-legacy-1.0.0" || profile.id=="maui-karen-premium-1.0.0" || profile.id=="maui-lee-premium-1.0.0" || profile.id=="maui-emma-premium-5.0.1" || profile.id=="maui-marisol-premium-2.0.1" || profile.id=="maui-anna-premium-1.0.0" || profile.id=="maui-lilian-premium-3.0.0" || profile.id=="maui-lili-premium-1.0.0" || profile.id=="maui-sinji-premium-1.1.0" || profile.id=="maui-kiyara-premium-1.0.1" || profile.id=="maui-isha-premium-2.0.0" || profile.id=="maui-maged-premium-1.0.0" || profile.id=="maui-maged-premium-legacy-1.0.0" || profile.id=="maui-alva-premium-1.0.0" || profile.id=="maui-matilda-premium-1.0.0" || profile.id=="maui-ewa-premium-1.0.0" || profile.id=="maui-mariska-premium-1.0.0" || profile.id=="maui-malcolm-premium-1.0.0" || profile.id=="maui-magnus-high-4.0.0" || profile.id=="maui-henrik-high-3.0.0" || profile.id=="maui-fangfang-premium-1.0.1" || profile.id=="maui-lilian-premium-1.2.2" || profile.id=="maui-sinji-premium-2.0.1" || profile.id=="maui-rishi-high-3.0.0" || profile.id=="maui-nora-high-2.1.0" || profile.id=="maui-joana-high-3.0.0" || profile.id=="maui-zosia-high-2.0.1" || profile.id=="maui-zuzana-high-1.0.2" || profile.id=="maui-zuzana-premium-1.0.1")) {
                val model=commonLanguageModel(File(context.filesDir.canonicalFile,"maui-runtime")) {
                    commonAsset("clm.dat")
                }
                for(key in listOf("clm","clm.xmf","vocalizer/clm.xmf",
                        "clm.dat","vocalizer/clm.dat")) map[key]=model
                Log.i("LocalVoices","maui profile=${profile.id} common_clm=Mac5857444_SHA7f8ee92c")
            }
            // Original common resources for the explicit BET5/BET6 candidates.
            // Federica BET5 still refuses synthesis after this change; the
            // new BET6 candidates get independent trials, not inherited status.
            if(legacyPremiumCommon || (profile.id in setOf("maui-federica-premium-2.0.0","maui-fung-premium-2.0.0","maui-han-premium-1.0.0","maui-jina-premium-1.0.0","maui-petra-premium-2.0.0","maui-serena-premium-1.0.0","maui-ava-premium-1.0.0","maui-wing-premium-1.0.0","maui-yue-premium-2.1.0","maui-yun-premium-1.0.0","maui-zoe-premium-2.0.0","maui-zuzana-premium-1.0.1","maui-meijia-premium-1.0.0","maui-audrey-premium-3.1.0","maui-karen-premium-1.0.0","maui-lee-premium-1.0.0","maui-emma-premium-5.0.1","maui-marisol-premium-2.0.1","maui-anna-premium-1.0.0","maui-lilian-premium-3.0.0","maui-lili-premium-1.0.0","maui-sinji-premium-1.1.0","maui-kiyara-premium-1.0.1","maui-isha-premium-2.0.0","maui-maged-premium-1.0.0","maui-alva-premium-1.0.0","maui-matilda-premium-1.0.0","maui-ewa-premium-1.0.0","maui-mariska-premium-1.0.0","maui-malcolm-premium-1.0.0","maui-fangfang-premium-1.0.1","maui-lilian-premium-1.2.2","maui-sinji-premium-2.0.1") && profile.id!="maui-emma-premium-5.0.1")) {
                val directory=File(context.filesDir.canonicalFile,"maui-runtime")
                val neural=neuralCommonLanguageModel(directory) { commonAsset("clmnn.dat") }
                val support=commonMsp(directory) { commonAsset("msp.dat") }
                for(key in listOf("clmnn","clmnn.xmf","vocalizer/clmnn.xmf","clmnn.dat","vocalizer/clmnn.dat")) map[key]=neural
                for(key in listOf("msp","msp.xmf","vocalizer/msp.xmf","msp.dat","vocalizer/msp.dat")) map[key]=support
                Log.i("LocalVoices","maui profile=${profile.id} common_clmnn=Mac521214 common_msp=Mac213872")
            }
            if(sourceFrontend) {
                val aliases=if(xander) mapOf(
                    "clc_enz_cfg3.dat" to listOf("clc/enz/cfg3","clc/enz/cfg3.xmf","clc_enz_cfg3.dat","vocalizer/clc/enz/cfg3.xmf"),
                    "clc_enz_tessa_cfg3.dat" to listOf("clc/enz/tessa/cfg3","clc/enz/tessa/cfg3.xmf","clc_enz_tessa_cfg3.dat","vocalizer/clc/enz/tessa/cfg3.xmf"),
                    "uselect_tessa_full.dat" to listOf("uselect/tessa/cfg3/full","uselect/tessa/full","uselect/tessa/cfg3/full.xmf","uselect/tessa/full.xmf"))
                else if(minji) mapOf(
                    "clc_kok_cfg3.dat" to listOf("clc/kok/cfg3","clc/kok/cfg3.xmf","clc_kok_cfg3.dat","vocalizer/clc/kok/cfg3.xmf"),
                    "clc_kok_yuna_cfg3.dat" to listOf("clc/kok/yuna/cfg3","clc/kok/yuna/cfg3.xmf","clc_kok_yuna_cfg3.dat","vocalizer/clc/kok/yuna/cfg3.xmf"),
                    "clc_eng_cfg3.dat" to listOf("clc/eng/cfg3","clc/eng/cfg3.xmf","clc_eng_cfg3.dat","vocalizer/clc/eng/cfg3.xmf"),
                    "uselect_yuna_full.dat" to listOf("uselect/yuna/cfg3/full","uselect/yuna/full","uselect/yuna/cfg3/full.xmf","uselect/yuna/full.xmf"))
                else if(oren) mapOf(
                    "clc_jpj_cfg3.dat" to listOf("clc/jpj/cfg3","clc/jpj/cfg3.xmf","clc_jpj_cfg3.dat","vocalizer/clc/jpj/cfg3.xmf"),
                    "clc_jpj_o-ren_cfg3.dat" to listOf("clc/jpj/o-ren/cfg3","clc/jpj/o-ren/cfg3.xmf","clc_jpj_o-ren_cfg3.dat","vocalizer/clc/jpj/o-ren/cfg3.xmf"),
                    "clc_eng_cfg3.dat" to listOf("clc/eng/cfg3","clc/eng/cfg3.xmf","clc_eng_cfg3.dat","vocalizer/clc/eng/cfg3.xmf"),
                    "uselect_o-ren_full.dat" to listOf("uselect/o-ren/cfg3/full","uselect/o-ren/full","uselect/o-ren/cfg3/full.xmf","uselect/o-ren/full.xmf"))
                else if(francesca) mapOf(
                    "clc_iti_cfg3.dat" to listOf("clc/iti/cfg3","clc/iti/cfg3.xmf","clc_iti_cfg3.dat","vocalizer/clc/iti/cfg3.xmf"),
                    "clc_iti_alice_cfg3.dat" to listOf("clc/iti/alice/cfg3","clc/iti/alice/cfg3.xmf","clc_iti_alice_cfg3.dat","vocalizer/clc/iti/alice/cfg3.xmf"),
                    "clc_eng_cfg3.dat" to listOf("clc/eng/cfg3","clc/eng/cfg3.xmf","clc_eng_cfg3.dat","vocalizer/clc/eng/cfg3.xmf"),
                    "uselect_alice_full.dat" to listOf("uselect/alice/cfg3/full","uselect/alice/full","uselect/alice/cfg3/full.xmf","uselect/alice/full.xmf"))
                else if(luisa) mapOf(
                    "clc_spe_cfg3.dat" to listOf("clc/spe/cfg3","clc/spe/cfg3.xmf","clc_spe_cfg3.dat","vocalizer/clc/spe/cfg3.xmf"),
                    "clc_spe_monica_cfg3.dat" to listOf("clc/spe/monica/cfg3","clc/spe/monica/cfg3.xmf","clc_spe_monica_cfg3.dat","vocalizer/clc/spe/monica/cfg3.xmf"),
                    "clc_eng_cfg3.dat" to listOf("clc/eng/cfg3","clc/eng/cfg3.xmf","clc_eng_cfg3.dat","vocalizer/clc/eng/cfg3.xmf"),
                    "uselect_monica_full.dat" to listOf("uselect/monica/cfg3/full","uselect/monica/full","uselect/monica/cfg3/full.xmf","uselect/monica/full.xmf"))
                else if(helena) mapOf(
                    "clc_ged_cfg4.dat" to listOf("clc/ged/cfg4","clc/ged/cfg4.xmf","clc_ged_cfg4.dat","vocalizer/clc/ged/cfg4.xmf"),
                    "clc_ged_helena_cfg4.dat" to listOf("clc/ged/helena/cfg4","clc/ged/helena/cfg4.xmf","clc_ged_helena_cfg4.dat","vocalizer/clc/ged/helena/cfg4.xmf"),
                    "clc_eng_cfg3.dat" to listOf("clc/eng/cfg3","clc/eng/cfg3.xmf","clc_eng_cfg3.dat","vocalizer/clc/eng/cfg3.xmf"),
                    "uselect_helena_full.dat" to listOf("uselect/helena/cfg4/full","uselect/helena/full","uselect/helena/cfg4/full.xmf","uselect/helena/full.xmf"))
                else mapOf("clc_rur_cfg3.dat" to listOf("clc/rur/cfg3","clc/rur/cfg3.xmf",
                        "clc_rur_cfg3.dat","vocalizer/clc/rur/cfg3.xmf"),
                    "clc_rur_milena_cfg3.dat" to listOf("clc/rur/milena/cfg3","clc/rur/milena/cfg3.xmf",
                        "clc_rur_milena_cfg3.dat","vocalizer/clc/rur/milena/cfg3.xmf"),
                    "uselect_milena_full.dat" to listOf("uselect/milena/cfg3/full","uselect/milena/full",
                        "uselect/milena/cfg3/full.xmf","uselect/milena/full.xmf"))
                for((name,keys) in aliases) {
                    check(profile.files.count { it.name==name }==1)
                    val data=File(folder,name).canonicalFile
                    for(key in keys) map[key]=data
                }
            } else {
                val data=File(folder,profile.files.single { it.name.endsWith(".dat") }.name).canonicalFile
                for(key in listOf(profile.packageKey,data.name,"vocalizer/${profile.packageKey}.xmf",
                        "vocalizer/${data.name.removeSuffix(".dat")}.xmf",profile.packageKey+".xmf")) map[key]=data
            }
            val sourceXml=File(folder,profile.files.single { it.name.endsWith(".hdr") }.name).readBytes()
            val xml=if(sourceFrontend) source1125Broker(sourceXml,helena,luisa,francesca,oren,minji,xander) else sourceXml
            val runtime=verifiedRuntime(context)
            // The existing JNI selector names the original5.2 frontend ABI,
            // not the neural voice. Aleksei supplies the same pinned CLC/HDR
            // bytes, while its profile, ONNX and waveform weights stay distinct.
            val nativePoint=if(sourceFrontend && profile.id=="siri-aleksei-source-1112")
                "siri-source-1125" else profile.operatingPoint
            val native=MauiBridge.nativeCreate(runtime.path,xml,map.keys.toTypedArray(),
                map.values.map { it.canonicalPath }.toTypedArray(),profile.nativeName.toByteArray(Charsets.UTF_8),
                nativePoint.toByteArray(Charsets.UTF_8),sourceFrontend)
            check(native!=0L) { "Maui не создал выбранный профиль; подмены нет" }
            handle.set(native);signature=wanted
            Log.i("LocalVoices","maui profile=${profile.id} backend=MAUI2303 quality=${profile.operatingPoint}")
        }
    }

    /** Yelena's declared Milena6.5 frontend data, never Milena audio. The caller
     * uses a validated Yelena pack containing these pinned DAT/HDR files. */
    @Synchronized internal fun russianPhones(folder:File,text:String,canceled:()->Boolean):IntArray {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH && BuildConfig.MAUI_RESEARCH)
        require(text.isNotBlank() && text.toByteArray(Charsets.UTF_8).size<=4096 && '\u0000' !in text)
        val profile=Profiles.all.single { it.id=="milena-high-1.0.6" }
        val wanted="g2p:"+profile.id+folder.canonicalPath
        if(signature!=wanted) PackChecks.validate(profile,folder,canceled)
        if(canceled()) return IntArray(0)
        prepare(profile,folder,russianFrontend=true)
        if(canceled()) return IntArray(0)
        val phones=try {
            MauiBridge.nativeRussianPhones(handle.get(),text.toByteArray(Charsets.UTF_8))
        } catch(error:IllegalStateException) {
            val refusal=russianFrontendTextRefusal(error) ?: throw error
            // nativeRussianPhones already finished/reset marker mode. Release
            // this owner before a spoken notice/new text after a callback stop.
            // A cleanup refusal remains fatal; never mask it as text refusal.
            close()
            throw refusal
        }
        if(canceled()) return IntArray(0)
        check(phones.isNotEmpty() && phones.size<=256) { "Yelena G2P не вернул ограниченный поток фонем" }
        Log.i("LocalVoices","yelena frontend=Milena6.5 phones=${phones.size}; no frontend PCM output")
        return phones
    }

    /** Original1125 frontend resources and live C LINGDB, never vendor6.5
     * fallback. The separate profile was already fully validated by its store. */
    @Synchronized internal fun russianSourceWords(profile:Profile,folder:File,text:String,
            canceled:()->Boolean):Array<MauiBridge.SourceChunk> {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH && BuildConfig.MAUI_RESEARCH)
        check(profile.id in setOf("siri-yelena-source-1125","siri-aleksei-source-1112","siri-helena-neural-1068","siri-luisa-neural-1011","siri-francesca-neural-1061","siri-oren-neural-1033","siri-minji-neural-1039","siri-xander-neural-1045"))
        require(text.isNotBlank() && text.toByteArray(Charsets.UTF_8).size<=4096 && '\u0000' !in text)
        if(canceled()) return emptyArray()
        prepare(profile,folder,sourceFrontend=true)
        if(canceled()) return emptyArray()
        val chunks=MauiBridge.nativeRussianSourceWords(handle.get(),text.toByteArray(Charsets.UTF_8))
        if(canceled()) return emptyArray()
        check(chunks.size in 1..8) { "Yelena source frontend returned invalid chunk count" }
        return chunks
    }

    fun cancel() { val current=handle.get();if(current!=0L) MauiBridge.nativeCancel(current) }
    @Synchronized fun close() {
        val current=handle.get()
        if(current!=0L) { MauiBridge.nativeDestroy(current);handle.compareAndSet(current,0) }
        signature=null
    }

    companion object {
        /** The only source-HDR adaptation: native registry supplies this
         * extractor under be/, not monogryph/. Source bytes on disk stay exact. */
        internal fun source1125Broker(bytes:ByteArray,helena:Boolean=false,luisa:Boolean=false,francesca:Boolean=false,oren:Boolean=false,minji:Boolean=false,xander:Boolean=false):ByteArray {
            check(listOf(helena,luisa,francesca,oren,minji,xander).count { it }<=1)
            val xml=bytes.toString(Charsets.UTF_8)
            val old="<COMPONENT>monogryph/featextract</COMPONENT>"
            val exact=if(xander) "pipeline/South African English/tessa/48/full_155mrf22/text/pcm" else if(minji) "pipeline/Korean/yuna/48/full_155mrf22/text/pcm" else if(oren) "pipeline/Japanese/o-ren/48/full_155mrf22/text/pcm" else if(francesca) "pipeline/Italian/alice/48/full_155mrf22/text/pcm" else if(luisa) "pipeline/Spanish/monica/48/full_155mrf22/text/pcm" else if(helena) "pipeline/German/helena/48/full_155mrf22/text/pcm" else "pipeline/Russian/milena/48/full_155mrf22/text/pcm"
            check(bytes.contentEquals(xml.toByteArray(Charsets.UTF_8)) &&
                xml.split(old).size==2 && "<BROKERSTRING>$exact</BROKERSTRING>" in xml &&
                "<COMPONENT>be/featextract</COMPONENT>" !in xml) { "Pinned Yelena source broker contract changed" }
            return xml.replace(old,"<COMPONENT>be/featextract</COMPONENT>").toByteArray(Charsets.UTF_8)
        }
        /** Existing JNI messages identify text failures, not infrastructure.
         * Do not recover from data/hash/linkage/owner/PCM-capacity errors. */
        internal fun foreignTextRefused(error:Exception):Boolean = error is IllegalStateException &&
            (error.message=="Maui returned no16-bit PCM; no substitute audio" ||
             Regex("Maui synthesis failed:0x[0-9a-f]{8}; no fallback").matches(error.message.orEmpty()))
        /** Only two identified input-dependent outcomes of nativeRussianPhones.
         * All code/ABI/resource/ownership/buffer/reset failures remain critical. */
        internal fun russianFrontendTextRefusal(error:Exception):SimoneTextFrontend.UnsupportedText? {
            if(error !is IllegalStateException || error.cause!=null || error.message !in setOf(
                    "Maui Russian G2P returned no numeric phones",
                    "Maui phone sequence exceeds bounded256 symbols")) return null
            return SimoneTextFrontend.UnsupportedText("Yelena: native frontend could not pronounce this fragment").also {
                it.initCause(error)
            }
        }
        private const val SYSTEM_DICTIONARY_BYTES=188392L
        private const val SYSTEM_DICTIONARY_SHA="b95b1299ac62db71cf22ef7d1589463140c54346ef545da0e40c02f034ffa689"
        private const val COMMON_MODEL_BYTES=5857444L
        private const val COMMON_MODEL_SHA="7f8ee92cd518caca453b3cf6bd0f7d30f77056842f821925558f39cbc479f798"

        @Synchronized internal fun systemDictionary(directory:File,asset:()->InputStream):File =
            pinnedResource(directory,"sysdct.dat",SYSTEM_DICTIONARY_BYTES,SYSTEM_DICTIONARY_SHA,asset)

        @Synchronized internal fun commonLanguageModel(directory:File,asset:()->InputStream):File =
            pinnedResource(directory,"clm.dat",COMMON_MODEL_BYTES,COMMON_MODEL_SHA,asset)

        @Synchronized internal fun neuralCommonLanguageModel(directory:File,asset:()->InputStream):File =
            pinnedResource(directory,"clmnn.dat",521214L,"708a4985544e9c8cce80dea0a3635289e2191cb30f5a97da52c7ce08eb48c99d",asset)

        @Synchronized internal fun commonMsp(directory:File,asset:()->InputStream):File =
            pinnedResource(directory,"msp.dat",213872L,"dce2428a49595d8ca2cb9d90d1414077169c9cc64908ca27b81077bed371b967",asset)

        /** Concrete pinned Maui data files; never caller-supplied paths or hashes. */
        private fun pinnedResource(directory:File,name:String,bytes:Long,sha:String,
                                   asset:()->InputStream):File {
            PackChecks.plain(directory)
            check(directory.isDirectory || directory.mkdirs()) { "Не удалось подготовить данные Maui" }
            val dest=File(directory,name); val temp=File(directory,"$name.tmp")
            PackChecks.plain(dest);PackChecks.plain(temp)
            if(dest.isFile && dest.length()==bytes && PackChecks.sha256(dest)==sha) return dest
            try {
                asset().use { src -> temp.outputStream().use { out ->
                    val buffer=ByteArray(16384);var total=0L
                    while(true) {
                        val count=src.read(buffer);if(count<0) break
                        total+=count
                        require(total<=bytes) { "Неверный размер ресурса Maui" }
                        out.write(buffer,0,count)
                    }
                    out.fd.sync()
                } }
                require(temp.length()==bytes && PackChecks.sha256(temp)==sha) { "Повреждён ресурс Maui" }
                check(temp.renameTo(dest)) { "Не удалось активировать ресурс Maui" }
            } finally { temp.delete() }
            return dest
        }

        val PROFILES:List<Profile> by lazy {
            listOf(PROFILE,RISHI_PROFILE,KAREN_PROFILE,KAREN_LEGACY_PROFILE,TINA_PROFILE,TINGTING_PROFILE,
                LANA_PROFILE,AURELIE_PROFILE,AUDE_PROFILE,MEIJIA_PROFILE,
                AMELIE_PROFILE,LUCA_PROFILE,FANGFANG_PROFILE,YUNA_PROFILE,THOMAS_PROFILE,AUDREY_PROFILE,
                YURI_PROFILE,YURI_LEGACY_PROFILE,MONICA_PROFILE,AASING_PROFILE,BINBIN_PROFILE,BOBO_PROFILE,CATARINA_PROFILE,
                CHANTAL_PROFILE,CLAIRE_PROFILE,DANIEL_PROFILE,EMMA_PROFILE,EMMA_LEGACY_PROFILE,EVAN_PROFILE,
                FEDERICA_PREMIUM_PROFILE,FEDERICA_PROFILE,FELIPE_PROFILE,FERNANDA_PROFILE,FERNANDA_LEGACY_PROFILE,
                FUNG_PROFILE,HAN_PREMIUM_PROFILE,HAN_PROFILE,ISABELA_PROFILE,
                JINA_PREMIUM_PROFILE,JINA_PROFILE,JINA_LEGACY_PROFILE,JOELLE_PROFILE,JUAN_PROFILE,JUAN_LEGACY_PROFILE,
                KATE_PROFILE,KLARA_PROFILE,KRZYSZTOF_PROFILE,LANLAN_PROFILE,LEE_PROFILE,LEE_LEGACY_PROFILE,LILI_PROFILE,LILIAN_PROFILE,LISHENG_PROFILE,MAGED_PROFILE,MAGED_HIGH_LEGACY_PROFILE,MAGED_PREMIUM_LEGACY_PROFILE,MALCOLM_PROFILE,MARIAM_PROFILE,MARIAM_LEGACY_PROFILE,MARISOL_PROFILE,MARISOL_LEGACY_PROFILE,MINSU_PROFILE,
                MONTSERRAT_PROFILE,NARISA_PROFILE,NATHAN_PROFILE,NATHAN_LEGACY_PROFILE,
                NICOLAS_PROFILE,NOELLE_PROFILE,NORA_PROFILE,
                NURI_PROFILE,OSKAR_PROFILE,OSKAR_LEGACY_PROFILE,OTOYA_PROFILE,PAULINA_PROFILE,PETRA_PREMIUM_PROFILE,PETRA_PROFILE,SERENA_PREMIUM_PROFILE,SERENA_PROFILE,SHANSHAN_PROFILE,SHASHA_PROFILE,SOLEDAD_PROFILE,AVA_PREMIUM_PROFILE,AVA_PROFILE,STEPHANIE_PROFILE,SUSAN_PROFILE,TAOTAO_PROFILE,TARIK_PROFILE,TIANTIAN_PROFILE,TOM_PROFILE,VIKTOR_PROFILE,WING_PROFILE,XIMENA_PROFILE,YANNICK_PROFILE,YELDA_PROFILE,YUE_PREMIUM_PROFILE,YUN_PREMIUM_PROFILE,ZOE_PREMIUM_PROFILE,ZOE_PROFILE,ZOSIA_PROFILE,ZUZANA_PREMIUM_PROFILE,ZUZANA_PROFILE,ALICE_PROFILE,PAOLA_PROFILE,MATILDA_PROFILE,MATILDA_CONTENT0_PROFILE,ISHA_PROFILE,VEENA_PROFILE,SANGEETA_PROFILE,JOANA_PROFILE,KIYARA_PROFILE,KIYARA_LEGACY_PROFILE,SARA_LEGACY_PROFILE,ISHA_LEGACY_PROFILE,CEM_PROFILE,ALVA_PROFILE,AMELIE_HIGH_PROFILE,MEIJIA_HIGH_PROFILE,MEIJIA_PREMIUM1_PROFILE,SINJI_HIGH_PROFILE,AUDREY_PREMIUM_PROFILE,AUDREY_PREMIUM_LEGACY_PROFILE,AMELIE_PREMIUM_LEGACY_PROFILE,KAREN_PREMIUM_PROFILE,KAREN_PREMIUM_LEGACY_PROFILE,LEE_PREMIUM_PROFILE,EMMA_PREMIUM_PROFILE,MARISOL_PREMIUM_PROFILE,ANNA_PREMIUM_PROFILE,LILIAN_PREMIUM_PROFILE,LILI_PREMIUM_PROFILE,SINJI_PREMIUM_PROFILE,KIYARA_PREMIUM_PROFILE,ISHA_PREMIUM_PROFILE,MAGED_PREMIUM_PROFILE,ALVA_PREMIUM_PROFILE,MATILDA_PREMIUM_PROFILE,EWA_PREMIUM_PROFILE,MARISKA_PREMIUM_PROFILE,MALCOLM_PREMIUM_PROFILE,MAGNUS_MODERN_PROFILE,HENRIK_MODERN_PROFILE,FANGFANG_PREMIUM_LEGACY_PROFILE,LILIAN_PREMIUM_LEGACY_PROFILE,SINJI_PREMIUM_LEGACY_PROFILE,RISHI_MODERN_PROFILE,NORA_LEGACY_PROFILE,JOANA_LEGACY_PROFILE)
                .plus(listOf(EMMA_PREMIUM_LEGACY3_PROFILE,KIYARA_PREMIUM_LEGACY_PROFILE,ISHA_PREMIUM_LEGACY_PROFILE,YUNA_PREMIUM_PROFILE,MATILDA_PREMIUM_LEGACY_PROFILE))
        }
        @Volatile private var trustedRuntimePath:String?=null
        internal fun verifyRuntimeFile(runtime:File) {
            // Profile data are checked independently by the normal pack store.
            check(runtime.isFile && runtime.length()==9441800L &&
                VoiceStore.sha256(runtime)=="d836fb90504cb329f2cc20d6b78ffcffb3ce4dc6b3d2c667820369d356955ae5") {
                "Maui runtime не совпадает с проверенным private ELF" }
        }
        val PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="sara-high-3.0.0" }.copy(id="maui-sara-high-3.0.0",
                name="Sara · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Sara Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val RISHI_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="rishi-high-2.0.1" }.copy(id="maui-rishi-high-2.0.1",
                name="Rishi · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Rishi Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val KAREN_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="karen-high-3.0.0" }.copy(id="maui-karen-high-3.0.0",
                name="Karen · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Karen Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val KAREN_LEGACY_PROFILE = Profile("maui-karen-high-2.0.0","en-AU","Karen · Maui","Enhanced",
            "ena/karen/embedded-high/2-0-0",listOf(
                DataFile("ena_karen_embedded-high_2-0-0.dat",147066979,"8fecf949b9513601d16042bb2866489d6875da9182b3fcaf44e4e55382eb5223"),
                DataFile("ve_pipeline_ena_karen_22_embedded-high_2-0-0.hdr",3523,"bf72f1c472a47795ec5568600fa9a1867b97a444e813b8a6ab8dcefabed83750")),
            compatibility=Compatibility.VERIFIED,nativeName="Karen",headerLocale="en-AU",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Karen Enhanced legacy voice/VOP2.0.0/CLC19.6: exact own-service WAV6.301s/playback and saved selection100/100/80 confirmed in private9056; original PSOLA archive79ee. Phone/full text coverage not checked.")
        private val TINA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="tina-high-1.1.2" }.copy(id="maui-tina-high-1.1.2",
                name="Tina · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Tina Enhanced проверен после адресного исправления clm. Телефоны и автоматическое mixed-чтение не подтверждены; другой голос или качество не подставляются.")
        }
        private val TINGTING_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="tingting-high-2.1.1" }.copy(id="maui-tingting-high-2.1.1",
                name="Tingting · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Tingting Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val LANA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="lana-high-2.0.0" }.copy(id="maui-lana-high-2.0.0",
                name="Lana · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Lana Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val AURELIE_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="aurelie-high-3.0.0" }.copy(id="maui-aurelie-high-3.0.0",
                name="Aurelie · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Aurelie Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val AUDE_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="aude-high-1.0.0" }.copy(id="maui-aude-high-1.0.0",
                name="Aude · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Aude Enhanced проверен после адресного исправления clm. Телефоны и автоматическое mixed-чтение не подтверждены; другой голос или качество не подставляются.")
        }
        private val MEIJIA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="meijia-premium-2.0.0" }.copy(id="maui-meijia-premium-2.0.0",
                name="Meijia · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Meijia Premium2.0.0 проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val AMELIE_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="amelie-pro-2.0.1" }.copy(id="maui-amelie-pro-2.0.1",
                name="Amelie · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Amelie Enhanced/embedded-pro2.0.1 проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val LUCA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="luca-high-3.0.0" }.copy(id="maui-luca-high-3.0.0",
                name="Luca · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Luca Enhanced проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val FANGFANG_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="fangfang-premium-2.0.0" }.copy(id="maui-fangfang-premium-2.0.0",
                name="Fangfang · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Fangfang Premium проверен на стенде. Телефоны и все возможности backend не подтверждены; другой голос или качество не подставляются.")
        }
        private val YUNA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="yuna-high-7.1.0" }.copy(id="maui-yuna-high-7.1.0",
                name="Yuna · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Yuna Enhanced7.1.0, WAV/playback и сохранённый выбор проверены на стенде. Это PSOLA, не neural; телефоны и все тексты не подтверждены. Другой голос не подставляется.")
        }
        private val THOMAS_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="thomas-high-3.0.0" }.copy(id="maui-thomas-high-3.0.0",
                name="Thomas · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Экспериментальный Maui2303: короткий системный синтез Thomas Enhanced3.0.0/CLC24, WAV/playback и сохранённый выбор проверены на стенде. Это PSOLA, не neural; телефоны и все тексты не подтверждены. Другой голос не подставляется.")
        }
        private val AUDREY_PROFILE:Profile by lazy {
            Profile("maui-audrey-high-2.2.0","fr-FR","Audrey · Maui","Enhanced",
                "frf/audrey-ml/embedded-high/2-2-0",listOf(
                    DataFile("frf_audrey-ml_embedded-high_2-2-0.dat",273590838L,
                        "72e7a90641df220c550b95efded6f3621730ff8b57a0afeea9fe94df8fb98d4a"),
                    DataFile("ve_pipeline_frf_audrey-ml_22_embedded-high_2-2-0.hdr",3964L,
                        "ca6c1eda652bc033cb88d2825fed1d50b246a03e8e72020497b650d24ae454f2")),
                compatibility=Compatibility.EXPERIMENTAL,nativeName="Audrey-Ml",
                operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
                limitation="Audrey Enhanced2.2.0/CLC24: короткий системный Android WAV12,781с/playback и сохранённый выбор подтверждены в200. Неизменённые DAT/HDR; это PSOLA, не neural.")
        }
        private val YURI_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="yuri-high-2.0.0" }.copy(id="maui-yuri-high-2.0.0",
                name="Yuri · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Yuri Enhanced2.0.0: exact system-service WAV8,328с/playback и сохранённый выбор подтверждены в253 через Maui2303. DAT/HDR не изменены; отказ Vocalizer относится к другому пути.")
        }
        private val YURI_LEGACY_PROFILE=Profile("maui-yuri-high-legacy-2.0.0","ru-RU","Yuri · Maui VOP 2.0.1","Enhanced",
            "rur/yuri/embedded-high/2-0-1",listOf(
                DataFile("rur_yuri_embedded-high_2-0-1.dat",52471262,"c7fb1b9d665bfec5cc266e8b77bc6e0bce09d8eb06758e05f1b5ef07bdd7a522"),
                DataFile("ve_pipeline_rur_yuri_22_embedded-high_2-0-1.hdr",3588,"165c4d4bd600dc72625c76774aad67e38506442fdbe96cfba5b90ce0354ca64c")),
            compatibility=Compatibility.VERIFIED,nativeName="Yuri",headerLocale="ru-RU",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Voice 2.0.0 / VOP 2.0.1: exact own-service WAV, playback и автоматический выбор после перезапуска подтверждены на APK9073; ручную смену не имитировали.")
        private val MONICA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="monica-high-3.0.0" }.copy(id="maui-monica-high-3.0.0",
                name="Monica · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Monica Enhanced3.0.0: exact system-service WAV5,270с/playback и сохранённый выбор подтверждены в253 через Maui2303. DAT/HDR не изменены; отказ Vocalizer относится к другому пути.")
        }
        private val AASING_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="aasing-high-1.0.0" }.copy(id="maui-aasing-high-1.0.0",
                name="Aasing · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL,
                limitation="Aasing Enhanced/embedded-pro1.0.0: exact system-service WAV8,382с/playback и сохранённый выбор подтверждены в255 через Maui2303. DAT/HDR не изменены.")
        }
        private val BINBIN_PROFILE = Profile("maui-binbin-high-2.0.1","zh-CN","Binbin · Maui","Enhanced",
            "mnc/binbin-ml/embedded-high/3-1-2",listOf(
                DataFile("mnc_binbin-ml_embedded-high_3-1-2.dat",43329264,"bddad7077ff4ca41ecf8b818c05c36621e5077704c65d1c9681ff31824ec2231"),
                DataFile("ve_pipeline_mnc_binbin-ml_22_embedded-high_3-1-2.hdr",3663,"e7f143bbaaee312b663fddd36bca65f155a05e9b4103e1130edf8285b902f289")),
            compatibility=Compatibility.VERIFIED,nativeName="Binbin-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Binbin Enhanced2.0.1/VOP3.1.2: exact own-service WAV7,907с/playback и сохранённый выбор100/100/80 подтверждены в private9001 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val BOBO_PROFILE = Profile("maui-bobo-high-1.1.0","zh-CN","Bobo · Maui","Enhanced",
            "mnc/bobo-ml/embedded-high/2-1-1",listOf(
                DataFile("mnc_bobo-ml_embedded-high_2-1-1.dat",43005597,"277d5decc2536df87dbeb3a222eb01a38b6cf1f3f3492e31b126b2dbfb8f0539"),
                DataFile("ve_pipeline_mnc_bobo-ml_22_embedded-high_2-1-1.hdr",3712,"98ef26c0958aebdd600a9b797818391217c2b5b9a68f76b57789f9c16f83d8a4")),
            compatibility=Compatibility.VERIFIED,nativeName="Bobo-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Bobo Enhanced1.1.0/VOP2.1.1: exact own-service WAV8,740с/playback и сохранённый выбор100/100/80 подтверждены в private9002 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val CATARINA_PROFILE = Profile("maui-catarina-high-2.0.0","pt-PT","Catarina · Maui","Enhanced",
            "ptp/catarina/embedded-high/2-0-0",listOf(
                DataFile("ptp_catarina_embedded-high_2-0-0.dat",56799766,"04372a885e2bc74cbbb0c6f6354488f5fd9ff3190fa171e81eef8c43f939f269"),
                DataFile("ve_pipeline_ptp_catarina_22_embedded-high_2-0-0.hdr",3616,"977d4f66c85a10284835e601fac70b6bb2974fe7235dcf8ea0abf189faa5c278")),
            compatibility=Compatibility.VERIFIED,nativeName="Catarina",headerLocale="pt-PT",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Catarina Enhanced2.0.0/VOP2.0.0: exact own-service WAV7,094с/playback и сохранённый выбор100/100/80 подтверждены в private9003 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val CHANTAL_PROFILE = Profile("maui-chantal-high-2.1.0","fr-CA","Chantal · Maui","Enhanced",
            "frc/chantal/embedded-high/2-1-0",listOf(
                DataFile("frc_chantal_embedded-high_2-1-0.dat",53320863,"b04a605210a2534b21f9078b14dda07ae19349e829e3b2e478854457df48b564"),
                DataFile("ve_pipeline_frc_chantal_22_embedded-high_2-1-0.hdr",3644,"b158a401307c50791bcaf8d983cd81a1057732eb9f6351fe5145e245ac5f15d7")),
            compatibility=Compatibility.VERIFIED,nativeName="Chantal",headerLocale="fr-CA",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Chantal Enhanced2.1.0/VOP2.1.0: exact own-service WAV7,270с/playback и сохранённый выбор100/100/80 подтверждены в private9004 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val CLAIRE_PROFILE = Profile("maui-claire-high-2.0.0","nl-NL","Claire · Maui","Enhanced",
            "dun/claire-ml/embedded-high/3-0-2",listOf(
                DataFile("dun_claire-ml_embedded-high_3-0-2.dat",224768379,"43fa6469ca444bc1927c74377e9a888ecaba1f9dd3b87b92730db0d7f408e7fb"),
                DataFile("ve_pipeline_dun_claire-ml_22_embedded-high_3-0-2.hdr",3745,"1cbf63057d86d19de6f7ab81be3fc42da9ab3a028dbcfcec5f412964116559eb")),
            compatibility=Compatibility.VERIFIED,nativeName="Claire-Ml",headerLocale="nl-NL",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Claire Enhanced2.0.0/VOP3.0.2: exact own-service WAV6,829с/playback и сохранённый выбор100/100/80 подтверждены в private9004 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val DANIEL_PROFILE = Profile("maui-daniel-high-2.0.0","en-GB","Daniel · Maui","Enhanced",
            "eng/daniel/embedded-high/2-0-1",listOf(
                DataFile("eng_daniel_embedded-high_2-0-1.dat",170377488,"66f95ef662329cfa4d5d103958cdb7a582e6d237031df8425a0e9b5bc85d42ba"),
                DataFile("ve_pipeline_eng_daniel_22_embedded-high_2-0-1.hdr",3638,"6584b5f9ef1792f573ddaaf95b8bd2fcfd2681200853d6be879d133dcdb26298")),
            compatibility=Compatibility.VERIFIED,nativeName="Daniel",headerLocale="en-GB",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Daniel Enhanced2.0.0/VOP2.0.1: exact own-service WAV6,296с/playback и сохранённый выбор100/100/80 подтверждены в private9005 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val EMMA_PROFILE = Profile("maui-emma-high-5.0.0","it-IT","Emma · Maui","Enhanced",
            "iti/emma/embedded-high/5-0-1",listOf(
                DataFile("iti_emma_embedded-high_5-0-1.dat",219255800,"72d7825a321684f42931eb603d021530b7864aec17a0a33c1b8a56907a110b7f"),
                DataFile("ve_pipeline_iti_emma_22_embedded-high_5-0-1.hdr",3814,"289697b1e0ceba9acae1baada37a2d96f68b2c3b313b2cddf067db21e8428e36")),
            compatibility=Compatibility.VERIFIED,nativeName="Emma",headerLocale="it-IT",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Emma Enhanced5.0.0/VOP5.0.1: exact own-service WAV6,046с/playback и сохранённый выбор100/100/80 подтверждены в private9005 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val EMMA_LEGACY_PROFILE = Profile("maui-emma-high-2.0.1","it-IT","Emma · Maui","Enhanced",
            "iti/emma/embedded-high/2-0-1",listOf(
                DataFile("iti_emma_embedded-high_2-0-1.dat",215351125,"95c421e3cf4490682fd7049be86ac247a6473fcd3c881e19f69f6c61e71de2f6"),
                DataFile("ve_pipeline_iti_emma_22_embedded-high_2-0-1.hdr",3823,"7328bf4ddf451b840b9e94685d74711cec46ca749481811ebb174f0c57620973")),
            compatibility=Compatibility.VERIFIED,nativeName="Emma",headerLocale="it-IT",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9054; pending runtime recheck in this recovery.")
        private val EVAN_PROFILE = Profile("maui-evan-high-1.0.1","en-US","Evan · Maui","Enhanced",
            "enu/evan/embedded-high/2-0-1",listOf(
                DataFile("enu_evan_embedded-high_2-0-1.dat",290835093,"772781109c6cdca53eb8f79aec121a10ab0a0eec15031f091de35c0fc66dd5e8"),
                DataFile("ve_pipeline_enu_evan_22_embedded-high_2-0-1.hdr",3585,"76970f41d4919ce646f1c54c242956872a2508be99813ca7b77997a14e3d967b")),
            compatibility=Compatibility.VERIFIED,nativeName="Evan",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Evan Enhanced1.0.1/VOP2.0.1: exact own-service WAV5,871с/playback и сохранённый выбор100/100/80 подтверждены в private9005 через Maui2303. Телефон и полный охват текстов не проверены.")
        private val FEDERICA_PREMIUM_PROFILE = Profile("maui-federica-premium-2.0.0","it-IT","Federica · Maui","Premium",
            "iti/federica-ml/embedded-premium/2-0-1",listOf(
                DataFile("iti_federica-ml_embedded-premium_2-0-1.dat",197527978,"14bd1d5215d8df65c471081724f5f6995f3fd345625eb2aca31c1a61c770b11b"),
                DataFile("ve_pipeline_iti_federica-ml_22_embedded-premium_2-0-1.hdr",4508,"29e222f0750f1a7dcc981b708cf9bbd628a0e297e4864d471a5e048e653186b4")),
            compatibility=Compatibility.VERIFIED,nativeName="Federica-Ml",headerLocale="it-IT",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Federica Premium2.0.0/VOP2.0.1/BET5: exact own-service WAV7.488s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; Enhanced remains separate.")
        private val FEDERICA_PROFILE = Profile("maui-federica-high-3.0.0","it-IT","Federica · Maui","Enhanced",
            "iti/federica-ml/embedded-high/3-0-0",listOf(
                DataFile("iti_federica-ml_embedded-high_3-0-0.dat",155740850,"5e893ee5ddbf7ef0778813c3e1081da75380ebe8049e3383d58c5e7b9b19dc32"),
                DataFile("ve_pipeline_iti_federica-ml_22_embedded-high_3-0-0.hdr",4251,"9f74c7fdd83850df6e3dce674da02c8a0755ce5df3e2aa1f64ca472233241456")),
            compatibility=Compatibility.VERIFIED,nativeName="Federica-Ml",headerLocale="it-IT",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Federica Enhanced3.0.0/VOP3.0.0: exact own-service WAV6,737с/playback и сохранённый выбор100/100/80 подтверждены в private9006. Не результат Premium.")
        private val FELIPE_PROFILE = Profile("maui-felipe-high-1.0.0","pt-BR","Felipe · Maui","Enhanced",
            "ptb/felipe/embedded-high/1-1-3",listOf(
                DataFile("ptb_felipe_embedded-high_1-1-3.dat",46814327,"64b54cd588cbece87ebe16f029dc2fb3e9d7be787f871a0c6e2a96186545a77c"),
                DataFile("ve_pipeline_ptb_felipe_22_embedded-high_1-1-3.hdr",3625,"9747968cc4b69b58b5b91a00eac423ac540ec9a98659d6d13627b5f4edcc9648")),
            compatibility=Compatibility.VERIFIED,nativeName="Felipe",headerLocale="pt-BR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Felipe Enhanced1.0.0/VOP1.1.3: exact own-service WAV6,256с/playback и сохранённый выбор100/100/80 подтверждены в private9006.")
        private val FERNANDA_PROFILE = Profile("maui-fernanda-high-2.0.0","pt-BR","Fernanda · Maui","Enhanced",
            "ptb/fernanda/embedded-pro/2-0-0",listOf(
                DataFile("ptb_fernanda_embedded-pro_2-0-0.dat",42735030,"4330a9f2b074009a8f84906acf4fafc4fabd33ed6772006bc5dbba32e3aa522f"),
                DataFile("ve_pipeline_ptb_fernanda_22_embedded-pro_2-0-0.hdr",3634,"0d734155904a2eb948faa0329e5f3edfcb9e25fdb55285782c0ef2e8d051712a")),
            compatibility=Compatibility.VERIFIED,nativeName="Fernanda",headerLocale="pt-BR",
            operatingPoint="embedded-pro",backend=Backend.MAUI_RESEARCH,
            limitation="Fernanda Enhanced2.0.0/VOP2.0.0: exact own-service WAV6,626с/playback и сохранённый выбор100/100/80 подтверждены в private9006; исходный point embedded-pro, не подмена качества.")
        private val FERNANDA_LEGACY_PROFILE = Profile("maui-fernanda-high-legacy-1.0.0","pt-BR","Fernanda · Maui","Enhanced",
            "ptb/fernanda/embedded-high/1-1-4",listOf(
                DataFile("ptb_fernanda_embedded-high_1-1-4.dat",46027008,"a316c4de41e37bc075ca4411b74bb4dbd5a0c8b6e119dd83eb0b6bb22a7e1d77"),
                DataFile("ve_pipeline_ptb_fernanda_22_embedded-high_1-1-4.hdr",3637,"b01e77587383748677e233fb489b08add4310210d9fd3336b96311c894fe17a8")),
            compatibility=Compatibility.VERIFIED,nativeName="Fernanda",headerLocale="pt-BR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9065; pending runtime recheck in this recovery.")
        private val FUNG_PROFILE = Profile("maui-fung-premium-2.0.0","zh-HK","Fung · Maui","Premium",
            "cah/fung-ml/embedded-premium/1-0-0",listOf(
                DataFile("cah_fung-ml_embedded-premium_1-0-0.dat",54496803,"434ea3f4890fe8867526e295b77b96f6ba0e07c642416fd59aef4211e6a386b5"),
                DataFile("ve_pipeline_cah_fung-ml_22_embedded-premium_1-0-0.hdr",3554,"a620c7a1fb9e1948161cb283b12d4e5f390719277107562f3b43aa22e58048c3")),
            compatibility=Compatibility.VERIFIED,nativeName="Fung-Ml",headerLocale="yue-HK",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Fung Premium2.0.0/VOP1.0.0: exact own-service WAV5,469с/playback и сохранённый выбор100/100/80 подтверждены в private9008 через Maui2303/BET6; API zh-HK, HDR yue-HK. Не результат Enhanced.")
        private val HAN_PREMIUM_PROFILE = Profile("maui-han-premium-1.0.0","zh-CN","Han · Maui","Premium",
            "mnc/han-ml/embedded-premium/1-0-1",listOf(
                DataFile("mnc_han-ml_embedded-premium_1-0-1.dat",60192288,"cc8c4d95b4470df9a9f22786c32250035683c92ebcb2e01ffde46ae2ee344594"),
                DataFile("ve_pipeline_mnc_han-ml_22_embedded-premium_1-0-1.hdr",3686,"e474431dc8d7a218284cc61265cffa4c6d9dcfa7d6540fb5cd0a30ca6be0ffcd")),
            compatibility=Compatibility.VERIFIED,nativeName="Han-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Han Premium1.0.0/VOP1.0.1: exact own-service WAV7,467с/playback и сохранённый выбор100/100/80 подтверждены в private9008 через Maui2303/BET6; HDR cmn-CN. Не результат Enhanced.")
        private val HAN_PROFILE = Profile("maui-han-high-2.0.0","zh-CN","Han · Maui","Enhanced",
            "mnc/han-ml/embedded-high/2-1-2",listOf(
                DataFile("mnc_han-ml_embedded-high_2-1-2.dat",43715618,"b53603f24f40d1534ef9a09b75132c07c9c9b7dac3a794dfaa51ab9e73cd2b66"),
                DataFile("ve_pipeline_mnc_han-ml_22_embedded-high_2-1-2.hdr",3648,"162c694cf7189aa5d3b27c06b80bd55572f3cb00ec6b63592b226d984a0ccdd0")),
            compatibility=Compatibility.VERIFIED,nativeName="Han-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Han Enhanced2.0.0/VOP2.1.2: exact own-service WAV6,884с/playback и сохранённый выбор100/100/80 подтверждены в private9008 через Maui2303/BET3; HDR cmn-CN. Не результат Premium.")
        private val ISABELA_PROFILE = Profile("maui-isabela-high-1.0.1","es-AR","Isabela · Maui","Enhanced",
            "spa/isabela/embedded-high/1-0-5",listOf(
                DataFile("spa_isabela_embedded-high_1-0-5.dat",116262053,"62e09d913ea7476e302ac86cf0721be48da8c12bf32f0e96500d62eb2f5019fa"),
                DataFile("ve_pipeline_spa_isabela_22_embedded-high_1-0-5.hdr",3623,"96d853e4ce414c8a277248ae7b28a858f60646174654db4da8b46fdb5df6c7df")),
            compatibility=Compatibility.VERIFIED,nativeName="Isabela",headerLocale="es-AR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Isabela Enhanced1.0.1/VOP1.0.5: exact own-service WAV6,831с/playback и сохранённый выбор100/100/80 подтверждены в private9008 через Maui2303/PSOLA; es-AR.")
        private val JINA_PREMIUM_PROFILE = Profile("maui-jina-premium-1.0.0","ko-KR","Jina · Maui","Premium",
            "kok/jina/embedded-premium/1-0-0",listOf(
                DataFile("kok_jina_embedded-premium_1-0-0.dat",279091155,"d88e1153be3a8ff93158d2203554d5d97438b99310ce50ad72672bce4ad48e60"),
                DataFile("ve_pipeline_kok_jina_22_embedded-premium_1-0-0.hdr",3481,"f1a38653dd5734869c79cbc2c3cda92f92dd403f5f4435760c73cbdfebcffe47")),
            compatibility=Compatibility.VERIFIED,nativeName="Jina",headerLocale="ko-KR",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Jina Premium1.0.0/VOP1.0.0/BET5: exact own-service WAV7.427s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Enhanced/legacy remains separate; phone/full-text coverage not checked.")
        private val JINA_PROFILE = Profile("maui-jina-high-4.0.1","ko-KR","Jina · Maui","Enhanced",
            "kok/jina/embedded-high/3-2-0",listOf(
                DataFile("kok_jina_embedded-high_3-2-0.dat",207394732,"59187e3b0e3b077b0497d34e02a79faf51c1ac427d92f61c4efc08713d595fa3"),
                DataFile("ve_pipeline_kok_jina_22_embedded-high_3-2-0.hdr",3471,"2fb313f44e9dc0e1073a46deca24fd7fdb0a7d3296190533cd42392b3434ba84")),
            compatibility=Compatibility.VERIFIED,nativeName="Jina",headerLocale="ko-KR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Jina Enhanced4.0.1/VOP3.2.0: exact own-service WAV6,984с/playback и сохранённый выбор100/100/80 подтверждены в private9009 через Maui2303/PSOLA. Не результат Premium.")
        private val JINA_LEGACY_PROFILE = Profile("maui-jina-high-3.0.1","ko-KR","Jina · Maui","Enhanced",
            "kok/jina/embedded-high/2-0-1",listOf(
                DataFile("kok_jina_embedded-high_2-0-1.dat",226118219,"cced97273ddba751379a3aa5a185ac487eac1ee260886595df520ac2028a976c"),
                DataFile("ve_pipeline_kok_jina_22_embedded-high_2-0-1.hdr",3471,"7056dbb409a04faf1c1b464a4ce38d79bb75f4789736f5c589bd4dd081823475")),
            compatibility=Compatibility.VERIFIED,nativeName="Jina",headerLocale="ko-KR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Jina Enhanced legacy voice3.0.1/VOP2.0.1/CLC23.9: exact own-service WAV7,315с/playback и сохранённый выбор100/100/80 подтверждены в private9060 через Maui2303/PSOLA; native/system SHA совпали.")
        private val JOELLE_PROFILE = Profile("maui-joelle-high-1.0.0","en-US","Joelle · Maui","Enhanced",
            "enu/joelle/embedded-high/2-2-1",listOf(
                DataFile("enu_joelle_embedded-high_2-2-1.dat",143146628,"cf1946a454b8fdb15a58b08c12e0a8db22e4c457a842b5f3278fffc06908533c"),
                DataFile("ve_pipeline_enu_joelle_22_embedded-high_2-2-1.hdr",3921,"24e04bb75ea66687e8c8f35908c897a3b0d8e00aee0940d72c26378247ee34c0")),
            compatibility=Compatibility.VERIFIED,nativeName="Joelle",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Joelle Enhanced1.0.0/VOP2.2.1: exact own-service WAV5,661с/playback и сохранённый выбор100/100/80 подтверждены в private9009 через Maui2303/PSOLA; en-US.")
        private val JUAN_PROFILE = Profile("maui-juan-high-3.0.0","es-MX","Juan · Maui","Enhanced",
            "spm/juan/embedded-high/3-0-0",listOf(
                DataFile("spm_juan_embedded-high_3-0-0.dat",65237911,"3dd35e346d2e198988ee0e38f496f0466c32fd54998da47d2dc3b5ccc124be46"),
                DataFile("ve_pipeline_spm_juan_22_embedded-high_3-0-0.hdr",3624,"94413657f29363e47eb12dace421765a923379328858f1b03612a586499a1297")),
            compatibility=Compatibility.VERIFIED,nativeName="Juan",headerLocale="es-MX",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Juan Enhanced3.0.0/VOP3.0.0: exact own-service WAV6,694с/playback и сохранённый выбор100/100/80 подтверждены в private9009 через Maui2303/PSOLA; es-MX.")
        private val JUAN_LEGACY_PROFILE = Profile("maui-juan-high-2.0.0","es-MX","Juan · Maui","Enhanced",
            "spm/juan/embedded-high/2-0-0",listOf(
                DataFile("spm_juan_embedded-high_2-0-0.dat",59464063,"7eb9152e4f42201c783a7860c8848e672720787f68bfb2b61822310831ba7c7a"),
                DataFile("ve_pipeline_spm_juan_22_embedded-high_2-0-0.hdr",3627,"885585ac93da7f4995fdd935e41b937bf65196ad4a6419bc34c57e2727ae40a3")),
            compatibility=Compatibility.VERIFIED,nativeName="Juan",headerLocale="es-MX",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Juan voice2.0.0/VOP2.0.0/CLC6.5: exact own-service WAV6.528s/playback and saved selection100/100/80 confirmed in private9052; archive5e29 differs from working voice3.0.0. Phone and full text coverage not checked.")
        private val KATE_PROFILE = Profile("maui-kate-high-2.0.0","en-GB","Kate · Maui","Enhanced",
            "eng/kate/embedded-high/2-0-0",listOf(
                DataFile("eng_kate_embedded-high_2-0-0.dat",56373093,"079bba7613832fe53e9fbc71d528f001327281d46286ca904a9f9e2f7bf86f4c"),
                DataFile("ve_pipeline_eng_kate_22_embedded-high_2-0-0.hdr",3630,"661fa810777e38703b3029a4eedce36358b148bce91f5cdbce8d530701823618")),
            compatibility=Compatibility.VERIFIED,nativeName="Kate",headerLocale="en-GB",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Kate Enhanced2.0.0/VOP2.0.0: exact own-service WAV5,836с/playback и сохранённый выбор100/100/80 подтверждены в private9011 через Maui2303/PSOLA. Предыдущая9010 потеряла debug-доставку, не native-отказ.")
        private val KLARA_PROFILE = Profile("maui-klara-high-2.0.0","sv-SE","Klara · Maui","Enhanced",
            "sws/klara/embedded-high/2-0-2",listOf(
                DataFile("sws_klara_embedded-high_2-0-2.dat",47052964,"26dcb59d446bd10dcdb6a4b2ab2f7f35137ab7feecd66c50ca8902832bfd9e3f"),
                DataFile("ve_pipeline_sws_klara_22_embedded-high_2-0-2.hdr",3595,"fb0fc323d6b2897878aad2344015b0e149c6955978ddc0755fe9c2cbd4f211c5")),
            compatibility=Compatibility.VERIFIED,nativeName="Klara",headerLocale="sv-SE",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Klara Enhanced2.0.0/VOP2.0.2: exact own-service WAV6,050с/playback и сохранённый выбор100/100/80 подтверждены в private9011 через Maui2303/PSOLA; sv-SE.")
        private val KRZYSZTOF_PROFILE = Profile("maui-krzysztof-high-2.0.0","pl-PL","Krzysztof · Maui","Enhanced",
            "plp/krzysztof/embedded-high/2-0-0",listOf(
                DataFile("plp_krzysztof_embedded-high_2-0-0.dat",37190243,"8030ab0dabc34b4e210f16439696e0d30e22e037d705dc99d460a0ad67dadf4b"),
                DataFile("ve_pipeline_plp_krzysztof_22_embedded-high_2-0-0.hdr",3611,"94ea04cead5229b2c747450e15241a258b5e73f58cc235e70fe25948e590a237")),
            compatibility=Compatibility.VERIFIED,nativeName="Krzysztof",headerLocale="pl-PL",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Krzysztof Enhanced2.0.0/VOP2.0.0: exact own-service WAV6,660с/playback и сохранённый выбор100/100/80 подтверждены в private9011 через Maui2303/PSOLA; pl-PL.")
        private val LANLAN_PROFILE = Profile("maui-lanlan-high-1.0.1","zh-CN","Lanlan · Maui","Enhanced",
            "mnc/lanlan-ml/embedded-high/1-1-1",listOf(
                DataFile("mnc_lanlan-ml_embedded-high_1-1-1.dat",43575754,"7fbde0f489d8703330214ca0789f124d7c330f85f8649dd5bb92de42b3b4f754"),
                DataFile("ve_pipeline_mnc_lanlan-ml_22_embedded-high_1-1-1.hdr",3665,"6dbd18e5bac43ea9951ee0d617b9724c31dcc9e6f34da18df1edcaa244bca514")),
            compatibility=Compatibility.VERIFIED,nativeName="Lanlan-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Lanlan Enhanced1.0.1/VOP1.1.1: exact own-service WAV8,526с/playback и сохранённый выбор100/100/80 подтверждены в private9011 через Maui2303/BET3; API zh-CN, HDR cmn-CN.")
        private val LEE_PROFILE = Profile("maui-lee-high-2.0.0","en-AU","Lee · Maui","Enhanced",
            "ena/lee/embedded-high/3-0-0",listOf(
                DataFile("ena_lee_embedded-high_3-0-0.dat",146050567,"1d203701bef570057fd139c0d9efd7b74fe39ebfe8050011355d563cec34ee93"),
                DataFile("ve_pipeline_ena_lee_22_embedded-high_3-0-0.hdr",3511,"499562f8dd15bcf328354dbd8ec36699b1790f03e4856b80746805ad78d90765")),
            compatibility=Compatibility.VERIFIED,nativeName="Lee",headerLocale="en-AU",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Lee Enhanced2.0.0/VOP3.0.0: exact own-service WAV5,854с/playback и сохранённый выбор100/100/80 подтверждены в private9012 через Maui2303/PSOLA; K2 native PCM был ненулевым, но его SHA не совпал с system WAV.")
        private val LEE_LEGACY_PROFILE = Profile("maui-lee-high-legacy-2.0.0","en-AU","Lee · Maui","Enhanced",
            "ena/lee/embedded-high/2-0-0",listOf(
                DataFile("ena_lee_embedded-high_2-0-0.dat",144501683,"4618f036c7430f2b9a5441bf93f585904f39f1224a003c8b006ce9b5f3b5ed45"),
                DataFile("ve_pipeline_ena_lee_22_embedded-high_2-0-0.hdr",3511,"6c5067bf7ddc6b963828b568fcddcbbc4534a0b5b45fafc51c39e1e33d32b652")),
            compatibility=Compatibility.VERIFIED,nativeName="Lee",headerLocale="en-AU",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Lee Enhanced legacy voice2.0.0/VOP2.0.0/CLC19.6: exact own-service WAV5,854с/playback и сохранённый выбор100/100/80 подтверждены в private9059 через Maui2303/PSOLA; native/system SHA совпали.")
        private val LILI_PROFILE = Profile("maui-lili-high-3.0.1","zh-CN","Lili · Maui","Enhanced",
            "mnc/lili-ml/embedded-high/3-4-3",listOf(
                DataFile("mnc_lili-ml_embedded-high_3-4-3.dat",43803093,"05423b043f93c256a16004513d60900d96848aed0a6d25e221c11a66b30d1cb3"),
                DataFile("ve_pipeline_mnc_lili-ml_22_embedded-high_3-4-3.hdr",3655,"45650da98165c4dca172dea896906938bc835252e6f66c7aba9b803af23fb73d")),
            compatibility=Compatibility.VERIFIED,nativeName="Lili-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Lili Enhanced3.0.1/VOP3.4.3: exact own-service WAV8,649с/playback и сохранённый выбор100/100/80 подтверждены в private9013 через Maui2303/BET3; API zh-CN, HDR cmn-CN. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val LILIAN_PROFILE = Profile("maui-lilian-high-4.0.2","zh-CN","Lilian · Maui","Enhanced",
            "mnc/lilian-ml/embedded-high/1-2-2",listOf(
                DataFile("mnc_lilian-ml_embedded-high_1-2-2.dat",43207501,"6a28f8f1e453c308da92da1043217d9ac936eafc97a63b7e9ca4e028d9c19e44"),
                DataFile("ve_pipeline_mnc_lilian-ml_22_embedded-high_1-2-2.hdr",3665,"b78ec224f51dd50801ade729dd0caf90edf740f32a8099b5f2b68d37a87e5be9")),
            compatibility=Compatibility.VERIFIED,nativeName="Lilian-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Lilian Enhanced4.0.2/VOP1.2.2: exact own-service WAV8,474с/playback и сохранённый выбор100/100/80 подтверждены в private9014 через Maui2303/BET3; API zh-CN, HDR cmn-CN. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val LISHENG_PROFILE = Profile("maui-lisheng-high-1.0.1","zh-CN","Lisheng · Maui","Enhanced",
            "mnc/lisheng-ml/embedded-high/2-1-1",listOf(
                DataFile("mnc_lisheng-ml_embedded-high_2-1-1.dat",43251809,"a6577f47559419a6aa0a6ac4b45f8cb7b37f995d4c8a1e107e3e148b20a99d53"),
                DataFile("ve_pipeline_mnc_lisheng-ml_22_embedded-high_2-1-1.hdr",3670,"ac3efe8aa5d99dd2c8d43e8984c6c0c042909925e097adf21d679b47e6db32da")),
            compatibility=Compatibility.VERIFIED,nativeName="Lisheng-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9015; pending runtime recheck in this recovery.")
        private val MAGED_PROFILE = Profile("maui-maged-high-4.0.1","ar-001","Maged · Maui","Enhanced",
            "arw/maged-ml/embedded-high/5-0-0",listOf(
                DataFile("arw_maged-ml_embedded-high_5-0-0.dat",264089562,"77c42c2dc44189fb29c7578e9d8c8695618ffc81189665c28d1a64e87a994b91"),
                DataFile("ve_pipeline_arw_maged-ml_22_embedded-high_5-0-0.hdr",4108,"d3d954e93c1dc5617c6a23aa7cd03d44ec45bdf79c3495bd3648001e6609abad")),
            compatibility=Compatibility.VERIFIED,nativeName="Maged-Ml",headerLocale="arb-001",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Maged Enhanced4.0.1/VOP5.0.0: exact own-service WAV10,305с/playback и сохранённый выбор100/100/80 подтверждены в private9016 через Maui2303/PSOLA; API ar-001, HDR arb-001. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val MAGED_HIGH_LEGACY_PROFILE = Profile("maui-maged-high-4.0.0","ar-001","Maged · Maui","Enhanced",
            "arw/maged-ml/embedded-high/2-0-0",listOf(
                DataFile("arw_maged-ml_embedded-high_2-0-0.dat",260998086,"e7ae6cbb09a80980f440412d462057731faaad728b6222758a18d5acd3556a44"),
                DataFile("ve_pipeline_arw_maged-ml_22_embedded-high_2-0-0.hdr",3673,"71017547b3e091bbe06d05da715ec9f0da5ae208db3c8bc566d71d1b5f24b22a")),
            compatibility=Compatibility.VERIFIED,nativeName="Maged-Ml",headerLocale="arb-001",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Maged Enhanced voice4.0.0/VOP2.0.0/CLC9.5: exact own-service WAV8.621s/playback and saved selection100/100/80 confirmed in private9055. Distinct archive779b, Maui2303/PSOLA; not Premium/BET5. Phone and full text coverage not checked.")
        private val MAGED_PREMIUM_LEGACY_PROFILE = Profile("maui-maged-premium-legacy-1.0.0","ar-001","Maged · Maui","Premium",
            "arw/maged-ml/embedded-premium/1-0-0",listOf(
                DataFile("arw_maged-ml_embedded-premium_1-0-0.dat",314305426,"6a6719206b7045a4b4a541d5a754103922a0a5cba7700603b283958049dc58f2"),
                DataFile("ve_pipeline_arw_maged-ml_22_embedded-premium_1-0-0.hdr",3683,"841af2308275befa44b14cee4d41c8af9c6e1bd039d4fd7d6a87a8fc118e81ea")),
            compatibility=Compatibility.VERIFIED,nativeName="Maged-Ml",headerLocale="arb-001",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Maged Premium legacy1.0.0/VOP1.0.0/BET5: exact own-service WAV11.224s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val MALCOLM_PROFILE = Profile("maui-malcolm-high-2.0.0","en-GB","Malcolm · Maui","Enhanced",
            "eng/malcolm/embedded-high/5-0-0",listOf(
                DataFile("eng_malcolm_embedded-high_5-0-0.dat",131057953,"34b3a619cb250656c851029b48045d7a9c18a3601d4e49ca38a85c3bb7c7001d"),
                DataFile("ve_pipeline_eng_malcolm_22_embedded-high_5-0-0.hdr",3644,"1fe38f06b5ad0ac3f273536fe2ac8bd67fad4766d91e55a5b836dcc17bb24dff")),
            compatibility=Compatibility.VERIFIED,nativeName="Malcolm",headerLocale="en-GB",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Malcolm Enhanced2.0.0/VOP5.0.0: exact own-service WAV5,605с/playback и сохранённый выбор100/100/80 подтверждены в private9017 через Maui2303/PSOLA; en-GB. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val MARIAM_PROFILE = Profile("maui-mariam-high-1.1.0","ar-001","Mariam · Maui","Enhanced",
            "arg/mariam/embedded-high/4-0-0",listOf(
                DataFile("arg_mariam_embedded-high_4-0-0.dat",130825488,"120fb5435eda23d00bf7c23563f38be8d370383236ce8763cbd34563e3cb8f87"),
                DataFile("ve_pipeline_arg_mariam_22_embedded-high_4-0-0.hdr",4084,"fcdf78db6f18c2f507aeff5ae42c0c4c7881f963806074314a80aaf63ae7512a")),
            compatibility=Compatibility.VERIFIED,nativeName="Mariam",headerLocale="arb-146",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Mariam Enhanced1.1.0/VOP4.0.0: exact own-service WAV9,001с/playback и сохранённый выбор100/100/80 подтверждены в private9018 через Maui2303/PSOLA; API ar-001, HDR arb-146. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val MARIAM_LEGACY_PROFILE = Profile("maui-mariam-high-1.0.0","ar-001","Mariam · Maui","Enhanced",
            "arg/mariam/embedded-high/1-0-3",listOf(
                DataFile("arg_mariam_embedded-high_1-0-3.dat",126588253,"6d57e35422440d5bcde1d5f9fdb9175de79902bb13415ff27830fe0eebe43c33"),
                DataFile("ve_pipeline_arg_mariam_22_embedded-high_1-0-3.hdr",3653,"91dc1ba10880d38e4f9e5afd58e5f22d5b1b9236194192d95ea43d687fb2e0e2")),
            compatibility=Compatibility.VERIFIED,nativeName="Mariam",headerLocale="arb-146",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9057; pending runtime recheck in this recovery.")
        private val MARISOL_PROFILE = Profile("maui-marisol-high-3.1.1","es-ES","Marisol · Maui","Enhanced",
            "spe/marisol-ml/embedded-pro/3-1-3",listOf(
                DataFile("spe_marisol-ml_embedded-pro_3-1-3.dat",75655111,"2d7470eb7ef1a873d70ea1707fa1b519428af27263c943547439180da4f51a14"),
                DataFile("ve_pipeline_spe_marisol-ml_22_embedded-pro_3-1-3.hdr",3825,"365647bd797bdcce926e3e0355cf621f73ffc41a967902f7d8b95f7c42eff1cc")),
            compatibility=Compatibility.VERIFIED,nativeName="Marisol-Ml",headerLocale="es-ES",
            operatingPoint="embedded-pro",backend=Backend.MAUI_RESEARCH,
            limitation="Marisol Enhanced3.1.1/VOP3.1.3: exact own-service WAV5,728с/playback и сохранённый выбор100/100/80 подтверждены в private9019 через Maui2303/PSOLA; es-ES/embedded-pro. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val MARISOL_LEGACY_PROFILE = Profile("maui-marisol-high-4.0.0","es-ES","Marisol · Maui","Enhanced",
            "spe/marisol-ml/embedded-high/3-0-0",listOf(
                DataFile("spe_marisol-ml_embedded-high_3-0-0.dat",145047964,"c12c7cf40152a57f5d165d24f25096edcc5c90c8bfc8af706cbc856599c20605"),
                DataFile("ve_pipeline_spe_marisol-ml_22_embedded-high_3-0-0.hdr",3766,"27938606baca722d189cac64943b03b42c70b631953718370b3bddbc9e8ecf0d")),
            compatibility=Compatibility.EXPERIMENTAL,nativeName="Marisol-Ml",headerLocale="es-ES",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Marisol voice4.0.0/VOP3.0.0/CLC6.5: exact own-service WAV6.055s/playback confirmed in private9051; saved selection blocked by System UI ANR focus. Distinct archive4e1c/embedded-high; phone and full text coverage not checked.")
        private val MINSU_PROFILE = Profile("maui-minsu-high-1.0.0","ko-KR","Minsu · Maui","Enhanced",
            "kok/minsu/embedded-high/2-0-1",listOf(
                DataFile("kok_minsu_embedded-high_2-0-1.dat",118193584,"60fd22bf7695091ae1f050d06133284f0f8cda97fd808b79e5f078ba0f319302"),
                DataFile("ve_pipeline_kok_minsu_22_embedded-high_2-0-1.hdr",3497,"3a3e23b4e450e5d7add0c21fb817b4a0ded367325c088228cf43da488614acee")),
            compatibility=Compatibility.VERIFIED,nativeName="Minsu",headerLocale="ko-KR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Minsu Enhanced1.0.0/VOP2.0.1: exact own-service WAV7,019с/playback и сохранённый выбор100/100/80 подтверждены в private9020 через Maui2303/PSOLA; ko-KR. K2 native PCM ненулевой, SHA отличается от system WAV.")
        private val MONTSERRAT_PROFILE = Profile("maui-montserrat-high-2.0.1","ca-ES","Montserrat · Maui","Enhanced",
            "cae/montserrat/embedded-high/2-0-1",listOf(
                DataFile("cae_montserrat_embedded-high_2-0-1.dat",33931439,"dbabe8829eeebfef04b21f56479d0e9d75b745f384db50def01190668858b80d"),
                DataFile("ve_pipeline_cae_montserrat_22_embedded-high_2-0-1.hdr",3620,"8f17488cf5b3555f45eb3683fe3270f31570f9bbac1fd1ce492baccfd82ed704")),
            compatibility=Compatibility.VERIFIED,nativeName="Montserrat",headerLocale="ca-ES",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Montserrat Enhanced: exact own-service WAV5,831с/playback и сохранённый выбор100/100/80 подтверждены в private9021 через Maui2303/PSOLA. Native/system WAV совпали на одинаковом тексте; телефон не проверен.")
        private val NARISA_PROFILE = Profile("maui-narisa-high-1.1.0","th-TH","Narisa · Maui","Enhanced",
            "tht/narisa/embedded-high/1-0-1",listOf(
                DataFile("tht_narisa_embedded-high_1-0-1.dat",116303824,"dbcef631292edf5737af8b42fde6795d4da7e49cf2199429bb191fc96d3edd41"),
                DataFile("ve_pipeline_tht_narisa_22_embedded-high_1-0-1.hdr",3503,"b11753532a455ca6cc818ff94a02881a649c8667873d2c456f587a4b79f172c8")),
            compatibility=Compatibility.VERIFIED,nativeName="Narisa",headerLocale="th-TH",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Narisa Enhanced: exact own-service WAV9,211с/playback и сохранённый выбор100/100/80 подтверждены в private9021 через Maui2303/PSOLA. Native/system WAV совпали на одинаковом тексте; телефон не проверен.")
        private val NATHAN_PROFILE = Profile("maui-nathan-high-2.0.0","en-US","Nathan · Maui","Enhanced",
            "enu/nathan/embedded-high/3-0-0",listOf(
                DataFile("enu_nathan_embedded-high_3-0-0.dat",136362494,"19dbf9b0b1eabd0b6eaff48326b0fd8e4f611bd9d4a6170008ad1c211ac88c8d"),
                DataFile("ve_pipeline_enu_nathan_22_embedded-high_3-0-0.hdr",3637,"21ae454181f69b0eaeda5ab578dcd3b8d7b12e7beb0bd710ffaa999a046c219f")),
            compatibility=Compatibility.VERIFIED,nativeName="Nathan",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Nathan Enhanced: exact own-service WAV5,604с/playback и сохранённый выбор100/100/80 подтверждены в private9021 через Maui2303/PSOLA. Native/system WAV совпали на одинаковом тексте; телефон не проверен.")
        private val NATHAN_LEGACY_PROFILE = Profile("maui-nathan-high-1.0.0","en-US","Nathan · Maui","Enhanced",
            "enu/nathan/embedded-high/2-0-0",listOf(
                DataFile("enu_nathan_embedded-high_2-0-0.dat",137122233,"69821aa9e8eaaa57602a46a90a676de224496dc371181aa335298bd103145199"),
                DataFile("ve_pipeline_enu_nathan_22_embedded-high_2-0-0.hdr",3596,"daf556f75da416e4ace709b726f555c6207b58e4f667f8ed32b117cea21d7257")),
            compatibility=Compatibility.VERIFIED,nativeName="Nathan",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Nathan voice1.0.0/VOP2.0.0/CLC14.7: exact own-service WAV5.224s/playback and saved selection100/100/80 confirmed in private9053; archive6192 differs from working voice2.0.0/VOP3.0.0. Phone and full text coverage not checked.")
        private val NICOLAS_PROFILE = Profile("maui-nicolas-high-2.0.0","fr-CA","Nicolas · Maui","Enhanced",
            "frc/nicolas/embedded-high/2-0-0",listOf(
                DataFile("frc_nicolas_embedded-high_2-0-0.dat",46152372,"74d9f2c8583963da1e14378586e09b1c243da30d926fdc6d7a741f0ea184f5e2"),
                DataFile("ve_pipeline_frc_nicolas_22_embedded-high_2-0-0.hdr",3642,"35b3c477143101b7fd5f463fb5e13d81b09da00ce65bdc40a7c65702132026ee")),
            compatibility=Compatibility.VERIFIED,nativeName="Nicolas",headerLocale="fr-CA",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Nicolas Enhanced: exact own-service WAV6,071с/playback и сохранённый выбор100/100/80 подтверждены в private9022 через Maui2303/PSOLA. Native/system WAV совпали на одинаковом тексте; телефон не проверен.")
        private val NOELLE_PROFILE = Profile("maui-noelle-high-1.0.0","en-US","Noelle · Maui","Enhanced",
            "enu/noelle/embedded-high/2-2-1",listOf(
                DataFile("enu_noelle_embedded-high_2-2-1.dat",145994564,"36500d79f026652f14fd18dc21e56fcb170392bc6fc29a92b99343a089c27716"),
                DataFile("ve_pipeline_enu_noelle_22_embedded-high_2-2-1.hdr",3921,"000c0879b43594236a25c8084a0599ed909783e8fd9f465bacacf18fafed5886")),
            compatibility=Compatibility.VERIFIED,nativeName="Noelle",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Noelle Enhanced: exact own-service WAV5,495с/playback и сохранённый выбор100/100/80 подтверждены в private9022 через Maui2303/PSOLA. Native/system WAV совпали на одинаковом тексте; телефон не проверен.")
        private val NORA_PROFILE = Profile("maui-nora-high-4.0.0","nb-NO","Nora · Maui","Enhanced",
            "non/nora/embedded-high/3-0-0",listOf(
                DataFile("non_nora_embedded-high_3-0-0.dat",65040736,"9af00fc862b0c6798a2375926e11472bf7bfec09a20d45cd82f6ebf9afcbda9d"),
                DataFile("ve_pipeline_non_nora_22_embedded-high_3-0-0.hdr",3985,"b907a4b0bde7c58396839fe63e6c63fe42e1243674e4d61aacad813f7b81623c")),
            compatibility=Compatibility.VERIFIED,nativeName="Nora",headerLocale="nb-NO",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Nora Enhanced: exact own-service WAV6,008с/playback и сохранённый выбор100/100/80 подтверждены в private9022 через Maui2303/PSOLA. Native/system WAV совпали на одинаковом тексте; телефон не проверен.")
        private val NURI_PROFILE = Profile("maui-nuri-high-1.0.0","ko-KR","Nuri · Maui","Enhanced",
            "kok/nuri-ml/embedded-high/1-0-2",listOf(
                DataFile("kok_nuri-ml_embedded-high_1-0-2.dat",195688709,"ead4c7b4497e298174e42e731d8c21e5fccf9a28c87c403f1c618c4594eec198"),
                DataFile("ve_pipeline_kok_nuri-ml_22_embedded-high_1-0-2.hdr",3626,"9534e97b60e1bba8b3d5b7243329c308ef4ea808be6f964345d2c4546a832437")),
            compatibility=Compatibility.VERIFIED,nativeName="Nuri-Ml",headerLocale="ko-KR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Nuri Enhanced1.0.0/VOP1.0.2: короткий exact Android-синтез, WAV/playback и сохранённый выбор проверены; телефон и полный охват текстов не подтверждены.")
        private val OSKAR_PROFILE = Profile("maui-oskar-high-2.0.0","sv-SE","Oskar · Maui","Enhanced",
            "sws/oskar/embedded-high/2-0-1",listOf(
                DataFile("sws_oskar_embedded-high_2-0-1.dat",139577788,"6acba263439d3186ca2a44992315c1d72f53e1c460dbb7eeb019faf0b8cb0cec"),
                DataFile("ve_pipeline_sws_oskar_22_embedded-high_2-0-1.hdr",3948,"b648eb570b9b79f9d0ae1c0cc6c47dd581bacfe782905604f3126131ed9b3694")),
            compatibility=Compatibility.VERIFIED,nativeName="Oskar",headerLocale="sv-SE",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Oskar Enhanced2.0.0/VOP2.0.1: короткий exact Android-синтез, WAV/playback и сохранённый выбор проверены; телефон и полный охват текстов не подтверждены.")
        private val OSKAR_LEGACY_PROFILE = Profile("maui-oskar-high-1.0.0","sv-SE","Oskar · Maui","Enhanced",
            "sws/oskar/embedded-high/1-0-3",listOf(
                DataFile("sws_oskar_embedded-high_1-0-3.dat",138278615,"6c8bb5b65e9eb9aae396fdceda60810330636774cc8f3f8428ea31b0a29c7e2a"),
                DataFile("ve_pipeline_sws_oskar_22_embedded-high_1-0-3.hdr",3594,"778ef0b584dc2791a10e5902cd9058f668c4bde9222216c84ebd7fdc1d794f06")),
            compatibility=Compatibility.VERIFIED,nativeName="Oskar",headerLocale="sv-SE",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9058; pending runtime recheck in this recovery.")
        private val OTOYA_PROFILE = Profile("maui-otoya-high-1.0.0","ja-JP","Otoya · Maui","Enhanced",
            "jpj/otoya/embedded-high/1-0-1",listOf(
                DataFile("jpj_otoya_embedded-high_1-0-1.dat",101482790,"a6eb647baf6a17054e87cee4a59cbb524c9ae56dcceba0d3d1118c165cc20e6c"),
                DataFile("ve_pipeline_jpj_otoya_22_embedded-high_1-0-1.hdr",3264,"3e8db0aa96f94f399c86e21e6220f4ade2e71dc8b90526e455dec548d057480c")),
            compatibility=Compatibility.VERIFIED,nativeName="Otoya",headerLocale="ja-JP",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Otoya Enhanced1.0.0/VOP1.0.1: короткий exact Android-синтез, WAV/playback и сохранённый выбор проверены; телефон и полный охват текстов не подтверждены.")
        private val PAULINA_PROFILE = Profile("maui-paulina-high-2.0.0","es-MX","Paulina · Maui","Enhanced",
            "spm/paulina/embedded-high/2-0-1",listOf(
                DataFile("spm_paulina_embedded-high_2-0-1.dat",141189716,"d446edba9526fbc41886163d343708f07a13e508b805765daba9f2b8a99fdd22"),
                DataFile("ve_pipeline_spm_paulina_22_embedded-high_2-0-1.hdr",3644,"ac26195e1bac9dc30925115bee0b48b7e40988ecf31dd21a60465e807f4275e6")),
            compatibility=Compatibility.VERIFIED,nativeName="Paulina",headerLocale="es-MX",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Paulina Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9024; телефон и полный охват текстов не проверены.")
        private val PETRA_PREMIUM_PROFILE = Profile("maui-petra-premium-2.0.0","de-DE","Petra · Maui","Premium",
            "ged/petra-ml/embedded-premium/6-2-0",listOf(
                DataFile("ged_petra-ml_embedded-premium_6-2-0.dat",404306750,"ba5ae5a7c67ad4847bf15df220a95e1a8a8c82f8e774509e941c4d47a8a3a07f"),
                DataFile("ve_pipeline_ged_petra-ml_22_embedded-premium_6-2-0.hdr",3736,"ca1209b33e79bf3d0f083e1247d6da262c0fef258d5527575abbf3cba83da265")),
            compatibility=Compatibility.VERIFIED,nativeName="Petra-Ml",headerLocale="de-DE",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Petra Premium2.0.0/VOP6.2.0/BET5: exact own-service WAV7.049s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val PETRA_PROFILE = Profile("maui-petra-high-3.1.0","de-DE","Petra · Maui","Enhanced",
            "ged/petra-ml/embedded-high/7-3-0",listOf(
                DataFile("ged_petra-ml_embedded-high_7-3-0.dat",323454678,"557dea848acc06bbaea877a4cab5ab8f1f55186dc3fc6ca305e118472b29f346"),
                DataFile("ve_pipeline_ged_petra-ml_22_embedded-high_7-3-0.hdr",3725,"190292a5a9e35d0f5c7953f6bab2b73307bfed1a27debbdc51ee0113412ef5e9")),
            compatibility=Compatibility.VERIFIED,nativeName="Petra-Ml",headerLocale="de-DE",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Petra Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9024; телефон и полный охват текстов не проверены.")
        private val SERENA_PREMIUM_PROFILE = Profile("maui-serena-premium-1.0.0","en-GB","Serena · Maui","Premium",
            "eng/serena/embedded-premium/1-0-1",listOf(
                DataFile("eng_serena_embedded-premium_1-0-1.dat",210765226,"809d05dd32186cf31b88daecb44a9ace8b449c8e67433bb0e41deeec298bbdb9"),
                DataFile("ve_pipeline_eng_serena_22_embedded-premium_1-0-1.hdr",3651,"004f704dc3bab94e5413a16406adec7b6174d1451319a13b4145ee5d4545753a")),
            compatibility=Compatibility.VERIFIED,nativeName="Serena",headerLocale="en-GB",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Serena Premium1.0.0/VOP1.0.1/BET5: exact own-service WAV6.290s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val SERENA_PROFILE = Profile("maui-serena-high-4.0.0","en-GB","Serena · Maui","Enhanced",
            "eng/serena/embedded-high/4-0-1",listOf(
                DataFile("eng_serena_embedded-high_4-0-1.dat",147154486,"9d0ab8a4e3f5891dc0ed8e739312f7a9f71564324a9bd51b96a7fa80a1d1b7cb"),
                DataFile("ve_pipeline_eng_serena_22_embedded-high_4-0-1.hdr",3641,"ddb5c7d7937bdf43193b9a69d504e90dd52391fc32ca93b06c84411274ec9c5e")),
            compatibility=Compatibility.VERIFIED,nativeName="Serena",headerLocale="en-GB",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9024; pending runtime recheck in this recovery.")
        private val SHANSHAN_PROFILE = Profile("maui-shanshan-high-1.0.0","zh-CN","Shanshan · Maui","Enhanced",
            "mnc/shanshan-ml/embedded-high/2-1-1",listOf(
                DataFile("mnc_shanshan-ml_embedded-high_2-1-1.dat",43056627,"86627ab44485cc1bdf6656dc60824e2a9e3105f2b505e8f0402a2eb23f154e25"),
                DataFile("ve_pipeline_mnc_shanshan-ml_22_embedded-high_2-1-1.hdr",3734,"3fad808e9d0a89d11718c9b5c440184ce3b467884b70ccee46ccc3fae1ade0e0")),
            compatibility=Compatibility.VERIFIED,nativeName="Shanshan-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9025; pending runtime recheck in this recovery.")
        private val SHASHA_PROFILE = Profile("maui-shasha-high-2.0.0","zh-CN","Shasha · Maui","Enhanced",
            "mnc/shasha-ml/embedded-high/3-1-2",listOf(
                DataFile("mnc_shasha-ml_embedded-high_3-1-2.dat",43417539,"d78591ab7db2d0e4610dcffe258a5ce45b1488a28f54116c4ceab39ee172354a"),
                DataFile("ve_pipeline_mnc_shasha-ml_22_embedded-high_3-1-2.hdr",3665,"cea037a68e490523b813434ed8d37433762293405dfa0ec41aed0c9dc402fb62")),
            compatibility=Compatibility.VERIFIED,nativeName="Shasha-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9025; pending runtime recheck in this recovery.")
        private val SOLEDAD_PROFILE = Profile("maui-soledad-high-2.0.0","es-CO","Soledad · Maui","Enhanced",
            "spc/soledad/embedded-high/2-0-1",listOf(
                DataFile("spc_soledad_embedded-high_2-0-1.dat",34424302,"25ef37535bce9ac9bc9543163113710d842f1c77134b90e209e7b94804e93ebd"),
                DataFile("ve_pipeline_spc_soledad_22_embedded-high_2-0-1.hdr",3625,"0669898f725e4384b411e310cf5a39371df8253e7e09ea45df3bb5c3e75a41d4")),
            compatibility=Compatibility.VERIFIED,nativeName="Soledad",headerLocale="es-CO",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Soledad Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9025; телефон и полный охват текстов не проверены.")
        private val AVA_PREMIUM_PROFILE = Profile("maui-ava-premium-1.0.0","en-US","Ava · Maui","Premium",
            "enu/ava-ml/embedded-premium/2-0-5",listOf(
                DataFile("enu_ava-ml_embedded-premium_2-0-5.dat",322948291,"c29af69409a48da5d27d68574b12940b73fa1eb304ad743a92f7e9860be99cd6"),
                DataFile("ve_pipeline_enu_ava-ml_22_embedded-premium_2-0-5.hdr",3678,"5f55bd41833ad46472dad9ac065f0cae1cca3354d82c91a04c8d6a33f3e73750")),
            compatibility=Compatibility.VERIFIED,nativeName="Ava-Ml",headerLocale="en-US",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Ava Premium1.0.0/VOP2.0.5/BET5: exact own-service WAV6.557s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val AVA_PROFILE = Profile("maui-ava-high-6.0.0","en-US","Ava · Maui","Enhanced",
            "enu/ava-ml/embedded-high/6-0-0",listOf(
                DataFile("enu_ava-ml_embedded-high_6-0-0.dat",263752004,"0d6da52fa09e71a4bebe2a359f213d9d7c60c482950620db659bb4691fc770e4"),
                DataFile("ve_pipeline_enu_ava-ml_22_embedded-high_6-0-0.hdr",3669,"054fbc7642aaf9c1abbe1a54a9fa6d24b422b551dba9618d964a773d6bb09ecc")),
            compatibility=Compatibility.VERIFIED,nativeName="Ava-Ml",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Ava Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9026; телефон и полный охват текстов не проверены.")
        private val STEPHANIE_PROFILE = Profile("maui-stephanie-high-1.0.0","en-GB","Stephanie · Maui","Enhanced",
            "eng/stephanie/embedded-high/1-0-0",listOf(
                DataFile("eng_stephanie_embedded-high_1-0-0.dat",212372837,"78d5532fbe89113cc8eb821c5114dfd03f9e597b30c4bf043530a1e77593dd9a"),
                DataFile("ve_pipeline_eng_stephanie_22_embedded-high_1-0-0.hdr",3675,"185a62a33b0d5339466556b0fda2dda2b3411559865784af54682710a4f10250")),
            compatibility=Compatibility.VERIFIED,nativeName="Stephanie",headerLocale="en-GB",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Stephanie Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9026; телефон и полный охват текстов не проверены.")
        private val SUSAN_PROFILE = Profile("maui-susan-high-2.0.0","en-US","Susan · Maui","Enhanced",
            "enu/susan/embedded-high/2-0-0",listOf(
                DataFile("enu_susan_embedded-high_2-0-0.dat",54840728,"666f886ecd6bf425278d3864cdab27f7b0b744d5aba8da4793302f6c8e95eaa3"),
                DataFile("ve_pipeline_enu_susan_22_embedded-high_2-0-0.hdr",3591,"23c91c83d9601580d9dbeaaeda698ba6626d1012831edf0b5a20eebea51a2f8b")),
            compatibility=Compatibility.VERIFIED,nativeName="Susan",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Susan Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9026; телефон и полный охват текстов не проверены.")
        private val TAOTAO_PROFILE = Profile("maui-taotao-high-1.0.0","zh-CN","Taotao · Maui","Enhanced",
            "mnc/taotao-ml/embedded-high/2-1-1",listOf(
                DataFile("mnc_taotao-ml_embedded-high_2-1-1.dat",42981272,"2aa48dd973eaca33b8c18158ae80bbc55da9fb7165cd4396dbb9cf8509d98c2a"),
                DataFile("ve_pipeline_mnc_taotao-ml_22_embedded-high_2-1-1.hdr",3663,"699c47afb133db8867eee969bd5b81515deeafc5d18010cfbaf68bcfa064f3e5")),
            compatibility=Compatibility.VERIFIED,nativeName="Taotao-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9027; pending runtime recheck in this recovery.")
        private val TARIK_PROFILE = Profile("maui-tarik-high-2.1.0","ar-001","Tarik · Maui","Enhanced",
            "arw/tarik/embedded-high/2-1-1",listOf(
                DataFile("arw_tarik_embedded-high_2-1-1.dat",38553287,"721f621deee1d5f08980864c2b08fa550820e04eb46b6b4c3be3870b1c61df94"),
                DataFile("ve_pipeline_arw_tarik_22_embedded-high_2-1-1.hdr",3634,"72cfc02c56575d2416da13921f2dd2f3ff419da60939191b57380446a875ed28")),
            compatibility=Compatibility.VERIFIED,nativeName="Tarik",headerLocale="ar-WW",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9027; pending runtime recheck in this recovery.")
        private val TIANTIAN_PROFILE = Profile("maui-tiantian-high-1.0.0","zh-CN","Tiantian · Maui","Enhanced",
            "mnc/tiantian-ml/embedded-high/3-1-1",listOf(
                DataFile("mnc_tiantian-ml_embedded-high_3-1-1.dat",42979658,"796ecbc73146d904b4709254c28f3cb278c836b1cb93ec16a239ca307a03838b"),
                DataFile("ve_pipeline_mnc_tiantian-ml_22_embedded-high_3-1-1.hdr",3645,"6268e6e693df17dc557fe63b92928b13e1a48b50ce02613880767e4dec7b430d")),
            compatibility=Compatibility.VERIFIED,nativeName="Tiantian-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9027; pending runtime recheck in this recovery.")
        private val TOM_PROFILE = Profile("maui-tom-high-3.0.1","en-US","Tom · Maui","Enhanced",
            "enu/tom/embedded-high/4-1-1",listOf(
                DataFile("enu_tom_embedded-high_4-1-1.dat",239000732,"55ff39585a23f0cbdaa09853bb94a8cca0985303db171d5de6d21ede835ca293"),
                DataFile("ve_pipeline_enu_tom_22_embedded-high_4-1-1.hdr",3580,"288d6af7d30b79a84603286c75f65de17dc23cff0bbb332f1328afdd386025f6")),
            compatibility=Compatibility.VERIFIED,nativeName="Tom",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9028; pending runtime recheck in this recovery.")
        private val VIKTOR_PROFILE = Profile("maui-viktor-high-2.0.0","de-DE","Viktor · Maui","Enhanced",
            "ged/viktor/embedded-high/3-0-0",listOf(
                DataFile("ged_viktor_embedded-high_3-0-0.dat",170721733,"391e61a493ea0e92bdc233e2c216474d66acefc7b9da43ffc7045b537a7a90b5"),
                DataFile("ve_pipeline_ged_viktor_22_embedded-high_3-0-0.hdr",3670,"1a5c1a5173c7f4cfd6f16eaa59ccdec02b5b70f25f869e61e875ec21de7ddd40")),
            compatibility=Compatibility.VERIFIED,nativeName="Viktor",headerLocale="de-DE",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9028; pending runtime recheck in this recovery.")
        private val WING_PROFILE = Profile("maui-wing-premium-1.0.0","zh-HK","Wing · Maui","Premium",
            "cah/wing-ml/embedded-premium/1-0-0",listOf(
                DataFile("cah_wing-ml_embedded-premium_1-0-0.dat",54137132,"eade1ac08268058da772e717745ee3e39a96fd88b07238628d2a828a36f79607"),
                DataFile("ve_pipeline_cah_wing-ml_22_embedded-premium_1-0-0.hdr",3556,"06cca8244c4189c86a9f20a77082cdda084e21aa20e78ff908046117f981bb22")),
            compatibility=Compatibility.VERIFIED,nativeName="Wing-Ml",headerLocale="yue-HK",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9028; pending runtime recheck in this recovery.")
        private val XIMENA_PROFILE = Profile("maui-ximena-high-1.0.0","es-CO","Ximena · Maui","Enhanced",
            "spc/ximena/embedded-high/1-0-2",listOf(
                DataFile("spc_ximena_embedded-high_1-0-2.dat",34804157,"69130056bbeda8b99dd05f54e22d80c7579d85294bd5b9b14a4c8078fa08bc25"),
                DataFile("ve_pipeline_spc_ximena_22_embedded-high_1-0-2.hdr",3620,"3b23a9740b5395b6c6d43d7b456c16d25d9cdadbb7f7b6f40ce7661f6a992d85")),
            compatibility=Compatibility.VERIFIED,nativeName="Ximena",headerLocale="es-CO",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9029; pending runtime recheck in this recovery.")
        private val YANNICK_PROFILE = Profile("maui-yannick-high-2.0.0","de-DE","Yannick · Maui","Enhanced",
            "ged/yannick/embedded-high/3-0-0",listOf(
                DataFile("ged_yannick_embedded-high_3-0-0.dat",247840647,"a3d79d653c65327d8c29657e0417e726f5de0960496ae5a81a2f298776a0f608"),
                DataFile("ve_pipeline_ged_yannick_22_embedded-high_3-0-0.hdr",3675,"b7c09c7d07d354f5c942301e99efff5e7f12a6ebbe827aa8bf0e82425b96360c")),
            compatibility=Compatibility.VERIFIED,nativeName="Yannick",headerLocale="de-DE",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Yannick Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9029; телефон и полный охват текстов не проверены.")
        private val YELDA_PROFILE = Profile("maui-yelda-high-2.0.2","tr-TR","Yelda · Maui","Enhanced",
            "trt/yelda/embedded-high/2-0-2",listOf(
                DataFile("trt_yelda_embedded-high_2-0-2.dat",176521880,"d6f474b586a36b16dd67a57f3afae18fcc7b01a9a31b8c97fb7726374d988fb2"),
                DataFile("ve_pipeline_trt_yelda_22_embedded-high_2-0-2.hdr",3595,"48f8c5c9a9edea7783ed4a7f4d8d181cbb83b326944b56928ff7a1287e606f77")),
            compatibility=Compatibility.VERIFIED,nativeName="Yelda",headerLocale="tr-TR",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Yelda Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9029; телефон и полный охват текстов не проверены.")
        private val YUE_PREMIUM_PROFILE = Profile("maui-yue-premium-2.1.0","zh-CN","Yue · Maui","Premium",
            "mnc/yue-ml/embedded-premium/1-1-0",listOf(
                DataFile("mnc_yue-ml_embedded-premium_1-1-0.dat",60398135,"f44ba7e6af5c604fe8eb079674f485b38bc08ce58833a1d25fc1c26edd8171d4"),
                DataFile("ve_pipeline_mnc_yue-ml_22_embedded-premium_1-1-0.hdr",3688,"3bac29f8b3f6b10b9fff103ae4010ca636a176ab1ab8254bd900723b38b0cabc")),
            compatibility=Compatibility.VERIFIED,nativeName="Yue-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Yue Premium: exact own-service WAV/playback и сохранённый выбор подтверждены в private9030; телефон и полный охват текстов не проверены.")
        private val YUN_PREMIUM_PROFILE = Profile("maui-yun-premium-1.0.0","zh-CN","Yun · Maui","Premium",
            "mnc/yun-ml/embedded-premium/1-0-0",listOf(
                DataFile("mnc_yun-ml_embedded-premium_1-0-0.dat",60282056,"1ba42e9d8285fbd57e5a8581b65a04f6e902e403df286a7d4652a03c56dea41a"),
                DataFile("ve_pipeline_mnc_yun-ml_22_embedded-premium_1-0-0.hdr",3689,"547719a8adc39b13496381348bf08e62a8d3ce8a3638395e10699c3c78c452db")),
            compatibility=Compatibility.VERIFIED,nativeName="Yun-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Yun Premium: exact own-service WAV/playback и сохранённый выбор подтверждены в private9030; телефон и полный охват текстов не проверены.")
        private val ZOE_PREMIUM_PROFILE = Profile("maui-zoe-premium-2.0.0","en-US","Zoe · Maui","Premium",
            "enu/zoe-mlsc/embedded-premium/3-0-2",listOf(
                DataFile("enu_zoe-mlsc_embedded-premium_3-0-2.dat",513297074,"a70eb23fb62f206c376ad69ee73408c5071054c1324b44b572ef8c3d726343e5"),
                DataFile("ve_pipeline_enu_zoe-mlsc_22_embedded-premium_3-0-2.hdr",3813,"ff145c14994d2e8bb6834a5dccba028b3931651b92c0bde62c5262858b71c215")),
            compatibility=Compatibility.VERIFIED,nativeName="Zoe-Mlsc",headerLocale="en-US",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Zoe Premium2.0.0/VOP3.0.2/BET5: exact own-service WAV5.283s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; Enhanced remains separate.")
        private val ZOE_PROFILE = Profile("maui-zoe-high-3.0.0","en-US","Zoe · Maui","Enhanced",
            "enu/zoe-ml/embedded-high/3-0-1",listOf(
                DataFile("enu_zoe-ml_embedded-high_3-0-1.dat",312447705,"02675971a55ab20f874b946b28b144205ae48657e40f0d158f45d42488ff45c1"),
                DataFile("ve_pipeline_enu_zoe-ml_22_embedded-high_3-0-1.hdr",3672,"c0e0eaa5b52238c654c665d8f4ae4e8320c7a761dc394d8dddf4b0cf7065c896")),
            compatibility=Compatibility.VERIFIED,nativeName="Zoe-Ml",headerLocale="en-US",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Zoe Enhanced: exact own-service WAV/playback и сохранённый выбор подтверждены в private9030; телефон и полный охват текстов не проверены.")
        private val ZOSIA_PROFILE = Profile("maui-zosia-high-2.0.1","pl-PL","Zosia · Maui","Enhanced",
            "plp/zosia/embedded-high/2-0-1",listOf(
                DataFile("plp_zosia_embedded-high_2-0-1.dat",39652458,"02dacfdd414c8c0e4f1aa93001c18b5db8604fddc5439ef0acbfdf85677d298b"),
                DataFile("ve_pipeline_plp_zosia_22_embedded-high_2-0-1.hdr",3593,"00491c2caa8238aa187ffedd210bef7ee760e3d0964cd89e305f68b6719936f4")),
            compatibility=Compatibility.VERIFIED,nativeName="Zosia",headerLocale="pl-PL",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9031; pending runtime recheck in this recovery.")
        private val ZUZANA_PREMIUM_PROFILE = Profile("maui-zuzana-premium-1.0.1","cs-CZ","Zuzana · Maui","Premium",
            "czc/zuzana-ml/embedded-premium/1-0-1",listOf(
                DataFile("czc_zuzana-ml_embedded-premium_1-0-1.dat",253425983,"0b86ba35df85c8de87d61f2e9dad6d7390052c31cfd55d621930e97b7642e842"),
                DataFile("ve_pipeline_czc_zuzana-ml_22_embedded-premium_1-0-1.hdr",3674,"a585f80509de93ba1e96f79e275a2d46603ea57b8c6f55f0ea857bdaf22e65e1")),
            compatibility=Compatibility.VERIFIED,nativeName="Zuzana-Ml",headerLocale="cs-CZ",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Zuzana Premium1.0.0/VOP1.0.1/BET5: exact own-service WAV6.648s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; Enhanced remains separate.")
        private val ZUZANA_PROFILE = Profile("maui-zuzana-high-1.0.2","cs-CZ","Zuzana · Maui","Enhanced",
            "czc/zuzana-ml/embedded-high/1-0-2",listOf(
                DataFile("czc_zuzana-ml_embedded-high_1-0-2.dat",207064893,"8863eb1c5f9936c0362f55023184c0a889921fb6e34e99850460e188cb9fec1c"),
                DataFile("ve_pipeline_czc_zuzana-ml_22_embedded-high_1-0-2.hdr",3664,"9c3818c53b78181a93d06b255ee07de5660afb98af3545cbd977ab5535e59e82")),
            compatibility=Compatibility.VERIFIED,nativeName="Zuzana-Ml",headerLocale="cs-CZ",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Zuzana Enhanced1.0.1/VOP1.0.2: exact own-service WAV/playback and saved selection confirmed in private9031; phone and full text coverage not checked.")
        private val ALICE_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="alice-high-4.0.1" }.copy(id="maui-alice-high-4.0.1",
                name="Alice · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9032; pending runtime recheck in this recovery.")
        }
        private val PAOLA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="paola-high-3.0.0" }.copy(id="maui-paola-high-3.0.0",
                name="Paola · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9032; pending runtime recheck in this recovery.")
        }
        private val MATILDA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="matilda-high-1.0.0" }.copy(id="maui-matilda-high-1.0.0",
                name="Matilda · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research trial; pending runtime recheck in this recovery.")
        }
        private val MATILDA_CONTENT0_PROFILE = Profile("maui-matilda-high-2.0.0","en-AU","Matilda · Maui","Enhanced",
            "ena/matilda/embedded-high/2-0-0",listOf(
                DataFile("ena_matilda_embedded-high_2-0-0.dat",104801865,"d3a48dc973dd41a0e05a4cf2afb185accf68ba428074423ce3614248fab947cc"),
                DataFile("ve_pipeline_ena_matilda_22_embedded-high_2-0-0.hdr",3533,"3197d06c268c2aba5b80fdb6332f35b3bfb09b633780de405c3b12bc2aba3bcd")),
            compatibility=Compatibility.EXPERIMENTAL,nativeName="Matilda",headerLocale="en-AU",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Matilda content0/compatibility2 voice1.0.0/VOP2.0.0: exact own-service WAV/playback confirmed in private9050; saved selection was blocked by System UI ANR focus. Phone and full text coverage not checked.")
        private val ISHA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="isha-pro-5.0.0" }.copy(id="maui-isha-pro-5.0.0",
                name="Isha · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9033; pending runtime recheck in this recovery.")
        }
        private val VEENA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="veena-high-3.0.0" }.copy(id="maui-veena-high-3.0.0",
                name="Veena · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9033; pending runtime recheck in this recovery.")
        }
        private val SANGEETA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="sangeeta-high-2.0.0" }.copy(id="maui-sangeeta-high-2.0.0",
                name="Sangeeta · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9033; pending runtime recheck in this recovery.")
        }
        private val JOANA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="joana-high-4.0.0" }.copy(id="maui-joana-high-4.0.0",
                name="Joana · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9034; pending runtime recheck in this recovery.")
        }
        private val KIYARA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="kiyara-high-1.0.4" }.copy(id="maui-kiyara-high-1.0.4",
                name="Kiyara · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9034; pending runtime recheck in this recovery.")
        }
        private val KIYARA_LEGACY_PROFILE = Profile("maui-kiyara-high-legacy-1.0.4","hi-IN","Kiyara · Maui","Enhanced",
            "hii/kiyara-ml/embedded-high/1-0-1",listOf(
                DataFile("hii_kiyara-ml_embedded-high_1-0-1.dat",302545605,"c1439618b3c90e1ad6c518c4e7d3577e493c3c769ee0ff3466a2fd83cfcbd314"),
                DataFile("ve_pipeline_hii_kiyara-ml_22_embedded-high_1-0-1.hdr",3633,"c9c201b365bcf91ce4727f224a3d1e03fdec4d9d6bc407f47c09c1f1c8cc9093")),
            compatibility=Compatibility.VERIFIED,nativeName="Kiyara-Ml",headerLocale="hi-IN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9062; pending runtime recheck in this recovery.")
        private val SARA_LEGACY_PROFILE = Profile("maui-sara-high-legacy-3.0.0","da-DK","Sara · Maui","Enhanced",
            "dad/sara/embedded-high/2-1-1",listOf(
                DataFile("dad_sara_embedded-high_2-1-1.dat",42900852,"746a17fc61b5fd059e40282bbc356a76bcc78efa7fb79ede7e3414f4b2c65d19"),
                DataFile("ve_pipeline_dad_sara_22_embedded-high_2-1-1.hdr",3588,"f91fc0768174043af928490fe59ce8ea28555b7ce7596e2239eaa093916abd32")),
            compatibility=Compatibility.VERIFIED,nativeName="Sara",headerLocale="da-DK",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9063; pending runtime recheck in this recovery.")
        private val ISHA_LEGACY_PROFILE = Profile("maui-isha-high-legacy-2.0.0","en-IN","Isha · Maui","Enhanced",
            "eni/isha-ml/embedded-high/2-0-0",listOf(
                DataFile("eni_isha-ml_embedded-high_2-0-0.dat",320713255,"3cf750dfa05a6dbdd9d44473de131245a8ef90af6a456dc8aa7759b323bbb8a4"),
                DataFile("ve_pipeline_eni_isha-ml_22_embedded-high_2-0-0.hdr",3642,"8deaabd14f0468d931b232efef34325ae75b4e536da3e4514cc16979adece2b0")),
            compatibility=Compatibility.VERIFIED,nativeName="Isha-Ml",headerLocale="en-IN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9064; pending runtime recheck in this recovery.")
        private val CEM_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="cem-high-4.0.1" }.copy(id="maui-cem-high-4.0.1",
                name="Cem · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9035; pending runtime recheck in this recovery.")
        }
        private val ALVA_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="alva-high-3.0.1" }.copy(id="maui-alva-high-3.0.1",
                name="Alva · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9035; pending runtime recheck in this recovery.")
        }
        private val AMELIE_HIGH_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="amelie-high-1.1.1" }.copy(id="maui-amelie-high-1.1.1",
                name="Amelie · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9035; pending runtime recheck in this recovery.")
        }
        private val MEIJIA_HIGH_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="meijia-high-1.0.0" }.copy(id="maui-meijia-high-1.0.0",
                name="Meijia · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9036; pending runtime recheck in this recovery.")
        }
        private val MEIJIA_PREMIUM1_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="meijia-premium-1.0.0" }.copy(id="maui-meijia-premium-1.0.0",
                name="Meijia · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9036; pending runtime recheck in this recovery.")
        }
        private val SINJI_HIGH_PROFILE:Profile by lazy {
            Profiles.all.single { it.id=="sinji-high-1.0.1" }.copy(id="maui-sinji-high-1.0.1",
                name="Sinji · Maui",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.VERIFIED,
                limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research APK9036; pending runtime recheck in this recovery.")
        }
        private val AUDREY_PREMIUM_PROFILE = Profile("maui-audrey-premium-3.1.0","fr-FR","Audrey · Maui","Premium",
            "frf/audrey-ml/embedded-premium/2-1-2",listOf(
                DataFile("frf_audrey-ml_embedded-premium_2-1-2.dat",415017464,"00fa7d07e963d6ac1a862f71b60d06fb11676faa577b25bed237d19969949d29"),
                DataFile("ve_pipeline_frf_audrey-ml_22_embedded-premium_2-1-2.hdr",4354,"bdac72fd4971c57b611740ee1e5c1b4b2f292cc2e30062bf7b72217705a4a022")),
            compatibility=Compatibility.VERIFIED,nativeName="Audrey-Ml",headerLocale="fr-FR",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Audrey Premium voice3.1.0/VOP2.1.2/BET5: exact own-service WAV7.030s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Legacy VOP2.0.2 is separate; phone/full-text coverage not checked.")
        private val AUDREY_PREMIUM_LEGACY_PROFILE = Profile("maui-audrey-premium-legacy-3.1.0","fr-FR","Audrey · Maui","Premium",
            "frf/audrey-ml/embedded-premium/2-0-2",listOf(
                DataFile("frf_audrey-ml_embedded-premium_2-0-2.dat",399981687,"5f9d8758912703f2ca19a567c49a005bf3f9e77b8a77cbaf1236d5c20d4fa5bd"),
                DataFile("ve_pipeline_frf_audrey-ml_22_embedded-premium_2-0-2.hdr",3796,"c3e3a883354488c6c0bfe781e31db27e247053d0bcd9f14998772a0e3d0bfa54")),
            compatibility=Compatibility.VERIFIED,nativeName="Audrey-Ml",headerLocale="fr-FR",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Audrey Premium legacy3.1.0/VOP2.0.2/BET5: exact own-service WAV7.085s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val AMELIE_PREMIUM_LEGACY_PROFILE = Profile("maui-amelie-premium-legacy-1.0.0","fr-CA","Amelie · Maui","Premium",
            "frc/amelie-ml/embedded-premium/1-0-0",listOf(
                DataFile("frc_amelie-ml_embedded-premium_1-0-0.dat",193456591,"ff395ff509dce9d887a823add2f36955839644295220da25d2a1bdc123587c00"),
                DataFile("ve_pipeline_frc_amelie-ml_22_embedded-premium_1-0-0.hdr",3699,"a9ea861ba46a0b144c1ad6e4e56c5800c26a90a38ad9df9f97c0b3bb7a4007e8")),
            compatibility=Compatibility.VERIFIED,nativeName="Amelie-Ml",headerLocale="fr-CA",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Amelie Premium legacy1.0.0/VOP1.0.0/BET5: exact own-service WAV7.175s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; High/Pro remain separate.")
        private val KAREN_PREMIUM_PROFILE = Profile("maui-karen-premium-1.0.0","en-AU","Karen · Maui","Premium",
            "ena/karen/embedded-premium/2-0-0",listOf(
                DataFile("ena_karen_embedded-premium_2-0-0.dat",213456730,"83f6c77dc2341517813bb1d399eea7022730362ac6bcfd8227e940bf0d19460b"),
                DataFile("ve_pipeline_ena_karen_22_embedded-premium_2-0-0.hdr",3586,"e933e19393f311d377d44127e6e5704a69a579d4c1e43c522276c59c613af168")),
            compatibility=Compatibility.VERIFIED,nativeName="Karen",headerLocale="en-AU",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Karen Premium voice1.0.0/VOP2.0.0/BET5: exact own-service WAV6.437s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Legacy VOP1.0.0 is separate; phone/full-text coverage not checked.")
        private val KAREN_PREMIUM_LEGACY_PROFILE = Profile("maui-karen-premium-legacy-1.0.0","en-AU","Karen · Maui","Premium",
            "ena/karen/embedded-premium/1-0-1",listOf(
                DataFile("ena_karen_embedded-premium_1-0-1.dat",211907846,"aa9f1d629d0a798a8914d173bc8e721c670ab46d3994d3e19515192fa0205497"),
                DataFile("ve_pipeline_ena_karen_22_embedded-premium_1-0-1.hdr",3586,"aaa991c9ec14c6275279df7f8c10fcac229f39f6ede17ea9e3f15d91317f2225")),
            compatibility=Compatibility.VERIFIED,nativeName="Karen",headerLocale="en-AU",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Karen Premium legacy voice1.0.0/VOP1.0.1/CLC19.6: exact own-service WAV6.947s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Native/system SHA matched; phone/full-text coverage not checked.")
        private val LEE_PREMIUM_PROFILE = Profile("maui-lee-premium-1.0.0","en-AU","Lee · Maui","Premium",
            "ena/lee/embedded-premium/2-0-0",listOf(
                DataFile("ena_lee_embedded-premium_2-0-0.dat",193093042,"fecaa275144fe68da7e55654ebd4ac91d95dade26dd13fff9bcb47a6dac44d3e"),
                DataFile("ve_pipeline_ena_lee_22_embedded-premium_2-0-0.hdr",3574,"2e33d5bb365f80f1fef21741b7a4f4bd2405f275ab02a0fde8476744394aa387")),
            compatibility=Compatibility.VERIFIED,nativeName="Lee",headerLocale="en-AU",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Lee Premium voice1.0.0/VOP2.0.0/BET5: exact own-service WAV6.037s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val EMMA_PREMIUM_PROFILE = Profile("maui-emma-premium-5.0.1","it-IT","Emma · Maui","Premium",
            "iti/emma/embedded-premium/5-0-1",listOf(
                DataFile("iti_emma_embedded-premium_5-0-1.dat",322358822,"18b5b13762bd392adffaa50f9faee3f33ce3cf43bf726bb729c1f6758901a8d8"),
                DataFile("ve_pipeline_iti_emma_22_embedded-premium_5-0-1.hdr",3675,"c7c8dd16d24a7747122384e01229662b2692258d0508041879be5b9a8a4c0da0")),
            compatibility=Compatibility.VERIFIED,nativeName="Emma",headerLocale="it-IT",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Emma Premium voice5.0.1/VOP5.0.1/BET5: exact own-service system WAV6.726s/playback and saved selection100/100/80 confirmed after the 16-KiB Android thread-stack normalization control. Historical 0x80000003 controls remain in provenance; phone/full-text coverage is not claimed. Working Enhanced remains separate.")
        private val MARISOL_PREMIUM_PROFILE = Profile("maui-marisol-premium-2.0.1","es-ES","Marisol · Maui","Premium",
            "spe/marisol-ml/embedded-premium/3-0-4",listOf(
                DataFile("spe_marisol-ml_embedded-premium_3-0-4.dat",186887702,"e40550c95f29cc9edbc5001e3033ea70d54f97aa88b804c9acd5230574e79723"),
                DataFile("ve_pipeline_spe_marisol-ml_22_embedded-premium_3-0-4.hdr",3838,"35099574c2abac3e867d0f210e4e42d83bbf89f03a970702bc7381f3a208dc9f")),
            compatibility=Compatibility.VERIFIED,nativeName="Marisol-Ml",headerLocale="es-ES",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Marisol Premium voice2.0.1/VOP3.0.4/BET5: exact own-service WAV6.578s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val ANNA_PREMIUM_PROFILE = Profile("maui-anna-premium-1.0.0","de-DE","Anna · Maui","Premium",
            "ged/anna-ml/embedded-premium/1-0-0",listOf(
                DataFile("ged_anna-ml_embedded-premium_1-0-0.dat",402267874,"afc6775de22e8ba56f655499b0fd1ed0cf1d1d0707bf8f0b3dcb434b663bfc8e"),
                DataFile("ve_pipeline_ged_anna-ml_22_embedded-premium_1-0-0.hdr",3729,"9a7f9287cfd8bc1f2d8b79691e745a1d88a09e09d67357c619ff57f5299b0071")),
            compatibility=Compatibility.VERIFIED,nativeName="Anna-Ml",headerLocale="de-DE",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Android system WAV, playback and saved choice confirmed in the original Maui research trial; pending runtime recheck in this recovery.")
        private val LILIAN_PREMIUM_PROFILE = Profile("maui-lilian-premium-3.0.0","zh-CN","Lilian · Maui","Premium",
            "mnc/lilian-ml/embedded-premium/3-1-0",listOf(
                DataFile("mnc_lilian-ml_embedded-premium_3-1-0.dat",60119534,"330d0d9c39f564c0a38e7f06553bdd80f13de3c6d27826f6de4551b725d428b3"),
                DataFile("ve_pipeline_mnc_lilian-ml_22_embedded-premium_3-1-0.hdr",3787,"13e7193b58509bc7f046cc9c189173a42f7afd3130a205d0bdb029ce25dff004")),
            compatibility=Compatibility.VERIFIED,nativeName="Lilian-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Lilian Premium voice3.0.0/VOP3.1.0/BET6: exact own-service WAV7.507s/playback and saved selection100/100/80 confirmed in private9039; API/HDR zh-CN/cmn-CN. Working Enhanced stays separate; phone and full text coverage not checked.")
        private val LILI_PREMIUM_PROFILE = Profile("maui-lili-premium-1.0.0","zh-CN","Lili · Maui","Premium",
            "mnc/lili-ml/embedded-premium/3-0-2",listOf(
                DataFile("mnc_lili-ml_embedded-premium_3-0-2.dat",60192559,"da4c8fce491bf26c1a57b6c136add56e60c336a6e9282aa287a40e9ae1ffdfd8"),
                DataFile("ve_pipeline_mnc_lili-ml_22_embedded-premium_3-0-2.hdr",3693,"f6b4c4f7f10678608b80fb0bfbeea59d68687d693c0499ef64b16871193e1bd8")),
            compatibility=Compatibility.VERIFIED,nativeName="Lili-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Lili Premium voice1.0.0/VOP3.0.2/BET6: exact own-service WAV8.345s/playback and saved selection100/100/80 confirmed in private9039; API/HDR zh-CN/cmn-CN. Working Enhanced stays separate; phone and full text coverage not checked.")
        private val SINJI_PREMIUM_PROFILE = Profile("maui-sinji-premium-1.1.0","zh-HK","Sinji · Maui","Premium",
            "cah/sinji-ml/embedded-premium/2-0-0",listOf(
                DataFile("cah_sinji-ml_embedded-premium_2-0-0.dat",54127069,"9fdd6ad28c9cec5b5301801977d59dd424942bf9d70cef0d916dada53a45e03f"),
                DataFile("ve_pipeline_cah_sinji-ml_22_embedded-premium_2-0-0.hdr",3561,"f4616b7df93191baba3e570039985918b7b97d17d8fb31c9fd7a46f2423314c0")),
            compatibility=Compatibility.VERIFIED,nativeName="Sinji-Ml",headerLocale="yue-HK",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Sinji Premium voice1.1.0/VOP2.0.0/BET6: exact own-service WAV7.265s/playback and saved selection100/100/80 confirmed in private9039; API/HDR zh-HK/yue-HK. Working Enhanced stays separate; phone and full text coverage not checked.")
        private val KIYARA_PREMIUM_PROFILE = Profile("maui-kiyara-premium-1.0.1","hi-IN","Kiyara · Maui","Premium",
            "hii/kiyara-ml/embedded-premium/3-0-0",listOf(
                DataFile("hii_kiyara-ml_embedded-premium_3-0-0.dat",362972385,"86f5a30a3c44d8ae37d3a5db0f5212f8330b5d68b264c5e643163c8d77655759"),
                DataFile("ve_pipeline_hii_kiyara-ml_22_embedded-premium_3-0-0.hdr",4113,"262f329abd7064ddf5723123e973df3777f1134e52638bbb9608eceacf1aab6f")),
            compatibility=Compatibility.VERIFIED,nativeName="Kiyara-Ml",headerLocale="hi-IN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Kiyara Premium voice1.0.1/VOP3.0.0/BET5: exact own-service WAV10.274s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val ISHA_PREMIUM_PROFILE = Profile("maui-isha-premium-2.0.0","en-IN","Isha · Maui","Premium",
            "eni/isha-ml/embedded-premium/4-0-0",listOf(
                DataFile("eni_isha-ml_embedded-premium_4-0-0.dat",311714124,"a9de30ac37cabee0ecfbe987567a06ccdf696101d956129fd833f30ffebda6f3"),
                DataFile("ve_pipeline_eni_isha-ml_22_embedded-premium_4-0-0.hdr",3683,"9513fff964e2afc467317ca18adad7b5980feb3c4346282444abf4ad8fbf652b")),
            compatibility=Compatibility.VERIFIED,nativeName="Isha-Ml",headerLocale="en-IN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Isha Premium voice2.0.0/VOP4.0.0/BET5: exact own-service WAV6.842s/playback and saved selection100/100/80 confirmed after source-built thread-stack EINVAL correction. Request2048 rejected22, effective65536 succeeded; valid40960 preserved. Phone/full-text coverage not checked.")
        private val MAGED_PREMIUM_PROFILE = Profile("maui-maged-premium-1.0.0","ar-001","Maged · Maui","Premium",
            "arw/maged-ml/embedded-premium/3-0-0",listOf(
                DataFile("arw_maged-ml_embedded-premium_3-0-0.dat",317270240,"722689877486284453256b9d0a3ff21b947c2709394a68bc5d0ff1d7ca5eeda9"),
                DataFile("ve_pipeline_arw_maged-ml_22_embedded-premium_3-0-0.hdr",4124,"3d4e071bbf4e24b67fbbf8a78e867eb5235643ffae5b6ed8ff17f0453d7311da")),
            compatibility=Compatibility.VERIFIED,nativeName="Maged-Ml",headerLocale="arb-001",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Maged Premium voice1.0.0/VOP3.0.0/BET5: exact own-service WAV10.632s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. API/HDR ar-001/arb-001; legacy VOP1.0.0 is separate. Phone/full-text coverage not checked.")
        private val ALVA_PREMIUM_PROFILE = Profile("maui-alva-premium-1.0.0","sv-SE","Alva · Maui","Premium",
            "sws/alva/embedded-premium/2-0-1",listOf(
                DataFile("sws_alva_embedded-premium_2-0-1.dat",329573903,"8e2b1dd0805e506ad5d1c632722a3bd4952d085406920a8c3dc4fc90645e4a4a"),
                DataFile("ve_pipeline_sws_alva_22_embedded-premium_2-0-1.hdr",3957,"dfe03d0dea47c0829fa2409e317ba30d78879adc841da7c46505ec1fde0d3317")),
            compatibility=Compatibility.VERIFIED,nativeName="Alva",headerLocale="sv-SE",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Alva Premium voice1.0.0/VOP2.0.1/BET5: exact own-service WAV7.149s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked.")
        private val MATILDA_PREMIUM_PROFILE = Profile("maui-matilda-premium-1.0.0","en-AU","Matilda · Maui","Premium",
            "ena/matilda/embedded-premium/2-0-0",listOf(
                DataFile("ena_matilda_embedded-premium_2-0-0.dat",132794396,"43058472f771985c5d6742acc84ec542ecbabe21374d3e513ec33f2d79cf32bf"),
                DataFile("ve_pipeline_ena_matilda_22_embedded-premium_2-0-0.hdr",3596,"13ff2965db16bd846a41307890d981d2013b03179ce710b0f8df565b4729c4ad")),
            compatibility=Compatibility.VERIFIED,nativeName="Matilda",headerLocale="en-AU",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Matilda Premium voice1.0.0/VOP2.0.0/BET5 content0: exact own-service WAV7.333s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Content5/VOP1.0.0 is separate; phone/full-text coverage not checked.")
        private val EWA_PREMIUM_PROFILE = Profile("maui-ewa-premium-1.0.0","pl-PL","Ewa · Maui","Premium",
            "plp/ewa/embedded-premium/1-0-0",listOf(
                DataFile("plp_ewa_embedded-premium_1-0-0.dat",67140509,"aeada3a94bf85f180f62c54848ea6a50785560ee83808b01e19fe53bed429d92"),
                DataFile("ve_pipeline_plp_ewa_22_embedded-premium_1-0-0.hdr",3594,"16dd752f2d24b22715929ba6179b094d99dfc4b019f184485ab2c1925fade3ec")),
            compatibility=Compatibility.VERIFIED,nativeName="Ewa",headerLocale="pl-PL",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Ewa Premium1.0.0/VOP1.0.0/BET5: exact own-service WAV7.069s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; Enhanced remains separate.")
        private val MARISKA_PREMIUM_PROFILE = Profile("maui-mariska-premium-1.0.0","hu-HU","Mariska · Maui","Premium",
            "huh/mariska/embedded-premium/1-0-0",listOf(
                DataFile("huh_mariska_embedded-premium_1-0-0.dat",63938026,"1c9821c6d18eb49d8a4dd2e4d2975d30e44def175805bcb58cbdda67520e865d"),
                DataFile("ve_pipeline_huh_mariska_22_embedded-premium_1-0-0.hdr",3619,"c26b5955ed1a8bf26598a3cd0d2bcfadea2fb18724d24e55001ac5c91e45c92c")),
            compatibility=Compatibility.VERIFIED,nativeName="Mariska",headerLocale="hu-HU",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Mariska Premium1.0.0/VOP1.0.0/BET5: exact own-service WAV7.706s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; Enhanced remains separate.")
        private val MALCOLM_PREMIUM_PROFILE = Profile("maui-malcolm-premium-1.0.0","en-GB","Malcolm · Maui","Premium",
            "eng/malcolm/embedded-premium/2-0-0",listOf(
                DataFile("eng_malcolm_embedded-premium_2-0-0.dat",163714394,"79af77ab02493b6c95893eaaa4200bfe4b747869ddfd423aa6741a72ac1fc9b8"),
                DataFile("ve_pipeline_eng_malcolm_22_embedded-premium_2-0-0.hdr",3707,"6f2a396cadb11b02aece54d07b8b7f5180bcbb029563b3d4decb2aed6c228f10")),
            compatibility=Compatibility.VERIFIED,nativeName="Malcolm",headerLocale="en-GB",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Malcolm Premium1.0.0/VOP2.0.0/BET5: exact own-service WAV6.504s/playback and saved selection100/100/80 confirmed after source-built thread-stack correction. Phone/full-text coverage not checked; Enhanced remains separate.")
        private val MAGNUS_MODERN_PROFILE = Profile("maui-magnus-high-4.0.0","da-DK","Magnus · Maui","Enhanced",
            "dad/magnus/embedded-high/4-0-0",listOf(
                DataFile("dad_magnus_embedded-high_4-0-0.dat",39447790,"ef733ac937c62f97ed032dbd015f73da5eb25202a3cc97a968e3c1db57febd3c"),
                DataFile("ve_pipeline_dad_magnus_22_embedded-high_4-0-0.hdr",3955,"cedd2c92a21334c8170b6d8f42b910bebf7b73fc6b6488d31888f89452546173")),
            compatibility=Compatibility.VERIFIED,nativeName="Magnus",headerLocale="da-DK",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Magnus Enhanced voice3.0.0/VOP4.0.0/PSOLA: exact own-service WAV5.263s/playback and saved selection100/100/80 confirmed in private9043. Older package and WAV preserved; phone/full text coverage not checked.")
        private val HENRIK_MODERN_PROFILE = Profile("maui-henrik-high-3.0.0","nb-NO","Henrik · Maui","Enhanced",
            "non/henrik/embedded-high/3-0-0",listOf(
                DataFile("non_henrik_embedded-high_3-0-0.dat",66749760,"8ed058270fd64fa88ef825608ce2758abbbdeae6cf0447c374540630a6a6431d"),
                DataFile("ve_pipeline_non_henrik_22_embedded-high_3-0-0.hdr",4001,"fc8c37648ea7427ce00b834c5f746139d013f73b5c667701310d8b901b1410c4")),
            compatibility=Compatibility.VERIFIED,nativeName="Henrik",headerLocale="nb-NO",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Henrik Enhanced voice3.0.0/VOP3.0.0/PSOLA: exact own-service WAV5.799s/playback and saved selection100/100/80 confirmed in private9043. Older package and WAV preserved; phone/full text coverage not checked.")
        private val FANGFANG_PREMIUM_LEGACY_PROFILE = Profile("maui-fangfang-premium-1.0.1","zh-CN-u-sd-cnsc","Fangfang · Maui","Premium",
            "sic/fangfang-ml/embedded-premium/1-0-1",listOf(
                DataFile("sic_fangfang-ml_embedded-premium_1-0-1.dat",33635928,"1aa7082dee1bc7f659d261fa2a456073fb4669b4fb4eaba6acfced5ccb01ca5f"),
                DataFile("ve_pipeline_sic_fangfang-ml_22_embedded-premium_1-0-1.hdr",3571,"f788a6645d5d846b17cf588f7774dfe3b1273f3f538089dd2712761c221d9da0")),
            compatibility=Compatibility.VERIFIED,nativeName="Fangfang-Ml",headerLocale="sz-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Fangfang Premium original archive voice1.0.1/VOP1.0.1/BET6/full: exact own-service WAV6.826s/playback and saved selection100/100/80 confirmed in private9044; API/HDR zh-CN-u-sd-cnsc/sz-CN. Previous versions preserved; phone/full text coverage not checked.")
        private val LILIAN_PREMIUM_LEGACY_PROFILE = Profile("maui-lilian-premium-1.2.2","zh-CN","Lilian · Maui","Premium",
            "mnc/lilian-ml/embedded-premium/1-2-2",listOf(
                DataFile("mnc_lilian-ml_embedded-premium_1-2-2.dat",59832495,"fc81783c7bc2bf143610be18658ba5ab486fbbfbf28041fa1e45a230aa81d927"),
                DataFile("ve_pipeline_mnc_lilian-ml_22_embedded-premium_1-2-2.hdr",3703,"af0d5e771f3d2d51577d09fba541fec97a7a1345d64046bf375da8e712ac33ad")),
            compatibility=Compatibility.VERIFIED,nativeName="Lilian-Ml",headerLocale="cmn-CN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Lilian Premium original archive voice1.2.2/VOP1.2.2/BET6/full: exact own-service WAV7.986s/playback and saved selection100/100/80 confirmed in private9044; API/HDR zh-CN/cmn-CN. Previous versions preserved; phone/full text coverage not checked.")
        private val SINJI_PREMIUM_LEGACY_PROFILE = Profile("maui-sinji-premium-2.0.1","zh-HK","Sinji · Maui","Premium",
            "cah/sinji-ml/embedded-premium/1-0-1",listOf(
                DataFile("cah_sinji-ml_embedded-premium_1-0-1.dat",30768088,"7f508929cc892bff23b0ff9a6356f3ed9013182d641838e997ad0e2b6667a6e9"),
                DataFile("ve_pipeline_cah_sinji-ml_22_embedded-premium_1-0-1.hdr",3613,"3c528fed4e82b3d811e9f8aec4148ef94a9dc89f81561031f89f2ee7e0ceef97")),
            compatibility=Compatibility.VERIFIED,nativeName="Sinji-Ml",headerLocale="yue-HK",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Sinji Premium original archive voice2.0.1/VOP1.0.1/BET6/full: exact own-service WAV7.065s/playback and saved selection100/100/80 confirmed in private9044; API/HDR zh-HK/yue-HK. Previous versions preserved; phone/full text coverage not checked.")
        private val RISHI_MODERN_PROFILE = Profile("maui-rishi-high-3.0.0","en-IN","Rishi · Maui","Enhanced",
            "eni/rishi-ml/embedded-high/3-0-0",listOf(
                DataFile("eni_rishi-ml_embedded-high_3-0-0.dat",279427510,"c29c8d7e35e4e9158fb50a51240372ca292fece7958257e93687f76efa9faaaa"),
                DataFile("ve_pipeline_eni_rishi-ml_22_embedded-high_3-0-0.hdr",3645,"6ef43c192823349104de4adaf024062e6e929e38b71d611025b9ea22c302f932")),
            compatibility=Compatibility.VERIFIED,nativeName="Rishi-Ml",headerLocale="en-IN",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Rishi voice2.0.1/VOP3.0.0: exact own-service WAV6.314s, playback and saved selection100/100/80 in private9045. Phone/full text coverage not checked.")
        private val NORA_LEGACY_PROFILE = Profile("maui-nora-high-2.1.0","nb-NO","Nora · Maui","Enhanced",
            "non/nora/embedded-high/2-1-0",listOf(
                DataFile("non_nora_embedded-high_2-1-0.dat",46647171,"a1732c65fe96cecca3ea18426b3dbd2c98c2bf476e44d0b31e2d684cd4a2205a"),
                DataFile("ve_pipeline_non_nora_22_embedded-high_2-1-0.hdr",3594,"b2a75352c62995e545b13a5247ab1a67e9d75f70891e6c16259b5824bfe40096")),
            compatibility=Compatibility.VERIFIED,nativeName="Nora",headerLocale="nb-NO",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Nora voice3.0.0/VOP2.1.0: exact own-service WAV6.037s, playback and saved selection100/100/80 in private9045. Phone/full text coverage not checked.")
        private val JOANA_LEGACY_PROFILE = Profile("maui-joana-high-3.0.0","pt-PT","Joana · Maui","Enhanced",
            "ptp/joana/embedded-high/3-0-0",listOf(
                DataFile("ptp_joana_embedded-high_3-0-0.dat",140204689,"2fa4015bfa7603431c421476a67aec46d47cb7adb1470aa1ef79a7ddc84ecb9e"),
                DataFile("ve_pipeline_ptp_joana_22_embedded-high_3-0-0.hdr",3602,"025a75316ef07c3b6c9ccaa7e5ed6f09d0ebd70a77145d582979b4bcec735a45")),
            compatibility=Compatibility.EXPERIMENTAL,nativeName="Joana",headerLocale="pt-PT",
            operatingPoint="embedded-high",backend=Backend.MAUI_RESEARCH,
            limitation="Joana voice2.0.0/VOP3.0.0: exact own-service WAV6.851s and playback in private9045; saved selection not checked after focus guard mCurrentFocus=null.")
        private val EMMA_PREMIUM_LEGACY3_PROFILE = Profile("maui-emma-premium-legacy-3.0.0","it-IT","Emma · Maui","Premium",
            "iti/emma/embedded-premium/3-0-0",listOf(
                DataFile("iti_emma_embedded-premium_3-0-0.dat",316245853,"ebd3131e0ffe0d7033e623be422dc08c2bbe31941b27552f09a1a41d58b1209b"),
                DataFile("ve_pipeline_iti_emma_22_embedded-premium_3-0-0.hdr",4010,"494c2200bfde32fe03bda1bad6b2684126deb505976528f54559feb03c488f05")),
            compatibility=Compatibility.VERIFIED,nativeName="Emma",headerLocale="it-IT",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact legacy voice/VOP3.0.0, archive a4ab: own-service WAV7.001s/playback/selection100/100/80 confirmed on source9069; phone/full-text coverage not checked.")
        private val KIYARA_PREMIUM_LEGACY_PROFILE = Profile("maui-kiyara-premium-legacy-1.0.0","hi-IN","Kiyara · Maui","Premium",
            "hii/kiyara-ml/embedded-premium/1-0-0",listOf(
                DataFile("hii_kiyara-ml_embedded-premium_1-0-0.dat",360254195,"0a461e3289df9bb364a3b6606f5f29265c49190eab17d3a6878e3e60c77e920d"),
                DataFile("ve_pipeline_hii_kiyara-ml_22_embedded-premium_1-0-0.hdr",3643,"e2edbf0bef729cf05d9f51daa1fefc3bb54767846686c627128cf49b7a30d1b6")),
            compatibility=Compatibility.VERIFIED,nativeName="Kiyara-Ml",headerLocale="hi-IN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact legacy voice/VOP1.0.0, archive d75f: own-service WAV9.446s/playback/selection100/100/80 confirmed on source9069; phone/full-text coverage not checked.")
        private val ISHA_PREMIUM_LEGACY_PROFILE = Profile("maui-isha-premium-legacy-1.0.0","en-IN","Isha · Maui","Premium",
            "eni/isha-ml/embedded-premium/1-0-0",listOf(
                DataFile("eni_isha-ml_embedded-premium_1-0-0.dat",380394730,"56d0d9803d777b5f5dee264d767df949a264c716e1a98e48ba5c31b1bb4349f4"),
                DataFile("ve_pipeline_eni_isha-ml_22_embedded-premium_1-0-0.hdr",3653,"b196eb1d957bfb63c6298cb56f022847858b36b838bf49ab7080a37732ea4d4c")),
            compatibility=Compatibility.VERIFIED,nativeName="Isha-Ml",headerLocale="en-IN",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact legacy voice/VOP1.0.0, archive d52b: own-service WAV7.808s/playback/selection100/100/80 confirmed on source9069; phone/full-text coverage not checked.")
        private val YUNA_PREMIUM_PROFILE = Profile("maui-yuna-premium-4.0.0","ko-KR","Yuna · Maui","Premium",
            "kok/yuna-ml/embedded-premium/4-0-0",listOf(
                DataFile("kok_yuna-ml_embedded-premium_4-0-0.dat",309758228,"05674362810f8b72e91aefc45e03c2f67489c37f3b6ef9ac321d45ca3923a921"),
                DataFile("ve_pipeline_kok_yuna-ml_22_embedded-premium_4-0-0.hdr",3636,"9676b2bb7655ea9a141cca97a380ccde89ee4ef19b5bc9333e1e0c29be0be412")),
            compatibility=Compatibility.VERIFIED,nativeName="Yuna-Ml",headerLocale="ko-KR",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Premium voice/VOP4.0.0, archive de516, not Enhanced7.1.0: own-service WAV8.064s/playback/selection100/100/80 confirmed on source9069; phone/full-text coverage not checked.")
        private val MATILDA_PREMIUM_LEGACY_PROFILE = Profile("maui-matilda-premium-legacy-1.0.0","en-AU","Matilda · Maui","Premium",
            "ena/matilda/embedded-premium/1-0-0",listOf(
                DataFile("ena_matilda_embedded-premium_1-0-0.dat",131245512,"2ebe990c97b19d1f7528ddc70f67727675a3e064477c7499e85fb6bdf13c681f"),
                DataFile("ve_pipeline_ena_matilda_22_embedded-premium_1-0-0.hdr",3596,"50e01335b7569127db945d9bf868c85895fc8e4dc2dc8443ee337cab798758de")),
            compatibility=Compatibility.VERIFIED,nativeName="Matilda",headerLocale="en-AU",
            operatingPoint="embedded-premium",backend=Backend.MAUI_RESEARCH,
            limitation="Exact Premium content5/VOP1.0.0, archive2978, not working content0/VOP2.0.0: own-service WAV7.204s/playback/selection100/100/80 confirmed on source9069; phone/full-text coverage not checked.")

        private fun verifiedRuntime(context:Context):File {
            val runtime=File(context.applicationInfo.nativeLibraryDir,"libmaui_sdk_research.so").canonicalFile
            if(trustedRuntimePath!=runtime.path) synchronized(this) {
                if(trustedRuntimePath!=runtime.path) {
                    verifyRuntimeFile(runtime)
                    trustedRuntimePath=runtime.path // immutable extracted APK library, once per process
                }
            }
            return runtime
        }
    }
}
