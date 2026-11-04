package lab.p4c.nextup.feature.survey.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import lab.p4c.nextup.feature.survey.ui.components.QuestionCard
import lab.p4c.nextup.feature.survey.ui.components.QuestionCardText
import lab.p4c.nextup.feature.survey.ui.components.QuestionCardTimeRange
import lab.p4c.nextup.feature.survey.ui.components.SurveyNavBar

data class SurveyActions(
    val onMissedYesterdayReason: (String) -> Unit,
    val onSleepStartTime: (String) -> Unit,
    val onSleepEndTime: (String) -> Unit,
    val onSleepQualityScore: (Int) -> Unit,
    val onProductivityScore: (Int) -> Unit,
    val onGoalAchievement: (Int) -> Unit,
    val onNextGoal: (String) -> Unit,
)

/**
 * Renders the content corresponding to the current [SurveyStep].
 *
 * - Exhaustive `when` branching ensures compile-time safety
 *   when steps are added or modified.
 * - This composable is responsible only for UI rendering.
 * - All state mutations are delegated to [SurveyScreenViewModel].
 *
 * Note:
 * The actual survey flow is defined by [SurveyScreenViewModel].
 * Optional steps (e.g., `MissedReason`, `NextGoal`) may or may not appear
 * depending on runtime conditions such as experiment activation
 * and whether yesterday's survey was missing.
 *
 * @param step Current survey step determined by the ViewModel.
 * @param needsMissedReason Whether the "missed yesterday reason" step is required.
 * @param form Current survey form state.
 * @param vm ViewModel providing update callbacks.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun SurveyScreen(
    vm: SurveyScreenViewModel = hiltViewModel(),
    onComplete: () -> Unit,
    onError: (List<SurveyValidationError>) -> Unit = {}
) {
    SurveyContent(
        step = vm.step,
        form = vm.form,
        needsMissedReason = vm.needsMissedReason,
        showPrev = !vm.isFirstStep(),
        primaryText = vm.primaryText(),
        primaryEnabled = vm.primaryEnabled(),
        onPrev = vm::goPrev,
        onPrimary = { vm.onPrimary(onComplete, onError) },
        actions = SurveyActions(
            onMissedYesterdayReason = vm::onMissedYesterdayReason,
            onSleepStartTime = vm::onSleepStartTime,
            onSleepEndTime = vm::onSleepEndTime,
            onSleepQualityScore = vm::onSleepQualityScore,
            onProductivityScore = vm::onProductivityScore,
            onGoalAchievement = vm::onGoalAchievement,
            onNextGoal = vm::onNextGoal,
        )
    )
}

/** Shared rendering for the real survey and the offline screenshot gallery. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun SurveyContent(
    step: SurveyStep,
    form: SurveyFormState,
    needsMissedReason: Boolean,
    showPrev: Boolean,
    primaryText: String,
    primaryEnabled: Boolean,
    onPrev: () -> Unit,
    onPrimary: () -> Unit,
    actions: SurveyActions,
) {
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography

    val focusManager = LocalFocusManager.current

    var prevStep by remember { mutableStateOf(step) }
    val forward = step.ordinal > prevStep.ordinal
    LaunchedEffect(step) { prevStep = step }

    val scrollState = rememberScrollState()
    LaunchedEffect(step) { scrollState.scrollTo(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Daily Survey", style = t.titleLarge) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = c.background,
                    titleContentColor = c.onBackground
                )
            )
        },
        bottomBar = {
            SurveyNavBar(
                showPrev = showPrev,
                onPrev = {
                    focusManager.clearFocus()
                    onPrev()
                },
                primaryText = primaryText,
                primaryEnabled = primaryEnabled,
                onPrimary = {
                    focusManager.clearFocus()
                    onPrimary()
                },
                modifier = Modifier.imePadding()
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val direction = if (forward) 1 else -1
                slideInHorizontally { it * direction } + fadeIn() togetherWith
                        slideOutHorizontally { -it * direction } + fadeOut()
            },
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 24.dp)
        ) { s ->
            SurveyStepContent(
                step = s,
                needsMissedReason = needsMissedReason,
                form = form,
                actions = actions
            )
        }
    }
}

/**
 * Renders the content corresponding to the current [SurveyStep].
 *
 * - Exhaustive `when` branching ensures compile-time safety
 *   when steps are added or modified.
 * - This composable is responsible only for UI rendering.
 * - All state mutations are delegated to [SurveyScreenViewModel].
 *
 * Note:
 * The actual survey flow is defined by [SurveyScreenViewModel].
 * Optional steps (e.g., `MissedReason`, `NextGoal`) may or may not appear
 * depending on runtime conditions such as experiment activation
 * and whether yesterday's survey was missing.
 *
 * @param step Current survey step determined by the ViewModel.
 * @param needsMissedReason Whether the "missed yesterday reason" step is required.
 * @param form Current survey form state.
 * @param actions Callbacks for changes to the form.
 */
@Composable
private fun SurveyStepContent(
    step: SurveyStep,
    needsMissedReason: Boolean,
    form: SurveyFormState,
    actions: SurveyActions,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when (step) {
            SurveyStep.MissedReason -> {
                if (needsMissedReason) {
                    QuestionCardText(
                        question = "Why were you unable to complete yesterday's survey?",
                        text = form.missedYesterdayReason,
                        placeholder = "Please enter at least 10 characters",
                        enabled = true,
                        onChange = actions.onMissedYesterdayReason
                    )
                }
            }

            SurveyStep.SleepTime -> {
                QuestionCardTimeRange(
                    question = "Enter when you fell asleep yesterday and woke up today.",
                    startTime = form.sleepStartTime,
                    endTime = form.sleepEndTime,
                    enabled = true,
                    onStartChange = actions.onSleepStartTime,
                    onEndChange = actions.onSleepEndTime
                )
            }

            SurveyStep.SleepQuality -> {
                QuestionCard(
                    question = "How was your sleep quality last night?",
                    options = listOf("Very poor", "Poor", "Average", "Good", "Very good"),
                    selected = form.sleepQualityScore,
                    onSelect = actions.onSleepQualityScore,
                    enabled = true
                )
            }

            SurveyStep.ProductivityScore -> {
                QuestionCard(
                    question = "Do you think you had a productive day today?",
                    options = listOf("Strongly disagree", "Disagree", "Neutral", "Agree", "Strongly agree"),
                    selected = form.productivityScore,
                    onSelect = actions.onProductivityScore,
                    enabled = true
                )
            }

//            SurveyStep.ProductivityReason -> {
//                QuestionCardText(
//                    question = "Please explain why you think so.",
//                    text = form.productivityReason,
//                    placeholder = "Please enter at least 10 characters",
//                    enabled = true,
//                    onChange = vm::onReason
//                )
//            }

            SurveyStep.GoalAchievement -> {
                QuestionCard(
                    question = "Did you achieve the goal you wanted to accomplish today?",
                    options = listOf("Strongly disagree", "Disagree", "Neutral", "Agree", "Strongly agree"),
                    selected = form.goalAchievement,
                    onSelect = actions.onGoalAchievement,
                    enabled = true
                )
            }

            SurveyStep.NextGoal -> {
                QuestionCardText(
                    question = "What goal do you want to accomplish tomorrow?",
                    text = form.nextGoal,
                    placeholder = "Write a brief answer",
                    enabled = true,
                    onChange = actions.onNextGoal
                )
            }
        }
    }
}
