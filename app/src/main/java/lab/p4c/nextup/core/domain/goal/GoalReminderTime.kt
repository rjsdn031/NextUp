package lab.p4c.nextup.core.domain.goal

import java.time.LocalTime
import java.time.ZonedDateTime

/** Returns the next 18:00 in the device's current time zone. */
fun nextGoalReminderAt(now: ZonedDateTime): ZonedDateTime {
    val today = now.toLocalDate().atTime(LocalTime.of(18, 0)).atZone(now.zone)
    return if (today.isAfter(now)) today else today.plusDays(1)
}
