package com.vimalchaudhary07.neurogenai.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class ReminderScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    data class Settings(val enabled: Boolean, val hour: Int, val minute: Int)
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun settings() = Settings(prefs.getBoolean(ENABLED, false),
        prefs.getInt("hour", 20).coerceIn(0, 23), prefs.getInt("minute", 0).coerceIn(0, 59))

    suspend fun configure(enabled: Boolean, hour: Int, minute: Int) = withContext(Dispatchers.IO) {
        require(hour in 0..23 && minute in 0..59)
        val manager = WorkManager.getInstance(context)
        if (!enabled) {
            check(prefs.edit().putBoolean(ENABLED, false).putInt("hour", hour).putInt("minute", minute).commit())
            manager.cancelUniqueWork(WORK).result.get()
        } else {
            check(notificationsAllowed(context)) { "Allow notifications in Android settings first." }
            createChannel(context)
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(nextDelayMinutes(ZonedDateTime.now(), hour, minute), TimeUnit.MINUTES)
                .build()
            // Disable the old configuration before replacing the work.
            check(prefs.edit().putBoolean(ENABLED, false).commit())
            manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request).result.get()
            check(prefs.edit().putBoolean(ENABLED, true).putInt("hour", hour).putInt("minute", minute).commit())
        }
    }

    companion object {
        const val PREFS = "wellness_reminder_settings"
        const val ENABLED = "enabled"
        const val WORK = "daily_wellness_reminder"
        const val CHANNEL = "wellness_reminders"
        fun nextDelayMinutes(now: ZonedDateTime, hour: Int, minute: Int): Long {
            val local = LocalTime.of(hour, minute)
            var target = now.toLocalDate().atTime(local).atZone(now.zone)
            if (!target.isAfter(now)) target = now.toLocalDate().plusDays(1).atTime(local).atZone(now.zone)
            return ((Duration.between(now, target).seconds + 59) / 60).coerceAtLeast(1)
        }
        fun notificationsAllowed(context: Context): Boolean =
            (Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()

        fun createChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }
}
