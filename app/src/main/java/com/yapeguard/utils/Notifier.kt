package com.yapeguard.utils

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.yapeguard.YapeGuardApp
import com.yapeguard.data.AppSettings
import com.yapeguard.data.UserCategory
import com.yapeguard.data.YapeNotification
import kotlinx.coroutines.flow.first

object Notifier {

    private const val TAG = "Notifier"

    fun sendYapeNotification(context: Context, notification: YapeNotification, settings: AppSettings) {
        val message = when (settings.category) {
            UserCategory.NINO -> buildNinoMessage(notification, settings.notificationReadMode)
            UserCategory.ADULTO -> buildAdultoMessage(notification, settings.notificationReadMode)
            UserCategory.ANCIANO -> buildAncianoMessage(notification, settings.notificationReadMode)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        val notificationBuilder = NotificationCompat.Builder(context, YapeGuardApp.CHANNEL_YAPE)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("YapeGuard - Yape Recibido")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        manager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }

    fun sendSuspiciousAlert(
        context: Context,
        photoPath: String,
        sender: String,
        amount: String,
        settings: AppSettings
    ) {
        val message = "Persona no autorizada detectada al abrir Yape.\n" +
                "Remitente del yape: $sender\n" +
                "Monto: $amount\n" +
                "Foto guardada en: $photoPath"

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        val notificationBuilder = NotificationCompat.Builder(context, YapeGuardApp.CHANNEL_SECURITY)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("YapeGuard - Alerta de Seguridad")
            .setContentText("Persona sospechosa detectada")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        manager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())

        when {
            settings.trustedContactPhone.isNotBlank() -> {
                sendSMS(settings.trustedContactPhone,
                    "YapeGuard Alerta: Persona no autorizada detectada al abrir Yape. " +
                    "Remitente: $sender, Monto: $amount. Foto guardada.")
            }
            settings.trustedContactEmail.isNotBlank() -> {
                sendEmail(context, settings.trustedContactEmail,
                    "YapeGuard - Alerta de Seguridad",
                    message)
            }
            else -> Log.d(TAG, "No hay contacto configurado para alertas")
        }
    }

    fun sendStolenAlert(context: Context, photoPath: String, latitude: Double, longitude: Double) {
        val message = "YapeGuard MODO ROBADO ACTIVADO\n" +
                "Se detectó intento de acceso.\n" +
                "Foto capturada: $photoPath\n" +
                "Ubicación: https://maps.google.com/?q=$latitude,$longitude"

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        val notificationBuilder = NotificationCompat.Builder(context, YapeGuardApp.CHANNEL_STOLEN)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("YapeGuard - MODO ROBADO")
            .setContentText("Dispositivo en modo robado - Foto y ubicación capturadas")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)

        manager.notify(9999, notificationBuilder.build())
    }

    private fun buildNinoMessage(n: YapeNotification, readMode: String = "full"): String {
        return when (com.yapeguard.data.NotificationType.valueOf(n.type.name)) {
            com.yapeguard.data.NotificationType.YAPE_RECIBIDO -> {
                val base = "Dale! Te yapearon! "
                when (readMode) {
                    "name_only" -> "$base De ${n.sender}"
                    "name_amount" -> "$base De ${n.sender} - ${n.amount}"
                    else -> "$base De ${n.sender} - ${n.amount} Código: ${n.verificationCode.ifEmpty { "N/A" }} "
                }
            }
            com.yapeguard.data.NotificationType.PAGO_RECIBIDO ->
                "Pago recibido de ${n.sender} por ${n.amount}"
            com.yapeguard.data.NotificationType.YAPE_ENVIADO ->
                "Yapeaste ${n.amount} a ${n.sender}"
            else -> "Actividad en Yape: ${n.rawText.take(100)}"
        }
    }

    private fun buildAdultoMessage(n: YapeNotification, readMode: String = "full"): String {
        return when (com.yapeguard.data.NotificationType.valueOf(n.type.name)) {
            com.yapeguard.data.NotificationType.YAPE_RECIBIDO -> {
                when (readMode) {
                    "name_only" -> "Pago recibido de ${n.sender}"
                    "name_amount" -> "Pago recibido de ${n.sender}. Monto: ${n.amount}"
                    else -> "Pago recibido de ${n.sender}. Monto: ${n.amount}. Código: ${n.verificationCode.ifEmpty { "N/A" }}"
                }
            }
            com.yapeguard.data.NotificationType.PAGO_RECIBIDO ->
                "Transacción recibida de ${n.sender} por ${n.amount}"
            com.yapeguard.data.NotificationType.YAPE_ENVIADO ->
                "Transferencia realizada a ${n.sender} por ${n.amount}"
            else -> "Actividad en Yape: ${n.rawText.take(100)}"
        }
    }

    private fun buildAncianoMessage(n: YapeNotification, readMode: String = "full"): String {
        return when (com.yapeguard.data.NotificationType.valueOf(n.type.name)) {
            com.yapeguard.data.NotificationType.YAPE_RECIBIDO -> {
                when (readMode) {
                    "name_only" -> "Yape recibido!\nDe: ${n.sender}"
                    "name_amount" -> "Yape recibido!\nDe: ${n.sender}\nMonto: S/${n.amount.replace("S/", "")}"
                    else -> "Yape recibido!\nDe: ${n.sender}\nMonto: S/${n.amount.replace("S/", "")}\nCódigo: ${n.verificationCode.ifEmpty { "No disponible" }}"
                }
            }
            com.yapeguard.data.NotificationType.PAGO_RECIBIDO ->
                "Pago de ${n.sender}\nMonto: ${n.amount}"
            else -> "Notificación de Yape: ${n.rawText.take(80)}"
        }
    }

    private fun sendSMS(phoneNumber: String, message: String) {
        try {
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            Log.d(TAG, "SMS enviado a $phoneNumber")
        } catch (e: Exception) {
            Log.e(TAG, "Error enviando SMS", e)
        }
    }

    private fun sendEmail(context: Context, email: String, subject: String, body: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$email")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error enviando email", e)
        }
    }

    fun notifyViaWhatsApp(context: Context, phone: String, message: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                val url = "https://api.whatsapp.com/send?phone=$phone&text=${Uri.encode(message)}"
                data = Uri.parse(url)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error abriendo WhatsApp", e)
        }
    }
}
