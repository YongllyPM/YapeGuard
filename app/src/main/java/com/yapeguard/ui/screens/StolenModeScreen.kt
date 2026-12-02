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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.AppSettings
import com.yapeguard.service.LocationService
import com.yapeguard.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StolenModeScreen(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var currentSettings by remember { mutableStateOf(settings) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Modo Robado") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SecurityRed)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.PhoneAndroid,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = SecurityRed
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Modo Robado",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = SecurityRed
            )

            Text(
                text = "Si su celular es robado, esta función tomará fotos y enviará " +
                       "su ubicación para ayudar a recuperarlo.",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SecurityRed.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Qué hace el Modo Robado:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    FeatureItem("Toma fotos con la cámara frontal cuando alguien intenta usar Yape")
                    FeatureItem("Registra la ubicación del dispositivo continuamente")
                    FeatureItem("Envía alertas con fotos y ubicación a su contacto de confianza")
                    FeatureItem("Bloquea notificaciones para que no se detecte el monitoreo")
                    FeatureItem("Funciona incluso sin datos (almacena y envía cuando haya internet)")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Contacto de recuperación:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = currentSettings.trustedContactName,
                        onValueChange = {
                            currentSettings = currentSettings.copy(trustedContactName = it)
                        },
                        label = { Text("Nombre del contacto") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = currentSettings.trustedContactPhone,
                        onValueChange = {
                            currentSettings = currentSettings.copy(trustedContactPhone = it)
                        },
                        label = { Text("Teléfono") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = currentSettings.trustedContactEmail,
                        onValueChange = {
                            currentSettings = currentSettings.copy(trustedContactEmail = it)
                        },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val isStolenActive = currentSettings.stolenModeEnabled

            Button(
                onClick = {
                    showConfirmDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isStolenActive) SecurityGreen else SecurityRed
                )
            ) {
                Icon(
                    if (isStolenActive) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isStolenActive) "DESACTIVAR Modo Robado" else "ACTIVAR Modo Robado",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = YapePurpleLight.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Permisos necesarios:", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    PermissionItem("Cámara", "Para tomar fotos del intruso")
                    PermissionItem("Ubicación", "Para rastrear el dispositivo")
                    PermissionItem("Notificaciones", "Para detectar cuándo se abre Yape")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            })
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Abrir permisos de la app")
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(
                    if (currentSettings.stolenModeEnabled) "Desactivar Modo Robado"
                    else "Activar Modo Robado"
                )
            },
            text = {
                Text(
                    if (currentSettings.stolenModeEnabled)
                        "¿Está seguro de desactivar el modo robado? Se dejará de rastrear el dispositivo."
                    else
                        "¿Está seguro de activar el modo robado? La app tomará fotos y enviará ubicación " +
                        "si alguien intenta usar Yape."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newState = !currentSettings.stolenModeEnabled
                        currentSettings = currentSettings.copy(stolenModeEnabled = newState)
                        onSettingsChanged(currentSettings)

                        if (newState) {
                            val intent = Intent(context, LocationService::class.java).apply {
                                action = LocationService.ACTION_START_TRACKING
                                putExtra(LocationService.EXTRA_STOLEN_MODE, true)
                            }
                            try {
                                context.startForegroundService(intent)
                            } catch (_: Exception) {}
                        } else {
                            val intent = Intent(context, LocationService::class.java).apply {
                                action = LocationService.ACTION_STOP_TRACKING
                            }
                            try {
                                context.startService(intent)
                            } catch (_: Exception) {}
                        }
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (currentSettings.stolenModeEnabled) SecurityGreen else SecurityRed
                    )
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun FeatureItem(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = SecurityGreen
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontSize = 13.sp)
    }
}

@Composable
fun PermissionItem(name: String, description: String) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = YapePurple)
        Spacer(modifier = Modifier.width(8.dp))
        Text("$name: $description", fontSize = 12.sp, color = Color.Gray)
    }
}
