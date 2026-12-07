package finlife.engine.year

import finlife.engine.GameState
import finlife.engine.Investments
import finlife.engine.Pensions
import kotlin.random.Random

/** Pension points for this year's gross, and a year of growth for private contracts. Runs after the market moved. */
class PensionStep(
    private val pensions: Pensions,
    private val investments: Investments,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val points = if (state.retiredAt == null) pensions.yearlyPoints(state) else 0.0
        val market = investments.market(state)
        val provisions =
            state.provisions.mapValues { (id, p) ->
                val product = pensions.rules.product(id)
                val history = product.fund?.let { market.prices.getValue(it) }.orEmpty()
                val growth = if (history.size > 1) history.last().toDouble() / history[history.size - 2] - 1 else 0.0
                pensions.grow(product, p, growth)
            }
        return state.copy(pensionPoints = state.pensionPoints + points, provisions = provisions)
    }
}
