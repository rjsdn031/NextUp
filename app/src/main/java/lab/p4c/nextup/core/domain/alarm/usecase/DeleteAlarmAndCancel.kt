package lab.p4c.nextup.core.domain.alarm.usecase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.port.AlarmScheduler

/**
 * Deletes an alarm and cancels any scheduled trigger associated with it.
 *
 * Notes:
 * - Cancellation is performed regardless of whether the alarm existed in persistence,
 *   to ensure scheduling consistency.
 */
class DeleteAlarmAndCancel @Inject constructor(
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler,
) {
    suspend operator fun invoke(id: Int) = withContext(Dispatchers.IO) {
        repo.delete(id)
        scheduler.cancel(id)
    }
}
