package lab.p4c.nextup.feature.settings.ui.experiment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lab.p4c.nextup.core.domain.experiment.model.ExperimentInfo
import lab.p4c.nextup.core.domain.experiment.port.ExperimentInfoRepository

data class ExperimentInfoUiState(
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class ExperimentInfoViewModel @Inject constructor(
    private val repo: ExperimentInfoRepository,
) : ViewModel() {

    private val _info = MutableStateFlow<ExperimentInfo?>(null)
    val info: StateFlow<ExperimentInfo?> = _info

    private val _uiState = MutableStateFlow(ExperimentInfoUiState())
    val uiState: StateFlow<ExperimentInfoUiState> = _uiState

    init {
        viewModelScope.launch {
            _info.value = repo.get()
        }
    }

    fun save(name: String, age: String, gender: String) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "저장에 실패했어요.") }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
