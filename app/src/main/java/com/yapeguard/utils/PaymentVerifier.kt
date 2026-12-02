package com.yapeguard.utils

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.yapeguard.data.VerificationResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object PaymentVerifier {

    private const val TAG = "PaymentVerifier"

    suspend fun verifyPaymentScreen(
        context: Context,
        screenshotPath: String,
        expectedSender: String,
        expectedAmount: String,
        expectedCode: String
    ): VerificationResult {
        return try {
            val bitmap = BitmapFactory.decodeFile(screenshotPath)
                ?: return VerificationResult(
                    message = "No se pudo cargar la imagen. Intente de nuevo."
                )

            val image = InputImage.fromBitmap(bitmap, 0)

            val recognizedText = suspendCancellableCoroutine<String> { cont ->
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { result -> cont.resume(result.text) }
                    .addOnFailureListener { cont.resume("") }
            }

            if (recognizedText.isBlank()) {
                return VerificationResult(
                    message = "No se pudo leer el texto de la imagen. " +
                            "Asegúrese de que la foto no esté borrosa e intente de nuevo."
                )
            }

            Log.d(TAG, "Texto reconocido: $recognizedText")

            val senderMatch = verifySender(recognizedText, expectedSender)
            val amountMatch = verifyAmount(recognizedText, expectedAmount)
            val codeMatch = verifyCode(recognizedText, expectedCode)

            val matchCount = listOf(senderMatch, amountMatch, codeMatch).count { it }

            when {
                matchCount == 3 -> VerificationResult(
                    isAuthentic = true,
                    senderMatch = true,
                    amountMatch = true,
                    codeMatch = true,
                    message = "VERIFICADO CORRECTAMENTE\n\n" +
                            "El código de verificación, el monto y el remitente " +
                            "coinciden con la notificación recibida.\n\n" +
                            "Este pago es legítimo."
                )
                matchCount >= 2 -> VerificationResult(
                    isAuthentic = false,
                    senderMatch = senderMatch,
                    amountMatch = amountMatch,
                    codeMatch = codeMatch,
                    message = "POSIIBLE IRREGULARIDAD\n\n" +
                            "Algunos datos no coinciden:\n" +
                            "- Remitente: ${if (senderMatch) "Coincide" else "NO coincide"}\n" +
                            "- Monto: ${if (amountMatch) "Coincide" else "NO coincide"}\n" +
                            "- Código: ${if (codeMatch) "Coincide" else "NO coincide"}\n\n" +
                            "Tenga precaución con este pago."
                )
                matchCount == 1 -> VerificationResult(
                    isAuthentic = false,
                    senderMatch = senderMatch,
                    amountMatch = amountMatch,
                    codeMatch = codeMatch,
                    message = "POSIBLE ESTAFA\n\n" +
                            "Solo un dato coincide con la notificación.\n" +
                            "Se recomienda NO proceder con esta transacción.\n\n" +
                            "- Remitente: ${if (senderMatch) "Coincide" else "NO coincide"}\n" +
                            "- Monto: ${if (amountMatch) "Coincide" else "NO coincide"}\n" +
                            "- Código: ${if (codeMatch) "Coincide" else "NO coincide"}"
                )
                else -> {
                    val isBlurry = detectBlur(bitmap)
                    if (isBlurry) {
                        VerificationResult(
                            message = "IMAGEN BORROSA\n\n" +
                                    "La captura no es clara enough para verificar.\n" +
                                    "Por favor, tome una nueva captura más nítida."
                        )
                    } else {
                        VerificationResult(
                            message = "ESTAFA DETECTADA\n\n" +
                                    "Ningún dato coincide con la notificación recibida.\n" +
                                    "Esta captura parece ser FALSA.\n\n" +
                                    "NO proceda con esta transacción."
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error verificando pago", e)
            VerificationResult(
                message = "Error al verificar. Intente de nuevo."
            )
        }
    }

    private fun verifySender(text: String, expectedSender: String): Boolean {
        if (expectedSender.isBlank()) return true
        return text.contains(expectedSender, ignoreCase = true)
    }

    private fun verifyAmount(text: String, expectedAmount: String): Boolean {
        if (expectedAmount.isBlank()) return true
        val cleanAmount = expectedAmount.replace("S/", "").replace(" ", "").trim()
        val patterns = listOf(
            Regex("""S/\.?\s*\d+\.?\d*"""),
            Regex("""\d+\.?\d*\s*soles"""),
            Regex("""\d+\.?\d*""")
        )

        for (pattern in patterns) {
            val matches = pattern.findAll(text)
            for (match in matches) {
                val matchClean = match.value.replace("S/", "").replace("soles", "").replace(" ", "").trim()
                if (matchClean == cleanAmount) return true
            }
        }
        return false
    }

    private fun verifyCode(text: String, expectedCode: String): Boolean {
        if (expectedCode.isBlank()) return true
        return text.contains(expectedCode)
    }

    private fun detectBlur(bitmap: android.graphics.Bitmap): Boolean {
        val width = bitmap.width
        val height = bitmap.height
        val sampleSize = 4

        var sum = 0.0
        var count = 0

        for (x in 0 until width - sampleSize step sampleSize) {
            for (y in 0 until height - sampleSize step sampleSize) {
                val pixel1 = bitmap.getPixel(x, y)
                val pixel2 = bitmap.getPixel(x + sampleSize, y)

                val diff = Math.abs(
                    android.graphics.Color.red(pixel1) - android.graphics.Color.red(pixel2)
                ) + Math.abs(
                    android.graphics.Color.green(pixel1) - android.graphics.Color.green(pixel2)
                ) + Math.abs(
                    android.graphics.Color.blue(pixel1) - android.graphics.Color.blue(pixel2)
                )

                sum += diff
                count++
            }
        }

        val avgEdgeStrength = if (count > 0) sum / count else 0.0
        return avgEdgeStrength < 5.0
    }
}
