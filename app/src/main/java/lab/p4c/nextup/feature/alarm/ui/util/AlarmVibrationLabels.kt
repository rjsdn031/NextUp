package lab.p4c.nextup.feature.alarm.ui.util

import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern

internal val AlarmVibrationPattern.label: String
    get() = when (this) {
        AlarmVibrationPattern.DEFAULT -> "기본"
        AlarmVibrationPattern.SHORT -> "짧게"
        AlarmVibrationPattern.LONG -> "길게"
    }
