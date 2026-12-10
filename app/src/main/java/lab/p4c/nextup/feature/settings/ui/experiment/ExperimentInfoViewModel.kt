package lab.p4c.nextup.feature.settings.ui.experiment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import lab.p4c.nextup.core.domain.auth.usecase.EnsureAnonymousSignedIn
import lab.p4c.nextup.core.domain.experiment.model.ExperimentInfo
import lab.p4c.nextup.core.domain.experiment.port.ExperimentInfoRepository
import lab.p4c.nextup.core.domain.experiment.usecase.UpsertExperimentInfoRemote
import lab.p4c.nextup.core.domain.telemetry.port.UserIdProvider

data class ExperimentInfoUiState(
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val syncErrorMessage: String? = null,
)

@HiltViewModel
class ExperimentInfoViewModel @Inject constructor(
    private val repo: ExperimentInfoRepository,
    private val ensureAnonymousSignedIn: EnsureAnonymousSignedIn,
    private val upsertExperimentInfoRemote: UpsertExperimentInfoRemote,
    private val userIdProvider: UserIdProvider
) : ViewModel() {

    private val _info = MutableStateFlow<ExperimentInfo?>(null)
    val info: StateFlow<ExperimentInfo?> = _info

    private val _uiState = MutableStateFlow(ExperimentInfoUiState())
    val uiState: StateFlow<ExperimentInfoUiState> = _uiState

    private val _userId = MutableStateFlow<String?>(null)
    val userId: StateFlow<String?> = _userId

    private var syncJob: Job? = null

    init {
        viewModelScope.launch {
            _info.value = repo.get()
            _userId.value = userIdProvider.getUserId()
        }
    }

    fun save(name: String, age: String, gender: String) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, syncErrorMessage = null) }

        viewModelScope.launch {
            try {
                val trimmedName = name.trim()
                require(trimmedName.isNotEmpty())
                
                val parsedAge = age.toIntOrNull()
                require(parsedAge != null)
                
                require(gender.isNotBlank())

                val info = ExperimentInfo(trimmedName, parsedAge, gender)

                repo.save(info)
                _info.value = info
                syncToRemote(info)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "저장에 실패했어요.") }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun syncToRemote(info: ExperimentInfo) {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            try {
                val synced = withTimeoutOrNull(10_000L) {
                    val uid = ensureAnonymousSignedIn()
                    _userId.value = uid
                    upsertExperimentInfoRemote(uid, info)
                    true
                } ?: false
                if (!synced) showSyncError()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showSyncError()
            }
        }
    }

    private fun showSyncError() {
        _uiState.update {
            it.copy(syncErrorMessage = "기기에 저장했습니다. 서버 전송에 실패했습니다.")
        }
    }
}
