package lab.p4c.nextup.feature.alarm.infra.player

import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.port.AlarmScheduler
import lab.p4c.nextup.core.domain.alarm.usecase.DismissAlarm
import lab.p4c.nextup.core.domain.system.TimeProvider
import lab.p4c.nextup.feature.blocking.infra.BlockGate

enum class AlarmExitAction(val priority: Int) {
    DISMISS(0), TIMEOUT(1), SNOOZE(2),
}

sealed interface AlarmExitResult {
    data class Snoozed(
        val triggerAtUtcMillis: Long,
        val intervalMinutes: Int,
        val notifyUser: Boolean,
    ) : AlarmExitResult
    data class Dismissed(val error: Exception? = null) : AlarmExitResult
    data class SnoozeFailed(val error: Exception) : AlarmExitResult
    data object AlarmMissing : AlarmExitResult
}

sealed interface AlarmExitPhase {
    data object Idle : AlarmExitPhase
    data class Pending(val action: AlarmExitAction) : AlarmExitPhase
    data object Handling : AlarmExitPhase
    data class Finished(val result: AlarmExitResult) : AlarmExitPhase
}

data class AlarmRingingSessionState(
    val token: Long = 0,
    val alarmId: Int? = null,
    val alarm: Alarm? = null,
    val usedSnoozes: Int = 0,
    val exitPhase: AlarmExitPhase = AlarmExitPhase.Idle,
) {
    val canSnooze: Boolean
        get() = alarm?.let {
            it.snoozeEnabled && it.snoozeInterval > 0 && usedSnoozes < it.maxSnoozeCount
        } == true
    val acceptsExit: Boolean
        get() = exitPhase == AlarmExitPhase.Idle || exitPhase is AlarmExitPhase.Pending
}

