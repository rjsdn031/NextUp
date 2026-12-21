package lab.p4c.nextup.feature.privacy.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lab.p4c.nextup.feature.privacy.data.PrivacyConsentManager

@HiltViewModel
class PrivacyConsentViewModel @Inject constructor(
    private val manager: PrivacyConsentManager,
) : ViewModel() {
    val consent = manager.consent
    var isSaving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun setConsent(granted: Boolean, onSaved: () -> Unit = {}) {
        if (isSaving) return
        isSaving = true
        errorMessage = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { manager.setConsent(granted) }
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                errorMessage = "동의 설정을 저장하지 못했습니다. 기기의 저장 공간을 확인한 후 다시 변경해 주세요."
            } catch (e: Exception) {
                errorMessage = "수집 설정을 적용하지 못했습니다. 문제가 계속되면 개인정보처리방침의 문의처로 알려 주세요."
            } finally {
                isSaving = false
            }
        }
    }
}
