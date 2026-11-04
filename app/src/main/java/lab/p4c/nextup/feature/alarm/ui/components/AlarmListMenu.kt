package lab.p4c.nextup.feature.alarm.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.time.ZonedDateTime

@Composable
fun AlarmListMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateUsage: () -> Unit,
    onTestSurveyReminder: (ZonedDateTime) -> Unit,
    onTestFirebaseUploader: () -> Unit,
    now: ZonedDateTime
) {
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography
    val ctx = LocalContext.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("Settings", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onNavigateSettings()
            },
            colors = MenuDefaults.itemColors()
        )

        DropdownMenuItem(
            text = { Text("App usage stats", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onNavigateUsage()
            },
            colors = MenuDefaults.itemColors()
        )

        DropdownMenuItem(
            text = { Text("Test push notification", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onTestSurveyReminder(now)
            },
            colors = MenuDefaults.itemColors()
        )

        DropdownMenuItem(
            text = { Text("Test usage upload", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onTestFirebaseUploader()
            },
            colors = MenuDefaults.itemColors()
        )
    }
}
