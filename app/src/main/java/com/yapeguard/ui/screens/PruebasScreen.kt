package com.yapeguard.ui.screens

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.AppSettings
import com.yapeguard.data.CaptureMethod
import com.yapeguard.data.NotificationType
import com.yapeguard.data.UserCategory
import com.yapeguard.data.YapeNotification
import com.yapeguard.service.*
import com.yapeguard.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PruebasScreen(
    settings: AppSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pruebas", fontWeight = FontWeight.Bold)
                        Text(
                            "Probar funciones de YapeGuard",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = YapePurple)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            SettingsSummaryCard(settings)

            Spacer(modifier = Modifier.height(16.dp))

            TestNotificationVoiceCard(settings)

            Spacer(modifier = Modifier.height(16.dp))

            TestCameraCaptureCard(context, settings)

            Spacer(modifier = Modifier.height(16.dp))

            TestNotificationPopupCard(settings)

            Spacer(modifier = Modifier.height(16.dp))

            TestFaceDetectionCard()

            Spacer(modifier = Modifier.height(16.dp))

            TestStolenModeCard()

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SettingsSummaryCard(settings: AppSettings) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = YapePurpleLight.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = YapePurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Configuración Actual", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))

            SummaryRow("Categoría", getCategoryLabel(settings.category))
            SummaryRow("Método de captura", getCaptureMethodLabel(settings.captureMethod))
            SummaryRow("Foto al abrir Yape", if (settings.cameraOnYapeOpen) "Activado" else "Desactivado")
            SummaryRow("Modo de lectura", getReadModeLabel(settings.notificationReadMode))
            SummaryRow("Velocidad de voz", "${String.format("%.1f", settings.notificationVoiceSpeed)}x")
            SummaryRow("Volumen", "${(settings.notificationVoiceVolume * 100).toInt()}%")
            SummaryRow("Detección facial", if (settings.faceDetectionEnabled) "Activada" else "Desactivada")
            SummaryRow("Modo robado", if (settings.stolenModeEnabled) "Activado" else "Desactivado")
            SummaryRow("Popup de Yape", if (settings.showYapePopup) "Activado" else "Desactivado")
            SummaryRow("Auto-verificar", if (settings.autoVerifyOnOpen) "Activado" else "Desactivado")
            if (settings.ownerName.isNotBlank()) {
                SummaryRow("Nombre dueño", settings.ownerName)
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun TestNotificationVoiceCard(settings: AppSettings) {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var testSender by remember { mutableStateOf("Juan Perez") }
    var testAmount by remember { mutableStateOf("S/25.50") }
    var testCode by remember { mutableStateOf("123456") }

    DisposableEffect(Unit) {
        val textToSpeech = TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale("es", "PE")
                tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                    }
                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                    }
                })
            }
        }
        tts = textToSpeech
        onDispose {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SecurityGreen.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            TestHeader(
                icon = Icons.Default.VolumeUp,
                title = "Probar Voz de Notificación",
                subtitle = "Simula una notificación de Yape y la lee en voz alta",
                color = SecurityGreen
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = testSender,
                onValueChange = { testSender = it },
                label = { Text("Nombre remitente") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = testAmount,
                onValueChange = { testAmount = it },
                label = { Text("Monto") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = testCode,
                onValueChange = { testCode = it },
                label = { Text("Código de verificación") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Lectura: ${getReadModeLabel(settings.notificationReadMode)}",
                fontSize = 12.sp,
                color = Color.Gray
            )
            Text(
                "Velocidad: ${String.format("%.1f", settings.notificationVoiceSpeed)}x | Volumen: ${(settings.notificationVoiceVolume * 100).toInt()}%",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    if (!ttsReady) {
                        Toast.makeText(context, "TTS no disponible aún", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val testNotification = YapeNotification(
                        sender = testSender,
                        amount = testAmount,
                        verificationCode = testCode,
                        type = NotificationType.YAPE_RECIBIDO
                    )

                    val message = when (settings.category) {
                        UserCategory.NINO -> when (settings.notificationReadMode) {
                            "name_only" -> "Dale! Te yapearon! De $testSender"
                            "name_amount" -> "Dale! Te yapearon! De $testSender - $testAmount"
                            else -> "Dale! Te yapearon! De $testSender - $testAmount Código: $testCode"
                        }
                        UserCategory.ADULTO -> when (settings.notificationReadMode) {
                            "name_only" -> "Pago recibido de $testSender"
                            "name_amount" -> "Pago recibido de $testSender. Monto: $testAmount"
                            else -> "Pago recibido de $testSender. Monto: $testAmount. Código: $testCode"
                        }
                        UserCategory.ANCIANO -> when (settings.notificationReadMode) {
                            "name_only" -> "Yape recibido! De: $testSender"
                            "name_amount" -> "Yape recibido! De: $testSender. Monto: $testAmount"
                            else -> "Yape recibido! De: $testSender. Monto: $testAmount. Código: $testCode"
                        }
                    }

                    tts?.setSpeechRate(settings.notificationVoiceSpeed)
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                    val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                    val targetVol = (maxVol * settings.notificationVoiceVolume).toInt().coerceIn(1, maxVol)
                    audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, targetVol, 0)
                    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "yapeguard_test")
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SecurityGreen),
                enabled = ttsReady && !isSpeaking
            ) {
                if (isSpeaking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hablando...")
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Probar Voz", fontWeight = FontWeight.Bold)
                }
            }

            if (isSpeaking) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        tts?.stop()
                        isSpeaking = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Detener")
                }
            }
        }
    }
}

