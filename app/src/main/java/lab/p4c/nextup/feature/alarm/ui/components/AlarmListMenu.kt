package lab.p4c.nextup.feature.alarm.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

@Composable
fun AlarmListMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateUsage: () -> Unit,
    onTestFirebaseUploader: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("설정", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onNavigateSettings()
            },
            colors = MenuDefaults.itemColors()
        )

        DropdownMenuItem(
            text = { Text("앱 사용 통계", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onNavigateUsage()
            },
            colors = MenuDefaults.itemColors()
        )

        DropdownMenuItem(
            text = { Text("사용량 업로드 테스트", style = t.bodyLarge, color = c.onSurface) },
            onClick = {
                onDismiss()
                onTestFirebaseUploader()
            },
            colors = MenuDefaults.itemColors()
        )
    }
}
