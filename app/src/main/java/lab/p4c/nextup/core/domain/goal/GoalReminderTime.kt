package lab.p4c.nextup.core.domain.goal

import java.time.LocalTime
import java.time.ZonedDateTime

val DEFAULT_GOAL_REMINDER_TIME: LocalTime = LocalTime.of(18, 0)

/** Returns the next occurrence of the selected local time in the device's time zone. */
fun nextGoalReminderAt(
    now: ZonedDateTime,
    reminderTime: LocalTime = DEFAULT_GOAL_REMINDER_TIME,
): ZonedDateTime {
    val today = now.toLocalDate().atTime(reminderTime).atZone(now.zone)
    return if (today.isAfter(now)) today
    else now.toLocalDate().plusDays(1).atTime(reminderTime).atZone(now.zone)
}
