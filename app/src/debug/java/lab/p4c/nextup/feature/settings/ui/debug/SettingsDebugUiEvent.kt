package lab.p4c.nextup.feature.settings.ui.debug

import android.net.Uri

sealed interface SettingsDebugUiEvent {
    data class Toast(val message: String) : SettingsDebugUiEvent
    data class ShareFile(
        val uri: Uri,
        val fileName: String,
        val mimeType: String = "application/zip",
    ) : SettingsDebugUiEvent
}
