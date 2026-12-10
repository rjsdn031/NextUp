package lab.p4c.nextup.feature.overlay.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import lab.p4c.nextup.app.ui.theme.NextUpTheme
import lab.p4c.nextup.feature.blocking.infra.BlockGate
import lab.p4c.nextup.feature.overlay.infra.BlockingOverlayController
import lab.p4c.nextup.feature.overlay.ui.util.getSimilarity
import javax.inject.Inject

@AndroidEntryPoint
class OverlayHostActivity : ComponentActivity() {

    @Inject lateinit var blockGate: BlockGate
    private var target: String = ""

    private var timeoutJob: Job? = null

    private var fallbackTargetPhrase: String? = null

    private var confirmed: Boolean = false

    private val speechFallbackLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        handleSpeechFallbackResult(result.resultCode, result.data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        OverlayState.isRunning = true

        target = intent.getStringExtra("appLabel") ?: ""
        val phrase = intent.getStringExtra("phrase") ?: ""

        timeoutJob = lifecycleScope.launch {
            delay(10 * 60_000L)

            // 타임아웃 시 세션 종료 + 화면 닫기
            BlockingOverlayController.stopSession()
            finish()
        }

        setContent {
            NextUpTheme {
                BlockingOverlayView(
                    title = "${target}를 계속 이용하려면\n아래 문장을 따라 말하세요",
                    onDismiss = {
                        BlockingOverlayController.stopSession()
                        finish()
                    },
                    onStartListening = {
                        BlockingOverlayController.startSession(
                            activity = this,
                            targetPhrase = phrase,
                            onUnlocked = {},
                            onFailed = { phase ->
                                if (phase == UnlockPhase.PermissionErr || phase == UnlockPhase.ClientErr) {
                                    launchSpeechFallback(
                                        targetPhrase = phrase,
                                        originalPhase = phase
                                    )
                                }
                            }
                        )
                    },
                    onStopListening = {
                        BlockingOverlayController.stopSession(clearBindings = false)
                    },
                    onConfirm = {
                        if (confirmed) return@BlockingOverlayView
                        confirmed = true

                        BlockingOverlayController.stopSession()
                        val intent = Intent("lab.p4c.nextup.OVERLAY_UNLOCKED")
                            .setPackage(packageName)
                        sendBroadcast(intent)
                        blockGate.disableUntilNextAlarm()
                        blockGate.clearReady()
                        Log.d("AppA11y", "Unlocked — blocking disabled until next alarm")

                        setResult(RESULT_OK)
                        finish()
                    },
                    onBind = { setTarget, setPhase, setPartial, setErrno ->
                        BlockingOverlayController.bind(
                            setTarget = setTarget,
                            setPhase = setPhase,
                            setPartial = setPartial,
                            setErrno = setErrno,
                            targetPhrase = phrase
                        )
                    }
                )
            }
        }
    }

    private fun launchSpeechFallback(
        targetPhrase: String,
        originalPhase: UnlockPhase
    ) {
        fallbackTargetPhrase = targetPhrase

        BlockingOverlayController.updateErrno(null)
        BlockingOverlayController.updatePhase(UnlockPhase.Listening)

        val fallbackIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        runCatching {
            speechFallbackLauncher.launch(fallbackIntent)
        }.onFailure { t ->
            Log.e("OverlaySpeechFallback", "Failed to launch fallback recognizer", t)
            fallbackTargetPhrase = null
            BlockingOverlayController.updatePhase(originalPhase)
        }
    }

    private fun handleSpeechFallbackResult(resultCode: Int, data: Intent?) {
        val targetPhrase = fallbackTargetPhrase ?: return
        fallbackTargetPhrase = null

        val hypotheses = if (resultCode == Activity.RESULT_OK) {
            data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
        } else {
            emptyList()
        }

        val best = hypotheses.maxByOrNull { hyp ->
            getSimilarity(targetPhrase, hyp).second
        }.orEmpty()

        val similarity = getSimilarity(targetPhrase, best).second
        BlockingOverlayController.updatePartial(best, similarity)

        if (best.isNotBlank() && similarity >= 0.80f) {
            BlockingOverlayController.updatePartial(targetPhrase, 1f)
            BlockingOverlayController.updatePhase(UnlockPhase.Matched)
        } else {
            val reason = if (best.isBlank()) UnlockPhase.ClientErr else UnlockPhase.Mismatch
            BlockingOverlayController.updatePhase(reason)
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        OverlayState.isRunning = false
        timeoutJob?.cancel()
        BlockingOverlayController.stopSession()
    }
}
