package lab.p4c.nextup.core.domain.alarm.usecase

import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.common.permission.ExactAlarmPermissionRequiredException
import lab.p4c.nextup.core.common.permission.PermissionChecker
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.port.AlarmScheduler
import lab.p4c.nextup.core.domain.alarm.service.NextTriggerCalculator
import lab.p4c.nextup.core.domain.system.TimeProvider

/**
 * Toggles enabled state of an alarm and updates its scheduled trigger accordingly.
 *
 * Scheduling:
 * - When enabled is set to true, schedule the next trigger based on current time.
 * - When enabled is set to false, cancel any scheduled trigger.
 */
class ToggleAlarm @Inject constructor(
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val nextTrigger: NextTriggerCalculator,
    private val timeProvider: TimeProvider,
    private val permissionChecker: PermissionChecker,
) {
    suspend operator fun invoke(id: Int, enabled: Boolean) = withContext(Dispatchers.IO) {
        if (enabled && !permissionChecker.hasExactAlarm()) {
            throw ExactAlarmPermissionRequiredException()
        }
        val updated = repo.setEnabledAndGet(id, enabled) ?: return@withContext

        try {
            scheduler.cancel(id)
            if (!updated.enabled) return@withContext
            val nowZdt = timeProvider.nowLocal().atZone(ZoneId.systemDefault())
            val nextAtUtcMillis = nextTrigger.computeUtcMillis(updated, now = nowZdt)
            check(nextAtUtcMillis > timeProvider.now().toEpochMilli()) {
                "다음 알람 시간을 계산할 수 없습니다. 알람 시간을 확인해 주세요."
            }
            scheduler.schedule(id, nextAtUtcMillis, updated)
        } catch (e: Exception) {
            withContext(NonCancellable) {
                runCatching { repo.setEnabled(id, false) }.exceptionOrNull()?.let(e::addSuppressed)
                runCatching { scheduler.cancel(id) }.exceptionOrNull()?.let(e::addSuppressed)
            }
            throw e
        }
    }
}
