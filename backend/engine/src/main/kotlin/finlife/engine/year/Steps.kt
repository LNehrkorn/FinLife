package finlife.engine.year

import finlife.engine.Budget
import finlife.engine.Decision
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.Money
import finlife.engine.Mortality
import finlife.engine.PeopleFactory
import finlife.engine.Role
import finlife.engine.Schedule
import finlife.engine.Stat
import finlife.engine.Tone
import finlife.engine.chance
import finlife.engine.nextId
import kotlin.random.Random

/** Twelve months of budget, plus what side jobs do to body and mind. */
class IncomeStep(
    private val content: GameContent,
    private val budget: Budget,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ) = state.sideJobs
        .map(content::sideJob)
        .fold(state.copy(money = state.money + budget.monthly(state) * 12)) { s, job -> s.affect(job.yearlyEffects) }
}

/** Birthday: life stages that start now announce themselves, all current stages apply their effects. */
class AgingStep(
    private val content: GameContent,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val older = state.copy(age = state.age + 1)
        return content.stagesAt(older.age).fold(older) { s, stage ->
            val affected = s.affect(stage.yearlyEffects)
            if (stage.fromAge == s.age && stage.text != null) affected.log(stage.text) else affected
        }
    }
}

/** Ages everyone, lets bonds fade, family members may die, friends drift away. */
class PeopleStep : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState =
        state.people.fold(state.copy(people = emptyList())) { s, p ->
            val aged = p.copy(age = p.age + 1).bondedBy(if (p.role.family) -2 else -5)
            when {
                p.role.family && p.role != Role.SIBLING && random.chance(Mortality.chance(aged.age, 60)) ->
                    s
                        .affect(
                            mapOf(Stat.HAPPINESS to -10),
                        ).log("${p.name} ist mit ${aged.age} Jahren gestorben.", Tone.BAD)
                p.role == Role.FRIEND && aged.bond < 10 ->
                    s.log("Du und ${p.firstName} habt euch aus den Augen verloren.")
                else -> s.copy(people = s.people + aged)
            }
        }
}

/** A new school brings new classmates; close ones stay as friends. */
class ClassmatesStep(
    private val content: GameContent,
    private val factory: PeopleFactory,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val starting = content.stages.filter { it.fromAge == state.age && it.classmates > 0 }
        val ended = content.stages.any { it.untilAge == state.age - 1 && it.classmates > 0 }
        if (starting.isEmpty() && !ended) return state
        val kept =
            state.people.mapNotNull {
                when {
                    it.role != Role.CLASSMATE -> it
                    it.bond >= 50 -> it.copy(role = Role.FRIEND)
                    else -> null
                }
            }
        val newcomers =
            (0 until starting.sumOf { it.classmates }).map {
                factory.create(random, kept.nextId() + it, Role.CLASSMATE, state.age + random.nextInt(-1, 2), 20)
            }
        return state.copy(people = kept + newcomers)
    }
}

/** Chance events such as a cold; more likely under stress. */
class EventStep(
    private val content: GameContent,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val stressFactor = 1 + (state.stats[Stat.STRESS] - 50).coerceAtLeast(0) / 50.0
        return content.events
            .filter { state.age >= it.minAge && random.chance(it.chance * stressFactor) }
            .fold(state) { s, event ->
                s.copy(money = s.money + Money.euros(event.money)).affect(event.effects).log(event.text, event.tone)
            }
    }
}

/** Stress drifts back to calm, but lasting stress costs happiness and health and can cost side jobs. */
class StressStep(
    private val content: GameContent,
    private val schedule: Schedule,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val stress = state.stats[Stat.STRESS]
        val strained =
            state.affect(
                mapOf(
                    Stat.STRESS to (15 - stress) * 3 / 10,
                    Stat.HAPPINESS to -(stress - 60).coerceAtLeast(0) / 5,
                    Stat.HEALTH to -(stress - 70).coerceAtLeast(0) / 6,
                ),
            )
        return generateSequence(strained) { s ->
            s.sideJobs.lastOrNull()?.takeIf { schedule.occupiedHours(s) > schedule.capacity(s) }?.let { job ->
                s
                    .copy(
                        sideJobs = s.sideJobs - job,
                    ).log("Zu viel auf einmal: Du gibst ${content.sideJob(job).name} auf.", Tone.BAD)
            }
        }.last()
    }
}

class MortalityStep : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val health = state.stats[Stat.HEALTH]
        return if (health == 0 || random.chance(Mortality.chance(state.age, health))) {
            state.copy(alive = false).log("Du bist mit ${state.age} Jahren gestorben.", Tone.BAD)
        } else {
            state
        }
    }
}

/** A year without any entry gets a calm line, so the feed never skips an age. */
class QuietYearStep(
    private val content: GameContent,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ) = if (state.feed.any { it.age == state.age }) {
        state
    } else {
        content.quietYears
            .filter { state.age in it.fromAge..it.untilAge }
            .randomOrNull(random)
            ?.let { state.log(it.text) } ?: state
    }
}

/** Fresh yearly time budget; repeated activities count from zero again. */
class NewYearStep(
    private val schedule: Schedule,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ) = state.copy(timeLeft = schedule.timePerYear(state), uses = emptyMap())
}

/** Up to two situations a year that wait for the player's answer. */
class ChoiceStep(
    private val content: GameContent,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ) = content.choices
        .filter { state.age in it.minAge..it.maxAge && random.chance(it.chance) }
        .shuffled(random)
        .take(2)
        .fold(state) { s, event ->
            val candidates = s.people.filter { it.role == event.person && it.bond >= event.minBond }
            val person = candidates.randomOrNull(random)
            if (event.person != null && person == null) return@fold s
            val id = (s.decisions.maxOfOrNull { it.id } ?: 0) + 1
            s.copy(decisions = s.decisions + Decision(id, event.id, event.text.replace("{name}", person?.firstName.orEmpty()), person?.id))
        }
}
