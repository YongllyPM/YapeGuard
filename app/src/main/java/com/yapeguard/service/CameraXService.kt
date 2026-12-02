package com.yapeguard.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.yapeguard.MainActivity
import com.yapeguard.YapeGuardApp
import com.yapeguard.data.SuspiciousEventEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class CameraXService : LifecycleService() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        const val TAG = "CameraXService"
        const val ACTION_CAPTURE = "com.yapeguard.CAPTURE_X"
        const val EXTRA_NOTIFICATION_SENDER = "sender"
        const val EXTRA_NOTIFICATION_AMOUNT = "amount"
        private const val NOTIFICATION_ID = 2002
        private const val CHANNEL = "security_channel"
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        startForeground(NOTIFICATION_ID, buildNotification())

        if (intent?.action == ACTION_CAPTURE) {
            val sender = intent.getStringExtra(EXTRA_NOTIFICATION_SENDER) ?: ""
            val amount = intent.getStringExtra(EXTRA_NOTIFICATION_AMOUNT) ?: ""
            captureWithRetry(sender, amount)
        }

        return START_NOT_STICKY
    }

    private fun captureWithRetry(sender: String, amount: String) {
        scope.launch {
            var attempts = 0
            val maxAttempts = 3
            while (attempts < maxAttempts) {
                try {
                    val file = capturePhoto()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@CameraXService, "YapeGuard: Foto capturada con CameraX", Toast.LENGTH_SHORT).show()
                    }
                    checkAndReport(file, sender, amount)
                    break
                } catch (e: Exception) {
                    attempts++
                    Log.e(TAG, "Intento $attempts fallo", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@CameraXService, "YapeGuard: Reintentando foto ($attempts/$maxAttempts)...", Toast.LENGTH_SHORT).show()
                    }
                    if (attempts < maxAttempts) delay(3000)
                }
            }
            withContext(Dispatchers.Main) { stopSelf() }
        }
    }

    private suspend fun capturePhoto(): File {
        return suspendCancellableCoroutine { cont ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
            cameraProviderFuture.addListener({
                try {
                    val provider = cameraProviderFuture.get()

                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                    provider.unbindAll()
                    provider.bindToLifecycle(this@CameraXService, cameraSelector, imageCapture)

                    val photoDir = getExternalFilesDir(null)?.let { File(it, "yapeguard_photos") }
                    if (photoDir != null && !photoDir.exists()) {
                        photoDir.mkdirs()
                    }
                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val photoFile = File(photoDir, "YAPECAMERAX_$timestamp.jpg")

                    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                    imageCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(this@CameraXService),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                if (cont.isActive) cont.resume(photoFile, null)
                            }

                            override fun onError(exc: ImageCaptureException) {
                                Log.e(TAG, "Error capturando", exc)
                                if (cont.isActive) cont.resumeWith(Result.failure(exc))
                            }
                        }
                    )
                } catch (e: Exception) {
                    if (cont.isActive) cont.resumeWith(Result.failure(e))
                }
            }, ContextCompat.getMainExecutor(this))
        }
    }

    private suspend fun checkAndReport(photoFile: File, sender: String, amount: String) {
        val settings = YapeGuardApp.instance.settingsRepository
        val settingsData = settings.settingsFlow.first()
        if (!settingsData.faceDetectionEnabled) return

        val db = YapeGuardApp.instance.database
        val authorizedPersons = db.authorizedPersonDao().getAll().first()

        if (authorizedPersons.isEmpty()) {
            if (settingsData.autoReportEnabled || settingsData.category == com.yapeguard.data.UserCategory.ANCIANO) {
                val event = SuspiciousEventEntity(
                    photoPath = photoFile.absolutePath,
                    timestamp = System.currentTimeMillis(),
                    description = "Persona no autorizada detectada. Remitente: $sender, Monto: $amount",
                    reportedTo = settingsData.trustedContactName,
                    sentVia = settingsData.notifyVia
                )
                db.suspiciousEventDao().insert(event)
            }
            return
        }

        try {
            val faceAnalyzer = com.yapeguard.security.FaceAnalyzer(this)
            val isAuthorized = faceAnalyzer.isAuthorizedFace(photoFile.absolutePath, authorizedPersons)
            if (!isAuthorized) {
                val event = SuspiciousEventEntity(
                    photoPath = photoFile.absolutePath,
                    timestamp = System.currentTimeMillis(),
                    description = "Persona no autorizada detectada. Remitente: $sender, Monto: $amount",
                    reportedTo = settingsData.trustedContactName,
                    sentVia = settingsData.notifyVia
                )
                db.suspiciousEventDao().insert(event)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analizando rostro", e)
        }
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("YapeGuard")
            .setContentText("Capturando con CameraX...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
