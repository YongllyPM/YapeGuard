package com.yapeguard

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.yapeguard.data.*
import com.yapeguard.service.CameraService
import com.yapeguard.service.LocationService
import com.yapeguard.service.YapeNotificationService
import com.yapeguard.ui.screens.*
import com.yapeguard.ui.theme.YapeGuardTheme
import com.yapeguard.utils.Notifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepository: SettingsRepository
    private var currentSettings by mutableStateOf(AppSettings())
    private var notifications by mutableStateOf<List<NotificationEntity>>(emptyList())
    private var authorizedPersons by mutableStateOf<List<AuthorizedPersonEntity>>(emptyList())
    private var suspiciousEvents by mutableStateOf<List<SuspiciousEventEntity>>(emptyList())
    private var galleryPhotos by mutableStateOf<List<File>>(emptyList())
    private var currentScreen by mutableStateOf<Screen>(Screen.CategorySelection)
    private var showYapePopup by mutableStateOf(false)
    private var lastYapeNotification by mutableStateOf<YapeNotification?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            startServices()
        }
    }

    sealed class Screen {
        object CategorySelection : Screen()
        object Dashboard : Screen()
        object Settings : Screen()
        object NotificationHistory : Screen()
        object Security : Screen()
        object PaymentVerification : Screen()
        object Contacts : Screen()
        object StolenMode : Screen()
        object DeviceConnect : Screen()
        object Pruebas : Screen()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settingsRepository = (application as YapeGuardApp).settingsRepository

        runBlocking {
            currentSettings = settingsRepository.settingsFlow.first()
        }

        setContent {
            YapeGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val scope = rememberCoroutineScope()

                    LaunchedEffect(Unit) {
                        settingsRepository.settingsFlow.collect { settings ->
                            val wasFirstLaunch = currentSettings.isFirstLaunch
                            currentSettings = settings
                            if (!settings.isFirstLaunch) {
                                if (wasFirstLaunch || currentScreen == Screen.CategorySelection) {
                                    if (settings.autoVerifyOnOpen && settings.category == UserCategory.ANCIANO) {
                                        currentScreen = Screen.PaymentVerification
                                    } else {
                                        currentScreen = Screen.Dashboard
                                    }
                                }
                                loadData()
                            }
                        }
                    }

                    YapeNotificationService.onYapeNotification = { notification ->
                        scope.launch {
                            Notifier.sendYapeNotification(
                                this@MainActivity,
                                notification,
                                currentSettings
                            )
                            if (currentSettings.showYapePopup) {
                                lastYapeNotification = notification
                                showYapePopup = true
                            }
                        }
                    }

                    if (showYapePopup && lastYapeNotification != null) {
                        YapePopupDialog(
                            notification = lastYapeNotification!!,
                            onDismiss = { showYapePopup = false },
                            onVerify = {
                                showYapePopup = false
                                currentScreen = Screen.PaymentVerification
                            }
                        )
                    }

                    when (currentScreen) {
                        Screen.CategorySelection -> {
                            CategorySelectionScreen(
                                onCategorySelected = { category ->
                                    scope.launch {
                                        settingsRepository.saveCategory(category)
                                        currentSettings = currentSettings.copy(
                                            category = category,
                                            isFirstLaunch = false
                                        )
                                        currentScreen = Screen.Dashboard
                                        requestPermissions()
                                        loadData()
                                    }
                                }
                            )
                        }

                        Screen.Dashboard -> {
                            DashboardScreen(
                                settings = currentSettings,
                                onNavigateToSettings = { currentScreen = Screen.Settings },
                                onNavigateToHistory = { currentScreen = Screen.NotificationHistory },
                                onNavigateToSecurity = { currentScreen = Screen.Security },
                                onNavigateToVerification = { currentScreen = Screen.PaymentVerification },
                                onNavigateToContacts = { currentScreen = Screen.Contacts },
                                onNavigateToStolenMode = { currentScreen = Screen.StolenMode },
                                onNavigateToDeviceConnect = { currentScreen = Screen.DeviceConnect },
                                onNavigateToPruebas = { currentScreen = Screen.Pruebas },
                                onNotificationServiceClick = {
                                    startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    )
                                }
                            )
                        }

                        Screen.Settings -> {
                            SettingsScreen(
                                settings = currentSettings,
                                onSettingsChanged = { newSettings ->
                                    scope.launch {
                                        settingsRepository.updateSettings(newSettings)
                                        currentSettings = newSettings
                                    }
                                },
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.NotificationHistory -> {
                            NotificationHistoryScreen(
                                notifications = notifications,
                                category = currentSettings.category,
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.Security -> {
                            SecurityScreen(
                                category = currentSettings.category,
                                authorizedPersons = authorizedPersons,
                                suspiciousEvents = suspiciousEvents,
                                galleryPhotos = galleryPhotos,
                                onAddPerson = { name, relationship, photoUri ->
                                    scope.launch {
                                        val db = (application as YapeGuardApp).database
                                        val photoPath = copyPhotoToInternal(photoUri)
                                        db.authorizedPersonDao().insert(
                                            AuthorizedPersonEntity(
                                                name = name,
                                                photoPath = photoPath,
                                                relationship = relationship,
                                                category = currentSettings.category.name
                                            )
                                        )
                                        loadData()
                                    }
                                },
                                onDeletePerson = { person ->
                                    scope.launch {
                                        val db = (application as YapeGuardApp).database
                                        db.authorizedPersonDao().delete(person)
                                        loadData()
                                    }
                                },
                                onDeleteEvent = { event ->
                                    scope.launch {
                                        val db = (application as YapeGuardApp).database
                                        db.suspiciousEventDao().deleteById(event.id)
                                        loadData()
                                    }
                                },
                                onDeletePhoto = { photo ->
                                    photo.delete()
                                    loadGalleryPhotos()
                                },
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.PaymentVerification -> {
                            val latestNotification = remember {
                                runBlocking {
                                    val db = (application as YapeGuardApp).database
                                    val entity = db.notificationDao().getLatestNotification()
                                    entity?.let {
                                        YapeNotification(
                                            sender = it.sender,
                                            amount = it.amount,
                                            verificationCode = it.verificationCode,
                                            type = try {
                                                NotificationType.valueOf(it.type)
                                            } catch (_: Exception) {
                                                NotificationType.DESCONOCIDO
                                            },
                                            timestamp = it.timestamp,
                                            rawText = it.rawText
                                        )
                                    }
                                }
                            }

                            PaymentVerificationScreen(
                                latestNotification = latestNotification,
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.Contacts -> {
                            ContactsScreen(
                                contacts = authorizedPersons,
                                category = currentSettings.category,
                                onAddContact = { name, relationship, photoUri ->
                                    scope.launch {
                                        val db = (application as YapeGuardApp).database
                                        val photoPath = copyPhotoToInternal(photoUri)
                                        db.authorizedPersonDao().insert(
                                            AuthorizedPersonEntity(
                                                name = name,
                                                photoPath = photoPath,
                                                relationship = relationship,
                                                category = currentSettings.category.name
                                            )
                                        )
                                        loadData()
                                    }
                                },
                                onDeleteContact = { contact ->
                                    scope.launch {
                                        val db = (application as YapeGuardApp).database
                                        db.authorizedPersonDao().delete(contact)
                                        loadData()
                                    }
                                },
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.StolenMode -> {
                            StolenModeScreen(
                                settings = currentSettings,
                                onSettingsChanged = { newSettings ->
                                    scope.launch {
                                        settingsRepository.updateSettings(newSettings)
                                        currentSettings = newSettings
                                    }
                                },
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.DeviceConnect -> {
                            DeviceConnectScreen(
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }

                        Screen.Pruebas -> {
                            PruebasScreen(
                                settings = currentSettings,
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadGalleryPhotos()
        if (!currentSettings.isFirstLaunch && currentScreen == Screen.CategorySelection) {
            if (currentSettings.autoVerifyOnOpen && currentSettings.category == UserCategory.ANCIANO) {
                currentScreen = Screen.PaymentVerification
            } else {
                currentScreen = Screen.Dashboard
            }
        }
        if (!currentSettings.isFirstLaunch) {
            startServices()
        }
    }

    private fun copyPhotoToInternal(uri: Uri?): String {
        if (uri == null) return ""
        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return uri.toString()
            val photoDir = File(filesDir, "authorized_photos")
            photoDir.mkdirs()
            val photoFile = File(photoDir, "person_${System.currentTimeMillis()}.jpg")
            FileOutputStream(photoFile).use { out ->
                inputStream.copyTo(out)
            }
            inputStream.close()
            photoFile.absolutePath
        } catch (e: Exception) {
            uri.toString()
        }
    }

    private fun loadGalleryPhotos() {
        val photoDir = getExternalFilesDir(null)?.let { File(it, "yapeguard_photos") }
        if (photoDir != null && photoDir.exists()) {
            val files = photoDir.listFiles()
                ?.filter { it.name.endsWith(".jpg") }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()

            val retentionDays = currentSettings.galleryRetentionDays
            val isPermanent = currentSettings.galleryPermanent
            val cutoffTime = if (!isPermanent) {
                System.currentTimeMillis() - (retentionDays * 24 * 60 * 60 * 1000L)
            } else {
                0L
            }

            galleryPhotos = files.filter { it.lastModified() >= cutoffTime }
        } else {
            galleryPhotos = emptyList()
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.CAMERA)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        } else {
            startServices()
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val pkgName = packageName
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (!TextUtils.isEmpty(flat)) {
            val names = flat.split(":")
            for (name in names) {
                val cn = ComponentName.unflattenFromString(name)
                if (cn != null && TextUtils.equals(pkgName, cn.packageName)) {
                    return true
                }
            }
        }
        return false
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun requestIgnoreBatteryOptimizations() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            intent.data = Uri.parse("package:$packageName")
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo solicitar exemption de batería", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startServices() {
        if (!isIgnoringBatteryOptimizations()) {
            requestIgnoreBatteryOptimizations()
        }

        if (!isNotificationServiceEnabled()) {
            Toast.makeText(this, "Active el servicio de notificaciones de YapeGuard", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        val locationIntent = Intent(this, LocationService::class.java).apply {
            action = LocationService.ACTION_START_TRACKING
        }
        try {
            startForegroundService(locationIntent)
        } catch (_: Exception) {}
    }

    private fun loadData() {
        runBlocking {
            val db = (application as YapeGuardApp).database
            db.notificationDao().getRecentNotifications().first().let {
                notifications = it
            }
            db.authorizedPersonDao().getAll().first().let {
                authorizedPersons = it
            }
            db.suspiciousEventDao().getAll().first().let {
                suspiciousEvents = it
            }
        }
        loadGalleryPhotos()
    }
}

@Composable
fun YapePopupDialog(
    notification: YapeNotification,
    onDismiss: () -> Unit,
    onVerify: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = com.yapeguard.ui.theme.SecurityGreen
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Yape Recibido!", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = com.yapeguard.ui.theme.YapePurpleLight.copy(alpha = 0.1f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text("De: ", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(notification.sender.ifBlank { "Desconocido" }, fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text("Monto: ", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(
                                notification.amount.ifBlank { "No disponible" },
                                fontSize = 20.sp,
                                color = com.yapeguard.ui.theme.SecurityGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (notification.verificationCode.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text("Código: ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(notification.verificationCode, fontSize = 14.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onVerify,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = com.yapeguard.ui.theme.SecurityGreen
                )
            ) {
                Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Escanear Yape para Verificar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cerrar")
            }
        }
    )
}
