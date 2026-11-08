package lab.p4c.nextup.feature.goal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import lab.p4c.nextup.core.domain.overlay.usecase.UpdateActiveGoal

data class GoalUiState(
    val text: String = "",
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
) {
    val canSave: Boolean = !isBusy && text.isNotBlank()
}

@HiltViewModel
class GoalViewModel @Inject constructor(
    private val updateActiveGoal: UpdateActiveGoal,
) : ViewModel() {
    private val _ui = MutableStateFlow(GoalUiState())
    val ui = _ui.asStateFlow()

    fun updateText(text: String) {
        if (_ui.value.isBusy) return
        _ui.value = _ui.value.copy(text = text, errorMessage = null)
    }

    fun save(onSaved: () -> Unit) = viewModelScope.launch {
        val s = _ui.value
        if (!s.canSave) return@launch
        _ui.value = s.copy(isBusy = true, errorMessage = null)
        try {
            updateActiveGoal(s.text)
            _ui.value = _ui.value.copy(text = s.text.trim())
            onSaved()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _ui.value = _ui.value.copy(errorMessage = "목표를 저장하지 못했습니다. 다시 시도해주세요.")
        } finally {
            _ui.value = _ui.value.copy(isBusy = false)
        }
    }
}
