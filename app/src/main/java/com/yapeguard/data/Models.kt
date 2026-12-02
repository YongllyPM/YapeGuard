package com.yapeguard.data

enum class UserCategory {
    NINO, ADULTO, ANCIANO
}

enum class NotificationType {
    YAPE_RECIBIDO, PAGO_RECIBIDO, YAPE_ENVIADO, DESCONOCIDO
}

data class YapeNotification(
    val id: Long = System.currentTimeMillis(),
    val sender: String = "",
    val amount: String = "",
    val verificationCode: String = "",
    val type: NotificationType = NotificationType.DESCONOCIDO,
    val timestamp: Long = System.currentTimeMillis(),
    val rawText: String = ""
)

data class AuthorizedPerson(
    val id: Long = 0,
    val name: String,
    val faceEmbedding: ByteArray? = null,
    val photoPath: String = "",
    val relationship: String = "",
    val category: UserCategory = UserCategory.ADULTO
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AuthorizedPerson) return false
        return id == other.id
    }
    override fun hashCode(): Int = id.hashCode()
}

data class SuspiciousEvent(
    val id: Long = System.currentTimeMillis(),
    val photoPath: String,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String = "",
    val reportedTo: String = "",
    val sentVia: String = ""
)

data class StolenReport(
    val id: Long = 0,
    val isActive: Boolean = false,
    val recoveryEmail: String = "",
    val recoveryPhone: String = "",
    val activatedAt: Long = 0L
)

data class AppSettings(
    val category: UserCategory = UserCategory.ADULTO,
    val isFirstLaunch: Boolean = true,
    val cameraOnYapeOpen: Boolean = true,
    val fontSize: Float = 16f,
    val isBoldFont: Boolean = false,
    val faceDetectionEnabled: Boolean = true,
    val stolenModeEnabled: Boolean = false,
    val autoReportEnabled: Boolean = false,
    val trustedContactName: String = "",
    val trustedContactPhone: String = "",
    val trustedContactEmail: String = "",
    val notifyVia: String = "notification",
    val autoVerifyOnOpen: Boolean = false,
    val showYapePopup: Boolean = true,
    val galleryRetentionDays: Int = 30,
    val galleryPermanent: Boolean = false,
    val notificationReadMode: String = "full",
    val notificationVoiceSpeed: Float = 1.0f,
    val notificationVoiceVolume: Float = 1.0f,
    val ownerName: String = "",
    val captureMethod: String = "camerax_bg"
)

enum class CaptureMethod(val key: String, val label: String, val description: String) {
    CAMERAX_BG("camerax_bg", "CámaraX fondo", "Foto automática con CameraX en segundo plano (recomendado)"),
    MEDIA_PROJECTION("media_proj", "Captura de pantalla", "Captura pantalla cuando se abre Yape (muy confiable)"),
    FLOATING_WINDOW("floating", "Ventana flotante", "Botón flotante sobre Yape para tomar foto"),
    FOREGROUND_CAMERA("fg_camera", "Cámara en primer plano", "Abre la cámara, tomas foto, vuelves a Yape")
}

data class VerificationResult(
    val isAuthentic: Boolean = false,
    val senderMatch: Boolean = false,
    val amountMatch: Boolean = false,
    val codeMatch: Boolean = false,
    val message: String = ""
)
