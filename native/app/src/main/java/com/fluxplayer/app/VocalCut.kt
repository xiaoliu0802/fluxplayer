package com.fluxplayer.app

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 伴唱（消原唱）：左右声道相减，抵消居中的原唱人声，做法和 KTV 的“原/伴”一样是近似。
 * 只对 16bit 立体声 PCM 生效；人声居中、双声道同相的录音效果最好，
 * 代价是低频和同样居中的乐器会被一起削掉，听感偏薄。
 */
class VocalCutProcessor : AudioProcessor {

    /** 伴唱开关：true 走相减，false 原样输出。运行中可随时切，不用重建播放器。 */
    var enabled = false

    private var supported = false
    private var out: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var ended = false
    private var scratch: ByteBuffer? = null

    /** 复用一块直连缓冲，避免每个音频块都 allocateDirect 造成抖动。 */
    private fun scratchFor(size: Int): ByteBuffer {
        val buf = scratch?.takeIf { it.capacity() >= size }
            ?: ByteBuffer.allocateDirect(size).order(ByteOrder.LITTLE_ENDIAN).also { scratch = it }
        buf.clear()
        buf.order(ByteOrder.LITTLE_ENDIAN)
        return buf
    }

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT &&
            inputAudioFormat.channelCount == 2 &&
            inputAudioFormat.sampleRate > 0
        out = AudioProcessor.EMPTY_BUFFER
        ended = false
        return inputAudioFormat
    }

    override fun isActive(): Boolean = supported

    override fun queueInput(inputBuffer: ByteBuffer) {
        val n = inputBuffer.remaining()
        if (n <= 0) {
            out = AudioProcessor.EMPTY_BUFFER
            return
        }
        val dst = scratchFor(n)
        val src = inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        if (!enabled) {
            dst.put(src)
        } else {
            val srcShorts = src.asShortBuffer()
            val dstShorts = dst.asShortBuffer()
            val frames = srcShorts.remaining() / 2
            for (i in 0 until frames) {
                val l = srcShorts.get().toInt()
                val r = srcShorts.get().toInt()
                // 相减后乘 0.9，尽量把音量补回来又不过载
                val v = ((l - r) * 0.9f).toInt().coerceIn(-32768, 32767)
                dstShorts.put(v.toShort())
                dstShorts.put(v.toShort())
            }
        }
        // 输入必须被完整消费，否则下游会把这段重复喂进来
        src.position(src.limit())
        dst.position(0).limit(n)
        out = dst
    }

    override fun queueEndOfStream() {
        ended = true
    }

    override fun getOutput(): ByteBuffer = out

    override fun isEnded(): Boolean = ended

    override fun flush() {
        out = AudioProcessor.EMPTY_BUFFER
        ended = false
    }

    override fun reset() = flush()
}

/** 全局单例，播放服务和界面共用同一个开关。 */
object VocalCut {
    val processor = VocalCutProcessor()
}
