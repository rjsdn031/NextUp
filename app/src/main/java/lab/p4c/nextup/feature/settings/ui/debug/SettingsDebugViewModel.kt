package lab.p4c.nextup.feature.settings.ui.debug

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import lab.p4c.nextup.core.domain.survey.usecase.DebugClearTodaySurvey
import lab.p4c.nextup.core.domain.survey.usecase.DebugScheduleSurveyReminder
import lab.p4c.nextup.feature.settings.infra.DebugDataExporter
import lab.p4c.nextup.feature.telemetry.infra.persist.TelemetryDailyEnqueueScheduler
import lab.p4c.nextup.feature.uploader.infra.scheduler.UploadAlarmScheduler
import lab.p4c.nextup.feature.usage.infra.persist.UsageDailyPersistScheduler

@HiltViewModel
class SettingsDebugViewModel @Inject constructor(
    private val debugScheduleSurveyReminder: DebugScheduleSurveyReminder,
    private val debugClearTodaySurvey: DebugClearTodaySurvey,
    private val debugDataExporter: DebugDataExporter,
) : ViewModel() {

    private val _events = MutableSharedFlow<SettingsDebugUiEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting = _isExporting.asStateFlow()

    fun clearTodaySurvey() = viewModelScope.launch {
        val zone = ZoneId.systemDefault()
        val clearedDateKey = debugClearTodaySurvey(zone)

        _events.tryEmit(
            SettingsDebugUiEvent.Toast("Cleared today's survey data: $clearedDateKey")
        )
    }

    fun scheduleSurveyReminderInTenSec() = viewModelScope.launch {
        val zone = ZoneId.systemDefault()

        val scheduledAt = debugScheduleSurveyReminder.scheduleForceInSeconds(
            offsetSeconds = 10,
            zone = zone,
        )

        _events.tryEmit(
            SettingsDebugUiEvent.Toast("Test notification scheduled: $scheduledAt")
        )
    }

    fun triggerUploaderInSeconds(context: Context, seconds: Long) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            _events.tryEmit(SettingsDebugUiEvent.Toast("Supported only on Android 12+"))
            return
        }

        UploadAlarmScheduler.scheduleInSecondsForDebug(context, seconds)
        _events.tryEmit(SettingsDebugUiEvent.Toast("Upload test trigger scheduled in $seconds seconds"))
    }

    fun triggerUsageUploadInSeconds(context: Context, seconds: Long) {
        UsageDailyPersistScheduler.scheduleInSecondsForDebug(context, seconds)
        _events.tryEmit(SettingsDebugUiEvent.Toast("Usage collection and upload scheduled in $seconds seconds"))
    }

    fun triggerTelemetryUploadInSeconds(context: Context, seconds: Long) {
        TelemetryDailyEnqueueScheduler.scheduleInSecondsForDebug(context, seconds)
        _events.tryEmit(SettingsDebugUiEvent.Toast("Telemetry upload scheduled in $seconds seconds"))
    }

    fun exportDebugData() = viewModelScope.launch {
        if (_isExporting.value) return@launch

        _isExporting.value = true
        try {
            val export = debugDataExporter.createExport()
            _events.emit(
                SettingsDebugUiEvent.ShareFile(
                    uri = export.uri,
                    fileName = export.fileName,
                )
            )
            _events.emit(
                SettingsDebugUiEvent.Toast(
                    "Debug export created: ${export.fileName} (${export.sizeBytes / 1024}KB)"
                )
            )
        } catch (t: Throwable) {
            _events.emit(
                SettingsDebugUiEvent.Toast(
                    "Debug export failed: ${t.message ?: t::class.java.simpleName}"
                )
            )
        } finally {
            _isExporting.value = false
        }
    }
}
