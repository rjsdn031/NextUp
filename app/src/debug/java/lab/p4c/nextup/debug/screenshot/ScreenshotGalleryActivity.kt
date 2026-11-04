package lab.p4c.nextup.debug.screenshot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lab.p4c.nextup.app.ui.theme.NextUpTheme
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.core.domain.alarm.policy.NoopHolidayProvider
import lab.p4c.nextup.core.domain.alarm.service.NextTriggerCalculator
import lab.p4c.nextup.feature.alarm.ui.edit.EditAlarmActions
import lab.p4c.nextup.feature.alarm.ui.edit.EditAlarmContent
import lab.p4c.nextup.feature.alarm.ui.edit.EditAlarmUiState
import lab.p4c.nextup.feature.alarm.ui.list.AlarmListContent
import lab.p4c.nextup.feature.alarm.ui.ringing.RingingScreen
import lab.p4c.nextup.feature.alarm.ui.util.NextTriggerFormatter
import lab.p4c.nextup.feature.overlay.ui.BlockingOverlayView
import lab.p4c.nextup.feature.overlay.ui.UnlockPhase
import lab.p4c.nextup.feature.survey.ui.SurveyActions
import lab.p4c.nextup.feature.survey.ui.SurveyContent
import lab.p4c.nextup.feature.survey.ui.SurveyFormState
import lab.p4c.nextup.feature.survey.ui.SurveyStep
import lab.p4c.nextup.feature.survey.ui.validate
import java.time.DayOfWeek
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/** Render-only entry point: no Hilt ViewModels, repositories, players or speech services. */
class ScreenshotGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NextUpTheme {
                ScreenshotGallery(
                    initialScreen = intent.getStringExtra("screen"),
                    initialSurveyStep = intent.getStringExtra("survey_step"),
                )
            }
        }
    }
}

private enum class ScreenshotScene(val id: String, val label: String, val statusBarTime: String) {
    Main("main", "1. 메인 화면", "2035"),
    Ringing("ringing", "2. 알람 울리는 화면 (무음)", "0730"),
    Edit("edit", "3. 알람 수정 화면", "2035"),
    Blocked("blocked", "4. 차단 화면", "0732"),
    Listening("listening", "5. 음성 해제 중 (부분 인식 고정)", "0732"),
    Unlocked("unlocked", "6. 차단 해제 완료 (Continue)", "0732"),
    Survey("survey", "7. 설문 화면", "2102"),
    BlockTargets("block-targets", "8. 차단 앱 선택 화면", "2035"),
}

private val sampleMainTime = LocalDateTime.of(2026, 10, 21, 20, 35)
private val sampleRingingTime = sampleMainTime.withHour(7).withMinute(30)
private val sampleMainNow = sampleMainTime.atZone(ZoneId.of("Asia/Seoul"))
private val sampleNextTrigger = NextTriggerCalculator(
    Clock.fixed(sampleMainNow.toInstant(), sampleMainNow.zone),
    NoopHolidayProvider(),
)
private const val sampleGoal = "I will finish reading one chapter of my book today."
private const val partialGoal = "I will finish reading one chapter"
private val sampleAlarm = Alarm(
    id = 1,
    hour = 7,
    minute = 30,
    days = DayOfWeek.values().toSet(),
    name = "Wake up",
    notificationBody = "Time to wake up",
    volume = 0.7,
)

private fun sampleNextAlarmText(alarm: Alarm = sampleAlarm, main: Boolean = false): String =
    NextTriggerFormatter.formatKor(
        sampleNextTrigger.computeUtcMillis(alarm, sampleMainNow),
        sampleMainNow,
        main = main,
    )

