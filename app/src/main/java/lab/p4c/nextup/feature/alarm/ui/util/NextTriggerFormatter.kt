package lab.p4c.nextup.feature.alarm.ui.util

import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object NextTriggerFormatter {

    fun formatKor(
        triggerAtUtcMillis: Long,
        now: ZonedDateTime,
        locale: Locale = Locale.US
    ): String {
        val zone = now.zone
        val trigger = Instant.ofEpochMilli(triggerAtUtcMillis).atZone(zone)

        val dayDiff = Duration.between(
            now.toLocalDate().atStartOfDay(zone),
            trigger.toLocalDate().atStartOfDay(zone)
        ).toDays()

        val datePart = when (dayDiff) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> trigger.format(DateTimeFormatter.ofPattern("MMM d (EEE)", locale))
        }

        val timePart = trigger.format(DateTimeFormatter.ofPattern("h:mm a", locale))

        val diff = Duration.between(now, trigger)
        val hours = diff.toHours()
        val minutes = diff.minusHours(hours).toMinutes()
        val remain = buildString {
            if (hours > 0) append("$hours hr ")
            append("$minutes min later")
        }

        return "$datePart $timePart ($remain)"
    }

    fun formatKor(
        triggerAtUtcMillis: Long,
        now: ZonedDateTime,
        main: Boolean = false,
        locale: Locale = Locale.US
    ): String {
        if (!main) return formatKor(triggerAtUtcMillis, now, locale)

        val zone = now.zone
        val trigger = Instant.ofEpochMilli(triggerAtUtcMillis).atZone(zone)

        val startOfToday = now.toLocalDate().atStartOfDay(zone)
        val startOfTriggerDay = trigger.toLocalDate().atStartOfDay(zone)
        val dayDiff = Duration.between(startOfToday, startOfTriggerDay).toDays()

        val diff = Duration.between(now, trigger)
        val hours = diff.toHours()
        val minutes = diff.minusHours(hours).toMinutes()

        val remainText = when {
            hours == 0L && minutes == 0L -> "Very soon"
            hours == 0L -> "In $minutes min"
            else -> "In $hours hr $minutes min"
        }

        val datePart = when {
            dayDiff == 0L -> ""
            dayDiff == 1L && diff.toHours() < 24 -> ""
            dayDiff == 1L -> "Tomorrow"
            else -> "In $dayDiff days"
        }

        val text = datePart.ifEmpty { remainText }

        return "$text\nuntil the alarm"
    }

    fun format(
        triggerAtUtcMillis: Long,
        now: ZonedDateTime,
        locale: Locale = Locale.US
    ): String {
        return formatKor(triggerAtUtcMillis, now, locale)
    }
}
