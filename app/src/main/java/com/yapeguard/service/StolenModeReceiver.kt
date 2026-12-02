package com.yapeguard.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.yapeguard.YapeGuardApp
import com.yapeguard.utils.Notifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class StolenModeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == "com.yapeguard.STOLEN_ACTIVATED") {
            val email = intent.getStringExtra("recovery_email") ?: return

            Log.d("StolenModeReceiver", "Modo robado activado desde email: $email")

            runBlocking {
                val settingsRepo = YapeGuardApp.instance.settingsRepository
                val settings = settingsRepo.settingsFlow.first()

                settingsRepo.updateSettings(settings.copy(
                    stolenModeEnabled = true,
                    trustedContactEmail = email
                ))

                val locationIntent = Intent(context, LocationService::class.java).apply {
                    action = LocationService.ACTION_START_TRACKING
                    putExtra(LocationService.EXTRA_STOLEN_MODE, true)
                }
                try {
                    context.startForegroundService(locationIntent)
                } catch (e: Exception) {
                    Log.e("StolenModeReceiver", "Error iniciando rastreo", e)
                }
            }
        }
    }
}
