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
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.random.Random

data class PlayfulReminderMessage(
    val title: String,
    val body: String,
    val slot: String
)

object HydrationNotificationHelper {
    const val CHANNEL_ID = "agua_cristalina_reminders"
    private const val CHANNEL_NAME = "Recordatorios Agua Cristalina"
    private const val CHANNEL_DESC = "Mensajes amigables para pedir agua, hielo y mantenerte hidratado"
    private const val LEGACY_PERIODIC_WORK_NAME = "agua_cristalina_periodic_reminder"
    private const val RANDOM_WORK_NAME = "agua_cristalina_random_reminder"

    private const val PREFS_NAME = "agua_notifications_prefs"
    private const val KEY_LAST_INDEX = "reminders_last_index"
    private const val KEY_ASKED_PERMISSION = "reminders_asked_permission"
    private const val KEY_TOTAL_SENT = "reminders_total_sent"
    private const val KEY_LAST_SENT_DATE = "reminders_last_sent_date"
    private const val KEY_SENT_TODAY_COUNT = "reminders_sent_today_count"
    private const val KEY_LAST_SENT_MILLIS = "reminders_last_sent_millis"

    private const val MAX_NOTIFICATIONS_PER_DAY = 4
    private const val MIN_GAP_MILLIS = 2L * 60L * 60L * 1000L
    private const val DAY_START_HOUR = 8
    private const val DAY_END_HOUR = 21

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

    private fun bogotaZone(): TimeZone = TimeZone.getTimeZone("America/Bogota")

    private fun todayColombiaKey(cal: Calendar = Calendar.getInstance(bogotaZone())): String {
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(year, month, day)
    }

    private fun getSentTodayCount(context: Context, todayKey: String = todayColombiaKey()): Int {
        val p = prefs(context)
        return if (p.getString(KEY_LAST_SENT_DATE, null) == todayKey) {
            p.getInt(KEY_SENT_TODAY_COUNT, 0)
        } else {
            0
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

    fun scheduleNextRandomReminder(
        context: Context,
        forceReschedule: Boolean = false
    ) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(LEGACY_PERIODIC_WORK_NAME)

        val delayMillis = computeNextRandomDelayMillis(context)
        val request = OneTimeWorkRequestBuilder<AguaReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(RANDOM_WORK_NAME)
            .build()

        val policy = if (forceReschedule) {
            ExistingWorkPolicy.REPLACE
        } else {
            ExistingWorkPolicy.KEEP
        }
        wm.enqueueUniqueWork(RANDOM_WORK_NAME, policy, request)
    }

    private fun computeNextRandomDelayMillis(context: Context): Long {
        val tz = bogotaZone()
        val nowCal = Calendar.getInstance(tz)
        val nowMillis = nowCal.timeInMillis
        val todayKey = todayColombiaKey(nowCal)
        val sentToday = getSentTodayCount(context, todayKey)
        val lastSentMillis = prefs(context).getLong(KEY_LAST_SENT_MILLIS, 0L)
        val currentHour = nowCal.get(Calendar.HOUR_OF_DAY)

        val targetCal = (nowCal.clone() as Calendar)
        val pushToTomorrow =
            sentToday >= MAX_NOTIFICATIONS_PER_DAY ||
                (sentToday == 3 && (currentHour >= 18 || Random.nextBoolean())) ||
                currentHour >= DAY_END_HOUR

        if (pushToTomorrow) {
            targetCal.add(Calendar.DAY_OF_YEAR, 1)
            targetCal.set(Calendar.HOUR_OF_DAY, Random.nextInt(DAY_START_HOUR, 11))
            targetCal.set(Calendar.MINUTE, Random.nextInt(5, 55))
            targetCal.set(Calendar.SECOND, Random.nextInt(0, 59))
        } else {
            val randomMinutes = if (lastSentMillis == 0L) {
                Random.nextLong(60L, 180L)
            } else {
                Random.nextLong(150L, 270L)
            }
            targetCal.timeInMillis = maxOf(
                nowMillis + TimeUnit.MINUTES.toMillis(randomMinutes),
                lastSentMillis + MIN_GAP_MILLIS + TimeUnit.MINUTES.toMillis(Random.nextLong(15L, 75L))
            )

            val targetHour = targetCal.get(Calendar.HOUR_OF_DAY)
            if (targetHour < DAY_START_HOUR) {
                targetCal.set(Calendar.HOUR_OF_DAY, Random.nextInt(DAY_START_HOUR, 11))
                targetCal.set(Calendar.MINUTE, Random.nextInt(5, 55))
            } else if (targetHour >= DAY_END_HOUR) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
                targetCal.set(Calendar.HOUR_OF_DAY, Random.nextInt(DAY_START_HOUR, 11))
                targetCal.set(Calendar.MINUTE, Random.nextInt(5, 55))
            }
        }

        val minSafeDelay = TimeUnit.MINUTES.toMillis(60L)
        return (targetCal.timeInMillis - nowMillis).coerceAtLeast(minSafeDelay)
    }

    fun isDaytimeInColombia(): Boolean {
        val cal = Calendar.getInstance(bogotaZone())
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour in DAY_START_HOUR until DAY_END_HOUR
    }

    fun canSendRandomNotificationNow(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        if (!isDaytimeInColombia()) return false

        val nowCal = Calendar.getInstance(bogotaZone())
        val todayKey = todayColombiaKey(nowCal)
        val sentToday = getSentTodayCount(context, todayKey)
        if (sentToday >= MAX_NOTIFICATIONS_PER_DAY) return false

        val lastSentMillis = prefs(context).getLong(KEY_LAST_SENT_MILLIS, 0L)
        if (lastSentMillis > 0L && (nowCal.timeInMillis - lastSentMillis) < MIN_GAP_MILLIS) {
            return false
        }
        return true
    }

    private fun pickNextMessage(context: Context): PlayfulReminderMessage {
        val nowCal = Calendar.getInstance(bogotaZone())
        val hour = nowCal.get(Calendar.HOUR_OF_DAY)
        val desiredSlot = when (hour) {
            in 6..11 -> "morning"
            in 12..16 -> "hot"
            in 17..18 -> "afternoon"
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
        val todayKey = todayColombiaKey(nowCal)
        val nextTodayCount = getSentTodayCount(context, todayKey) + 1
        p.edit()
            .putInt(KEY_LAST_INDEX, chosenIdx)
            .putInt(KEY_TOTAL_SENT, p.getInt(KEY_TOTAL_SENT, 0) + 1)
            .putString(KEY_LAST_SENT_DATE, todayKey)
            .putInt(KEY_SENT_TODAY_COUNT, nextTodayCount)
            .putLong(KEY_LAST_SENT_MILLIS, nowCal.timeInMillis)
            .apply()
        return MESSAGES[chosenIdx]
    }

    private fun loadScaledBrandBitmap(context: Context): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        BitmapFactory.decodeResource(context.resources, R.drawable.app_icon_company_logo_1796848235217, opts)
    }.getOrNull()

    @SuppressLint("MissingPermission")
    fun showPlayfulNotification(context: Context): PlayfulReminderMessage? {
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

        NotificationManagerCompat.from(context).notify(4101, notification)
        return message
    }
}
