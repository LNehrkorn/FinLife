package finlife.engine.year

import finlife.engine.Budget
import finlife.engine.Careers
import finlife.engine.Decision
import finlife.engine.Degree
import finlife.engine.Enrollment
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.Grades
import finlife.engine.Milestone
import finlife.engine.Money
import finlife.engine.Mortality
import finlife.engine.PeopleFactory
import finlife.engine.Relationships
import finlife.engine.Role
import finlife.engine.Schedule
import finlife.engine.School
import finlife.engine.Stat
import finlife.engine.TaxRules
import finlife.engine.Tone
import finlife.engine.chance
import finlife.engine.credit
import finlife.engine.newCircle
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

/** The yearly tax summary in the feed, once there is a taxed income. */
class TaxReportStep(
    private val careers: Careers,
    private val taxes: TaxRules,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val gross = careers.monthlyGross(state)
        if (gross == 0) return state
        val tax = (taxes.incomeTax(gross) + taxes.soli(gross)) * 12
        return state.log("Steuerbilanz: ${gross * 12} € brutto, davon ${taxes.social(gross) * 12} € Sozialabgaben und $tax € Steuern.")
    }
}

/** A year of loan rates: the rates were paid with the budget, here the debt shrinks. The Schufa remembers how it went. */
class LoanStep : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val paid =
            state.loans.fold(state.copy(loans = emptyList())) { s, loan ->
                loan.afterYear()?.let { s.copy(loans = s.loans + it) }
                    ?: s.credit(3).log("${loan.name} ist abbezahlt!", Tone.GOOD, Milestone.DEBT_FREE)
            }
        return when {
            state.age < 18 -> paid
            state.money < Money.ZERO && state.loans.isNotEmpty() ->
                paid.credit(-15).log("Raten geplatzt: Das Konto ist im Minus. Die Schufa vermerkt den Zahlungsausfall.", Tone.BAD)
            state.money < Money.ZERO -> paid.credit(-6).log("Dein Konto ist im Minus. Das schadet deiner Schufa.", Tone.BAD)
            else -> paid.credit(2)
        }
    }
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
private const val CHEAT_BOND = 40
private const val CHEAT_CHANCE = 0.08

class PeopleStep : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState =
        state.people.fold(state.copy(people = emptyList())) { s, p ->
            val aged = p.copy(age = p.age + 1).bondedBy(if (p.role.family) -2 else -5)
            when {
                p.role.parent && random.chance(Mortality.chance(aged.age, 60)) ->
                    s
                        .affect(
                            mapOf(Stat.HAPPINESS to -10),
                        ).log("${p.name} ist mit ${aged.age} Jahren gestorben.", Tone.BAD)
                p.role == Role.FRIEND && aged.bond < 10 ->
                    s.log("Du und ${p.firstName} habt euch aus den Augen verloren.")
                p.role.partner && aged.bond < 10 ->
                    Relationships.breakUp(s.copy(people = s.people + aged), aged, "${p.firstName} hat genug und trennt sich von dir.")
                p.role.partner && aged.bond < CHEAT_BOND && random.chance(CHEAT_CHANCE) ->
                    s
                        .copy(people = s.people + aged.bondedBy(-20))
                        .affect(mapOf(Stat.HAPPINESS to -12, Stat.STRESS to 8))
                        .log("${p.firstName} ist dir fremdgegangen. Du kannst verzeihen oder Schluss machen.", Tone.BAD)
                else -> s.copy(people = s.people + aged)
            }
        }
}

/** Yearly report, graduation, and the next school as far as the grades allow. */
class SchoolStep(
    private val content: GameContent,
    private val factory: PeopleFactory,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val reported = state.school?.let { report(state, it, random) } ?: state
        val current = reported.school?.let { content.school(it.schoolId) }
        current?.takeIf { reported.age <= it.untilAge }?.let { return reported.affect(it.yearlyEffects) }
        val average = reported.school?.average ?: 6.0
        val left = current?.let { graduate(reported, it, average) } ?: reported
        val next = content.schools.filter { it.fromAge == state.age && average <= it.maxEntryGrade }.minByOrNull { it.maxEntryGrade }
        return when {
            next != null ->
                left
                    .copy(
                        school = Enrollment(next.id),
                    ).log(next.text, milestone = Milestone.SCHOOL)
                    .newCircle(Role.CLASSMATE, next.classmates, factory, random)
            current != null -> left.newCircle(Role.CLASSMATE, 0, factory, random)
            else -> left
        }
    }

    private fun report(
        state: GameState,
        enrollment: Enrollment,
        random: Random,
    ): GameState {
        val grade = Grades.yearly(state, random)
        return state
            .copy(school = enrollment.copy(grades = enrollment.grades + grade))
            .log("Zeugnis: Notenschnitt ${Grades.format(grade)}.", Grades.tone(grade))
    }

    private fun graduate(
        state: GameState,
        school: School,
        average: Double,
    ): GameState {
        val left = state.copy(school = null)
        return when {
            school.degree == null -> left
            average <= 4.0 ->
                left
                    .copy(degrees = left.degrees + Degree(school.degree, average, state.age))
                    .log("${school.degree} geschafft, Abschlussnote ${Grades.format(average)}!", Tone.GOOD, Milestone.DEGREE)
            else -> left.log("Ohne Abschluss von der ${school.name} abgegangen.", Tone.BAD, Milestone.DEGREE)
        }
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
    ) = state.copy(timeLeft = schedule.timePerYear(state), uses = emptyMap(), effort = 0, allowanceUsed = 0)
}

/** Up to two situations a year that wait for the player's answer. */
class ChoiceStep(
    private val content: GameContent,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ) = content.choices
        .filter { state.age in it.minAge..it.maxAge && (!it.school || state.school != null) && random.chance(it.chance) }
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
