package com.yapeguard.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.AppSettings
import com.yapeguard.data.UserCategory
import com.yapeguard.service.LocationService
import com.yapeguard.service.YapeNotificationService
import com.yapeguard.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    settings: AppSettings,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onNavigateToVerification: () -> Unit,
    onNavigateToContacts: () -> Unit,
    onNavigateToStolenMode: () -> Unit,
    onNavigateToDeviceConnect: () -> Unit,
    onNavigateToPruebas: () -> Unit,
    onNotificationServiceClick: () -> Unit
) {
    val context = LocalContext.current
    var isNotificationServiceEnabled by remember {
        mutableStateOf(isNotificationServiceEnabled(context))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("YapeGuard", fontWeight = FontWeight.Bold)
                        Text(
                            text = getCategoryLabel(settings.category),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = YapePurple
                ),
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Configuración")
                    }
                }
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
            if (!isNotificationServiceEnabled) {
                NotificationServiceWarning(onClick = {
                    onNotificationServiceClick()
                })
                Spacer(modifier = Modifier.height(16.dp))
            }

            when (settings.category) {
                UserCategory.NINO -> NinoDashboard(settings, context,
                    onNavigateToHistory, onNavigateToSecurity, onNavigateToVerification, onNavigateToSettings, onNavigateToPruebas)
                UserCategory.ADULTO -> AdultoDashboard(settings, context,
                    onNavigateToHistory, onNavigateToSecurity, onNavigateToVerification, onNavigateToSettings, onNavigateToPruebas)
                UserCategory.ANCIANO -> AncianoDashboard(settings, context,
                    onNavigateToHistory, onNavigateToSecurity, onNavigateToVerification,
                    onNavigateToContacts, onNavigateToStolenMode, onNavigateToDeviceConnect, onNavigateToSettings, onNavigateToPruebas)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = YapePurpleLight.copy(alpha = 0.1f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = getCategoryMotivationalText(settings.category),
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = Color.DarkGray
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationServiceWarning(onClick: () -> Unit) {
    val manufacturer = android.os.Build.MANUFACTURER.lowercase()

    val steps = when {
        manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Ajustes > Batería > Optimización de batería > YapeGuard > No optimizar",
            "Ajustes > Apps > YapeGuard > Inicio automático > Activar",
            "Ajustes > Apps > YapeGuard > Permisos > Cámara > Permitir"
        )
        manufacturer.contains("samsung") -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Ajustes > Batería > Poner apps en reposo > YapeGuard > No restringir",
            "Ajustes > Batería > Batería adaptable > Desactivar para YapeGuard",
            "Ajustes > Apps > YapeGuard > Batería > Permitir uso en segundo plano"
        )
        manufacturer.contains("motorola") -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Ajustes > Batería > Batería adaptable > YapeGuard > Sin restricciones",
            "Ajustes > Apps > YapeGuard > Batería > Permitir en segundo plano",
            "Ajustes > Apps > YapeGuard > Permisos > Cámara > Permitir"
        )
        manufacturer.contains("huawei") || manufacturer.contains("honor") -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Ajustes > Batería > Inicio de apps > YapeGuard > Gestión manual > Permitir todo",
            "Ajustes > Apps > YapeGuard > Batería > Ejecutar en segundo plano"
        )
        manufacturer.contains("oppo") || manufacturer.contains("realme") || manufacturer.contains("oneplus") -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Ajustes > Batería > Gestión de batería > YapeGuard > No optimizar",
            "Ajustes > Apps > YapeGuard > Gestión de energía > Permitir ejecución en segundo plano"
        )
        manufacturer.contains("vivo") -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Ajustes > Batería > YapeGuard > Sin restricciones",
            "Ajustes > Apps > YapeGuard > Permisos > Permitir todo"
        )
        else -> listOf(
            "Active el servicio de notificaciones de YapeGuard",
            "Desactive la optimización de batería para YapeGuard",
            "Asegúrese de que los permisos de Cámara y Ubicación estén activos",
            "Permita que YapeGuard funcione en segundo plano"
        )
    }

    val brandLabel = when {
        manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") -> "Xiaomi/Redmi"
        manufacturer.contains("samsung") -> "Samsung"
        manufacturer.contains("motorola") -> "Motorola"
        manufacturer.contains("huawei") || manufacturer.contains("honor") -> "Huawei/Honor"
        manufacturer.contains("oppo") || manufacturer.contains("realme") || manufacturer.contains("oneplus") -> "OPPO/Realme"
        manufacturer.contains("vivo") -> "Vivo"
        else -> "tu teléfono"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SecurityOrange.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = SecurityOrange,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Servicio de notificaciones desactivado",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "Toca aquí para activar la lectura de notificaciones de Yape",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Pasos para $brandLabel:",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = SecurityRed
            )
            Spacer(modifier = Modifier.height(4.dp))
            steps.forEachIndexed { index, step ->
                SetupStep("${index + 1}", step)
            }
        }
    }
}

