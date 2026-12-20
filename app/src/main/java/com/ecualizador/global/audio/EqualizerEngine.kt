package com.ecualizador.global.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.ecualizador.global.data.BAND_COUNT
import com.ecualizador.global.data.EqState
import com.ecualizador.global.data.FREQUENCIES_HZ
import kotlin.math.abs

object EqualizerEngine {

    private const val TAG = "EqualizerEngine"
    private const val GLOBAL_SESSION = 0
    private const val CHANNEL_COUNT = 2

    private var dynamics: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var loudness: LoudnessEnhancer? = null

    fun apply(state: EqState): Boolean {
        if (!state.enabled) {
            release()
            return true
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                applyDynamics(state)
            } else {
                applyEqualizer(state)
            }
            applyLoudness(state)
            true
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo aplicar el ecualizador", e)
            false
        }
    }

    fun release() {
        dynamics?.release()
        dynamics = null
        equalizer?.release()
        equalizer = null
        loudness?.release()
        loudness = null
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyDynamics(state: EqState) {
        val dp = dynamics ?: createDynamics().also { dynamics = it }
        for (channel in 0 until CHANNEL_COUNT) {
            val eq = dp.getPostEqByChannelIndex(channel)
            eq.isEnabled = true
            for (band in 0 until BAND_COUNT) {
                eq.setBand(
                    band,
                    DynamicsProcessing.EqBand(true, FREQUENCIES_HZ[band].toFloat(), state.bands[band].toFloat())
                )
            }
            dp.setPostEqByChannelIndex(channel, eq)
        }
        dp.enabled = true
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun createDynamics(): DynamicsProcessing {
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            CHANNEL_COUNT,
            false, 0,
            false, 0,
            true, BAND_COUNT,
            false
        ).build()
        return DynamicsProcessing(0, GLOBAL_SESSION, config)
    }

    private fun applyEqualizer(state: EqState) {
        val eq = equalizer ?: Equalizer(0, GLOBAL_SESSION).also { equalizer = it }
        val range = eq.bandLevelRange
        for (band in 0 until eq.numberOfBands.toInt()) {
            val centerHz = eq.getCenterFreq(band.toShort()) / 1000
            val nearest = FREQUENCIES_HZ.indices.minBy { abs(FREQUENCIES_HZ[it] - centerHz) }
            val level = (state.bands[nearest] * 100).coerceIn(range[0].toInt(), range[1].toInt())
            eq.setBandLevel(band.toShort(), level.toShort())
        }
        eq.enabled = true
    }

    private fun applyLoudness(state: EqState) {
        val le = loudness ?: LoudnessEnhancer(GLOBAL_SESSION).also { loudness = it }
        le.setTargetGain(state.boostDb * 100)
        le.enabled = state.boostDb > 0
    }
}