@Composable
private fun ScreenshotGallery(initialScreen: String?, initialSurveyStep: String?) {
    var screenId by rememberSaveable {
        mutableStateOf(ScreenshotScene.entries.firstOrNull { it.id == initialScreen }?.id)
    }
    var surveyStepName by rememberSaveable {
        mutableStateOf(SurveyStep.entries.firstOrNull { it.name == initialSurveyStep }?.name ?: SurveyStep.SleepTime.name)
    }
    val scene = ScreenshotScene.entries.firstOrNull { it.id == screenId }
    val showMenu = { screenId = null }

    ScreenshotStatusBarClock(scene?.statusBarTime)

    // Re-entering a scene resets sample edits and speech state for repeatable captures.
    key(scene, surveyStepName) {
        when (scene) {
            null -> ScreenshotMenu(
                onSelect = { screenId = it.id },
                onSurveyStep = {
                    surveyStepName = it.name
                    screenId = ScreenshotScene.Survey.id
                },
            )
            ScreenshotScene.Main -> AlarmListContent(
                alarms = listOf(sampleAlarm),
                now = sampleMainNow,
                nextAlarmMessage = sampleNextAlarmText(main = true),
                surveyEnabled = true,
                onSettings = showMenu,
                onSurvey = { screenId = ScreenshotScene.Survey.id },
                onAdd = { screenId = ScreenshotScene.Edit.id },
                onEdit = { screenId = ScreenshotScene.Edit.id },
                onToggle = { _, _ -> },
                onFixedToggle = {},
            )
            ScreenshotScene.Ringing -> RingingScreen(
                title = sampleAlarm.name,
                body = sampleAlarm.notificationBody,
                showSnooze = true,
                snoozeMinutes = 5,
                onDismiss = { screenId = ScreenshotScene.Blocked.id },
                onSnooze = showMenu,
                fixedTime = sampleRingingTime,
            )
            ScreenshotScene.Edit -> SampleEditAlarm(onBack = showMenu)
            ScreenshotScene.BlockTargets -> SampleBlockTargets(onBack = showMenu)
            ScreenshotScene.Blocked, ScreenshotScene.Listening, ScreenshotScene.Unlocked -> {
                SampleBlockingOverlay(
                    scene = scene,
                    onListening = { screenId = ScreenshotScene.Listening.id },
                    onUnlocked = { screenId = ScreenshotScene.Unlocked.id },
                    onConfirm = showMenu,
                )
            }
            ScreenshotScene.Survey -> SampleSurvey(
                initialStep = SurveyStep.valueOf(surveyStepName),
                onComplete = showMenu,
            )
        }
    }

    // Re-register after each scene's own handler, including when entered from the menu.
    key(scene) {
        BackHandler(enabled = scene != null, onBack = showMenu)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenshotMenu(
    onSelect: (ScreenshotScene) -> Unit,
    onSurveyStep: (SurveyStep) -> Unit,
) {
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("Screenshot Gallery") }) }) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "촬영할 화면을 선택하세요. 뒤로 가기로 이 메뉴에 돌아옵니다.\n" +
                        "샘플 화면만 표시하며 알람·음성 인식·접근성 권한이 필요하지 않습니다.\n" +
                        "차단 화면: 마이크 → 인식 중(고정) → 정지 → Continue.\n" +
                        "촬영용 상태바: 알람 7:30 / 차단 7:32 / 메인 8:35 PM / 설문 9:02 PM.\n" +
                        "각 화면에서 에뮬레이터의 스크린샷 버튼을 사용하세요.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            ScreenshotScene.entries.forEach { scene ->
                item(key = scene.id) {
                    Button(onClick = { onSelect(scene) }, modifier = Modifier.fillMaxWidth()) {
                        Text(scene.label)
                    }
                }
            }
            item { Text("설문 문항별 바로가기", style = MaterialTheme.typography.titleMedium) }
            SurveyStep.entries.forEach { step ->
                item(key = step.name) {
                    Button(onClick = { onSurveyStep(step) }, modifier = Modifier.fillMaxWidth()) {
                        Text(step.name)
                    }
                }
            }
        }
    }
}

