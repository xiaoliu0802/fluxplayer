package com.fluxplayer.app

import android.media.audiofx.Equalizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 系统音频均衡器：挂在当前播放的音频会话上，设备不支持时静默降级。 */
object Eq {

    private var fx: Equalizer? = null
    private var session = 0
    private var centers = IntArray(0)

    var bands by mutableIntStateOf(0); private set
    var minLevel by mutableIntStateOf(-15000); private set
    var maxLevel by mutableIntStateOf(15000); private set
    var available by mutableStateOf(false); private set
    var presets by mutableStateOf<List<Pair<Int, String>>>(emptyList()); private set
    var preset by mutableIntStateOf(-1); private set

    fun attach(sessionId: Int) {
        if (sessionId == 0) return
        if (sessionId == session && fx != null) {
            apply()
            return
        }
        release()
        session = sessionId
        runCatching {
            val e = Equalizer(0, sessionId)
            fx = e
            bands = e.numberOfBands.toInt()
            val r = e.bandLevelRange
            minLevel = r[0].toInt()
            maxLevel = r[1].toInt()
            centers = IntArray(bands) { b -> e.getCenterFreq(b.toShort()) }
            presets = (0 until e.numberOfPresets.toInt()).map { i ->
                i to (runCatching { e.getPresetName(i.toShort()) }.getOrNull()?.trim().orEmpty()
                    .ifEmpty { "预设 ${i + 1}" })
            }
            available = true
        }.onFailure {
            fx = null
            bands = 0
            available = false
        }
        apply()
    }

    fun centerHz(band: Int): Int = centers.getOrElse(band) { 0 } / 1000

    fun gainMb(band: Int): Int = gains().getOrElse(band) { 0 }

    fun setGainMb(band: Int, levelMb: Int) {
        val list = gains().toMutableList()
        while (list.size <= band) list.add(0)
        list[band] = levelMb.coerceIn(minLevel, maxLevel)
        AppSettings.eqGains = list.joinToString(",")
        AppSettings.persist()
        preset = -1
        apply()
    }

    /** 套用系统预设，然后把设备实际的各段电平读回来存好，界面滑块跟着动。 */
    fun usePreset(index: Int) {
        val e = fx ?: return
        runCatching {
            e.usePreset(index.toShort())
            preset = index
            val levels = (0 until bands).map { b -> e.getBandLevel(b.toShort()).toInt() }
            AppSettings.eqGains = levels.joinToString(",")
            if (!AppSettings.eqOn) AppSettings.eqOn = true
            AppSettings.persist()
            e.enabled = AppSettings.eqOn
        }
    }

    fun apply() {
        val e = fx ?: return
        runCatching {
            e.enabled = AppSettings.eqOn
            if (AppSettings.eqOn) {
                val g = gains()
                for (b in 0 until bands) {
                    e.setBandLevel(b.toShort(), g.getOrElse(b) { 0 }.toShort())
                }
            }
        }
    }

    fun release() {
        runCatching { fx?.release() }
        fx = null
        bands = 0
        available = false
        presets = emptyList()
        preset = -1
        session = 0
        centers = IntArray(0)
    }

    private fun gains(): List<Int> =
        AppSettings.eqGains.split(",").mapNotNull { it.trim().toIntOrNull() }
}
