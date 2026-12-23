package lab.p4c.nextup.feature.goal.ui

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.domain.goal.DEFAULT_GOAL_REMINDER_TIME
import lab.p4c.nextup.feature.goal.data.GoalReminderSettingsStore
import lab.p4c.nextup.feature.goal.infra.GoalReminderScheduler

@HiltViewModel
class GoalReminderSettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: GoalReminderSettingsStore,
) : ViewModel() {
    var reminderTime by mutableStateOf(DEFAULT_GOAL_REMINDER_TIME)
        private set
    var isLoading by mutableStateOf(true)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            try {
                reminderTime = withContext(Dispatchers.IO) { store.getTime() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not read the goal reminder time", e)
                errorMessage = "저장된 알림 시간을 불러오지 못했어요."
            } finally {
                isLoading = false
            }
        }
    }

    fun clearError() {
        errorMessage = null
    }

    fun saveTime(time: LocalTime, onSaved: (scheduled: Boolean) -> Unit) {
        if (isLoading || isSaving) return
        isSaving = true
        errorMessage = null
        viewModelScope.launch {
            try {
                val scheduled = withContext(Dispatchers.IO) {
                    // Keep the write and replacement together even if the settings screen closes.
                    store.setTime(time)
                    try {
                        GoalReminderScheduler.scheduleNext(context)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Could not replace the goal reminder alarm", e)
                        null
                    }
                }
                reminderTime = time
                if (scheduled == null) {
                    errorMessage = "시간은 저장했지만 알림 예약을 갱신하지 못했어요."
                } else {
                    onSaved(scheduled)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not save the goal reminder time", e)
                errorMessage = "알림 시간을 저장하지 못했어요. 기기 저장 공간을 확인해 주세요."
            } finally {
                isSaving = false
            }
        }
    }

    private companion object {
        const val TAG = "GoalReminderSettings"
    }
}
