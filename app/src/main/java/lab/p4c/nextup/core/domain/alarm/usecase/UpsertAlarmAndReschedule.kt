package lab.p4c.nextup.core.domain.alarm.usecase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.common.permission.ExactAlarmPermissionRequiredException
import lab.p4c.nextup.core.common.permission.PermissionChecker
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
 * - Cancel schedules for deleted duplicates and the persisted alarm before rescheduling.
 *
 * Time contract:
 * - Scheduling uses UTC epoch millis returned from [NextTriggerCalculator.computeUtcMillis].
 *
 * Notes:
 * - If scheduling fails, the persisted alarm is disabled and the failure is propagated.
 */
class UpsertAlarmAndReschedule @Inject constructor(
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val nextTrigger: NextTriggerCalculator,
    private val timeProvider: TimeProvider,
    private val permissionChecker: PermissionChecker,
) {
    suspend operator fun invoke(alarm: Alarm) = withContext(Dispatchers.IO) {
        // Check before persisting or cancelling the existing alarm.
        if (alarm.enabled && !permissionChecker.hasExactAlarm()) {
            throw ExactAlarmPermissionRequiredException()
        }
        val result = repo.upsert(alarm)
        val persisted = result.alarm
        val idsToCancel = result.deletedIds + persisted.id

        try {
            idsToCancel.forEach(scheduler::cancel)

            if (!persisted.enabled) return@withContext

            val nowZdt = timeProvider.nowLocal().atZone(ZoneId.systemDefault())
            val at = nextTrigger.computeUtcMillis(persisted, now = nowZdt)
            check(at > timeProvider.now().toEpochMilli()) {
                "다음 알람 시간을 계산할 수 없습니다. 다시 저장해주세요."
            }

            scheduler.schedule(persisted.id, at, persisted)
        } catch (e: Exception) {
            // Finish cleanup even if the screen's coroutine has been cancelled.
            withContext(NonCancellable) {
                runCatching { repo.setEnabled(persisted.id, false) }
                    .exceptionOrNull()?.let(e::addSuppressed)
                idsToCancel.forEach { id ->
                    runCatching { scheduler.cancel(id) }
                        .exceptionOrNull()?.let { if (it !== e) e.addSuppressed(it) }
                }
            }
            throw e
        }
    }
}
