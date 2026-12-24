package com.ecualizador.global.data

import android.content.Context

data class EqState(
    val enabled: Boolean = false,
    val bands: List<Int> = List(BAND_COUNT) { 0 },
    val boostDb: Int = 0
)

class EqPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("equalizer_prefs", Context.MODE_PRIVATE)

    fun load(): EqState = EqState(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        bands = List(BAND_COUNT) { prefs.getInt("band_$it", 0).coerceIn(MIN_DB, MAX_DB) },
        boostDb = prefs.getInt(KEY_BOOST, 0).coerceIn(0, MAX_BOOST_DB)
    )

    fun save(state: EqState) {
        prefs.edit().apply {
            putBoolean(KEY_ENABLED, state.enabled)
            state.bands.forEachIndexed { index, value -> putInt("band_$index", value) }
            putInt(KEY_BOOST, state.boostDb)
        }.apply()
    }

    fun loadLocked(): Boolean = prefs.getBoolean(KEY_LOCKED, false)

    fun saveLocked(locked: Boolean) {
        prefs.edit().putBoolean(KEY_LOCKED, locked).apply()
    }

    fun loadPaletteIndex(): Int = prefs.getInt(KEY_PALETTE, 0)

    fun savePaletteIndex(index: Int) {
        prefs.edit().putInt(KEY_PALETTE, index).apply()
    }

    fun loadActiveIcon(): Int = prefs.getInt(KEY_ACTIVE_ICON, 0)

    fun saveActiveIcon(index: Int) {
        prefs.edit().putInt(KEY_ACTIVE_ICON, index).apply()
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_BOOST = "boost_db"
        const val KEY_LOCKED = "sliders_locked"
        const val KEY_PALETTE = "palette_index"
        const val KEY_ACTIVE_ICON = "active_icon_index"
    }
}
