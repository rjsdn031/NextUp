package lab.p4c.nextup.feature.overlay.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.feature.overlay.ui.components.OverlayActionButton
import lab.p4c.nextup.feature.overlay.ui.components.OverlayHeader
import lab.p4c.nextup.feature.overlay.ui.components.OverlayMatchedText
import lab.p4c.nextup.feature.overlay.ui.components.OverlayPhaseText

@Composable
fun BlockingOverlayView(
    title: String,
    onDismiss: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onConfirm: () -> Unit,
    onBind: (
        setTarget: (String) -> Unit,
        setPhase: (UnlockPhase) -> Unit,
        setPartial: (String, Float) -> Unit,
        setErrno: (Int?) -> Unit,
    ) -> Unit,
    threshold: Float = 0.90f,
) {
    val c = MaterialTheme.colorScheme
    val x = NextUpThemeTokens.colors
    val t = MaterialTheme.typography

    var target by remember { mutableStateOf("Loading sentence...") }
    var phase by remember { mutableStateOf(UnlockPhase.Idle) }
    var partial by remember { mutableStateOf("") }
    var similarity by remember { mutableFloatStateOf(0f) }
    var isListening by remember { mutableStateOf(false) }
    var errno by remember { mutableStateOf<Int?>(null) }

    val eligible = phase == UnlockPhase.Matched

    BackHandler(enabled = true) {
        if (eligible) onConfirm()
    }

    LaunchedEffect(Unit) {
        onBind(
            { t -> target = t },
            { p ->
                phase = p
                if (p == UnlockPhase.Listening || p == UnlockPhase.Idle || p == UnlockPhase.Matched) {
                    errno = null
                }

                isListening = when (p) {
                    UnlockPhase.Listening -> true
                    else -> false
                }
            },
            { hyp, sim ->
                partial = hyp
                similarity = sim.coerceIn(0f, 1f)
            },
            { error ->
                errno = error
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.scrim.copy(alpha = 0.75f))
            .pointerInput(Unit) { }
            .padding(horizontal = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OverlayHeader()
                Spacer(Modifier.height(24.dp))

                Text(
                    text = title,
                    style = t.titleMedium,
                    color = c.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                OverlayMatchedText(
                    target = target,
                    partial = partial,
                    textColor = x.textMuted,
                    matchedColor = c.onBackground
                )

                Spacer(Modifier.height(16.dp))

                OverlayPhaseText(
                    phase = phase,
                    errno = errno,
                )
            }
        }

        OverlayActionButton(
            isEligible = eligible,
            isListening = isListening,
            onToggleListening = {
                if (isListening) onStopListening() else onStartListening()
            },
            onConfirm = onConfirm,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                // Reserve space in the layout instead of overlapping the instructions.
                .padding(top = 8.dp, bottom = 24.dp)
        )
    }
}
