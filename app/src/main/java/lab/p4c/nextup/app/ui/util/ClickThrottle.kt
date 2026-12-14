package lab.p4c.nextup.app.ui.util

import android.os.SystemClock

/** Each interactive control owns its cooldown; wall-clock changes cannot affect it. */
class ClickThrottle(
    private val intervalMillis: Long = 300L,
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime,
) {
    private var lastAccepted: Long? = null

    init {
        require(intervalMillis >= 0L)
    }

    @Synchronized
    fun allow(): Boolean {
        val now = nowMillis()
        val previous = lastAccepted
        if (previous != null && now - previous < intervalMillis) return false
        lastAccepted = now
        return true
    }
}
