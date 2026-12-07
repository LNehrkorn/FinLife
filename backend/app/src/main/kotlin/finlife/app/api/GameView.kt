package finlife.app.api

import finlife.app.game.Game
import finlife.engine.ActivityKind
import finlife.engine.Budget
import finlife.engine.FeedEntry
import finlife.engine.GameContent
import finlife.engine.Person
import finlife.engine.Schedule
import finlife.engine.SideJobs
import finlife.engine.Stat
import finlife.engine.blocker
import org.springframework.stereotype.Component
import java.util.UUID

data class OptionView(
    val id: String,
    val name: String,
    val description: String?,
    val kind: ActivityKind?,
    val timeCost: Int,
    val cost: Int,
    val blocker: String?,
)

data class SideJobView(
    val id: String,
    val name: String,
    val description: String,
    val weeklyHours: Int,
    val monthlyPay: Int,
    val active: Boolean,
    val blocker: String?,
)

data class BudgetLineView(
    val label: String,
    val monthlyCents: Long,
)

data class GameView(
    val id: UUID,
    val seed: Long,
    val name: String,
    val female: Boolean,
    val look: Int,
    val age: Int,
    val stage: String,
    val alive: Boolean,
    val stats: Map<Stat, Int>,
    val moneyCents: Long,
    val budget: List<BudgetLineView>,
    val timeLeft: Int,
    val weeklyHours: Int,
    val weeklyCapacity: Int,
    val feed: List<FeedEntry>,
    val people: List<Person>,
    val activities: List<OptionView>,
    val socialActions: List<OptionView>,
    val sideJobs: List<SideJobView>,
)

/** Everything the main screen shows, with the server deciding what is possible. */
@Component
class GameViews(
    private val content: GameContent,
    private val schedule: Schedule,
    private val jobs: SideJobs,
    private val budget: Budget,
) {
    fun of(game: Game) =
        game.state.let { s ->
            GameView(
                id = game.id,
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
                budget = budget.lines(s).map { BudgetLineView(it.label, it.monthly.cents) },
                timeLeft = s.timeLeft,
                weeklyHours = schedule.occupiedHours(s),
                weeklyCapacity = schedule.capacity(s),
                feed = s.feed,
                people = s.people,
                activities =
                    content.activities.map {
                        OptionView(it.id, it.name, it.description, it.kind, it.timeCost, it.cost, s.blocker(it))
                    },
                socialActions =
                    content.socialActions.map {
                        OptionView(it.id, it.name, null, null, it.timeCost, it.cost, s.blocker(it))
                    },
                sideJobs =
                    content.sideJobs.map {
                        val active = it.id in s.sideJobs
                        SideJobView(
                            it.id,
                            it.name,
                            it.description,
                            it.weeklyHours,
                            it.monthlyPay,
                            active,
                            if (active) null else jobs.blocker(s, it),
                        )
                    },
            )
        }
}
