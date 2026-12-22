package lab.p4c.nextup.platform.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import lab.p4c.nextup.core.domain.blocking.usecase.ShouldBlockApp
import lab.p4c.nextup.core.domain.overlay.usecase.GetActiveBlockingTarget
import lab.p4c.nextup.feature.blocking.infra.BlockGate
import lab.p4c.nextup.feature.overlay.ui.OverlayHostActivity
import lab.p4c.nextup.feature.overlay.ui.OverlayState
import lab.p4c.nextup.platform.permission.AccessibilityPermission

@AndroidEntryPoint
class AppAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var shouldBlockApp: ShouldBlockApp

    @Inject
    lateinit var getActiveBlockingTarget: GetActiveBlockingTarget

    @Inject
    lateinit var blockGate: BlockGate

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + serviceJob)

    private var lastShowMillis = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        val appLabel = getAppLabel(pkg)

        val type = event.eventType
        val interesting =
            type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                    type == AccessibilityEvent.TYPE_VIEW_FOCUSED

        if (!interesting) return

        serviceScope.launch {
            if (pkg == packageName/* "lab.p4c.nextup" */) return@launch
            if (pkg == "com.android.systemui") return@launch

            val now = System.currentTimeMillis()

            val shouldBlock = shouldBlockApp(pkg, now)

            if (shouldBlock) {
                val shownRecently = now - lastShowMillis < 1500

                if (!OverlayState.isRunning && !shownRecently) {
                    val phrase = getActiveBlockingTarget()
                    val intent = Intent(this@AppAccessibilityService, OverlayHostActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra("appLabel", appLabel)
                        putExtra("phrase", phrase)
                    }

                    try {
                        startActivity(intent)
                        lastShowMillis = now
                    } catch (e: RuntimeException) {
                        Log.w(TAG, "Blocking screen could not be opened", e)
                    }
                }
            } else {
                // Activity 종료
            }
        }
    }

    private val overlayUnlockedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "lab.p4c.nextup.OVERLAY_UNLOCKED") {
                serviceScope.launch {
                    blockGate.disableUntilNextAlarm()
                    blockGate.clearReady()
                    Log.d(TAG, "Unlocked — blocking disabled until next alarm")
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(overlayUnlockedReceiver, IntentFilter("lab.p4c.nextup.OVERLAY_UNLOCKED"), RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(overlayUnlockedReceiver, IntentFilter("lab.p4c.nextup.OVERLAY_UNLOCKED"))
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (!AccessibilityPermission.isEnabled(this)) {
            sendBroadcast(Intent(OverlayHostActivity.ACTION_ACCESSIBILITY_UNAVAILABLE).setPackage(packageName))
        }
        runCatching { unregisterReceiver(overlayUnlockedReceiver) }

        serviceJob.cancel()
        super.onDestroy()
    }

    private fun getAppLabel(pkg: String): String {
        val pm = packageManager
        return try {
            val appInfo = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    companion object {
        private const val TAG = "AppA11y"
    }
}
