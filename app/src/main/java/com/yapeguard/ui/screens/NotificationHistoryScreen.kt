package com.yapeguard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.NotificationEntity
import com.yapeguard.data.UserCategory
import com.yapeguard.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationHistoryScreen(
    notifications: List<NotificationEntity>,
    category: UserCategory,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    when (category) {
                        UserCategory.NINO -> Text("Mis Yapes! \uD83D\uDCB0")
                        UserCategory.ADULTO -> Text("Historial de Notificaciones")
                        UserCategory.ANCIANO -> Text("Mis Yapes Recibidos")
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
        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.NotificationsOff,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when (category) {
                            UserCategory.NINO -> "Aún no tienes notificaciones! \uD83D\uDE10"
                            UserCategory.ADULTO -> "No hay notificaciones registradas"
                            UserCategory.ANCIANO -> "Aún no ha recibido ningún yape"
                        },
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                item {
                    Text(
                        text = "${notifications.size} notificaciones",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                items(notifications) { notification ->
                    NotificationCard(notification, category)
                }
            }
        }
    }
}

@Composable
fun NotificationCard(notification: NotificationEntity, category: UserCategory) {
    val isReceived = notification.type == "YAPE_RECIBIDO" || notification.type == "PAGO_RECIBIDO"
    val iconBg = if (isReceived) SecurityGreen else YapePurple
    val dateStr = remember(notification.timestamp) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(notification.timestamp))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isReceived) SecurityGreen.copy(alpha = 0.08f) else Color.Gray.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isReceived) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = iconBg,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val title = when (category) {
                    UserCategory.NINO -> when (notification.type) {
                        "YAPE_RECIBIDO" -> "Te yapearon!"
                        "PAGO_RECIBIDO" -> "Pago recibido!"
                        else -> "Actividad en Yape"
                    }
                    UserCategory.ADULTO -> when (notification.type) {
                        "YAPE_RECIBIDO" -> "Yape recibido"
                        "PAGO_RECIBIDO" -> "Pago recibido"
                        "YAPE_ENVIADO" -> "Yape enviado"
                        else -> "Notificación"
                    }
                    UserCategory.ANCIANO -> when (notification.type) {
                        "YAPE_RECIBIDO" -> "Le yapearon!"
                        "PAGO_RECIBIDO" -> "Pago recibido"
                        else -> "Notificación de Yape"
                    }
                }

                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                if (notification.sender.isNotBlank() && notification.sender != "Desconocido") {
                    Text(
                        text = "De: ${notification.sender}",
                        fontSize = if (category == UserCategory.ANCIANO) 16.sp else 13.sp,
                        fontWeight = if (category == UserCategory.ANCIANO) FontWeight.Bold else FontWeight.Normal
                    )
                }

                if (notification.amount.isNotBlank()) {
                    Text(
                        text = "Monto: ${notification.amount}",
                        fontSize = if (category == UserCategory.ANCIANO) 18.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SecurityGreen
                    )
                }

                if (notification.verificationCode.isNotBlank()) {
                    Text(
                        text = "Código: ${notification.verificationCode}",
                        fontSize = if (category == UserCategory.ANCIANO) 16.sp else 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }
    }
}
