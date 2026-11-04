package lab.p4c.nextup.feature.alarm.ui.edit

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleOutlinedButton
import lab.p4c.nextup.app.ui.util.ToastThrottler
import lab.p4c.nextup.app.ui.util.clickableThrottle
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.feature.alarm.ui.components.AlarmNameField
import lab.p4c.nextup.feature.alarm.ui.components.AlarmOptionRow
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTimePicker
import lab.p4c.nextup.feature.alarm.ui.components.AlarmVolumeRow
import lab.p4c.nextup.feature.alarm.ui.components.DaySelector

data class EditAlarmActions(
    val onBack: () -> Unit,
    val onSave: (String) -> Unit,
    val onDelete: () -> Unit,
    val onTimeChange: (Int, Int) -> Unit,
    val onDaysChange: (List<Int>) -> Unit,
    val onSkipHolidaysChange: (Boolean) -> Boolean,
    val onSoundEnabledChange: (Boolean) -> Boolean,
    val onSoundPicker: () -> Unit,
    val onVolumeChange: (Float) -> Boolean,
    val onVibrationChange: (Boolean) -> Boolean,
    val onSnoozeEnabledChange: (Boolean) -> Boolean,
    val onSnoozePicker: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAlarmScreen(
    alarmId: Int,
    navController: NavController,
    vm: EditAlarmViewModel = hiltViewModel()
) {
    val ui by vm.ui.collectAsState()

    LaunchedEffect(alarmId) { vm.load(alarmId) }

    val savedState = navController.currentBackStackEntry?.savedStateHandle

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

        // interval/maxCount는 세트로 왔을 때 반영
        if (interval != null && maxCount != null) {
            vm.selectSnooze(interval, maxCount)
            savedState?.remove<Int>("selectedSnoozeInterval")
            savedState?.remove<Int>("selectedSnoozeMaxCount")
        }
    }

    EditAlarmContent(
        ui = ui,
        actions = EditAlarmActions(
            onBack = { navController.popBackStack() },
            onSave = { label ->
                vm.updateLabel(label)
                vm.save { navController.popBackStack() }
            },
            onDelete = { vm.delete { navController.popBackStack() } },
            onTimeChange = { h, m -> vm.updateTime(h, m) },
            onDaysChange = { vm.updateDays(it) },
            onSkipHolidaysChange = vm::toggleSkipHolidays,
            onSoundEnabledChange = vm::toggleAlarmSound,
            onSoundPicker = { navController.navigate("alarm/sound-picker") },
            onVolumeChange = vm::updateVolume,
            onVibrationChange = vm::toggleVibration,
            onSnoozeEnabledChange = vm::toggleSnoozeEnabled,
            onSnoozePicker = {
                savedState?.set("snoozeInitialEnabled", true)
                savedState?.set("snoozeInitialInterval", ui.snoozeInterval)
                savedState?.set("snoozeInitialMaxCount", ui.maxSnoozeCount)
                navController.navigate("alarm/snooze-picker")
            }
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAlarmContent(ui: EditAlarmUiState, actions: EditAlarmActions) {
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography
    val context = LocalContext.current
    val toastThrottler = remember { ToastThrottler(minIntervalMs = 1000L) }
    val isMandatory = ui.id == 1
    var labelField by remember(ui.label) { mutableStateOf(TextFieldValue(ui.label)) }

    BackHandler(enabled = true, onBack = actions.onBack)

    Scaffold(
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
                        onClick = actions.onBack
                    ) { Text("Cancel") }

                    ThrottleButton(
                        modifier = Modifier.weight(1f),
                        enabled = ui.canSave && !ui.isBusy,
                        onClick = {
                            actions.onSave(labelField.text)
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    ) { inner ->
        if (!ui.loaded) {
            Box(
                Modifier
                    .padding(inner)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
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
                    minute = ui.minute, onTimeChange = actions.onTimeChange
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
                            text = ui.nextTriggerText ?: "Next alarm time will be calculated.",
                            style = t.bodySmall,
                            color = c.onSurfaceVariant
                        )
                    }

                    item {
                        DaySelector(
                            selectedDays = ui.repeatDays,
                            onChange = { days ->
                                if (isMandatory) {
                                    Toast.makeText(
                                        context,
                                        "The required alarm repeat days cannot be changed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    actions.onDaysChange(days)
                                }
                            }
                        )
                    }

                    if (!isMandatory) {
                        item {
                            AlarmOptionRow(
                                title = "Skip on holidays",
                                subtitle = if (ui.skipHolidays) "On" else "Off",
                                checked = ui.skipHolidays,
                                enabled = !ui.isBusy,
                                onCheckedChange = { checked ->
                                    val ok = actions.onSkipHolidaysChange(checked)
                                    if (!ok) {
                                        Toast.makeText(
                                            context,
                                            "The required alarm holiday setting cannot be changed",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                    }

                    item {
                        AlarmNameField(
                            value = labelField,
                            onValueChange = { labelField = it }
                        )
                    }


                    item {
                        val soundSummary = if (ui.alarmSoundEnabled) ui.ringtoneName else "Off"

                        AlarmOptionRow(
                            title = "Alarm sound",
                            subtitle = soundSummary,
                            checked = ui.alarmSoundEnabled,
                            onCheckedChange = { enabled ->
                                val ok = actions.onSoundEnabledChange(enabled)
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        "The required alarm sound cannot be turned off",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onClick = if (ui.alarmSoundEnabled) {
                                actions.onSoundPicker
                            } else null,
                            enabled = !ui.isBusy
                        )
                    }

                    item {
                        AlarmVolumeRow(
                            volume = ui.volume,
                            enabled = ui.alarmSoundEnabled && !ui.isBusy,
                            onValueChange = { v ->
                                val ok = actions.onVolumeChange(v)
                                if (!ok) {
                                    toastThrottler.show(
                                        context = context,
                                        message = "The required alarm volume cannot be set below 20%"
                                    )
                                }
                            }
                        )
                    }

                    item {
                        AlarmOptionRow(
                            title = "Vibration",
                            subtitle = if (ui.vibration) "On" else "Off",
                            checked = ui.vibration,
                            enabled = !ui.isBusy,
                            onCheckedChange = { enabled ->
                                val ok = actions.onVibrationChange(enabled)
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        "The required alarm vibration cannot be turned off",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }

                    item {
                        val maxCountLabel =
                            if (ui.maxSnoozeCount == Int.MAX_VALUE) "Repeat indefinitely" else "Up to ${ui.maxSnoozeCount} times"

                        val snoozeSummary =
                            if (ui.snoozeEnabled) "Every ${ui.snoozeInterval} min, $maxCountLabel" else "Off"

                        AlarmOptionRow(
                            title = "Snooze",
                            subtitle = snoozeSummary,
                            checked = ui.snoozeEnabled,
                            onCheckedChange = { enabled ->
                                val ok = actions.onSnoozeEnabledChange(enabled)
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        "The required alarm snooze cannot be turned off",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onClick = {
                                if (isMandatory) {
                                    Toast.makeText(
                                        context,
                                        "The required alarm snooze settings cannot be changed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else if (ui.snoozeEnabled) {
                                    actions.onSnoozePicker()
                                }
                            },
                            enabled = !ui.isBusy
                        )
                    }

                    if (!isMandatory) {
                        item {
                            ListItem(
                                headlineContent = {
                                    Text("Delete alarm", color = c.error)
                                },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = c.error
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickableThrottle(
                                        enabled = !ui.isBusy,
                                        onClick = actions.onDelete
                                    ),
                                colors = ListItemDefaults.colors(
                                    containerColor = c.surface
                                )
                            )
                        }
                    }

                }
            }
        }
    }
}
