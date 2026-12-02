package com.yapeguard.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.yapeguard.YapeGuardApp
import com.yapeguard.data.UserCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == "android.intent.action.QUICKBOOT_POWERON") {

            Log.d("BootReceiver", "Dispositivo reiniciado, verificando configuración YapeGuard")

            runBlocking {
                val settings = YapeGuardApp.instance.settingsRepository.settingsFlow.first()
                if (!settings.isFirstLaunch) {
                    val serviceIntent = Intent(context, LocationService::class.java).apply {
                        action = LocationService.ACTION_START_TRACKING
                    }
                    try {
                        context.startForegroundService(serviceIntent)
                    } catch (e: Exception) {
                        Log.e("BootReceiver", "Error iniciando servicio", e)
                    }
                }
            }
        }
    }
}
