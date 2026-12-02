package com.yapeguard.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
import com.yapeguard.MainActivity
import com.yapeguard.YapeGuardApp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val handler = Handler(Looper.getMainLooper())
    private var displayWidth = 0
    private var displayHeight = 0
    private var screenDensity = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildNotification()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)

                if (resultCode == 0 || resultData == null) {
                    showToast("YapeGuard: Error en captura de pantalla")
                    stopSelf()
                    return START_NOT_STICKY
                }

                captureResultCode = resultCode
                captureResultData = resultData

                val sender = intent.getStringExtra(EXTRA_NOTIFICATION_SENDER) ?: ""
                val amount = intent.getStringExtra(EXTRA_NOTIFICATION_AMOUNT) ?: ""

                startScreenCapture()
            }
            ACTION_STOP -> {
                stopScreenCapture()
                stopSelf()
            }
            else -> {
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun startScreenCapture() {
        val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val displayMetrics = DisplayMetrics()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            val bounds = windowMetrics.bounds
            displayWidth = bounds.width()
            displayHeight = bounds.height()
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(displayMetrics)
            displayWidth = displayMetrics.widthPixels
            displayHeight = displayMetrics.heightPixels
        }

        val densityDpi = resources.displayMetrics.densityDpi
        screenDensity = densityDpi

        imageReader = ImageReader.newInstance(
            displayWidth,
            displayHeight,
            PixelFormat.RGBA_8888,
            2
        )

        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        try {
            mediaProjection = projectionManager.getMediaProjection(captureResultCode, captureResultData!!)

            if (mediaProjection == null) {
                showToast("YapeGuard: Error en captura de pantalla")
                stopSelf()
                return
            }

            virtualDisplay = mediaProjection!!.createVirtualDisplay(
                "YapeGuardScreenCapture",
                displayWidth,
                displayHeight,
                screenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader!!.surface,
                null,
                handler
            )

            handler.postDelayed({
                captureScreen()
            }, 500)

        } catch (e: Exception) {
            showToast("YapeGuard: Error en captura de pantalla")
            stopSelf()
        }
    }

    private fun captureScreen() {
        try {
            val image: Image? = imageReader?.acquireLatestImage()

            if (image != null) {
                val planes = image.planes
                val buffer = planes[0].buffer
                val pixelStride = planes[0].pixelStride
                val rowStride = planes[0].rowStride
                val rowPadding = rowStride - pixelStride * displayWidth

                val bitmap = Bitmap.createBitmap(
                    displayWidth + rowPadding / pixelStride,
                    displayHeight,
                    Bitmap.Config.ARGB_8888
                )
                bitmap.copyPixelsFromBuffer(buffer)

                val croppedBitmap = Bitmap.createBitmap(bitmap, 0, 0, displayWidth, displayHeight)

                if (croppedBitmap != bitmap) {
                    bitmap.recycle()
                }

                image.close()

                saveScreenshot(croppedBitmap)
                showToast("YapeGuard: Captura de pantalla realizada")
            } else {
                showToast("YapeGuard: Error en captura de pantalla")
            }
        } catch (e: Exception) {
            showToast("YapeGuard: Error en captura de pantalla")
        } finally {
            stopScreenCapture()
            stopSelf()
        }
    }

    private fun saveScreenshot(bitmap: Bitmap) {
        try {
            val yapeGuardDir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "yapeguard_photos")
            if (!yapeGuardDir.exists()) {
                yapeGuardDir.mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "YAPESCREENCAP_${timestamp}.jpg"
            val file = File(yapeGuardDir, fileName)

            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
                outputStream.flush()
            }

            bitmap.recycle()
        } catch (e: Exception) {
            showToast("YapeGuard: Error en captura de pantalla")
        }
    }

    private fun stopScreenCapture() {
        try {
            virtualDisplay?.release()
            virtualDisplay = null

            imageReader?.close()
            imageReader = null

            mediaProjection?.stop()
            mediaProjection = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "security_channel",
                "YapeGuard Security",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "YapeGuard screen capture service"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, "security_channel")
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("YapeGuard")
            .setContentText("Monitoreando notificaciones de Yape")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun showToast(message: String) {
        handler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopScreenCapture()
    }

    companion object {
        const val ACTION_START = "com.yapeguard.START_SCREEN_CAPTURE"
        const val ACTION_STOP = "com.yapeguard.STOP_SCREEN_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_NOTIFICATION_SENDER = "sender"
        const val EXTRA_NOTIFICATION_AMOUNT = "amount"
        const val TAG = "ScreenCaptureService"
        const val NOTIFICATION_ID = 2003

        var captureResultCode: Int = 0
        var captureResultData: Intent? = null
    }
}