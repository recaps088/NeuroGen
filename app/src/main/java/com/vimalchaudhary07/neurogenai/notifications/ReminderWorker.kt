package com.vimalchaudhary07.neurogenai.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.vimalchaudhary07.neurogenai.MainActivity

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val context = applicationContext
        if (!context.getSharedPreferences(ReminderScheduler.PREFS, Context.MODE_PRIVATE)
                .getBoolean(ReminderScheduler.ENABLED, false)) return Result.success()
        if (!ReminderScheduler.notificationsAllowed(context)) return Result.success()
        ReminderScheduler.createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        // Generic text only; no private mood, journal or conversation content.
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("NeuroGen")
            .setContentText("A moment for yourself, if you have time.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        try { NotificationManagerCompat.from(context).notify(301, notification) }
        catch (_: SecurityException) { return Result.success() }
        return Result.success()
    }
}
