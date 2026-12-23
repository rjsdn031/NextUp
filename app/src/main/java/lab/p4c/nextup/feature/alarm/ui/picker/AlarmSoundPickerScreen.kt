package lab.p4c.nextup.feature.alarm.ui.picker

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.feature.alarm.infra.loader.SystemTone
import lab.p4c.nextup.feature.alarm.infra.player.AlarmPreviewPlayer

/** A preview selection is applied only after the user presses the bottom selection button. */
@Composable
fun AlarmSoundPickerScreen(
    systemSounds: List<SystemTone>,
    systemSoundsLoading: Boolean,
    systemSoundsLoadFailed: Boolean,
    onReloadSystemSounds: () -> Unit,
    onBack: () -> Unit,
    onSelect: (AlarmSound, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var selected by rememberSaveable(stateSaver = SelectedSoundSaver) {
        mutableStateOf<SelectedSound?>(null)
    }
    var previewRequest by remember { mutableStateOf<AlarmSound?>(null) }
    val appSounds = remember { defaultAppSounds.distinctBy { it.sound } }
    val availableSystemSounds = remember(systemSounds) { systemSounds.distinctBy { it.sound } }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult

            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, flags) }
            val name = UriNameResolver.displayName(ctx, uri) ?: "사용자 파일"
            selected = SelectedSound(AlarmSound.Custom(uri.toString()), name)
            previewRequest = selected?.sound
        },
    )

    val preview = remember(ctx) { AlarmPreviewPlayer(ctx.applicationContext) }
    DisposableEffect(preview, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                previewRequest = null
                preview.stop()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            preview.stop()
        }
    }
    LaunchedEffect(previewRequest, lifecycle) {
        val sound = previewRequest
        if (sound == null) preview.stop()
        else {
            lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
            runCatching { preview.play(sound) }
        }
    }

    AlarmPickerScaffold(
        title = "알람음 선택",
        modifier = modifier,
        onBack = onBack,
        confirmEnabled = selected != null,
        onConfirm = { selected?.let { onSelect(it.sound, it.title) } },
    ) {
        item { AlarmPickerSectionTitle("앱 기본 알람음") }
        items(appSounds, key = { "app:${it.sound.pickerKey()}" }) { item ->
            AlarmPickerOptionRow(
                title = item.title,
                selected = selected?.title == item.title && selected?.sound == item.sound,
                onClick = {
                    val next = SelectedSound(item.sound, item.title)
                    selected = if (selected == next) null else next
                    previewRequest = selected?.sound
                },
                icon = Icons.Default.LibraryMusic,
            )
        }

        item {
            Spacer(Modifier.height(20.dp))
            AlarmPickerSectionTitle("사용자 파일")
        }
        item {
            AlarmPickerOptionRow(
                title = selected?.takeIf { it.sound is AlarmSound.Custom }?.title ?: "파일에서 선택",
                selected = selected?.sound is AlarmSound.Custom,
                onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                icon = Icons.Default.Folder,
            )
        }

        item {
            Spacer(Modifier.height(20.dp))
            AlarmPickerSectionTitle("시스템 기본 알람음")
        }
        if (systemSoundsLoading && availableSystemSounds.isEmpty()) {
            item(key = "system:loading") {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        "시스템 알람음 불러오는 중",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (systemSoundsLoadFailed) {
            item(key = "system:error") {
                Column {
                    Text(
                        "시스템 알람음을 불러오지 못했어요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onReloadSystemSounds) { Text("다시 불러오기") }
                }
            }
        } else if (availableSystemSounds.isEmpty()) {
            item(key = "system:empty") {
                Text(
                    "사용 가능한 시스템 알람음이 없어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(availableSystemSounds, key = { "system:${it.sound.pickerKey()}" }) { item ->
            AlarmPickerOptionRow(
                title = item.title,
                selected = selected?.title == item.title && selected?.sound == item.sound,
                onClick = {
                    val next = SelectedSound(item.sound, item.title)
                    selected = if (selected == next) null else next
                    previewRequest = selected?.sound
                },
                icon = Icons.Default.LibraryMusic,
            )
        }
    }
}

private data class SelectedSound(val sound: AlarmSound, val title: String)

private val SelectedSoundSaver = listSaver<SelectedSound?, String>(
    save = { selection ->
        if (selection == null) emptyList() else {
            val (type, value) = when (val sound = selection.sound) {
                is AlarmSound.Asset -> "asset" to sound.resName
                is AlarmSound.System -> "system" to sound.uri
                is AlarmSound.Custom -> "custom" to sound.uri
            }
            listOf(type, value, selection.title)
        }
    },
    restore = { values ->
        if (values.size != 3) null else {
            val sound = when (values[0]) {
                "asset" -> AlarmSound.Asset(values[1])
                "system" -> AlarmSound.System(values[1])
                "custom" -> AlarmSound.Custom(values[1])
                else -> null
            }
            sound?.let { SelectedSound(it, values[2]) }
        }
    },
)

private fun AlarmSound.pickerKey(): String = when (this) {
    is AlarmSound.Asset -> "asset:$resName"
    is AlarmSound.System -> "system:$uri"
    is AlarmSound.Custom -> "custom:$uri"
}
