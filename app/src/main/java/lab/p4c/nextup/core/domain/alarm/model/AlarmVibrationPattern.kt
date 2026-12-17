package lab.p4c.nextup.core.domain.alarm.model

enum class AlarmVibrationPattern(val key: String) {
    DEFAULT("default"),
    SHORT("short"),
    LONG("long");

    companion object {
        fun fromKey(key: String): AlarmVibrationPattern =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
