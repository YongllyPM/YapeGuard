package com.yapeguard.service

import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.*

class FloatingWindowService : LifecycleService() {

    companion object {
        const val ACTION_SHOW = "com.yapeguard.SHOW_FLOATING"
        const val ACTION_HIDE = "com.yapeguard.HIDE_FLOATING"
        const val EXTRA_NOTIFICATION_SENDER = "sender"
        const val EXTRA_NOTIFICATION_AMOUNT = "amount"
        const val TAG = "FloatingWindowService"
    }

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createFloatingButton()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_SHOW -> showOverlay()
            ACTION_HIDE -> hideOverlay()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOverlay()
        serviceScope.cancel()
        cameraProvider?.unbindAll()
    }

    private fun createFloatingButton() {
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val sizeInPx = (60 * resources.displayMetrics.density).toInt()

        val params = WindowManager.LayoutParams(
            sizeInPx,
            sizeInPx,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = (16 * resources.displayMetrics.density).toInt()
            y = (100 * resources.displayMetrics.density).toInt()
        }

        val button = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_camera)
            setColorFilter(0xFFFFFFFF.toInt())
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF9C27B0.toInt())
            }
            background = bg
            setPadding(16, 16, 16, 16)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }

        button.setOnClickListener {
            takePhoto()
        }

        floatingView = button
        windowManager?.addView(floatingView, params)
    }

    private fun showOverlay() {
        floatingView?.visibility = View.VISIBLE
    }

    private fun hideOverlay() {
        floatingView?.visibility = View.GONE
    }

    private fun removeOverlay() {
        floatingView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {}
            floatingView = null
        }
    }

    private fun takePhoto() {
        hideOverlay()

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                startCameraCapture()
            } catch (e: Exception) {
                Toast.makeText(this, "YapeGuard: Error tomando foto", Toast.LENGTH_SHORT).show()
                showOverlay()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun startCameraCapture() {
        val provider = cameraProvider ?: run {
            Toast.makeText(this, "YapeGuard: Error tomando foto", Toast.LENGTH_SHORT).show()
            showOverlay()
            return
        }

        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(Surface.ROTATION_0)
            .build()

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
            .build()

        provider.unbindAll()

        try {
            provider.bindToLifecycle(this@FloatingWindowService, cameraSelector, imageCapture)
        } catch (e: Exception) {
            Toast.makeText(this, "YapeGuard: Error tomando foto", Toast.LENGTH_SHORT).show()
            showOverlay()
            return
        }

        val photoDir = getExternalFilesDir(null)?.let { File(it, "yapeguard_photos") }
        if (photoDir != null && !photoDir.exists()) {
            photoDir.mkdirs()
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val photoFile = File(photoDir, "YAPEFLOAT_$timestamp.jpg")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Toast.makeText(
                        this@FloatingWindowService,
                        "YapeGuard: Foto capturada",
                        Toast.LENGTH_SHORT
                    ).show()
                    provider.unbindAll()
                    resumeOverlay()
                }

                override fun onError(exc: ImageCaptureException) {
                    Toast.makeText(
                        this@FloatingWindowService,
                        "YapeGuard: Error tomando foto",
                        Toast.LENGTH_SHORT
                    ).show()
                    provider.unbindAll()
                    resumeOverlay()
                }
            }
        )
    }

    private fun resumeOverlay() {
        serviceScope.launch {
            delay(2000)
            showOverlay()
        }
    }
}