@Composable
fun SetupStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(SecurityOrange),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, color = Color.DarkGray)
    }
}

@Composable
fun NinoDashboard(
    settings: AppSettings,
    context: Context,
    onHistory: () -> Unit,
    onSecurity: () -> Unit,
    onVerification: () -> Unit,
    onSettings: () -> Unit,
    onPruebas: () -> Unit
) {
    Text(
        text = "Hey! Bienvenido a tu YapeGuard! \uD83D\uDE0E",
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    Text(
        text = "Tu app para cuidar tus yapes y estar al día con todo.",
        fontSize = 14.sp,
        color = Color.Gray,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    DashboardGrid(
        items = listOf(
            DashboardItem(
                icon = Icons.Default.Notifications,
                title = "Mis Notificaciones",
                subtitle = "Revisa quién te yapeó",
                color = NinoBlue,
                onClick = onHistory
            ),
            DashboardItem(
                icon = Icons.Default.Security,
                title = "Seguridad",
                subtitle = "Protege tu cuenta",
                color = NinoGreen,
                onClick = onSecurity
            ),
            DashboardItem(
                icon = Icons.Default.CreditCard,
                title = "Verificar Pago",
                subtitle = "Confirmar que es real",
                color = SecurityGreen,
                onClick = onVerification
            ),
            DashboardItem(
                icon = Icons.Default.Settings,
                title = "Ajustes",
                subtitle = "Configuración",
                color = YapePurple,
                onClick = onSettings
            ),
            DashboardItem(
                icon = Icons.Default.Science,
                title = "Pruebas",
                subtitle = "Probar funciones",
                color = SecurityOrange,
                onClick = onPruebas
            )
        )
    )
}

@Composable
fun AdultoDashboard(
    settings: AppSettings,
    context: Context,
    onHistory: () -> Unit,
    onSecurity: () -> Unit,
    onVerification: () -> Unit,
    onSettings: () -> Unit,
    onPruebas: () -> Unit
) {
    Text(
        text = "Bienvenido a YapeGuard",
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    Text(
        text = "Su asistente de seguridad y gestión para Yape.",
        fontSize = 14.sp,
        color = Color.Gray,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    DashboardGrid(
        items = listOf(
            DashboardItem(
                icon = Icons.Default.History,
                title = "Historial",
                subtitle = "Notificaciones recientes",
                color = AdultoBlue,
                onClick = onHistory
            ),
            DashboardItem(
                icon = Icons.Default.Shield,
                title = "Seguridad",
                subtitle = "Configurar protección",
                color = AdultoGray,
                onClick = onSecurity
            ),
            DashboardItem(
                icon = Icons.Default.CreditCard,
                title = "Verificar Pago",
                subtitle = "Confirmar transacción",
                color = SecurityGreen,
                onClick = onVerification
            ),
            DashboardItem(
                icon = Icons.Default.Settings,
                title = "Ajustes",
                subtitle = "Configuración general",
                color = YapePurple,
                onClick = onSettings
            ),
            DashboardItem(
                icon = Icons.Default.Science,
                title = "Pruebas",
                subtitle = "Probar funciones",
                color = SecurityOrange,
                onClick = onPruebas
            )
        )
    )
}

@Composable
fun AncianoDashboard(
    settings: AppSettings,
    context: Context,
    onHistory: () -> Unit,
    onSecurity: () -> Unit,
    onVerification: () -> Unit,
    onContacts: () -> Unit,
    onStolenMode: () -> Unit,
    onDeviceConnect: () -> Unit,
    onSettings: () -> Unit,
    onPruebas: () -> Unit
) {
    val displayName = settings.ownerName.ifBlank { "Su Ayudante" }
    Text(
        text = "YapeGuard - $displayName",
        fontSize = (settings.fontSize + 6).sp,
        fontWeight = if (settings.isBoldFont) FontWeight.ExtraBold else FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    Text(
        text = "Tocque en una opción para empezar",
        fontSize = settings.fontSize.sp,
        color = Color.Gray,
        modifier = Modifier.padding(bottom = 24.dp)
    )

    val ancianoItems = listOf(
        DashboardItemLarge(
            icon = Icons.Default.Verified,
            title = "Verificar Pago",
            subtitle = "Apunte la pantalla del que le pagó para confirmar que es real",
            color = SecurityGreen,
            onClick = onVerification
        ),
        DashboardItemLarge(
            icon = Icons.Default.Notifications,
            title = "Mis Yapes",
            subtitle = "Ver quién me envió dinero",
            color = AncianoOrange,
            onClick = onHistory
        ),
        DashboardItemLarge(
            icon = Icons.Default.CameraAlt,
            title = "Foto de Seguridad",
            subtitle = "Ver quién entra a mi celular",
            color = YapePurple,
            onClick = onSecurity
        ),
        DashboardItemLarge(
            icon = Icons.Default.People,
            title = "Mis Contactos de Confianza",
            subtitle = "Personas que me cuidan y reciben alertas",
            color = NinoBlue,
            onClick = onContacts
        ),
        DashboardItemLarge(
            icon = Icons.Default.PhoneAndroid,
            title = "Modo Robado",
            subtitle = "Si me roban el celular, rastrear y enviar fotos",
            color = SecurityRed,
            onClick = onStolenMode
        ),
        DashboardItemLarge(
            icon = Icons.Default.Link,
            title = "Conectar Dispositivo",
            subtitle = "Conectar con el celular de mi hijo o familiar",
            color = YapePurpleLight,
            onClick = onDeviceConnect
        ),
        DashboardItemLarge(
            icon = Icons.Default.Settings,
            title = "Ajustes",
            subtitle = "Cambiar tamaño de letra y más",
            color = AdultoGray,
            onClick = onSettings
        ),
        DashboardItemLarge(
            icon = Icons.Default.Science,
            title = "Pruebas",
            subtitle = "Probar funciones de la app",
            color = SecurityOrange,
            onClick = onPruebas
        )
    )

    ancianoItems.forEach { item ->
        DashboardLargeCard(item)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun DashboardGrid(items: List<DashboardItem>) {
    Column {
        items.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { item ->
                    DashboardGridCard(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun DashboardGridCard(item: DashboardItem, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { item.onClick() },
        colors = CardDefaults.cardColors(containerColor = item.color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(item.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.color,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = item.subtitle,
                fontSize = 11.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DashboardLargeCard(item: DashboardItemLarge) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { item.onClick() },
        colors = CardDefaults.cardColors(containerColor = item.color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(item.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.color,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = item.subtitle,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
    }
}

private fun isNotificationServiceEnabled(context: Context): Boolean {
    val packageName = context.packageName
    val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    return flat?.contains(packageName) == true
}

private fun getCategoryLabel(category: UserCategory): String = when (category) {
    UserCategory.NINO -> "Modo Joven"
    UserCategory.ADULTO -> "Modo Adulto"
    UserCategory.ANCIANO -> "Modo Adulto Mayor"
}

private fun getCategoryMotivationalText(category: UserCategory): String = when (category) {
    UserCategory.NINO -> "Mantén tus finanzas seguras y diviértete aprendiendo! \uD83D\uDE0A"
    UserCategory.ADULTO -> "Gestiona tus pagos con confianza y seguridad."
    UserCategory.ANCIANO -> "Estamos aquí para ayudarle. Si tiene duda, toque cualquier opción."
}

data class DashboardItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val color: Color,
    val onClick: () -> Unit
)

data class DashboardItemLarge(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val color: Color,
    val onClick: () -> Unit
)