@Composable
fun TestCameraCaptureCard(context: Context, settings: AppSettings) {
    var captureStatus by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = YapePurple.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            TestHeader(
                icon = Icons.Default.CameraAlt,
                title = "Probar Captura de Foto",
                subtitle = "Prueba el método de captura seleccionado",
                color = YapePurple
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = YapePurple.copy(alpha = 0.15f)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Método actual:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        getCaptureMethodLabel(settings.captureMethod),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = YapePurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        getCaptureMethodDescription(settings.captureMethod),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (captureStatus.isNotBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SecurityGreen.copy(alpha = 0.1f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SecurityGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(captureStatus, fontSize = 13.sp)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = {
                    captureStatus = ""
                    when (settings.captureMethod) {
                        "camerax_bg" -> {
                            val intent = Intent(context, CameraXService::class.java).apply {
                                action = CameraXService.ACTION_CAPTURE
                                putExtra(CameraXService.EXTRA_NOTIFICATION_SENDER, "Test Usuario")
                                putExtra(CameraXService.EXTRA_NOTIFICATION_AMOUNT, "S/10.00")
                            }
                            try {
                                context.startForegroundService(intent)
                                captureStatus = "CameraX iniciado - Foto será capturada en segundo plano"
                            } catch (e: Exception) {
                                captureStatus = "Error: ${e.message}"
                            }
                        }
                        "fg_camera" -> {
                            val intent = Intent(context, ForegroundCameraActivity::class.java).apply {
                                putExtra(ForegroundCameraActivity.EXTRA_NOTIFICATION_SENDER, "Test Usuario")
                                putExtra(ForegroundCameraActivity.EXTRA_NOTIFICATION_AMOUNT, "S/10.00")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(intent)
                                captureStatus = "Cámara abierta - Toma la foto y vuelve a YapeGuard"
                            } catch (e: Exception) {
                                captureStatus = "Error: ${e.message}"
                            }
                        }
                        "floating" -> {
                            val intent = Intent(context, FloatingWindowService::class.java).apply {
                                action = FloatingWindowService.ACTION_SHOW
                                putExtra(FloatingWindowService.EXTRA_NOTIFICATION_SENDER, "Test Usuario")
                                putExtra(FloatingWindowService.EXTRA_NOTIFICATION_AMOUNT, "S/10.00")
                            }
                            try {
                                context.startService(intent)
                                captureStatus = "Ventana flotante activada - Toca el botón púrpura para tomar foto"
                            } catch (e: Exception) {
                                captureStatus = "Error: ${e.message}"
                            }
                        }
                        "media_proj" -> {
                            captureStatus = "MediaProjection requiere permiso del sistema - se activa cuando llega un yape real"
                        }
                        else -> {
                            captureStatus = "Método no reconocido: ${settings.captureMethod}"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = YapePurple)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Probar Captura Ahora", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Nota: Verifica la galería en Seguridad para ver la foto capturada",
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun TestNotificationPopupCard(settings: AppSettings) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SecurityOrange.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            TestHeader(
                icon = Icons.Default.NotificationsActive,
                title = "Probar Popup de Notificación",
                subtitle = "Muestra la ventana emergente como si llegara un yape real",
                color = SecurityOrange
            )

            Spacer(modifier = Modifier.height(12.dp))

            val testNotification = YapeNotification(
                sender = "Maria Rodriguez",
                amount = "S/50.00",
                verificationCode = "789012",
                type = NotificationType.YAPE_RECIBIDO
            )

            Button(
                onClick = {
                    if (settings.showYapePopup) {
                        Toast.makeText(
                            context,
                            "Popup se mostraría con: De Maria Rodriguez, S/50.00",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            "El popup está desactivado en configuración",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SecurityOrange)
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simular Popup de Yape", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (settings.showYapePopup) Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = if (settings.showYapePopup) SecurityGreen else SecurityRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (settings.showYapePopup) "Popup activado" else "Popup desactivado (actívalo en Ajustes)",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun TestFaceDetectionCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NinoBlue.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            TestHeader(
                icon = Icons.Default.Face,
                title = "Detección Facial",
                subtitle = "Estado del sistema de reconocimiento facial",
                color = NinoBlue
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NinoBlue.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    FeatureStatusItem("ML Kit Face Detection", "Disponible")
                    FeatureStatusItem("Análisis de rostros autorizados", "Activo")
                    FeatureStatusItem("Comparación con galería", "Activo")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Para probar: Agrega una persona autorizada en Seguridad con su foto, luego prueba el modo robado o la captura automática.",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun TestStolenModeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SecurityRed.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            TestHeader(
                icon = Icons.Default.PhonelinkLock,
                title = "Modo Robado",
                subtitle = "Prueba las funciones del modo robado",
                color = SecurityRed
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SecurityRed.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    FeatureStatusItem("Captura de foto", "Activo")
                    FeatureStatusItem("Captura de ubicación", "Activo")
                    FeatureStatusItem("Envío a contactos de confianza", "Configurar en Ajustes")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "El modo robado se activa automáticamente cuando alguien intenta acceder a Yape sin autorización.",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun TestHeader(icon: ImageVector, title: String, subtitle: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
fun FeatureStatusItem(label: String, status: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp)
        Text(status, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SecurityGreen)
    }
}

private fun getCategoryLabel(category: UserCategory): String = when (category) {
    UserCategory.NINO -> "Niño"
    UserCategory.ADULTO -> "Adulto"
    UserCategory.ANCIANO -> "Anciano"
}

private fun getCaptureMethodLabel(method: String): String = when (method) {
    "camerax_bg" -> "CameraX en segundo plano"
    "media_proj" -> "Captura de pantalla (MediaProjection)"
    "floating" -> "Ventana flotante"
    "fg_camera" -> "Cámara en primer plano"
    else -> method
}

private fun getCaptureMethodDescription(method: String): String = when (method) {
    "camerax_bg" -> "Foto automática con la cámara frontal sin mostrar nada en pantalla"
    "media_proj" -> "Captura una imagen de la pantalla completa del teléfono"
    "floating" -> "Muestra un botón flotante sobre otras apps para tomar la foto"
    "fg_camera" -> "Abre la app de cámara, tomas la foto y vuelves a YapeGuard"
    else -> ""
}

private fun getReadModeLabel(mode: String): String = when (mode) {
    "name_only" -> "Solo nombre del remitente"
    "name_amount" -> "Nombre y monto"
    "full" -> "Nombre, monto y código"
    else -> mode
}