@Composable
private fun SampleBlockingOverlay(
    scene: ScreenshotScene,
    onListening: () -> Unit,
    onUnlocked: () -> Unit,
    onConfirm: () -> Unit,
) {
    BlockingOverlayView(
        title = "To keep using YouTube,\nread the sentence below aloud",
        onDismiss = onConfirm,
        onStartListening = onListening,
        onStopListening = onUnlocked,
        onConfirm = onConfirm,
        onBind = { setTarget, setPhase, setPartial, setErrno ->
            setTarget(sampleGoal)
            setErrno(null)
            when (scene) {
                ScreenshotScene.Listening -> {
                    setPartial(partialGoal, 0.6f)
                    setPhase(UnlockPhase.Listening)
                }
                ScreenshotScene.Unlocked -> {
                    setPartial(sampleGoal, 1f)
                    setPhase(UnlockPhase.Matched)
                }
                else -> {
                    setPartial("", 0f)
                    setPhase(UnlockPhase.Idle)
                }
            }
        },
    )
}

@Composable
private fun SampleEditAlarm(onBack: () -> Unit) {
    var ui by remember {
        mutableStateOf(
            EditAlarmUiState(
                id = sampleAlarm.id,
                loaded = true,
                hour = sampleAlarm.hour,
                minute = sampleAlarm.minute,
                label = sampleAlarm.name,
                repeatDays = (1..7).toList(),
                volume = sampleAlarm.volume.toFloat(),
                nextTriggerText = sampleNextAlarmText(),
            )
        )
    }
    EditAlarmContent(
        ui = ui,
        actions = EditAlarmActions(
            onBack = onBack,
            onSave = { onBack() },
            onDelete = onBack,
            onTimeChange = { h, m ->
                ui = ui.copy(
                    hour = h,
                    minute = m,
                    nextTriggerText = sampleNextAlarmText(sampleAlarm.copy(hour = h, minute = m)),
                )
            },
            onDaysChange = { ui = ui.copy(repeatDays = it) },
            onSkipHolidaysChange = { ui = ui.copy(skipHolidays = it); true },
            onSoundEnabledChange = { it },
            onSoundPicker = {},
            onVolumeChange = { ui = ui.copy(volume = it.coerceIn(0.2f, 1f)); it >= 0.2f },
            onVibrationChange = { it },
            onSnoozeEnabledChange = { false },
            onSnoozePicker = {},
        )
    )
}

@Composable
private fun SampleSurvey(initialStep: SurveyStep, onComplete: () -> Unit) {
    var step by remember { mutableStateOf(initialStep) }
    var form by remember {
        mutableStateOf(
            SurveyFormState(
                missedYesterdayReason = "I forgot to complete the survey yesterday.",
                sleepStartTime = "23:00",
                sleepEndTime = "07:30",
                sleepQualityScore = 3,
                productivityScore = 3,
                goalAchievement = 3,
                nextGoal = sampleGoal,
            )
        )
    }
    // Include optional questions so all existing survey UIs can be photographed.
    val steps = SurveyStep.entries
    val index = steps.indexOf(step)
    SurveyContent(
        step = step,
        form = form,
        needsMissedReason = true,
        showPrev = index > 0,
        primaryText = if (index == steps.lastIndex) "Submit" else "Next",
        primaryEnabled = form.validate(needsMissedReason = true, needsNextGoal = true).isEmpty(),
        onPrev = { if (index > 0) step = steps[index - 1] },
        onPrimary = {
            if (index == steps.lastIndex) onComplete() else step = steps[index + 1]
        },
        actions = SurveyActions(
            onMissedYesterdayReason = { form = form.copy(missedYesterdayReason = it) },
            onSleepStartTime = { form = form.copy(sleepStartTime = it) },
            onSleepEndTime = { form = form.copy(sleepEndTime = it) },
            onSleepQualityScore = { form = form.copy(sleepQualityScore = it) },
            onProductivityScore = { form = form.copy(productivityScore = it) },
            onGoalAchievement = { form = form.copy(goalAchievement = it) },
            onNextGoal = { form = form.copy(nextGoal = it) },
        ),
    )
}
