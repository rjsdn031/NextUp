package lab.p4c.nextup.feature.alarm.infra.player

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import androidx.core.net.toUri

class AlarmPreviewPlayer(
    private val context: Context
) {
    private var player: MediaPlayer? = null

    suspend fun play(sound: AlarmSound) = withContext(Dispatchers.Main.immediate) {
        stop()

        val nextPlayer = MediaPlayer()
        player = nextPlayer
        try {
            nextPlayer.isLooping = false

            when (sound) {
                is AlarmSound.Asset -> {
                    // AlarmSound.Asset(resName = "test_sound")
                    val resId = context.resources.getIdentifier(
                        sound.resName,
                        "raw",
                        context.packageName
                    )

                    if (resId == 0)
                        throw IllegalArgumentException("Raw resource not found: ${sound.resName}")

                    context.resources.openRawResourceFd(resId).use { afd ->
                        nextPlayer.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                }

                is AlarmSound.System -> {
                    nextPlayer.setDataSource(context, sound.uri.toUri())
                }

                is AlarmSound.Custom -> {
                    nextPlayer.setDataSource(context, sound.uri.toUri())
                }
            }

            nextPlayer.setOnPreparedListener { if (player === it) it.start() }
            nextPlayer.prepareAsync()
        } catch (e: Exception) {
            stop()
            throw e
        }
    }

    fun stop() {
        val previous = player
        player = null
        previous?.setOnPreparedListener(null)
        previous?.release()
    }
}
