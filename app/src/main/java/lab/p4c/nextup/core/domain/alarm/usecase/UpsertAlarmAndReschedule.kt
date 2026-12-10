package lab.p4c.nextup.core.domain.alarm.usecase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.port.AlarmScheduler
import lab.p4c.nextup.core.domain.alarm.service.NextTriggerCalculator
import lab.p4c.nextup.core.domain.system.TimeProvider
import java.time.ZoneId
import javax.inject.Inject

/**
 * Upserts an [Alarm] configuration and reschedules its next system trigger.
 *
 * Contract:
 * - Persistence (including deduplication and id assignment) is delegated to [AlarmRepository].
 * - If the persisted alarm is enabled, compute the next trigger instant via [NextTriggerCalculator].
 * - Cancel any previous schedule for the alarm id, then schedule the computed next trigger.
 *
 * Time contract:
 * - Scheduling uses UTC epoch millis returned from [NextTriggerCalculator.computeUtcMillis].
 *
 * Notes:
 * - If the computed next trigger is null or not strictly in the future, scheduling is skipped.
 */
class UpsertAlarmAndReschedule @Inject constructor(
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val nextTrigger: NextTriggerCalculator,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(alarm: Alarm) = withContext(Dispatchers.IO) {
        val result = repo.upsert(alarm)
        val persisted = result.alarm

        val nextAtUtcMillis = if (persisted.enabled) {
            val nowZdt = timeProvider.nowLocal().atZone(ZoneId.systemDefault())
            nextTrigger.computeUtcMillis(persisted, now = nowZdt)
        } else {
            null
        }

        // Always clear any previous schedule for consistency.
        scheduler.cancel(persisted.id)

        if (!persisted.enabled) return@withContext

        val at = nextAtUtcMillis ?: return@withContext

        // TODO(refactor): Prefer a TimeProvider-based UTC millis API for testability.
        if (at <= System.currentTimeMillis()) return@withContext

        scheduler.schedule(persisted.id, at, persisted)
    }
}
