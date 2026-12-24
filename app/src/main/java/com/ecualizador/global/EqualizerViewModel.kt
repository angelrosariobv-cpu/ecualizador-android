package com.ecualizador.global

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.ecualizador.global.audio.EqualizerEngine
import com.ecualizador.global.data.BAND_COUNT
import com.ecualizador.global.data.EqPrefs
import com.ecualizador.global.data.EqState
import com.ecualizador.global.data.MAX_BOOST_DB
import com.ecualizador.global.data.MAX_DB
import com.ecualizador.global.data.MIN_DB
import com.ecualizador.global.icon.DynamicIcon
import com.ecualizador.global.service.EqualizerService
import com.ecualizador.global.ui.theme.PALETTE_COUNT
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

class EqualizerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = EqPrefs(application)

    private val _state = MutableStateFlow(prefs.load())
    val state: StateFlow<EqState> = _state.asStateFlow()

    private val _engineError = MutableStateFlow(false)
    val engineError: StateFlow<Boolean> = _engineError.asStateFlow()

    private val _locked = MutableStateFlow(prefs.loadLocked())
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _paletteIndex = MutableStateFlow(prefs.loadPaletteIndex().coerceIn(0, PALETTE_COUNT - 1))
    val paletteIndex: StateFlow<Int> = _paletteIndex.asStateFlow()

    init {
        if (_state.value.enabled) commit(_state.value)
    }

    fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }

    fun setLocked(locked: Boolean) {
        _locked.value = locked
        prefs.saveLocked(locked)
    }

    fun setBand(index: Int, value: Int) = update { current ->
        current.copy(
            bands = current.bands.toMutableList().also { it[index] = value.coerceIn(MIN_DB, MAX_DB) }
        )
    }

    /**
     * Elige una paleta distinta a la actual (al abrir la app o pulsar el botón de paleta).
     * Solo cambia los colores de la interfaz; nunca toca el activity-alias en primer plano.
     */
    fun randomizePalette() {
        val current = _paletteIndex.value
        val next = (current + 1 + Random.nextInt(PALETTE_COUNT - 1)) % PALETTE_COUNT
        _paletteIndex.value = next
        prefs.savePaletteIndex(next)
    }

    /**
     * Sincroniza el activity-alias con la paleta actual. Se llama únicamente desde onStop,
     * y solo actúa si el ícono activo es distinto del que corresponde a la paleta actual.
     */
    fun syncIcon() {
        val palette = _paletteIndex.value
        if (palette == prefs.loadActiveIcon()) return
        DynamicIcon.apply(getApplication(), palette)
    }

    fun setBoost(db: Int) = update { it.copy(boostDb = db.coerceIn(0, MAX_BOOST_DB)) }

    fun reset() = update { it.copy(bands = List(BAND_COUNT) { 0 }, boostDb = 0) }

    private fun update(transform: (EqState) -> EqState) = commit(transform(_state.value))

    private fun commit(newState: EqState) {
        _state.value = newState
        prefs.save(newState)
        _engineError.value = !EqualizerEngine.apply(newState)
        val app = getApplication<Application>()
        if (newState.enabled) EqualizerService.start(app) else EqualizerService.stop(app)
    }
}
