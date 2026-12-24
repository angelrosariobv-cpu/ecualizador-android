package com.ecualizador.global.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.ecualizador.global.data.EqPrefs

/**
 * Cambia el ícono de la app habilitando el activity-alias de la paleta activa.
 * Se usa DONT_KILL_APP para no cerrar la app mientras el usuario la usa.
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

        val targetEnabled = isEnabled(pm, ComponentName(pkg, "$pkg.${ALIASES[idx]}"))
        val othersDisabled = ALIASES.indices
            .filter { it != idx }
            .all { i ->
                pm.getComponentEnabledSetting(ComponentName(pkg, "$pkg.${ALIASES[i]}")) ==
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }

        if (targetEnabled && othersDisabled) {
            prefs.saveActiveIcon(idx)
            return
        }

        // Activar primero el nuevo alias y después desactivar los demás.
        pm.setComponentEnabledSetting(
            ComponentName(pkg, "$pkg.${ALIASES[idx]}"),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        ALIASES.indices.filter { it != idx }.forEach { i ->
            pm.setComponentEnabledSetting(
                ComponentName(pkg, "$pkg.${ALIASES[i]}"),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        prefs.saveActiveIcon(idx)
    }

    private fun isEnabled(pm: PackageManager, component: ComponentName): Boolean =
        pm.getComponentEnabledSetting(component) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
}
