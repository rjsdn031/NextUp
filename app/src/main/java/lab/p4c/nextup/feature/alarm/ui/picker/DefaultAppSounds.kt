package lab.p4c.nextup.feature.alarm.ui.picker

import lab.p4c.nextup.core.domain.alarm.model.AlarmSound

data class LocalSoundItem(
    val title: String,
    val sound: AlarmSound
)

// 앱에 넣어둔 raw 리소스 기반 Sound 목록 Todo: 내장 sound 재확인 필요
val defaultAppSounds = listOf(
    LocalSoundItem("Default alarm", AlarmSound.Asset("test_sound")),
//    LocalSoundItem("Soft chime", AlarmSound.Asset("soft_chime")),
//    LocalSoundItem("Bright alarm", AlarmSound.Asset("happy_alarm")),
)
