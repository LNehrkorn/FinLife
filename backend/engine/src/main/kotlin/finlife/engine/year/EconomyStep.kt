package finlife.engine.year

import finlife.engine.GameState
import finlife.engine.Grades
import finlife.engine.MarketRules
import finlife.engine.Milestone
import finlife.engine.PeopleFactory
import finlife.engine.Role
import finlife.engine.Tone
import finlife.engine.Track
import finlife.engine.chance
import finlife.engine.gaussian
import finlife.engine.newCircle
import kotlin.math.roundToInt
import kotlin.random.Random

/** Spread of inflation around the phase's typical value. */
private const val INFLATION_NOISE = 0.006

/**
 * The economy follows the market phase the [MarketStep] just chose: prices and wages rise by its inflation,
 * and in a recession firms cut jobs.
 */
class EconomyStep(
    private val rules: MarketRules,
    private val factory: PeopleFactory,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val regime = rules.regime((state.market ?: return state).regime)
        val rate = (regime.inflation + INFLATION_NOISE * random.gaussian()).coerceAtLeast(-0.01)
        val job = state.occupation?.takeIf { it.track == Track.JOB }
        val priced =
            state.copy(
                priceLevel = state.priceLevel * (1 + rate),
                inflation = rate,
                occupation = job?.copy(monthlyGross = (job.monthlyGross * (1 + rate)).roundToInt()) ?: state.occupation,
            )
        val prices =
            if (rate <
                0
            ) {
                "Die Preise sinken um ${Grades.format(-rate * 100)} %."
            } else {
                "Die Preise steigen um ${Grades.format(rate * 100)} %."
            }
        val told =
            when {
                state.age < 16 -> priced
                regime.id == "recession" -> priced.log("Rezession: Firmen sparen und entlassen. $prices", Tone.BAD)
                regime.id == "boom" -> priced.log("Aufschwung: Die Wirtschaft brummt, Löhne ziehen an. $prices")
                else -> priced
            }
        return if (job != null && random.chance(regime.layoffChance)) {
            told
                .copy(occupation = null)
                .log("Betriebsbedingt gekündigt: Deine Firma streicht Stellen.", Tone.BAD, Milestone.JOB_END)
                .newCircle(Role.COLLEAGUE, 0, factory, random)
        } else {
            told
        }
    }
}
