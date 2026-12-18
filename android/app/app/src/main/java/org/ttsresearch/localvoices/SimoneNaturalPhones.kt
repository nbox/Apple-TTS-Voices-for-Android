package org.ttsresearch.localvoices

/** Source Natural5029 hyphen-nash, BOS/EOS and 73-symbol map; not Hydra prosody. */
internal object SimoneNaturalPhones {
    // At50%, <=199 ANETEC chunks expand to <800*240 samples. Other callers'
    // capacity stays unchanged; this is not an increase of neural frame bounds.
    fun pcmFrameBudget(rate:Int):Int {
        require(rate in 50..400)
        return if(rate<100) 800 else 400
    }
    fun encode(words:List<String>,map:Map<String,Int>):IntArray {
        require(map.size==73 && map["*"]==2 && map["~"]==1 && map["#"]==4)
        require(words.isNotEmpty() && words.size<=64)
        // Original PronounceNN default: replace spaces with ' # ', then '-' with space.
        val symbols=listOf("*")+words.joinToString(" ").replace(" "," # ").replace("-"," ")
            .split(Regex("\\s+")).filter { it.isNotEmpty() }+"~"
        if(symbols.size !in 3..200) throw SimoneTextFrontend.UnsupportedText("Natural5029: сократите предложение")
        return symbols.map { map[it] ?: throw SimoneTextFrontend.UnsupportedText("Natural5029: фонема пока не поддержана; другой голос не подставляется") }.toIntArray()
    }
}
