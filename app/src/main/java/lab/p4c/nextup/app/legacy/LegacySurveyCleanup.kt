package lab.p4c.nextup.app.legacy

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Removes the old reminder reservations and notification channel without changing saved data. */
internal fun cancelLegacySurveyReminders(context: Context) {
    val intent = Intent("lab.p4c.nextup.action.SURVEY_REMINDER")
        .setClassName(context, "lab.p4c.nextup.feature.survey.infra.scheduler.SurveyReminderReceiver")
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        9121,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pendingIntent != null) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    val notificationManager = context.getSystemService(NotificationManager::class.java)
    notificationManager.activeNotifications
        .filter { it.notification.channelId == "survey" }
        .forEach { notificationManager.cancel(it.tag, it.id) }
    notificationManager.deleteNotificationChannel("survey")
}
