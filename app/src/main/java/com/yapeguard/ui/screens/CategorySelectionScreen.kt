package com.yapeguard.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.UserCategory
import com.yapeguard.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySelectionScreen(
    onCategorySelected: (UserCategory) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<UserCategory?>(null) }
    var showDetailDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(YapePurple, YapePurpleDark)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = Color.White
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "YapeGuard",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            text = "Tu asistente de seguridad para Yape",
            fontSize = 16.sp,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.15f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Selecciona tu categoría para personalizar tu experiencia.\n\n" +
                        "Esto nos ayuda a darte las mejores herramientas de seguridad " +
                        "adaptadas a tus necesidades.",
                modifier = Modifier.padding(16.dp),
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        CategoryCard(
            title = "Niño",
            subtitle = "Menores de edad",
            icon = Icons.Default.ChildCare,
            description = "Para jóvenes que usan Yape bajo supervisión de sus padres.",
            features = listOf(
                "Lectura de notificaciones con estilo juvenil",
                "Voz cool y palabras de jóvenes",
                "Opciones divertidas para jóvenes",
                "Supervisión parental integrada",
                "Alertas personalizadas para padres",
                "Tutoriales fáciles de usar"
            ),
            colors = listOf(NinoBlue, NinoGreen),
            isSelected = selectedCategory == UserCategory.NINO,
            onClick = {
                selectedCategory = UserCategory.NINO
                showDetailDialog = true
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        CategoryCard(
            title = "Adulto",
            subtitle = "Mayores de 18 años",
            icon = Icons.Default.Person,
            description = "Para adultos que usan Yape en su día a día.",
            features = listOf(
                "Notificaciones con voz formal y profesional",
                "Gestión de pagos y cobros",
                "Herramientas para trabajo y estudios",
                "Historial de transacciones",
                "Reportes financieros",
                "Consejos de seguridad"
            ),
            colors = listOf(AdultoBlue, AdultoGray),
            isSelected = selectedCategory == UserCategory.ADULTO,
            onClick = {
                selectedCategory = UserCategory.ADULTO
                showDetailDialog = true
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        CategoryCard(
            title = "Anciano",
            subtitle = "Adultos mayores",
            icon = Icons.Default.Elderly,
            description = "Para adultos mayores que necesitan facilidad de uso.",
            features = listOf(
                "Letras grandes y personalizables",
                "Notificaciones simples y claras",
                "Verificación de pagos con cámara",
                "Detección de estafas automática",
                "Alertas a familiares de confianza",
                "Interfaz súper sencilla",
                "Modo de alta visibilidad"
            ),
            colors = listOf(AncianoOrange, AncianoBrown),
            isSelected = selectedCategory == UserCategory.ANCIANO,
            onClick = {
                selectedCategory = UserCategory.ANCIANO
                showDetailDialog = true
            }
        )

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (showDetailDialog && selectedCategory != null) {
        CategoryDetailDialog(
            category = selectedCategory!!,
            onConfirm = {
                showDetailDialog = false
                onCategorySelected(selectedCategory!!)
            },
            onDismiss = {
                showDetailDialog = false
                selectedCategory = null
            }
        )
    }
}

@Composable
fun CategoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    description: String,
    features: List<String>,
    colors: List<Color>,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (isSelected) 3.dp else 0.dp,
                color = if (isSelected) Color.White else Color.Transparent,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = colors
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = Color.White
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun CategoryDetailDialog(
    category: UserCategory,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val (title, subtitle, icon, description, features, color) = when (category) {
        UserCategory.NINO -> CategoryDetail(
            "Niño / Joven",
            "Menores de edad supervisionados",
            Icons.Default.ChildCare,
            "Esta categoría está diseñada para jóvenes que usan Yape " +
            "bajo la supervisión de sus padres o tutores.",
            listOf(
                "Notificaciones con estilo juvenil y palabras cool",
                "Voz年轻 y divertida en las alertas",
                "Tutoriales fáciles y entretenidos",
                "Panel de supervisión para padres",
                "Alertas automáticas a los padres",
                "Límites de gasto configurables",
                "Juegos educativos sobre seguridad digital"
            ),
            NinoBlue
        )
        UserCategory.ADULTO -> CategoryDetail(
            "Adulto",
            "Mayores de 18 años",
            Icons.Default.Person,
            "Para adultos que utilizan Yape en su vida diaria, " +
            "con herramientas profesionales y seguras.",
            listOf(
                "Notificaciones con tono formal y profesional",
                "Gestión completa de pagos y cobros",
                "Herramientas para trabajo y estudios",
                "Historial detallado de transacciones",
                "Reportes financieros mensuales",
                "Consejos de seguridad personalizados",
                "Detección de estafas avanzada",
                "Integración con calendario de pagos"
            ),
            AdultoBlue
        )
        UserCategory.ANCIANO -> CategoryDetail(
            "Anciano",
            "Adultos mayores",
            Icons.Default.Elderly,
            "Interfaz especialmente diseñada para adultos mayores con " +
            "letras grandes, funciones simples y verificación de pagos.",
            listOf(
                "Letras GRANDES y personalizables",
                "Tipos de letra ajustables (negrita/normal)",
                "Notificaciones simples: quién, cuánto, código",
                "Verificación de pagos con cámara frontal",
                "Detección automática de estafas",
                "Alertas a familiares de confianza",
                "Modo de alta visibilidad",
                "Botones grandes y fáciles de tocar",
                "Guía de voz paso a paso",
                "SOS rápido a familiares"
            ),
            AncianoOrange
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = color
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column {
                Text(
                    text = description,
                    fontSize = 14.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                    text = "Funciones incluidas:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                features.forEach { feature ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = color
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = feature,
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = color),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Seleccionar $title",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Cancelar",
                    fontSize = 14.sp
                )
            }
        }
    )
}

private data class CategoryDetail(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val description: String,
    val features: List<String>,
    val color: Color
)
