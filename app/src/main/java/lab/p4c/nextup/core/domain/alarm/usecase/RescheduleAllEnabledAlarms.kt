package lab.p4c.nextup.core.domain.alarm.usecase

import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.common.permission.PermissionChecker
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.port.AlarmScheduler
import lab.p4c.nextup.core.domain.alarm.service.NextTriggerCalculator
import lab.p4c.nextup.core.domain.system.TimeProvider

/**
 * Reschedules all currently enabled alarms.
 *
 * Intended usage:
 * - After reboot / app upgrade / time zone change / exact alarm permission changes,
 *   to restore system-level schedules from persisted configurations.
 *
 * Behavior:
 * - For each enabled alarm, cancel any existing schedule and schedule the next occurrence.
 * - If the computed next trigger is not strictly in the future, scheduling is skipped.
 *
 * Notes:
 * - This use case is best-effort: it attempts to reschedule all alarms even if some fail.
 */
class RescheduleAllEnabledAlarms @Inject constructor(
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val nextTrigger: NextTriggerCalculator,
    private val timeProvider: TimeProvider,
    private val permissionChecker: PermissionChecker,
) {
    suspend operator fun invoke(): Unit = withContext(Dispatchers.IO) {
        // Keep users' enabled alarms so they can be restored when permission returns.
        if (!permissionChecker.hasExactAlarm()) return@withContext
        val enabledAlarms = repo.getEnabledAll()
        if (enabledAlarms.isEmpty()) return@withContext

        val nowZdt = timeProvider.nowLocal().atZone(ZoneId.systemDefault())
        val nowUtcMillis = timeProvider.now().toEpochMilli()
        var failure: Exception? = null

        enabledAlarms.forEach { alarm ->
            try {
                scheduler.cancel(alarm.id)
                val nextAt = nextTrigger.computeUtcMillis(alarm, now = nowZdt)
                if (nextAt > nowUtcMillis) scheduler.schedule(alarm.id, nextAt, alarm)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val previousFailure = failure
                if (previousFailure == null) failure = e else previousFailure.addSuppressed(e)
            }
        }
        failure?.let { throw it }
    }
}
