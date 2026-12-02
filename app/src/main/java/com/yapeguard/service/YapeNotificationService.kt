package com.yapeguard.service

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.yapeguard.YapeGuardApp
import com.yapeguard.data.NotificationEntity
import com.yapeguard.data.NotificationType
import com.yapeguard.data.YapeNotification
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class YapeNotificationService : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var lastYapeNotification: YapeNotification? = null

    companion object {
        private const val TAG = "YapeNotificationService"
        private const val YAPE_PACKAGE = "com.yape.pe"
        private const val YAPE_PACKAGE_BETA = "com.yape.pe.beta"

        var isRunning = false
            private set
        var onYapeNotification: ((YapeNotification) -> Unit)? = null
        var onYapeDetected: (() -> Unit)? = null
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        Log.d(TAG, "Servicio de notificaciones YapeGuard iniciado")
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        scope.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return

        val packageName = sbn.packageName
        if (packageName != YAPE_PACKAGE && packageName != YAPE_PACKAGE_BETA) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: text

        val fullText = "$title $bigText"
        Log.d(TAG, "Notificación Yape detectada: $fullText")

        val yapeNotification = parseYapeNotification(title, bigText, fullText)
        lastYapeNotification = yapeNotification

        scope.launch {
            try {
                val db = YapeGuardApp.instance.database
                db.notificationDao().insert(
                    NotificationEntity(
                        sender = yapeNotification.sender,
                        amount = yapeNotification.amount,
                        verificationCode = yapeNotification.verificationCode,
                        type = yapeNotification.type.name,
                        timestamp = yapeNotification.timestamp,
                        rawText = yapeNotification.rawText
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error guardando notificación", e)
            }
        }

        onYapeNotification?.invoke(yapeNotification)
        triggerCameraIfNeeded(yapeNotification)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    }

    private fun parseYapeNotification(title: String, bigText: String, fullText: String): YapeNotification {
        val type = when {
            fullText.contains("recibiste", ignoreCase = true) ||
            fullText.contains("te yapearon", ignoreCase = true) ||
            fullText.contains("envió", ignoreCase = true) -> NotificationType.YAPE_RECIBIDO
            fullText.contains("pagaste", ignoreCase = true) ||
            fullText.contains("enviaste", ignoreCase = true) -> NotificationType.YAPE_ENVIADO
            fullText.contains("pago", ignoreCase = true) -> NotificationType.PAGO_RECIBIDO
            else -> NotificationType.DESCONOCIDO
        }

        val sender = extractSender(fullText, title)
        val amount = extractAmount(fullText)
        val code = extractVerificationCode(fullText)

        return YapeNotification(
            sender = sender,
            amount = amount,
            verificationCode = code,
            type = type,
            rawText = fullText
        )
    }

    private fun extractSender(text: String, title: String): String {
        val patterns = listOf(
            Regex("""(?:de|from)\s+([A-ZÁÉÍÓÚÑ][a-záéíóúñ]+(?:\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+)*)"""),
            Regex("""([A-ZÁÉÍÓÚÑ][a-záéíóúñ]+(?:\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+)*)\s+te\s+(?:yapeó|envió)"""),
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                return match.groupValues[1].trim()
            }
        }

        if (title.isNotBlank() && !title.contains("Yape", ignoreCase = true)) {
            return title
        }

        return "Desconocido"
    }

    private fun extractAmount(text: String): String {
        val patterns = listOf(
            Regex("""S/\.?\s*(\d+(?:\.\d{1,2})?)"""),
            Regex("""(\d+(?:\.\d{1,2})?)\s*(?:soles|S/)"""),
            Regex("""\b(\d+(?:\.\d{1,2})?)\b""")
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                return "S/${match.groupValues[1]}"
            }
        }
        return ""
    }

    private fun extractVerificationCode(text: String): String {
        val patterns = listOf(
            Regex("""(?:código|code|verificación|verification)[:\s]*(\d{4,6})""", RegexOption.IGNORE_CASE),
            Regex("""(?: código| code)\s+(\d{4,6})"""),
            Regex("""\b(\d{4,6})\b""")
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        return ""
    }

    private fun triggerCameraIfNeeded(notification: YapeNotification) {
        if (notification.type == NotificationType.YAPE_RECIBIDO) {
            onYapeDetected?.invoke()

            val settingsRepo = YapeGuardApp.instance.settingsRepository
            val currentSettings = runBlocking { settingsRepo.settingsFlow.first() }
            if (!currentSettings.cameraOnYapeOpen) return

            when (currentSettings.captureMethod) {
                "camerax_bg" -> {
                    val intent = Intent(this, CameraXService::class.java).apply {
                        action = CameraXService.ACTION_CAPTURE
                        putExtra(CameraXService.EXTRA_NOTIFICATION_SENDER, notification.sender)
                        putExtra(CameraXService.EXTRA_NOTIFICATION_AMOUNT, notification.amount)
                    }
                    try { startForegroundService(intent) } catch (e: Exception) {
                        Log.e(TAG, "Error iniciando CameraX", e)
                    }
                }
                "media_proj" -> {
                    val intent = Intent(this, ScreenCaptureService::class.java).apply {
                        action = ScreenCaptureService.ACTION_START
                        putExtra(ScreenCaptureService.EXTRA_NOTIFICATION_SENDER, notification.sender)
                        putExtra(ScreenCaptureService.EXTRA_NOTIFICATION_AMOUNT, notification.amount)
                    }
                    try { startForegroundService(intent) } catch (e: Exception) {
                        Log.e(TAG, "Error iniciando ScreenCapture", e)
                    }
                }
                "floating" -> {
                    val intent = Intent(this, FloatingWindowService::class.java).apply {
                        action = FloatingWindowService.ACTION_SHOW
                        putExtra(FloatingWindowService.EXTRA_NOTIFICATION_SENDER, notification.sender)
                        putExtra(FloatingWindowService.EXTRA_NOTIFICATION_AMOUNT, notification.amount)
                    }
                    try { startService(intent) } catch (e: Exception) {
                        Log.e(TAG, "Error iniciando FloatingWindow", e)
                    }
                }
                "fg_camera" -> {
                    val intent = Intent(this, ForegroundCameraActivity::class.java).apply {
                        putExtra(ForegroundCameraActivity.EXTRA_NOTIFICATION_SENDER, notification.sender)
                        putExtra(ForegroundCameraActivity.EXTRA_NOTIFICATION_AMOUNT, notification.amount)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try { startActivity(intent) } catch (e: Exception) {
                        Log.e(TAG, "Error abriendo cámara", e)
                    }
                }
                else -> {
                    val intent = Intent(this, CameraXService::class.java).apply {
                        action = CameraXService.ACTION_CAPTURE
                        putExtra(CameraXService.EXTRA_NOTIFICATION_SENDER, notification.sender)
                        putExtra(CameraXService.EXTRA_NOTIFICATION_AMOUNT, notification.amount)
                    }
                    try { startForegroundService(intent) } catch (e: Exception) {
                        Log.e(TAG, "Error iniciando CameraX (default)", e)
                    }
                }
            }
        }
    }

    fun getLatestNotification(): YapeNotification? = lastYapeNotification
}
