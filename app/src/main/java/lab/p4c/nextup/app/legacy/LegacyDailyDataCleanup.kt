package lab.p4c.nextup.app.legacy

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Cancels old collection/upload alarms while preserving databases, files, and queued records. */
internal fun cancelLegacyDailyDataAlarms(context: Context) {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    cancelLegacyDataAlarm(
        context,
        alarmManager,
        requestCode = 9203,
        action = "lab.p4c.nextup.action.PERSIST_USAGE_DAILY",
        receiverClass = "lab.p4c.nextup.feature.usage.infra.persist.UsageDailyPersistReceiver",
    )
    cancelLegacyDataAlarm(
        context,
        alarmManager,
        requestCode = 9401,
        action = "lab.p4c.nextup.action.ENQUEUE_TELEMETRY_DAILY",
        receiverClass = "lab.p4c.nextup.feature.telemetry.infra.persist.TelemetryDailyEnqueueReceiver",
    )
    cancelLegacyDataAlarm(
        context,
        alarmManager,
        requestCode = 9301,
        action = "lab.p4c.nextup.action.UPLOAD_DAILY",
        receiverClass = "lab.p4c.nextup.feature.uploader.infra.scheduler.UploadTriggerReceiver",
    )
}

private fun cancelLegacyDataAlarm(
    context: Context,
    alarmManager: AlarmManager,
    requestCode: Int,
    action: String,
    receiverClass: String,
) {
    val intent = Intent(action).setClassName(context, receiverClass)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    ) ?: return
    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
}
