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
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import lab.p4c.nextup.app.ui.util.clickableThrottle
import lab.p4c.nextup.app.ui.util.navigateFrom
import lab.p4c.nextup.core.common.permission.ExactAlarmPermissionRequiredException
import lab.p4c.nextup.core.common.time.dayOfWeekToKor
import lab.p4c.nextup.core.common.time.formatTimeOfDay
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.feature.alarm.ui.components.AlarmFAB
import lab.p4c.nextup.feature.alarm.ui.components.AlarmHeader
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTile
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTopBar
import lab.p4c.nextup.feature.alarm.ui.components.GoalLinkSection


@Composable
fun AlarmListScreen(
    navController: NavController,
    vm: AlarmListViewModel = hiltViewModel()
) {
    val alarmsState by vm.alarms.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var exactAlarmGranted by remember { mutableStateOf(vm.hasExactAlarmPermission()) }

    fun openPermissionSettings() {
        exactAlarmGranted = false
        Toast.makeText(ctx, ExactAlarmPermissionRequiredException().message, Toast.LENGTH_LONG).show()
        navController.navigateFrom(lifecycle, "permissions")
    }

    DisposableEffect(lifecycle, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) exactAlarmGranted = vm.hasExactAlarmPermission()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            if (event.needsExactAlarmPermission) {
                openPermissionSettings()
            } else {
                Toast.makeText(ctx, event.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    val c = MaterialTheme.colorScheme

    val alarms: List<Alarm> = alarmsState ?: emptyList()

    Scaffold(
        containerColor = c.background,
        contentColor = c.onBackground,
        topBar = { AlarmTopBar(onMenuClick = { navController.navigateFrom(lifecycle, "settings") }) },
        bottomBar = {
            GoalLinkSection(
                onClick = { navController.navigateFrom(lifecycle, "goal") }
            )
        },
        floatingActionButton = {
            AlarmFAB(
                onClick = {
                    if (vm.hasExactAlarmPermission()) {
                        navController.navigateFrom(lifecycle, "add")
                    } else {
                        openPermissionSettings()
                    }
                }
            )
        },
        floatingActionButtonPosition = FabPosition.End,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val nextMessage = remember(alarms, now, exactAlarmGranted) {
                if (!exactAlarmGranted) return@remember "정확한 알람 권한을 허용해야 알람이 울립니다"
                val nextMillis =
                    alarms.asSequence()
                        .filter { it.enabled }
                        .map { vm.computeNextMillis(it, now) }
                        .minOrNull()

                nextMillis?.let { vm.formatNext(it) } ?: "설정된 다음 알람이 없습니다"
            }

            AlarmHeader(now = now, nextAlarmMessage = nextMessage)
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 32.dp,
                    end = 16.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(alarms, key = { _, a -> a.id }) { _, alarm ->
                    val timeText = formatTimeOfDay(alarm.hour, alarm.minute)
                    val days = alarm.days.map { dayOfWeekToKor(it) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickableThrottle {
                                if (vm.hasExactAlarmPermission()) {
                                    navController.navigateFrom(lifecycle, "edit/${alarm.id}")
                                } else {
                                    openPermissionSettings()
                                }
                            }
                    ) {
                        AlarmTile(
                            time = timeText,
                            days = days,
                            enabled = alarm.enabled,
                            onToggle = { checked -> vm.onToggle(alarm, checked) }
                        )
                    }
                }
            }
        }
    }
}
