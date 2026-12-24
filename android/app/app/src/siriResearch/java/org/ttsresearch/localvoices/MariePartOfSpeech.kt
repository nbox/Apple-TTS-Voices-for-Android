package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/** Only Marie1076's source integer POS format. No guessed grammar/word table.
 * A raw-byte lookup preserves partial UTF8 prefix/suffix features exactly.
 * Not registered as an installed/supported voice until its service trial.
 */
internal class MariePartOfSpeech(bytes:ByteArray) {
    private val source=ByteBuffer.wrap(bytes.copyOf()).order(ByteOrder.LITTLE_ENDIAN).asReadOnlyBuffer()
        .order(ByteOrder.LITTLE_ENDIAN)
    private val labels:List<String>
    data class Tag(val label:String,val scores:IntArray?)

    init {
        require(bytes.size==6_822_166) { "Changed Marie POS model extent" }
        val header=intArrayOf(1,72,180383,4096,0x30,0x150,0x160650,0x4aa670,0x4ae670)
        require(header.indices.all { source.getInt(it*4)==header[it] }) { "Changed Marie POS header" }
        labels=(0 until CLASSES).map { readString(source.getInt(LABELS+it*4)).toString(Charsets.UTF_8) }
        require(labels.toSet().size==CLASSES)
        var previous=byteArrayOf()
        for(index in 0 until FEATURES_COUNT) {
            val key=readString(source.getInt(FEATURES+index*8))
            require(key.isNotEmpty() && (index==0 || compare(previous,key)<0)) {
                "Unsorted Marie source feature index"
            }
            previous=key
            var offset=source.getInt(FEATURES+index*8+4)
            var count=0
            while(true) {
                require(offset in 0 until WEIGHT_COUNT) { "Invalid Marie sparse weight extent" }
                val value=source.getInt(WEIGHTS+offset*4)
                if(value==-1) break
                require((value and 255)<CLASSES && ++count<=CLASSES) { "Invalid Marie sparse weight row" }
                offset++
            }
        }
        var previousWord=byteArrayOf()
        for(index in 0 until WORDS_COUNT) {
            val packed=source.getInt(WORDS+index*4)
            val key=readString(packed and 0xffffff)
            require((packed ushr 24)<CLASSES && (index==0 || compare(previousWord,key)<0)) {
                "Invalid Marie direct-word index"
            }
            previousWord=key
        }
    }

    /** One already tokenized plain sentence. Original two prior tags/context
     * sentinels; source direct-word lookup is case-sensitive before features.
     * Native tokenizer/normalizer metadata are not claimed by this component.
     */
    fun tags(words:List<String>):List<Tag> {
        require(words.size in 1..64 && words.all { it.isNotEmpty() && it.toByteArray(Charsets.UTF_8).size<=128 && '\u0000' !in it })
        val context=listOf("-START-","-START2-")+words.map { it.lowercase(Locale.ROOT) }+listOf("-END-","-END2-")
        var previousPrevious="-START2-";var previous="-START-"
        return words.mapIndexed { index,word ->
            val raw=word.toByteArray(Charsets.UTF_8)
            val direct=find(raw,WORDS,WORDS_COUNT,4,packedWord=true)
            val scores=if(direct>=0) null else {
                val beforeBefore=context[index].toByteArray(Charsets.UTF_8)
                val before=context[index+1].toByteArray(Charsets.UTF_8)
                val current=context[index+2].toByteArray(Charsets.UTF_8)
                val after=context[index+3].toByteArray(Charsets.UTF_8)
                val afterAfter=context[index+4].toByteArray(Charsets.UTF_8)
                val prev=previous.toByteArray(Charsets.UTF_8);val prevPrev=previousPrevious.toByteArray(Charsets.UTF_8)
                val features=listOf(byteArrayOf(1),byteArrayOf(2)+suffix(raw),byteArrayOf(3)+raw.copyOfRange(0,1),
                    byteArrayOf(4)+prev+byteArrayOf(32)+current,byteArrayOf(5)+prev+byteArrayOf(32)+prevPrev,
                    byteArrayOf(6)+prev,byteArrayOf(7)+prevPrev,byteArrayOf(8)+current,
                    byteArrayOf(9)+before,byteArrayOf(10)+suffix(before),byteArrayOf(11)+beforeBefore,
                    byteArrayOf(12)+after,byteArrayOf(13)+suffix(after),byteArrayOf(14)+afterAfter)
                IntArray(CLASSES).also { values ->
                    for(feature in features) {
                        val row=find(feature,FEATURES,FEATURES_COUNT,8)
                        if(row<0) continue
                        var offset=source.getInt(FEATURES+row*8+4)
                        while(true) {
                            val value=source.getInt(WEIGHTS+offset*4)
                            if(value==-1) break
                            // Kotlin Int overflow is the source signed32 wrap.
                            values[value and 255]+=value shr 8;offset++
                        }
                    }
                }
            }
            val row=if(direct>=0) source.getInt(WORDS+direct*4) ushr 24 else
                checkNotNull(scores).indices.maxBy { scores[it] } // first maximum wins
            previousPrevious=previous;previous=labels[row]
            Tag(previous,scores)
        }
    }

    private fun readString(offset:Int):ByteArray {
        val start=STRINGS+offset
        require(offset>=0 && start in STRINGS until source.limit()) { "Invalid Marie string offset" }
        var end=start
        while(end<source.limit() && end-start<=512 && source.get(end).toInt()!=0) end++
        require(end<source.limit() && end-start<=512) { "Unterminated Marie source string" }
        return ByteArray(end-start) { source.get(start+it) }
    }
    private fun find(key:ByteArray,table:Int,count:Int,stride:Int,packedWord:Boolean=false):Int {
        var low=0;var high=count
        while(low<high) {
            val mid=(low+high) ushr 1
            val offset=source.getInt(table+mid*stride).let { if(packedWord) it and 0xffffff else it }
            val order=compare(key,readString(offset))
            if(order==0) return mid
            if(order>0) low=mid+1 else high=mid
        }
        return -1
    }
    private fun compare(left:ByteArray,right:ByteArray):Int {
        for(index in 0 until minOf(left.size,right.size)) {
            val difference=(left[index].toInt() and 255)-(right[index].toInt() and 255)
            if(difference!=0) return difference
        }
        return left.size-right.size
    }
    private fun suffix(bytes:ByteArray)=bytes.copyOfRange(maxOf(0,bytes.size-3),bytes.size)
    private companion object {
        const val CLASSES=72
        const val LABELS=0x30
        const val FEATURES=0x150
        const val FEATURES_COUNT=180383
        const val WEIGHTS=0x160650
        const val WORDS=0x4aa670
        const val WORDS_COUNT=4096
        const val STRINGS=0x4ae670
        const val WEIGHT_COUNT=(WORDS-WEIGHTS)/4
    }
}
