package com.yapeguard.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.*
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.yapeguard.MainActivity
import com.yapeguard.YapeGuardApp
import com.yapeguard.data.AuthorizedPersonEntity
import com.yapeguard.data.SuspiciousEventEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.*

class CameraService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var cameraDevice: CameraDevice? = null
    private var imageReader: ImageReader? = null
    private var captureSession: CameraCaptureSession? = null

    companion object {
        const val TAG = "CameraService"
        const val ACTION_CAPTURE = "com.yapeguard.CAPTURE_PHOTO"
        const val EXTRA_NOTIFICATION_SENDER = "sender"
        const val EXTRA_NOTIFICATION_AMOUNT = "amount"
        private const val NOTIFICATION_ID = 2001
        private const val CHANNEL = "security_channel"
        private const val CAMERA_TIMEOUT_MS = 8000L
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())

        if (intent?.action == ACTION_CAPTURE) {
            val sender = intent.getStringExtra(EXTRA_NOTIFICATION_SENDER) ?: ""
            val amount = intent.getStringExtra(EXTRA_NOTIFICATION_AMOUNT) ?: ""
            capturePhoto(sender, amount)
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("YapeGuard")
            .setContentText("Monitoreo de seguridad activo")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun capturePhoto(sender: String, amount: String) {
        scope.launch {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@CameraService, "YapeGuard: Detectando cámara...", Toast.LENGTH_SHORT).show()
            }

            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val frontCameraId = findFrontCamera(cameraManager)

            if (frontCameraId == null) {
                Log.e(TAG, "No se encontró cámara frontal")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CameraService, "YapeGuard: No se encontró cámara frontal", Toast.LENGTH_LONG).show()
                }
                withContext(Dispatchers.Main) { stopSelf() }
                return@launch
            }

            val hasPermission = checkCameraPermission()
            if (!hasPermission) {
                Log.e(TAG, "Permiso de cámara no otorgado")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CameraService, "YapeGuard: Permiso de cámara requerido", Toast.LENGTH_LONG).show()
                }
                withContext(Dispatchers.Main) { stopSelf() }
                return@launch
            }

            var attempts = 0
            val maxAttempts = 3
            while (attempts < maxAttempts) {
                try {
                    val bitmap = takeFrontCameraPhoto(cameraManager, frontCameraId)
                    if (bitmap != null) {
                        val photoPath = savePhoto(bitmap)
                        Log.d(TAG, "Foto capturada exitosamente: $photoPath")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@CameraService, "YapeGuard: Foto capturada", Toast.LENGTH_SHORT).show()
                        }
                        checkIfAuthorizedPerson(photoPath, sender, amount)
                        break
                    } else {
                        attempts++
                        Log.w(TAG, "Intento $attempts/$maxAttempts falló")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@CameraService, "YapeGuard: Reintentando foto ($attempts/$maxAttempts)...", Toast.LENGTH_SHORT).show()
                        }
                        if (attempts < maxAttempts) delay(3000L)
                    }
                } catch (e: Exception) {
                    attempts++
                    Log.e(TAG, "Error capturando foto (intento $attempts)", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@CameraService, "YapeGuard: Error cámara - ${e.message?.take(50)}", Toast.LENGTH_LONG).show()
                    }
                    if (attempts < maxAttempts) delay(3000L)
                }
            }

            if (attempts >= maxAttempts) {
                Log.e(TAG, "No se pudo capturar foto tras $maxAttempts intentos")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CameraService, "YapeGuard: No se pudo tomar foto. Verifique permisos de cámara", Toast.LENGTH_LONG).show()
                }
            }

            withContext(Dispatchers.Main) {
                stopSelf()
            }
        }
    }

    private fun checkCameraPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun takeFrontCameraPhoto(cameraManager: CameraManager, frontCameraId: String): Bitmap? {
        val imageCount = CompletableDeferred<Bitmap?>()

        try {
            imageReader = ImageReader.newInstance(
                1280, 720,
                android.graphics.ImageFormat.JPEG,
                1
            )

            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                val buffer: ByteBuffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                image.close()

                var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                val matrix = Matrix()
                matrix.preScale(-1f, 1f)
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

                imageCount.complete(bitmap)
            }, Handler(Looper.getMainLooper()))

            val stateCallback = object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    try {
                        capturePhotoFromCamera(camera)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error en captura", e)
                        imageCount.complete(null)
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    imageCount.complete(null)
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    Log.e(TAG, "Error cámara: $error")
                    camera.close()
                    imageCount.complete(null)
                }
            }

            cameraManager.openCamera(frontCameraId, stateCallback, Handler(Looper.getMainLooper()))

            val result = runBlocking {
                withTimeoutOrNull(CAMERA_TIMEOUT_MS) {
                    imageCount.await()
                }
            }

            cameraDevice?.close()
            imageReader?.close()

            return result

        } catch (e: Exception) {
            Log.e(TAG, "Error accediendo a cámara", e)
            cameraDevice?.close()
            imageReader?.close()
            return null
        }
    }

    private fun findFrontCamera(cameraManager: CameraManager): String? {
        for (cameraId in cameraManager.cameraIdList) {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
            if (facing == CameraCharacteristics.LENS_FACING_FRONT) {
                return cameraId
            }
        }
        return null
    }

    private fun capturePhotoFromCamera(camera: CameraDevice) {
        val surface = imageReader?.surface ?: return

        val captureRequest = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
            addTarget(surface)
            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
        }

        camera.createCaptureSession(
            listOf(surface),
            object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    session.capture(captureRequest.build(), null, Handler(Looper.getMainLooper()))
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    Log.e(TAG, "Configuración de cámara fallida")
                }
            },
            Handler(Looper.getMainLooper())
        )
    }

    private fun savePhoto(bitmap: Bitmap): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val photoDir = File(getExternalFilesDir(null), "yapeguard_photos")
        photoDir.mkdirs()

        val photoFile = File(photoDir, "YAPEGUARD_$timestamp.jpg")
        FileOutputStream(photoFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return photoFile.absolutePath
    }

    private suspend fun checkIfAuthorizedPerson(photoPath: String, sender: String, amount: String) {
        val db = YapeGuardApp.instance.database
        val settings = YapeGuardApp.instance.settingsRepository

        val settingsData = settings.settingsFlow.first()

        if (!settingsData.faceDetectionEnabled) return

        val authorizedPersons = db.authorizedPersonDao().getAll().first()

        if (authorizedPersons.isEmpty()) {
            if (settingsData.autoReportEnabled || settingsData.category == com.yapeguard.data.UserCategory.ANCIANO) {
                reportSuspiciousPerson(photoPath, sender, amount, settingsData)
            }
            return
        }

        try {
            val faceAnalyzer = com.yapeguard.security.FaceAnalyzer(this)
            val isAuthorized = faceAnalyzer.isAuthorizedFace(photoPath, authorizedPersons)

            if (!isAuthorized) {
                reportSuspiciousPerson(photoPath, sender, amount, settingsData)
            } else {
                Log.d(TAG, "Rostro autorizado detectado")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analizando rostro", e)
        }
    }

    private suspend fun reportSuspiciousPerson(
        photoPath: String,
        sender: String,
        amount: String,
        settings: com.yapeguard.data.AppSettings
    ) {
        val db = YapeGuardApp.instance.database

        val event = SuspiciousEventEntity(
            photoPath = photoPath,
            timestamp = System.currentTimeMillis(),
            description = "Persona no autorizada detectada al abrir Yape. Remitente: $sender, Monto: $amount",
            reportedTo = settings.trustedContactName,
            sentVia = settings.notifyVia
        )

        db.suspiciousEventDao().insert(event)

        com.yapeguard.utils.Notifier.sendSuspiciousAlert(
            this, photoPath, sender, amount, settings
        )

        Log.w(TAG, "Persona sospechosa reportada y foto guardada")
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        cameraDevice?.close()
        imageReader?.close()
    }
}
