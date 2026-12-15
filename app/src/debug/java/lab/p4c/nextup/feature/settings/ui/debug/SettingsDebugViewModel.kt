package lab.p4c.nextup.feature.settings.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import lab.p4c.nextup.feature.settings.infra.DebugDataExporter

@HiltViewModel
class SettingsDebugViewModel @Inject constructor(
    private val debugDataExporter: DebugDataExporter,
) : ViewModel() {

    private val _events = MutableSharedFlow<SettingsDebugUiEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting = _isExporting.asStateFlow()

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
                    "데이터 추출 파일 생성 완료: ${export.fileName} (${export.sizeBytes / 1024}KB)"
                )
            )
        } catch (t: Throwable) {
            _events.emit(
                SettingsDebugUiEvent.Toast(
                    "데이터 추출 실패: ${t.message ?: t::class.java.simpleName}"
                )
            )
        } finally {
            _isExporting.value = false
        }
    }
}
