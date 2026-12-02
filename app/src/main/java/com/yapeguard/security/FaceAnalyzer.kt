package com.yapeguard.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.yapeguard.data.AuthorizedPersonEntity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class FaceAnalyzer(private val context: Context) {

    companion object {
        private const val TAG = "FaceAnalyzer"
    }

    private val detector: FaceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .build()

        FaceDetection.getClient(options)
    }

    suspend fun detectFaces(photoPath: String): List<FaceData> {
        return try {
            val bitmap = BitmapFactory.decodeFile(photoPath) ?: return emptyList()
            val image = InputImage.fromBitmap(bitmap, 0)

            val faces = suspendCancellableCoroutine<List<com.google.mlkit.vision.face.Face>> { cont ->
                detector.process(image)
                    .addOnSuccessListener { faceList -> cont.resume(faceList) }
                    .addOnFailureListener { cont.resume(emptyList()) }
            }

            faces.map { face ->
                FaceData(
                    boundingBox = face.boundingBox,
                    leftEyeOpenProbability = face.leftEyeOpenProbability ?: 0f,
                    rightEyeOpenProbability = face.rightEyeOpenProbability ?: 0f,
                    smilingProbability = face.smilingProbability ?: 0f,
                    eulerY = face.headEulerAngleY,
                    eulerZ = face.headEulerAngleZ,
                    faceId = face.trackingId ?: -1
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error detectando rostros", e)
            emptyList()
        }
    }

    suspend fun isAuthorizedFace(
        photoPath: String,
        authorizedPersons: List<AuthorizedPersonEntity>
    ): Boolean {
        if (authorizedPersons.isEmpty()) return false

        val faces = detectFaces(photoPath)
        if (faces.isEmpty()) {
            Log.w(TAG, "No se detectaron rostros")
            return false
        }

        val bitmap = BitmapFactory.decodeFile(photoPath) ?: return false

        for (authorized in authorizedPersons) {
            if (authorized.photoPath.isBlank()) continue

            val authorizedBitmap = BitmapFactory.decodeFile(authorized.photoPath) ?: continue

            val similarity = compareFaces(bitmap, authorizedBitmap)
            if (similarity > 0.65f) {
                Log.d(TAG, "Rostro coincidente encontrado: ${authorized.name}")
                return true
            }
        }

        return false
    }

    private fun compareFaces(bitmap1: Bitmap, bitmap2: Bitmap): Float {
        val resized1 = Bitmap.createScaledBitmap(bitmap1, 100, 100, true)
        val resized2 = Bitmap.createScaledBitmap(bitmap2, 100, 100, true)

        var totalDiff = 0L
        val totalPixels = 100 * 100

        for (x in 0 until 100) {
            for (y in 0 until 100) {
                val pixel1 = resized1.getPixel(x, y)
                val pixel2 = resized2.getPixel(x, y)

                val r1 = android.graphics.Color.red(pixel1)
                val g1 = android.graphics.Color.green(pixel1)
                val b1 = android.graphics.Color.blue(pixel1)

                val r2 = android.graphics.Color.red(pixel2)
                val g2 = android.graphics.Color.green(pixel2)
                val b2 = android.graphics.Color.blue(pixel2)

                totalDiff += Math.abs(r1 - r2) + Math.abs(g1 - g2) + Math.abs(b1 - b2)
            }
        }

        val avgDiff = totalDiff.toFloat() / (totalPixels * 3 * 255)
        val similarity = 1f - avgDiff

        resized1.recycle()
        resized2.recycle()

        return similarity
    }

    fun close() {
        detector.close()
    }
}

data class FaceData(
    val boundingBox: android.graphics.Rect,
    val leftEyeOpenProbability: Float,
    val rightEyeOpenProbability: Float,
    val smilingProbability: Float,
    val eulerY: Float,
    val eulerZ: Float,
    val faceId: Int
)
