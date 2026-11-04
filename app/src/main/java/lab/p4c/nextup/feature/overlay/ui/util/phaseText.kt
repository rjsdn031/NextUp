package lab.p4c.nextup.feature.overlay.ui.util

import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import lab.p4c.nextup.feature.overlay.ui.UnlockPhase

@Composable
fun phaseText(
    phase: UnlockPhase,
    errno: Int? = null,
): String {
    if (errno == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
        return "Permission error: allow microphone access in Settings"
    }

    return when (phase) {
        UnlockPhase.Idle -> "Tap the button to start speaking"
        UnlockPhase.Listening -> "Listening..."
        UnlockPhase.Processing -> "Processing..."
        UnlockPhase.Matched -> "Tap 'Continue' to proceed"
        UnlockPhase.Mismatch -> "No match. Please try again."
        UnlockPhase.Timeout -> "No speech detected"
        UnlockPhase.Busy -> "Speech engine is busy. Try again shortly."
        UnlockPhase.PermissionErr -> "Permission error: allow microphone access in Settings"
        UnlockPhase.ClientErr -> {
            if (errno != null) {
                "Speech recognition error ($errno)"
            } else {
                "Speech recognition error"
            }
        }
    }
}
