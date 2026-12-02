package com.yapeguard.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yapeguard.data.AuthorizedPersonEntity
import com.yapeguard.data.SuspiciousEventEntity
import com.yapeguard.data.UserCategory
import com.yapeguard.ui.theme.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityScreen(
    category: UserCategory,
    authorizedPersons: List<AuthorizedPersonEntity>,
    suspiciousEvents: List<SuspiciousEventEntity>,
    galleryPhotos: List<File>,
    onAddPerson: (String, String, Uri?) -> Unit,
    onDeletePerson: (AuthorizedPersonEntity) -> Unit,
    onDeleteEvent: (SuspiciousEventEntity) -> Unit,
    onDeletePhoto: (File) -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Seguridad") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = YapePurple)
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = YapePurple
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Personas Autorizadas") },
                    icon = { Icon(Icons.Default.People, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Galería") },
                    icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Alertas") },
                    icon = { Icon(Icons.Default.Warning, contentDescription = null) }
                )
            }

            when (selectedTab) {
                0 -> AuthorizedPersonsList(
                    persons = authorizedPersons,
                    category = category,
                    onDelete = onDeletePerson
                )
                1 -> GalleryList(
                    photos = galleryPhotos,
                    onDelete = onDeletePhoto
                )
                2 -> SuspiciousEventsList(
                    events = suspiciousEvents,
                    onDelete = onDeleteEvent
                )
            }
        }
    }

    if (showAddDialog) {
        AddAuthorizedPersonDialog(
            category = category,
            onConfirm = { name, relationship, photoUri ->
                onAddPerson(name, relationship, photoUri)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
fun GalleryList(
    photos: List<File>,
    onDelete: (File) -> Unit
) {
    if (photos.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No hay fotos capturadas aún.\nLas fotos aparecerán cuando se detecte un yape.",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "${photos.size} fotos (ordenadas de más reciente a más antigua)",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            items(photos) { photo ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(YapePurple.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                tint = YapePurple
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = photo.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            val dateStr = remember(photo) {
                                try {
                                    val timestamp = photo.name
                                        .removePrefix("YAPEGUARD_")
                                        .removeSuffix(".jpg")
                                    val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                                        .parse(timestamp)
                                    if (date != null) {
                                        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(date)
                                    } else {
                                        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                                            .format(Date(photo.lastModified()))
                                    }
                                } catch (e: Exception) {
                                    SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                                        .format(Date(photo.lastModified()))
                                }
                            }
                            Text(
                                text = dateStr,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            val sizeKB = photo.length() / 1024
                            Text(
                                text = "${sizeKB} KB",
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )
                        }
                        IconButton(onClick = { onDelete(photo) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = SecurityRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthorizedPersonsList(
    persons: List<AuthorizedPersonEntity>,
    category: UserCategory,
    onDelete: (AuthorizedPersonEntity) -> Unit
) {
    if (persons.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.PeopleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = when (category) {
                        UserCategory.NINO -> "Aún no tienes personas autorizadas.\nAgrega a tus padres o tutores."
                        UserCategory.ADULTO -> "No hay personas autorizadas registradas."
                        UserCategory.ANCIANO -> "No hay contactos de confianza.\nAgregue a un hijo o familiar."
                    },
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(persons) { person ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(YapePurple.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = YapePurple)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(person.name, fontWeight = FontWeight.Bold)
                            Text(person.relationship, fontSize = 12.sp, color = Color.Gray)
                        }
                        IconButton(onClick = { onDelete(person) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = SecurityRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SuspiciousEventsList(
    events: List<SuspiciousEventEntity>,
    onDelete: (SuspiciousEventEntity) -> Unit
) {
    if (events.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.CheckCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = SecurityGreen
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Todo está tranquilo! No hay alertas.", fontSize = 14.sp, color = SecurityGreen)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(events) { event ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SecurityRed.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = SecurityRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Alerta de Seguridad", fontWeight = FontWeight.Bold, color = SecurityRed)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(event.description, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                .format(Date(event.timestamp)),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        if (event.reportedTo.isNotBlank()) {
                            Text(
                                "Reportado a: ${event.reportedTo} via ${event.sentVia}",
                                fontSize = 11.sp,
                                color = SecurityOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { onDelete(event) }) {
                            Text("Eliminar alerta")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddAuthorizedPersonDialog(
    category: UserCategory,
    onConfirm: (name: String, relationship: String, photoUri: Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        photoUri = uri
    }

    val relationshipOptions = when (category) {
        UserCategory.NINO -> listOf("Padre", "Madre", "Tutor", "Hermano mayor")
        UserCategory.ADULTO -> listOf("Pareja", "Familiar", "Amigo", "Colega")
        UserCategory.ANCIANO -> listOf("Dueño", "Hijo", "Hija", "Nieto", "Cuidador", "Otro familiar")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (category) {
                    UserCategory.NINO -> "Agregar Padre/Tutor"
                    UserCategory.ADULTO -> "Agregar Persona Autorizada"
                    UserCategory.ANCIANO -> "Agregar Contacto de Confianza"
                }
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text("Parentesco/Relación:", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                relationshipOptions.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = relationship == option,
                            onClick = { relationship = option }
                        )
                        Text(option, modifier = Modifier.padding(start = 8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { photoPickerLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (photoUri != null) "Foto seleccionada" else "Seleccionar foto del rostro")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, relationship, photoUri) },
                enabled = name.isNotBlank() && relationship.isNotBlank()
            ) {
                Text("Agregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
