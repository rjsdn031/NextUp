package lab.p4c.nextup.feature.goal.infra

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import java.time.LocalDate
import lab.p4c.nextup.R
import lab.p4c.nextup.app.MainActivity

class GoalReminderNotifier(private val context: Context) {
    fun notifyDailyGoal(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false

        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) return false

        val prefs = context.getSharedPreferences("goal_reminder_notifications", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (prefs.getString("last_notified_date", null) == today) return false

        ensureChannel()
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "app://nextup/goal".toUri()
        }
        val pendingIntent = TaskStackBuilder.create(context)
            .addNextIntentWithParentStack(intent)
            .getPendingIntent(9122, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("상쾌한 아침을 미리 준비해 볼까요?")
            .setContentText("내일 이루고 싶은 목표를 입력해주세요.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        // A tag keeps this notification separate from alarm notifications using numeric alarm IDs.
        notificationManager.notify("goal_reminder", 2001, notification)
        prefs.edit().putString("last_notified_date", today).apply()
        return true
    }

    private fun ensureChannel() {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "목표 입력 알림", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "매일 오후 6시 목표 입력을 알려드립니다."
            }
        )
    }

    companion object {
        private const val CHANNEL_ID = "goal_reminder"
    }
}
