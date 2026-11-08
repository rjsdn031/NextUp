package lab.p4c.nextup.core.domain.overlay.usecase

import javax.inject.Inject
import lab.p4c.nextup.core.domain.overlay.model.TargetSource
import lab.p4c.nextup.core.domain.overlay.port.OverlayTargetRepository

class UpdateActiveGoal @Inject constructor(
    private val repo: OverlayTargetRepository,
) {
    suspend operator fun invoke(goalText: String) {
        val normalized = goalText.trim()
        require(normalized.isNotEmpty()) { "목표를 입력해주세요." }
        repo.setActiveGoal(normalized, TargetSource.MANUAL)
    }
}
