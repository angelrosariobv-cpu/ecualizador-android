package com.ecualizador.global.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.ecualizador.global.data.EqPrefs

/**
 * Cambia el ícono de la app habilitando el activity-alias de la paleta activa.
 * Solo debe invocarse en segundo plano (onStop): se usa DONT_KILL_APP y siempre
 * se habilita primero el alias nuevo antes de deshabilitar el anterior.
 */
object DynamicIcon {

    // Mismo orden que PALETTES. El alias 0 está habilitado por defecto en el manifiesto.
    private val ALIASES = listOf(
        "LauncherNeon",
        "LauncherAcido",
        "LauncherElectrico",
        "LauncherFuego",
        "LauncherUltravioleta",
        "LauncherTurquesa",
        "LauncherLaser",
        "LauncherDorado"
    )

    fun apply(context: Context, paletteIndex: Int) {
        val idx = paletteIndex.coerceIn(0, ALIASES.lastIndex)
        val prefs = EqPrefs(context)
        val pm = context.packageManager
        val pkg = context.packageName

        if (isAliasEnabled(pm, pkg, idx) && ALIASES.indices
                .filter { it != idx }
                .all { i -> pm.getComponentEnabledSetting(component(pkg, i)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED }
        ) {
            prefs.saveActiveIcon(idx)
            return
        }

        // 1) Habilitar primero el alias nuevo.
        pm.setComponentEnabledSetting(
            component(pkg, idx),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        // 2) Solo después deshabilitar los demás.
        ALIASES.indices.filter { it != idx }.forEach { i ->
            pm.setComponentEnabledSetting(
                component(pkg, i),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        prefs.saveActiveIcon(idx)
    }

    private fun component(pkg: String, index: Int) =
        ComponentName(pkg, "$pkg.${ALIASES[index]}")

    /**
     * El alias 0 está declarado android:enabled="true" en el manifiesto, por lo que
     * PackageManager devuelve COMPONENT_ENABLED_STATE_DEFAULT hasta que se toca por primera vez.
     */
    private fun isAliasEnabled(pm: PackageManager, pkg: String, index: Int): Boolean {
        val state = pm.getComponentEnabledSetting(component(pkg, index))
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (index == 0 && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
    }
}
