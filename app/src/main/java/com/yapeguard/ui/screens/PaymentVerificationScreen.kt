package com.yapeguard.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import com.yapeguard.data.VerificationResult
import com.yapeguard.data.YapeNotification
import com.yapeguard.ui.theme.*
import com.yapeguard.utils.PaymentVerifier
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentVerificationScreen(
    latestNotification: YapeNotification?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screenshotUri by remember { mutableStateOf<Uri?>(null) }
    var verificationResult by remember { mutableStateOf<VerificationResult?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                isVerifying = true
                val tempFile = java.io.File(context.cacheDir, "verification_${System.currentTimeMillis()}.jpg")
                java.io.FileOutputStream(tempFile).use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                }
                verificationResult = PaymentVerifier.verifyPaymentScreen(
                    context,
                    tempFile.absolutePath,
                    latestNotification?.sender ?: "",
                    latestNotification?.amount ?: "",
                    latestNotification?.verificationCode ?: ""
                )
                isVerifying = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Verificar Pago") },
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Verified,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = SecurityGreen
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Verificador de Pagos",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Apunte la cámara a la pantalla del que le pagó para verificar que el pago es real.",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )

            if (latestNotification != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = YapePurpleLight.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Último yape recibido:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoRow("De:", latestNotification.sender.ifBlank { "Desconocido" })
                        InfoRow("Monto:", latestNotification.amount.ifBlank { "No disponible" })
                        InfoRow("Código:", latestNotification.verificationCode.ifBlank { "No disponible" })
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SecurityOrange.copy(alpha = 0.1f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = SecurityOrange)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "No se ha detectado ningún yape reciente.\n" +
                            "Abra Yape y reciba un pago primero.",
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isVerifying) {
                CircularProgressIndicator(modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Verificando pago...", fontSize = 16.sp)
            } else if (verificationResult != null) {
                VerificationResultCard(verificationResult!!)
                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = {
                    cameraLauncher.launch(null)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SecurityGreen)
            ) {
                Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (verificationResult != null) "Verificar de Nuevo" else "Tomar Foto para Verificar",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cómo verificar:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    VerificationStep("1", "Pida a la persona que muestre su pantalla de confirmación de Yape")
                    VerificationStep("2", "Presione el botón de cámara y apunte a esa pantalla")
                    VerificationStep("3", "La app verificará si el código, monto y nombre coinciden")
                    VerificationStep("4", "Recibirá un resultado: VERIFICADO, DUDOSO o ESTAFA")
                }
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("$label ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(value, fontSize = 14.sp)
    }
}

@Composable
fun VerificationStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(YapePurple, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun VerificationResultCard(result: VerificationResult) {
    val (bgColor, icon, title, iconTint) = when {
        result.isAuthentic -> Quadruple(
            SecurityGreen.copy(alpha = 0.15f),
            Icons.Default.CheckCircle,
            "PAGO VERIFICADO",
            SecurityGreen
        )
        result.message.contains("BORROSA") -> Quadruple(
            SecurityOrange.copy(alpha = 0.15f),
            Icons.Default.BlurOn,
            "IMAGEN BORROSA",
            SecurityOrange
        )
        result.message.contains("ESTAFA") -> Quadruple(
            SecurityRed.copy(alpha = 0.15f),
            Icons.Default.Error,
            "POSIBLE ESTAFA",
            SecurityRed
        )
        else -> Quadruple(
            SecurityOrange.copy(alpha = 0.15f),
            Icons.Default.Warning,
            "REVISAR DETALLE",
            SecurityOrange
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = iconTint
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = iconTint
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = result.message,
                textAlign = TextAlign.Center,
                fontSize = 14.sp
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
