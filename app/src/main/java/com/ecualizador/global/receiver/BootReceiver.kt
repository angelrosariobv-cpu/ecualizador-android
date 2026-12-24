package com.ecualizador.global.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ecualizador.global.data.EqPrefs
import com.ecualizador.global.service.EqualizerService

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        if (!EqPrefs(context).load().enabled) return
        try {
            EqualizerService.start(context)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Android no permitió iniciar el servicio tras el reinicio", e)
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
