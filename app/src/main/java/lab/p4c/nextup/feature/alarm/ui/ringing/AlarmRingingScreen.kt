package lab.p4c.nextup.feature.alarm.ui.ringing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.feature.alarm.ui.components.DismissSlider
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RingingScreen(
    title: String,
    body: String,
    showSnooze: Boolean,
    snoozeMinutes: Int,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    fixedTime: LocalDateTime? = null,
) {
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography
    val x = NextUpThemeTokens.colors

    var now by remember(fixedTime) { mutableStateOf(fixedTime ?: LocalDateTime.now()) }

    LaunchedEffect(fixedTime) {
        if (fixedTime != null) return@LaunchedEffect
        while (true) {
            now = LocalDateTime.now()
            val ms = System.currentTimeMillis()
            val untilNextSecond = 1_000L - (ms % 1_000L)
            delay(untilNextSecond)
        }
    }

    val timeStr = remember(now) {
        now.format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
    }
    val dateStr = remember(now) {
        now.format(DateTimeFormatter.ofPattern("MMMM d, EEEE", Locale.US))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(88.dp))

            Text(
                text = timeStr,
                style = t.displayLarge,
                color = c.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = dateStr,
                style = t.titleMedium,
                color = x.textSecondary,
                textAlign = TextAlign.Center
            )

            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = t.headlineSmall,
                    color = c.onBackground,
                    textAlign = TextAlign.Center
                )
            }

            if (body.isNotBlank()) {
                Text(
                    text = body,
                    style = t.titleMedium,
                    color = x.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.weight(1f))

            DismissSlider(onComplete = onDismiss)

            Spacer(Modifier.height(88.dp))
        }

        if (showSnooze) {
            ThrottleButton(
                onClick = onSnooze,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryContainer,
                    contentColor = c.onPrimaryContainer
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 40.dp)
            ) {
                Text("Snooze for $snoozeMinutes min", style = t.titleMedium)
            }
        }
    }
}
