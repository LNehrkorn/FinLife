package finlife.engine

import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/** German grades, 1.0 (best) to 6.0. */
object Grades {
    fun round(grade: Double) = (grade * 10).roundToInt() / 10.0

    fun format(grade: Double) = String.format(Locale.GERMANY, "%.1f", grade)

    /** This year's report: brains and effort help, lasting stress hurts, a bit of luck on top. */
    fun yearly(
        state: GameState,
        random: Random,
    ): Double {
        val score =
            state.stats[Stat.INTELLIGENCE] + state.effort * 4 - (state.stats[Stat.STRESS] - 40).coerceAtLeast(0) / 2 +
                random.nextInt(-8, 9)
        return round((5.6 - score / 20.0).coerceIn(1.0, 6.0))
    }

    fun tone(grade: Double) =
        when {
            grade <= 2.0 -> Tone.GOOD
            grade > 4.0 -> Tone.BAD
            else -> Tone.NEUTRAL
        }
}
