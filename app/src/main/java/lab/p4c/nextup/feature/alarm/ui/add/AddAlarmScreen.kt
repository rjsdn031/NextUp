package lab.p4c.nextup.feature.alarm.ui.add

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import lab.p4c.nextup.R
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleOutlinedButton
import lab.p4c.nextup.app.ui.util.navigateFrom
import lab.p4c.nextup.app.ui.util.canNavigateFrom
import lab.p4c.nextup.app.ui.util.popBackStackFrom
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern
import lab.p4c.nextup.feature.alarm.ui.components.AlarmNameField
import lab.p4c.nextup.feature.alarm.ui.components.AlarmOptionRow
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTimePicker
import lab.p4c.nextup.feature.alarm.ui.components.AlarmVolumeRow
import lab.p4c.nextup.feature.alarm.ui.components.AlarmVibrationOptionRow
import lab.p4c.nextup.feature.alarm.ui.components.DaySelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAlarmScreen(
    navController: NavController,
    vm: AddAlarmViewModel = hiltViewModel()
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val savedState = remember(navController, lifecycle) {
        navController.currentBackStackEntry?.savedStateHandle
    }

    val vibrationFlow = savedState?.getStateFlow<String?>("selectedVibrationPattern", null)
    val pickedVibration by vibrationFlow?.collectAsState() ?: remember { mutableStateOf(null) }
    LaunchedEffect(pickedVibration) {
        pickedVibration?.let {
            vm.selectVibrationPattern(AlarmVibrationPattern.fromKey(it))
            savedState?.set<String?>("selectedVibrationPattern", null)
        }
    }

    val typeFlow = savedState?.getStateFlow<String?>("selectedSoundType", null)
    val valueFlow = savedState?.getStateFlow<String?>("selectedSoundValue", null)
    val titleFlow = savedState?.getStateFlow<String?>("selectedSoundTitle", null)

    val pickedType by typeFlow?.collectAsState() ?: remember { mutableStateOf(null) }
    val pickedValue by valueFlow?.collectAsState() ?: remember { mutableStateOf(null) }
    val pickedTitle by titleFlow?.collectAsState() ?: remember { mutableStateOf(null) }

    LaunchedEffect(pickedType, pickedValue) {
        val type = pickedType
        val value = pickedValue
        val title = pickedTitle ?: ""

        if (type != null && value != null) {
            val sound = when (type) {
                "asset" -> AlarmSound.Asset(value)
                "system" -> AlarmSound.System(value)
                "custom" -> AlarmSound.Custom(value)
                else -> return@LaunchedEffect
            }
            vm.selectSound(title, sound)

            savedState?.remove<String>("selectedSoundType")
            savedState?.remove<String>("selectedSoundValue")
            savedState?.remove<String>("selectedSoundTitle")
        }
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var labelField by rememberSaveable(ui.label, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(ui.label))
    }

    val snoozeEnabledFlow = savedState?.getStateFlow<Boolean?>("selectedSnoozeEnabled", null)
    val snoozeIntervalFlow = savedState?.getStateFlow<Int?>("selectedSnoozeInterval", null)
    val snoozeMaxCountFlow = savedState?.getStateFlow<Int?>("selectedSnoozeMaxCount", null)

    val pickedSnoozeEnabled by snoozeEnabledFlow?.collectAsState()
        ?: remember { mutableStateOf(null) }
    val pickedSnoozeInterval by snoozeIntervalFlow?.collectAsState() ?: remember {
        mutableStateOf(
            null
        )
    }
    val pickedSnoozeMaxCount by snoozeMaxCountFlow?.collectAsState() ?: remember {
        mutableStateOf(
            null
        )
    }

    LaunchedEffect(pickedSnoozeEnabled, pickedSnoozeInterval, pickedSnoozeMaxCount) {
        val enabled = pickedSnoozeEnabled
        val interval = pickedSnoozeInterval
        val maxCount = pickedSnoozeMaxCount

        if (enabled != null) {
            vm.toggleSnoozeEnabled(enabled)
            savedState?.remove<Boolean>("selectedSnoozeEnabled")
        }

        if (interval != null && maxCount != null) {
            vm.selectSnooze(interval, maxCount)
            savedState?.remove<Int>("selectedSnoozeInterval")
            savedState?.remove<Int>("selectedSnoozeMaxCount")
        }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is AddAlarmEvent.Saved -> navController.popBackStackFrom(lifecycle)
                is AddAlarmEvent.SaveFailed -> Toast.makeText(
                    context,
                    R.string.alarm_setup_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { focusManager.clearFocus() },
        containerColor = c.background,
        contentColor = c.onBackground,
        bottomBar = {
            Surface(
                color = c.background,
                contentColor = c.onBackground,
                tonalElevation = 0.dp,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThrottleOutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { navController.popBackStackFrom(lifecycle) }
                    ) { Text("취소") }

                    ThrottleButton(
                        modifier = Modifier.weight(1f),
                        enabled = ui.canSave && !ui.isBusy,
                        onClick = {
                            vm.updateLabel(labelField.text)
                            vm.save()
                        }
                    ) { Text("저장") }
                }
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .padding(horizontal = 16.dp)
                .padding(top = 30.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AlarmTimePicker(
                hour = ui.hour,
                minute = ui.minute,
                onTimeChange = { h, m -> vm.updateTime(h, m) }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = ui.nextTriggerText ?: "다음 울림 시간이 계산됩니다.",
                        style = t.bodySmall,
                        color = c.onSurfaceVariant
                    )
                }

                item {
                    DaySelector(
                        selectedDays = ui.repeatDays,
                        onChange = vm::updateDays
                    )
                }

                // TODO: 공휴일 판별 구현 후 설정 항목 복원.

                item {
                    AlarmNameField(
                        value = labelField,
                        onValueChange = { labelField = it }
                    )
                }

                item {
                    val soundSummary = if (ui.alarmSoundEnabled) ui.ringtoneName else "사용 안 함"

                    AlarmOptionRow(
                        title = "알람음",
                        subtitle = soundSummary,
                        checked = ui.alarmSoundEnabled,
                        enabled = !ui.isBusy,
                        onCheckedChange = vm::toggleAlarmSound,
                        onClick = if (ui.alarmSoundEnabled) {
                            { navController.navigateFrom(lifecycle, "alarm/sound-picker") }
                        } else null
                    )
                }

                item {
                    AlarmVolumeRow(
                        volume = ui.volume,
                        enabled = ui.alarmSoundEnabled && !ui.isBusy,
                        onValueChange = vm::updateVolume
                    )
                }

                item {
                    AlarmVibrationOptionRow(
                        checked = ui.vibration,
                        pattern = ui.vibrationPattern,
                        enabled = !ui.isBusy,
                        onCheckedChange = vm::toggleVibration,
                        onClick = {
                            if (navController.canNavigateFrom(lifecycle)) {
                                savedState?.set("vibrationInitialPattern", ui.vibrationPattern.key)
                                navController.navigateFrom(lifecycle, "alarm/vibration-picker")
                            }
                        },
                    )
                }

                item {
                    val maxCountLabel =
                        if (ui.maxSnoozeCount == Int.MAX_VALUE) "계속 반복"
                        else "최대 ${ui.maxSnoozeCount}회"

                    val snoozeSummary =
                        if (ui.snoozeEnabled) "매 ${ui.snoozeInterval}분, $maxCountLabel" else "사용 안 함"

                    AlarmOptionRow(
                        title = "다시 울림",
                        subtitle = snoozeSummary,
                        checked = ui.snoozeEnabled,
                        enabled = !ui.isBusy,
                        onCheckedChange = vm::toggleSnoozeEnabled,
                        onClick = {
                            if (ui.snoozeEnabled) {
                                savedState?.set("snoozeInitialEnabled", true)
                                savedState?.set("snoozeInitialInterval", ui.snoozeInterval)
                                savedState?.set("snoozeInitialMaxCount", ui.maxSnoozeCount)
                                navController.navigateFrom(lifecycle, "alarm/snooze-picker")
                            }
                        }
                    )
                }
            }
        }
    }
}
