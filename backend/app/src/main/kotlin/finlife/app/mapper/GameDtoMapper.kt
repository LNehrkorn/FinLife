package finlife.app.mapper

import finlife.app.dto.BudgetLineDto
import finlife.app.dto.GameDto
import finlife.app.dto.OptionDto
import finlife.app.dto.SideJobDto
import finlife.engine.Budget
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.Schedule
import finlife.engine.SideJobs
import finlife.engine.blocker
import finlife.engine.usesLeft
import org.springframework.stereotype.Component
import java.util.UUID

/** Engine state → what the client gets, including why an option is not available. */
@Component
class GameDtoMapper(
    private val content: GameContent,
    private val schedule: Schedule,
    private val jobs: SideJobs,
    private val budget: Budget,
) {
    fun toDto(
        id: UUID,
        s: GameState,
    ) = GameDto(
        id = id,
        seed = s.seed,
        name = s.name,
        female = s.female,
        look = s.look,
        age = s.age,
        stage =
            content
                .stagesAt(s.age)
                .mapNotNull { it.label }
                .lastOrNull()
                .orEmpty(),
        alive = s.alive,
        stats = s.stats.values,
        moneyCents = s.money.cents,
        budget = budget.lines(s).map { BudgetLineDto(it.label, it.monthly.cents) },
        timeLeft = s.timeLeft,
        weeklyHours = schedule.occupiedHours(s),
        weeklyCapacity = schedule.capacity(s),
        feed = s.feed,
        people = s.people,
        activities =
            content.activities.map {
                OptionDto(it.id, it.name, it.description, it.kind, it.timeCost, it.cost, s.blocker(it), s.usesLeft(it))
            },
        socialActions =
            content.socialActions.map {
                OptionDto(
                    it.id,
                    it.name,
                    null,
                    null,
                    it.timeCost,
                    it.cost,
                    s.blocker(it),
                    s.usesLeft(it),
                )
            },
        sideJobs =
            content.sideJobs.map {
                val active = it.id in s.sideJobs
                SideJobDto(it.id, it.name, it.description, it.weeklyHours, it.monthlyPay, active, if (active) null else jobs.blocker(s, it))
            },
    )
}
