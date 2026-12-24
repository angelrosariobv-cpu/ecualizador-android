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
import com.ecualizador.global.service.EqualizerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class EqualizerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = EqPrefs(application)

    private val _state = MutableStateFlow(prefs.load())
    val state: StateFlow<EqState> = _state.asStateFlow()

    private val _engineError = MutableStateFlow(false)
    val engineError: StateFlow<Boolean> = _engineError.asStateFlow()

    private val _locked = MutableStateFlow(prefs.loadLocked())
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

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
