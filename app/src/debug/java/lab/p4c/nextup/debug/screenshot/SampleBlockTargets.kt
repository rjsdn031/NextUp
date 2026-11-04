package lab.p4c.nextup.debug.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import lab.p4c.nextup.feature.settings.ui.BlockTargetSettingsScreen
import lab.p4c.nextup.feature.settings.ui.BlockTargetSettingsUi
import lab.p4c.nextup.feature.settings.ui.model.BlockTargetItemUi

/** Real selection UI with local sample choices and usage; nothing is persisted. */
@Composable
internal fun SampleBlockTargets(onBack: () -> Unit) {
    val context = LocalContext.current
    var ui by remember(context) {
        val samples = listOf(
            Triple("com.google.android.youtube", "YouTube", 522L),
            Triple("com.android.chrome", "Chrome", 316L),
            Triple("com.google.android.apps.photos", "Photos", 148L),
            Triple("com.google.android.apps.youtube.music", "YouTube Music", 95L),
            Triple("com.google.android.apps.maps", "Maps", 72L),
            Triple("com.google.android.gm", "Gmail", 41L),
            Triple("com.google.android.apps.docs", "Drive", 24L),
        )
        val items = samples.mapIndexed { index, (packageName, name, minutes) ->
            BlockTargetItemUi(
                packageName = packageName,
                appName = name,
                icon = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull(),
                usageMillis = minutes * 60_000L,
                checked = index < 2,
            )
        }
        mutableStateOf(BlockTargetSettingsUi(items = items, visibleItems = items, isLoading = false))
    }

    fun update(items: List<BlockTargetItemUi> = ui.items, query: String = ui.query) {
        val search = query.trim()
        ui = ui.copy(
            items = items,
            query = query,
            visibleItems = items.filter {
                it.appName.contains(search, ignoreCase = true) ||
                    it.packageName.contains(search, ignoreCase = true)
            },
        )
    }

    BlockTargetSettingsScreen(
        ui = ui,
        onToggle = { packageName ->
            update(items = ui.items.map {
                if (it.packageName == packageName) it.copy(checked = !it.checked) else it
            })
        },
        onSave = {},
        onBack = onBack,
        onQueryChange = { update(query = it) },
        onClearQuery = { update(query = "") },
    )
}
