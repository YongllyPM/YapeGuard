package com.yapeguard.service

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ForegroundCameraActivity : ComponentActivity() {

    companion object {
        const val TAG = "ForegroundCameraActivity"
        const val EXTRA_NOTIFICATION_SENDER = "sender"
        const val EXTRA_NOTIFICATION_AMOUNT = "amount"
    }

    private var photoFile: File? = null
    private var photoUri: Uri? = null

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            savePhotoAndFinish()
        } else {
            Toast.makeText(this, "YapeGuard: Foto cancelada", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sender = intent.getStringExtra(EXTRA_NOTIFICATION_SENDER) ?: "unknown"
        val amount = intent.getStringExtra(EXTRA_NOTIFICATION_AMOUNT) ?: "0.00"

        Log.d(TAG, "Foreground camera capture requested. sender=$sender, amount=$amount")

        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            photoFile = File(cacheDir, "temp_photo_$timestamp.jpg")
            photoUri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                photoFile!!
            )

            takePictureLauncher.launch(photoUri!!)
        } catch (e: Exception) {
            Log.e(TAG, "Error launching camera: ${e.message}")
            Toast.makeText(this, "YapeGuard: Foto cancelada", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun savePhotoAndFinish() {
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val yapeguardDir = File(getExternalFilesDir(null), "yapeguard_photos")
            if (!yapeguardDir.exists()) {
                yapeguardDir.mkdirs()
            }
            val destFile = File(yapeguardDir, "YAPEFRONT_$timestamp.jpg")

            photoFile?.inputStream()?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            Log.d(TAG, "Photo saved to: ${destFile.absolutePath}")
            Toast.makeText(this, "YapeGuard: Foto capturada desde cámara", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Error saving photo: ${e.message}")
        } finally {
            photoFile?.delete()
            finish()
        }
    }
}
