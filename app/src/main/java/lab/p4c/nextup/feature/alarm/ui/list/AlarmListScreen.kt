package lab.p4c.nextup.feature.alarm.ui.list

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import lab.p4c.nextup.app.ui.util.clickableThrottle
import lab.p4c.nextup.core.common.time.dayOfWeekToKor
import lab.p4c.nextup.core.common.time.formatTimeOfDay
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.feature.alarm.ui.components.AlarmAddTile
import lab.p4c.nextup.feature.alarm.ui.components.AlarmHeader
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTile
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTopBar
import lab.p4c.nextup.feature.alarm.ui.components.SurveyLinkSection
import java.time.ZonedDateTime


@Composable
fun AlarmListScreen(
    navController: NavController,
    vm: AlarmListViewModel = hiltViewModel()
) {
    val alarmsState by vm.alarms.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    val alarms: List<Alarm> = alarmsState ?: emptyList()

    val surveyEnabled by vm.surveyEnabled.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.refreshSurveyEnabled()
    }

    val nextMessage = remember(alarms, now) {
        val nextMillis = alarms.asSequence()
            .filter { it.enabled }
            .map { vm.computeNextMillis(it, now) }
            .minOrNull()
        nextMillis?.let { vm.formatNext(it) } ?: "No upcoming alarm"
    }

    AlarmListContent(
        alarms = alarms,
        now = now,
        nextAlarmMessage = nextMessage,
        surveyEnabled = surveyEnabled,
        onSettings = { navController.navigate("settings") },
        onSurvey = { navController.navigate("survey") },
        onAdd = {
            if (vm.canOpenAddAlarm()) {
                navController.navigate("add")
            } else {
                Toast.makeText(ctx, "Exact alarm permission is required to add an alarm", Toast.LENGTH_SHORT).show()
                navController.navigate("settings")
            }
        },
        onEdit = { navController.navigate("edit/${it.id}") },
        onToggle = { alarm, enabled -> vm.onToggle(alarm, enabled) },
        onFixedToggle = {
            Toast.makeText(ctx, "The required alarm cannot be turned off", Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
fun AlarmListContent(
    alarms: List<Alarm>,
    now: ZonedDateTime,
    nextAlarmMessage: String,
    surveyEnabled: Boolean,
    onSettings: () -> Unit,
    onSurvey: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onFixedToggle: () -> Unit,
) {
    val c = MaterialTheme.colorScheme

    Scaffold(
        containerColor = c.background,
        contentColor = c.onBackground,
        topBar = { AlarmTopBar(onMenuClick = onSettings) },
        bottomBar = {
            SurveyLinkSection(
                onClick = onSurvey,
                enabled = surveyEnabled
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AlarmHeader(now = now, nextAlarmMessage = nextAlarmMessage)
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (alarms.isEmpty()) {
                    item(key = "add") {
                        AlarmAddTile(onClick = onAdd)
                    }
                }

                itemsIndexed(alarms, key = { _, a -> a.id }) { _, alarm ->
                    val timeText = formatTimeOfDay(alarm.hour, alarm.minute)
                    val days = alarm.days.map { dayOfWeekToKor(it) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickableThrottle { onEdit(alarm) }
                    ) {
                        AlarmTile(
                            time = timeText,
                            days = days,
                            enabled = alarm.enabled,
                            onToggle = { checked -> onToggle(alarm, checked) },
                            fixed = (alarm.id == 1),
                            onFixedToggle = onFixedToggle
                        )
                    }
                }
            }
        }
        // TODO: Add Delete Update는 List화면에서 조작이 이뤄지지 않는다. 수정 요망
    }
}
