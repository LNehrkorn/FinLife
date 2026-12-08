package finlife.engine.year

import finlife.engine.Apprenticeship
import finlife.engine.Careers
import finlife.engine.Degree
import finlife.engine.GameState
import finlife.engine.Grades
import finlife.engine.Milestone
import finlife.engine.Occupation
import finlife.engine.PeopleFactory
import finlife.engine.Profession
import finlife.engine.Role
import finlife.engine.Stat
import finlife.engine.Study
import finlife.engine.Tone
import finlife.engine.Track
import finlife.engine.chance
import finlife.engine.newCircle
import kotlin.math.roundToInt
import kotlin.random.Random

private const val RAISE = 1.03
private const val PROMOTION_RAISE = 1.08

/** A year of training, studies or work: grades and degrees, or hidden performance with raises, promotions and dismissals. */
class CareerStep(
    private val careers: Careers,
    private val factory: PeopleFactory,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val o = state.occupation ?: return state
        return when (val path = careers.path(o.track, o.id)) {
            is Profession -> work(state, o, path, random)
            is Apprenticeship ->
                train(state, o, path.years, path.degree, "Berufsschule", random) {
                    careers
                        .start(
                            it,
                            Track.JOB,
                            path.profession,
                            random,
                        ).log("Dein Ausbildungsbetrieb übernimmt dich.", Tone.GOOD, Milestone.JOB)
                }
            is Study -> train(state, o, path.years, path.degree, "Prüfungen", random) { it }
        }
    }

    private fun train(
        state: GameState,
        o: Occupation,
        years: Int,
        degree: String,
        exam: String,
        random: Random,
        onDegree: (GameState) -> GameState,
    ): GameState {
        val grade = Grades.yearly(state, random).coerceAtMost(5.0)
        val graded =
            state
                .copy(
                    occupation = o.copy(grades = o.grades + grade),
                ).log("$exam: Note ${Grades.format(grade)}.", Grades.tone(grade))
        if (state.age - o.since < years) return graded
        val average = Grades.round((o.grades + grade).average())
        val done = graded.copy(occupation = null)
        return if (average <= 4.0) {
            onDegree(
                done
                    .copy(degrees = state.degrees + Degree(degree, average, state.age))
                    .log("$degree geschafft, Abschlussnote ${Grades.format(average)}!", Tone.GOOD, Milestone.DEGREE),
            )
        } else {
            done.log("Abschlussprüfung nicht bestanden. Das war's leider mit $degree.", Tone.BAD, Milestone.DEGREE)
        }
    }

    private fun work(
        state: GameState,
        o: Occupation,
        job: Profession,
        random: Random,
    ): GameState {
        val stats = state.stats
        val score =
            stats[Stat.INTELLIGENCE] * 0.3 + stats[Stat.HEALTH] * 0.2 + (100 - stats[Stat.STRESS]) * 0.3 + state.effort * 5 +
                (if (o.overtime) 10 else 0) + random.nextInt(-15, 16)
        val performance = (o.performance + score.roundToInt().coerceIn(0, 100)) / 2
        val worked =
            state
                .copy(experience = state.experience + (job.id to (state.experience[job.id] ?: 0) + 1))
                .affect(job.yearlyEffects + if (o.overtime) mapOf(Stat.STRESS to 5) else emptyMap())
        val rated = o.copy(performance = performance)
        return when {
            performance >= 65 && o.level < job.levels.lastIndex && random.chance(0.5) -> {
                val level = job.levels[o.level + 1]
                val gross = maxOf((o.monthlyGross * PROMOTION_RAISE).roundToInt(), level.monthlyGross)
                worked
                    .copy(
                        occupation = rated.copy(level = o.level + 1, monthlyGross = gross),
                    ).log("Beförderung! Du bist jetzt ${level.title}.", Tone.GOOD, Milestone.PROMOTION)
            }
            performance >= 50 && o.monthlyGross < ceiling(job, o.level) ->
                worked
                    .copy(occupation = rated.copy(monthlyGross = minOf((o.monthlyGross * RAISE).roundToInt(), ceiling(job, o.level))))
                    .log("Gehaltserhöhung: plus 3 Prozent.", Tone.GOOD)
            performance < 30 && random.chance(0.5) ->
                worked
                    .copy(occupation = null)
                    .log("Gekündigt. Deine Leistung hat nicht gereicht.", Tone.BAD)
                    .newCircle(Role.COLLEAGUE, 0, factory, random)
            else -> worked.copy(occupation = rated)
        }
    }

    /** Raises stop at the next level's pay; on the top level a quarter above its base. */
    private fun ceiling(
        job: Profession,
        level: Int,
    ) = job.levels.getOrNull(level + 1)?.monthlyGross ?: (job.levels.last().monthlyGross * 1.25).roundToInt()
}
