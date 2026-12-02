package com.yapeguard.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.AppSettings
import com.yapeguard.data.CaptureMethod
import com.yapeguard.data.UserCategory
import com.yapeguard.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    var currentSettings by remember { mutableStateOf(settings) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración") },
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
            SettingsSection(title = "Categoría") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Categoría actual: ${getCategoryName(currentSettings.category)}",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UserCategory.values().forEach { category ->
                                FilterChip(
                                    selected = currentSettings.category == category,
                                    onClick = {
                                        currentSettings = currentSettings.copy(category = category)
                                        onSettingsChanged(currentSettings)
                                    },
                                    label = { Text(getCategoryName(category)) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentSettings.category == UserCategory.ANCIANO) {
                SettingsSection(title = "Nombre del Dueño") {
                    OutlinedTextField(
                        value = currentSettings.ownerName,
                        onValueChange = {
                            currentSettings = currentSettings.copy(ownerName = it)
                            onSettingsChanged(currentSettings)
                        },
                        label = { Text("Su nombre (aparece en la app)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            SettingsSection(title = "Seguridad con Cámara") {
                SwitchSetting(
                    title = "Tomar foto al abrir Yape",
                    subtitle = "Captura foto frontal cuando se recibe un yape",
                    checked = currentSettings.cameraOnYapeOpen,
                    onCheckedChange = {
                        currentSettings = currentSettings.copy(cameraOnYapeOpen = it)
                        onSettingsChanged(currentSettings)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Método de captura:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                CaptureMethod.values().forEach { method ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (currentSettings.captureMethod == method.key)
                                YapePurple.copy(alpha = 0.15f) else Color.Gray.copy(alpha = 0.05f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .then(
                                    Modifier.padding(0.dp)
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentSettings.captureMethod == method.key,
                                onClick = {
                                    currentSettings = currentSettings.copy(captureMethod = method.key)
                                    onSettingsChanged(currentSettings)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(method.label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(method.description, fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
                SwitchSetting(
                    title = "Detección de rostros",
                    subtitle = "Identifica personas autorizadas o sospechosas",
                    checked = currentSettings.faceDetectionEnabled,
                    onCheckedChange = {
                        currentSettings = currentSettings.copy(faceDetectionEnabled = it)
                        onSettingsChanged(currentSettings)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Verificación de Pago (Anciano)") {
                SwitchSetting(
                    title = "Abrir directo al verificar pago",
                    subtitle = "Al abrir la app, ir directamente a la pantalla de verificación de pago",
                    checked = currentSettings.autoVerifyOnOpen,
                    onCheckedChange = {
                        currentSettings = currentSettings.copy(autoVerifyOnOpen = it)
                        onSettingsChanged(currentSettings)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Ventana de Notificación Yape") {
                SwitchSetting(
                    title = "Mostrar ventana emergente",
                    subtitle = "Al recibir un yape, mostrar ventana con info del pago y botón para verificar",
                    checked = currentSettings.showYapePopup,
                    onCheckedChange = {
                        currentSettings = currentSettings.copy(showYapePopup = it)
                        onSettingsChanged(currentSettings)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Notificaciones") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Servicio de notificaciones", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Para leer las notificaciones de Yape, necesitas activar el servicio.",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                )
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir Configuración")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Lectura de Notificación (Voz)") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Qué leer de la notificación:", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        val readModes = listOf(
                            "name_only" to "Solo nombre",
                            "name_amount" to "Nombre y monto",
                            "full" to "Nombre, monto y código"
                        )
                        readModes.forEach { (value, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = currentSettings.notificationReadMode == value,
                                    onClick = {
                                        currentSettings = currentSettings.copy(notificationReadMode = value)
                                        onSettingsChanged(currentSettings)
                                    }
                                )
                                Text(label, modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            "Velocidad de voz: ${String.format("%.1f", currentSettings.notificationVoiceSpeed)}x",
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = currentSettings.notificationVoiceSpeed,
                            onValueChange = {
                                currentSettings = currentSettings.copy(notificationVoiceSpeed = it)
                                onSettingsChanged(currentSettings)
                            },
                            valueRange = 0.5f..2.0f,
                            steps = 6
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "Volumen: ${(currentSettings.notificationVoiceVolume * 100).toInt()}%",
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = currentSettings.notificationVoiceVolume,
                            onValueChange = {
                                currentSettings = currentSettings.copy(notificationVoiceVolume = it)
                                onSettingsChanged(currentSettings)
                            },
                            valueRange = 0.1f..1.0f,
                            steps = 8
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentSettings.category == UserCategory.ANCIANO) {
                SettingsSection(title = "Visualización") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Tamaño de fuente: ${currentSettings.fontSize.toInt()} sp", fontWeight = FontWeight.Bold)
                            Slider(
                                value = currentSettings.fontSize,
                                onValueChange = {
                                    currentSettings = currentSettings.copy(fontSize = it)
                                    onSettingsChanged(currentSettings)
                                },
                                valueRange = 12f..32f,
                                steps = 9
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pequeño", fontSize = 10.sp)
                                Text("Grande", fontSize = 20.sp)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            SwitchSetting(
                                title = "Texto en negrita",
                                subtitle = "Hace el texto más grueso y fácil de leer",
                                checked = currentSettings.isBoldFont,
                                onCheckedChange = {
                                    currentSettings = currentSettings.copy(isBoldFont = it)
                                    onSettingsChanged(currentSettings)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Galería de Fotos") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SwitchSetting(
                            title = "Guardar fotos permanentemente",
                            subtitle = "Si está desactivado, las fotos se eliminan después de un tiempo",
                            checked = currentSettings.galleryPermanent,
                            onCheckedChange = {
                                currentSettings = currentSettings.copy(galleryPermanent = it)
                                onSettingsChanged(currentSettings)
                            }
                        )

                        if (!currentSettings.galleryPermanent) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Días de retención: ${currentSettings.galleryRetentionDays}",
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = currentSettings.galleryRetentionDays.toFloat(),
                                onValueChange = {
                                    currentSettings = currentSettings.copy(galleryRetentionDays = it.toInt())
                                    onSettingsChanged(currentSettings)
                                },
                                valueRange = 1f..90f,
                                steps = 88
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("1 día", fontSize = 10.sp)
                                Text("90 días", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Modo Robado") {
                SwitchSetting(
                    title = "Activar modo robado",
                    subtitle = "Cuando activado, tomará fotos y ubicación si alguien intenta usar Yape",
                    checked = currentSettings.stolenModeEnabled,
                    onCheckedChange = {
                        currentSettings = currentSettings.copy(stolenModeEnabled = it)
                        onSettingsChanged(currentSettings)
                    }
                )
                SwitchSetting(
                    title = "Reporte automático",
                    subtitle = "Enviar fotos y ubicación automáticamente a contactos de confianza",
                    checked = currentSettings.autoReportEnabled,
                    onCheckedChange = {
                        currentSettings = currentSettings.copy(autoReportEnabled = it)
                        onSettingsChanged(currentSettings)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSection(title = "Contacto de Confianza") {
                OutlinedTextField(
                    value = currentSettings.trustedContactName,
                    onValueChange = {
                        currentSettings = currentSettings.copy(trustedContactName = it)
                    },
                    label = { Text("Nombre") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = currentSettings.trustedContactPhone,
                    onValueChange = {
                        currentSettings = currentSettings.copy(trustedContactPhone = it)
                    },
                    label = { Text("Teléfono (para SMS/WhatsApp)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = currentSettings.trustedContactEmail,
                    onValueChange = {
                        currentSettings = currentSettings.copy(trustedContactEmail = it)
                    },
                    label = { Text("Email (para reportes)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Medio de notificación preferido:",
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("notification" to "App", "sms" to "SMS", "whatsapp" to "WhatsApp", "email" to "Email").forEach { (value, label) ->
                        FilterChip(
                            selected = currentSettings.notifyVia == value,
                            onClick = {
                                currentSettings = currentSettings.copy(notifyVia = value)
                                onSettingsChanged(currentSettings)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
    content()
}

@Composable
fun SwitchSetting(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Medium)
            Text(text = subtitle, fontSize = 12.sp, color = Color.Gray)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private fun getCategoryName(category: UserCategory): String = when (category) {
    UserCategory.NINO -> "Niño"
    UserCategory.ADULTO -> "Adulto"
    UserCategory.ANCIANO -> "Anciano"
}
