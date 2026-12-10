package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class PlayfulReminderMessage(
    val title: String,
    val body: String,
    val slot: String
)

object HydrationNotificationHelper {
    const val CHANNEL_ID = "agua_cristalina_reminders"
    private const val CHANNEL_NAME = "Recordatorios Agua Cristalina"
    private const val CHANNEL_DESC = "Mensajes amigables para pedir agua, hielo y mantenerte hidratado"
    private const val WORK_NAME = "agua_cristalina_periodic_reminder"

    private const val PREFS_NAME = "agua_notifications_prefs"
    private const val KEY_ENABLED = "reminders_enabled"
    private const val KEY_INTERVAL_HOURS = "reminders_interval_hours"
    private const val KEY_LAST_INDEX = "reminders_last_index"
    private const val KEY_ASKED_PERMISSION = "reminders_asked_permission"
    private const val KEY_TOTAL_SENT = "reminders_total_sent"

    val AVAILABLE_INTERVALS_HOURS = listOf(6L, 12L, 24L)

    val MESSAGES: List<PlayfulReminderMessage> = listOf(
        PlayfulReminderMessage(
            title = "¡Buenos días con Agua Cristalina!",
            body = "Es un bonito día para pedir un poco de agua. ¡Tu botellón fresco está a un toque!",
            slot = "morning"
        ),
        PlayfulReminderMessage(
            title = "¿Ya tomaste tu primer vaso hoy?",
            body = "Es un bonito día para pedir un poco de agua y empezar la jornada bien hidratado.",
            slot = "morning"
        ),
        PlayfulReminderMessage(
            title = "¡El calor está muy áspero!",
            body = "El calor está muy áspero como para no tener una gotita de agua. ¡Pide tu botellón o hielo ya!",
            slot = "hot"
        ),
        PlayfulReminderMessage(
            title = "¿Sientes ese calorcito?",
            body = "El calor está muy áspero y tu nevera está pidiendo Agua Cristalina bien fría. ¡Haz tu pedido!",
            slot = "hot"
        ),
        PlayfulReminderMessage(
            title = "¡Alerta de sed!",
            body = "El sol no perdona hoy… ¿y tu botellón sigue vacío? ¡Pídelo en segundos desde la app!",
            slot = "hot"
        ),
        PlayfulReminderMessage(
            title = "Agua y hielo para salvar el día",
            body = "El calor está muy áspero hoy. Nuestras bolsas de hielo de 3 kg y pacas están listas para salir.",
            slot = "hot"
        ),
        PlayfulReminderMessage(
            title = "Agua Cristalina te está mirando…",
            body = "Tu vaso vacío acaba de mandarnos una señal de auxilio. ¿Hoy sí pedimos el botellón?",
            slot = "afternoon"
        ),
        PlayfulReminderMessage(
            title = "No te hagas el que no tiene sed",
            body = "¡Su Agua de Confianza está a un toque! Pide ahora y te la llevamos directo a tu puerta.",
            slot = "afternoon"
        ),
        PlayfulReminderMessage(
            title = "¿Un consejito refrescante?",
            body = "Cambia ese 'luego pido el agua' por un 'ya viene en camino'. ¡Toca aquí y pide rápido!",
            slot = "afternoon"
        ),
        PlayfulReminderMessage(
            title = "¡Ey, que no te coja la noche!",
            body = "Que no falte agua pura en casa para la cena ni para mañana. Haz tu pedido en un momento.",
            slot = "evening"
        ),
        PlayfulReminderMessage(
            title = "Tu hidratación va primero",
            body = "¿Cómo va ese botellón en casa? Recuerda que puedes pedir botellón, paca o bolsa 6L en un clic.",
            slot = "general"
        ),
        PlayfulReminderMessage(
            title = "¡Gotita a gotita te cuidamos!",
            body = "Es un bonito día para pedir un poco de agua. ¡Agua Cristalina siempre llega fresca hasta ti!",
            slot = "general"
        )
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            scheduleReminders(context, forceUpdate = true)
        } else {
            cancelReminders(context)
        }
    }

    fun getIntervalHours(context: Context): Long =
        prefs(context).getLong(KEY_INTERVAL_HOURS, 6L).coerceIn(1L, 48L)

    fun setIntervalHours(context: Context, hours: Long) {
        val clean = hours.coerceIn(1L, 48L)
        prefs(context).edit().putLong(KEY_INTERVAL_HOURS, clean).apply()
        if (isEnabled(context)) {
            scheduleReminders(context, clean, forceUpdate = true)
        }
    }

    fun wasPermissionAsked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ASKED_PERMISSION, false)

    fun markPermissionAsked(context: Context) {
        prefs(context).edit().putBoolean(KEY_ASKED_PERMISSION, true).apply()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminders(
        context: Context,
        intervalHours: Long = getIntervalHours(context),
        forceUpdate: Boolean = false
    ) {
        if (!isEnabled(context)) {
            cancelReminders(context)
            return
        }
        val cleanHours = intervalHours.coerceAtLeast(1L)
        val request = PeriodicWorkRequestBuilder<AguaReminderWorker>(cleanHours, TimeUnit.HOURS)
            .setInitialDelay(cleanHours, TimeUnit.HOURS)
            .addTag(WORK_NAME)
            .build()

        val policy = if (forceUpdate) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, policy, request)
    }

    fun cancelReminders(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun isDaytimeInColombia(): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Bogota"))
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour in 7..21
    }

    private fun pickNextMessage(context: Context): PlayfulReminderMessage {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Bogota"))
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val desiredSlot = when (hour) {
            in 6..11 -> "morning"
            in 12..16 -> "hot"
            in 17..19 -> "afternoon"
            else -> "evening"
        }

        val p = prefs(context)
        val lastIdx = p.getInt(KEY_LAST_INDEX, -1)

        val candidateIndices = MESSAGES.indices.filter { idx ->
            val slot = MESSAGES[idx].slot
            idx != lastIdx && (slot == desiredSlot || slot == "general" || slot == "hot")
        }.ifEmpty {
            MESSAGES.indices.filter { it != lastIdx }
        }.ifEmpty {
            MESSAGES.indices.toList()
        }

        val chosenIdx = candidateIndices.random()
        p.edit()
            .putInt(KEY_LAST_INDEX, chosenIdx)
            .putInt(KEY_TOTAL_SENT, p.getInt(KEY_TOTAL_SENT, 0) + 1)
            .apply()
        return MESSAGES[chosenIdx]
    }

    private fun loadScaledBrandBitmap(context: Context): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        BitmapFactory.decodeResource(context.resources, R.drawable.app_icon_company_logo_1796848235217, opts)
    }.getOrNull()

    @SuppressLint("MissingPermission")
    fun showPlayfulNotification(context: Context, isTest: Boolean = false): PlayfulReminderMessage? {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return null

        val message = pickNextMessage(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2026,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = loadScaledBrandBitmap(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop_notif)
            .setColor(0xFF009FE3.toInt())
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .apply {
                if (largeIcon != null) setLargeIcon(largeIcon)
            }
            .build()

        val notifId = if (isTest) 4102 else 4101
        NotificationManagerCompat.from(context).notify(notifId, notification)
        return message
    }
}