/** One owner for the UI state and exit effects of each ringing occurrence. */
@Singleton
class AlarmRingingSession internal constructor(
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val dismiss: suspend (Int) -> Unit,
    private val snoozeStore: AlarmSnoozeStore,
    private val nowMillis: () -> Long,
    private val startBlockingWindow: (Long) -> Unit,
) {
    @Inject
    constructor(
        repo: AlarmRepository,
        scheduler: AlarmScheduler,
        dismissAlarm: DismissAlarm,
        snoozeStore: SharedPreferencesAlarmSnoozeStore,
        timeProvider: TimeProvider,
        blockGate: BlockGate,
    ) : this(
        repo, scheduler, dismissAlarm::invoke, snoozeStore,
        { timeProvider.now().toEpochMilli() },
        { now -> blockGate.disableForMinutes(10, now) },
    )

    private val tokens = AtomicLong()
    private val exitMutex = Mutex()
    private val displays = ConcurrentHashMap<Any, Int>()
    private val _state = MutableStateFlow(AlarmRingingSessionState())
    val state = _state.asStateFlow()

    fun begin(alarmId: Int): Long {
        val token = tokens.incrementAndGet()
        _state.value = AlarmRingingSessionState(token = token, alarmId = alarmId)
        return token
    }

    fun open(alarmId: Int): Long =
        _state.value.takeIf { it.alarmId == alarmId }?.token ?: begin(alarmId)

    fun attachDisplay(owner: Any, alarmId: Int) {
        displays[owner] = alarmId
    }

    fun detachDisplay(owner: Any) {
        displays.remove(owner)
    }

    suspend fun load(token: Long): Alarm? = withContext(Dispatchers.IO) {
        exitMutex.withLock { loadLocked(token) }
    }

    private suspend fun loadLocked(token: Long): Alarm? {
        val snapshot = _state.value.takeIf { it.token == token } ?: return null
        if (snapshot.exitPhase is AlarmExitPhase.Finished) return snapshot.alarm
        snapshot.alarm?.let { return it }
        val id = snapshot.alarmId ?: return null
        val alarm = repo.getById(id) ?: return null
        val used = snoozeStore.usedCount(id)
        update(token) { it.copy(alarm = alarm, usedSnoozes = used) }
        return alarm.takeIf { _state.value.token == token }
    }

    /** Returns true only for the first request; pending requests can raise its priority. */
    fun requestExit(token: Long, action: AlarmExitAction): Boolean {
        var firstRequest = false
        _state.update { current ->
            firstRequest = false
            if (current.token != token || !current.acceptsExit) return@update current
            val pending = current.exitPhase as? AlarmExitPhase.Pending
            firstRequest = pending == null
            val selected = if (pending == null || action.priority > pending.action.priority) action
                else pending.action
            current.copy(exitPhase = AlarmExitPhase.Pending(selected))
        }
        return firstRequest
    }

    /** Survives Activity/Service destruction once accepted, and performs effects once. */
    suspend fun completeQueued(token: Long): AlarmExitResult? = withContext(NonCancellable) {
        yield()
        withContext(Dispatchers.IO) {
            exitMutex.withLock {
                val snapshot = _state.value.takeIf { it.token == token } ?: return@withLock null
                val phase = snapshot.exitPhase
                if (phase is AlarmExitPhase.Finished) return@withLock phase.result
                if (phase !is AlarmExitPhase.Pending) return@withLock null

                update(token) { it.copy(exitPhase = AlarmExitPhase.Handling) }
                val result = try {
                    val alarm = loadLocked(token)
                    val loaded = _state.value.takeIf { it.token == token } ?: return@withLock null
                    if (alarm == null) {
                        snapshot.alarmId?.let(snoozeStore::clear)
                        AlarmExitResult.AlarmMissing
                    } else {
                        val hasDisplay = displays.containsValue(alarm.id)
                        val wantsSnooze = when (phase.action) {
                            AlarmExitAction.SNOOZE -> true
                            AlarmExitAction.TIMEOUT -> hasDisplay
                            AlarmExitAction.DISMISS -> false
                        }
                        if (wantsSnooze && loaded.canSnooze) {
                            snooze(token, alarm, loaded.usedSnoozes, phase.action)
                        } else {
                            dismissSession(
                                alarm.id,
                                startBlocking = phase.action != AlarmExitAction.TIMEOUT || hasDisplay,
                            )
                        }
                    }
                } catch (e: Exception) {
                    AlarmExitResult.Dismissed(e)
                }
                update(token) {
                    it.copy(
                        usedSnoozes = if (result is AlarmExitResult.Snoozed) it.usedSnoozes else 0,
                        exitPhase = AlarmExitPhase.Finished(result),
                    )
                }
                result
            }
        }
    }

    private suspend fun snooze(
        token: Long,
        alarm: Alarm,
        usedSnoozes: Int,
        action: AlarmExitAction,
    ): AlarmExitResult {
        val count = usedSnoozes + 1
        val trigger = nowMillis() + alarm.snoozeInterval * 60_000L
        return try {
            scheduler.cancel(alarm.id)
            scheduler.schedule(alarm.id, trigger, alarm)
            snoozeStore.setUsedCount(alarm.id, count)
            update(token) { it.copy(usedSnoozes = count) }
            AlarmExitResult.Snoozed(trigger, alarm.snoozeInterval, action == AlarmExitAction.SNOOZE)
        } catch (e: Exception) {
            val fallback = dismissSession(alarm.id)
            fallback.error?.let { if (it !== e) e.addSuppressed(it) }
            AlarmExitResult.SnoozeFailed(e)
        }
    }

    private suspend fun dismissSession(
        alarmId: Int,
        startBlocking: Boolean = true,
    ): AlarmExitResult.Dismissed {
        snoozeStore.clear(alarmId)
        val error = try {
            dismiss(alarmId)
            null
        } catch (e: Exception) {
            e
        }
        if (startBlocking) startBlockingWindow(nowMillis())
        return AlarmExitResult.Dismissed(error)
    }

    private fun update(token: Long, transform: (AlarmRingingSessionState) -> AlarmRingingSessionState) {
        _state.update { current -> if (current.token == token) transform(current) else current }
    }
}
