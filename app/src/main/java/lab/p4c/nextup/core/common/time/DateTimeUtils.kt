package lab.p4c.nextup.core.common.time

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d (EEE) h:mm a", Locale.US)
private val timeOfDayFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

fun formatDateTime(zdt: ZonedDateTime): String {
    return zdt.format(dateTimeFormatter)
}

fun formatTimeOfDay(hour: Int, minute: Int): String {
    return LocalTime.of(hour, minute).format(timeOfDayFormatter)
}

fun dayOfWeekToKor(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Mon"
    DayOfWeek.TUESDAY -> "Tue"
    DayOfWeek.WEDNESDAY -> "Wed"
    DayOfWeek.THURSDAY -> "Thu"
    DayOfWeek.FRIDAY -> "Fri"
    DayOfWeek.SATURDAY -> "Sat"
    DayOfWeek.SUNDAY -> "Sun"
}

fun daysToKorLine(days: Collection<DayOfWeek>): String =
    days.joinToString(" ") { dayOfWeekToKor(it) }
