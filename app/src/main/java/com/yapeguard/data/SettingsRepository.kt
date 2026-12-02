package com.yapeguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "yapeguard_settings")

class SettingsRepository(private val context: Context) {

    companion object {
        private val CATEGORY = stringPreferencesKey("user_category")
        private val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        private val CAMERA_ON_YAPE = booleanPreferencesKey("camera_on_yape")
        private val FONT_SIZE = floatPreferencesKey("font_size")
        private val BOLD_FONT = booleanPreferencesKey("bold_font")
        private val FACE_DETECTION = booleanPreferencesKey("face_detection")
        private val STOLEN_MODE = booleanPreferencesKey("stolen_mode")
        private val AUTO_REPORT = booleanPreferencesKey("auto_report")
        private val TRUSTED_NAME = stringPreferencesKey("trusted_name")
        private val TRUSTED_PHONE = stringPreferencesKey("trusted_phone")
        private val TRUSTED_EMAIL = stringPreferencesKey("trusted_email")
        private val NOTIFY_VIA = stringPreferencesKey("notify_via")
        private val AUTO_VERIFY = booleanPreferencesKey("auto_verify_on_open")
        private val SHOW_YAPE_POPUP = booleanPreferencesKey("show_yape_popup")
        private val GALLERY_RETENTION = intPreferencesKey("gallery_retention_days")
        private val GALLERY_PERMANENT = booleanPreferencesKey("gallery_permanent")
        private val NOTIF_READ_MODE = stringPreferencesKey("notification_read_mode")
        private val NOTIF_VOICE_SPEED = floatPreferencesKey("notification_voice_speed")
        private val NOTIF_VOICE_VOLUME = floatPreferencesKey("notification_voice_volume")
        private val OWNER_NAME = stringPreferencesKey("owner_name")
        private val CAPTURE_METHOD = stringPreferencesKey("capture_method")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { preferences ->
        AppSettings(
            category = try {
                UserCategory.valueOf(preferences[CATEGORY] ?: "ADULTO")
            } catch (e: Exception) {
                UserCategory.ADULTO
            },
            isFirstLaunch = preferences[FIRST_LAUNCH] ?: true,
            cameraOnYapeOpen = preferences[CAMERA_ON_YAPE] ?: true,
            fontSize = preferences[FONT_SIZE] ?: 16f,
            isBoldFont = preferences[BOLD_FONT] ?: false,
            faceDetectionEnabled = preferences[FACE_DETECTION] ?: true,
            stolenModeEnabled = preferences[STOLEN_MODE] ?: false,
            autoReportEnabled = preferences[AUTO_REPORT] ?: false,
            trustedContactName = preferences[TRUSTED_NAME] ?: "",
            trustedContactPhone = preferences[TRUSTED_PHONE] ?: "",
            trustedContactEmail = preferences[TRUSTED_EMAIL] ?: "",
            notifyVia = preferences[NOTIFY_VIA] ?: "notification",
            autoVerifyOnOpen = preferences[AUTO_VERIFY] ?: false,
            showYapePopup = preferences[SHOW_YAPE_POPUP] ?: true,
            galleryRetentionDays = preferences[GALLERY_RETENTION] ?: 30,
            galleryPermanent = preferences[GALLERY_PERMANENT] ?: false,
            notificationReadMode = preferences[NOTIF_READ_MODE] ?: "full",
            notificationVoiceSpeed = preferences[NOTIF_VOICE_SPEED] ?: 1.0f,
            notificationVoiceVolume = preferences[NOTIF_VOICE_VOLUME] ?: 1.0f,
            ownerName = preferences[OWNER_NAME] ?: "",
            captureMethod = preferences[CAPTURE_METHOD] ?: "camerax_bg"
        )
    }

    suspend fun saveCategory(category: UserCategory) {
        context.dataStore.edit { preferences ->
            preferences[CATEGORY] = category.name
            preferences[FIRST_LAUNCH] = false
        }
    }

    suspend fun updateSettings(settings: AppSettings) {
        context.dataStore.edit { preferences ->
            preferences[CATEGORY] = settings.category.name
            preferences[FIRST_LAUNCH] = settings.isFirstLaunch
            preferences[CAMERA_ON_YAPE] = settings.cameraOnYapeOpen
            preferences[FONT_SIZE] = settings.fontSize
            preferences[BOLD_FONT] = settings.isBoldFont
            preferences[FACE_DETECTION] = settings.faceDetectionEnabled
            preferences[STOLEN_MODE] = settings.stolenModeEnabled
            preferences[AUTO_REPORT] = settings.autoReportEnabled
            preferences[TRUSTED_NAME] = settings.trustedContactName
            preferences[TRUSTED_PHONE] = settings.trustedContactPhone
            preferences[TRUSTED_EMAIL] = settings.trustedContactEmail
            preferences[NOTIFY_VIA] = settings.notifyVia
            preferences[AUTO_VERIFY] = settings.autoVerifyOnOpen
            preferences[SHOW_YAPE_POPUP] = settings.showYapePopup
            preferences[GALLERY_RETENTION] = settings.galleryRetentionDays
            preferences[GALLERY_PERMANENT] = settings.galleryPermanent
            preferences[NOTIF_READ_MODE] = settings.notificationReadMode
            preferences[NOTIF_VOICE_SPEED] = settings.notificationVoiceSpeed
            preferences[NOTIF_VOICE_VOLUME] = settings.notificationVoiceVolume
            preferences[OWNER_NAME] = settings.ownerName
            preferences[CAPTURE_METHOD] = settings.captureMethod
        }
    }
}
