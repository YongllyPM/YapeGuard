package com.yapeguard.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.yapeguard.MainActivity
import com.yapeguard.YapeGuardApp
import kotlinx.coroutines.*

class LocationService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var fusedLocationClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null

    companion object {
        const val TAG = "LocationService"
        const val ACTION_START_TRACKING = "com.yapeguard.START_TRACKING"
        const val ACTION_STOP_TRACKING = "com.yapeguard.STOP_TRACKING"
        const val EXTRA_STOLEN_MODE = "stolen_mode"
        private const val NOTIFICATION_ID = 2002
        private const val CHANNEL = "stolen_channel"

        var lastKnownLocation: Location? = null
            private set
        var isTracking = false
            private set
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_TRACKING -> {
                startTracking(intent.getBooleanExtra(EXTRA_STOLEN_MODE, false))
            }
            ACTION_STOP_TRACKING -> {
                stopTracking()
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startTracking(stolenMode: Boolean) {
        startForeground(NOTIFICATION_ID, buildNotification(stolenMode))
        isTracking = true

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            if (stolenMode) 5000L else 30000L
        ).apply {
            setMinUpdateDistanceMeters(5f)
            setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
            setWaitForAccurateLocation(true)
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    lastKnownLocation = location
                    if (stolenMode) {
                        scope.launch {
                            YapeGuardApp.instance.database.notificationDao().insert(
                                com.yapeguard.data.NotificationEntity(
                                    sender = "LOCATION_UPDATE",
                                    amount = "",
                                    verificationCode = "",
                                    type = "LOCATION",
                                    timestamp = System.currentTimeMillis(),
                                    rawText = "Lat: ${location.latitude}, Lng: ${location.longitude}"
                                )
                            )
                        }
                    }
                }
            }
        }

        try {
            fusedLocationClient?.requestLocationUpdates(
                locationRequest,
                locationCallback!!,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    private fun stopTracking() {
        isTracking = false
        locationCallback?.let { fusedLocationClient?.removeLocationUpdates(it) }
        scope.cancel()
    }

    private fun buildNotification(stolenMode: Boolean): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (stolenMode) "YapeGuard - Rastreo Robado" else "YapeGuard - Ubicación"
        val text = if (stolenMode) "Rastreo de ubicación activo (modo robado)" else "Monitoreo de ubicación activo"

        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTracking()
    }
}
