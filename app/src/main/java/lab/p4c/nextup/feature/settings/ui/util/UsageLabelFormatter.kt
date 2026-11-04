package lab.p4c.nextup.feature.settings.ui.util

import java.util.concurrent.TimeUnit

/**
 * 사용 시간(ms)을 설명 라벨로 변환한다.
 */
object UsageLabelFormatter {
    fun forRollingDays(usageMillis: Long, days: Int): String {
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(usageMillis)

        if (totalSeconds <= 0L) {
            return "No usage in $days days"
        }

        val minutes = totalSeconds / 60
        if (minutes <= 0L) {
            return "Less than 1 min in $days days"
        }

        val hours = minutes / 60
        val remMinutes = minutes % 60

        return if (hours > 0L) {
            "$hours hr $remMinutes min in $days days"
        } else {
            "$minutes min in $days days"
        }
    }
}
