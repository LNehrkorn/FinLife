package finlife.engine.year

import finlife.engine.Businesses
import finlife.engine.GameState
import finlife.engine.Milestone
import finlife.engine.Money
import finlife.engine.TaxRules
import finlife.engine.Tone
import finlife.engine.credit
import finlife.engine.gaussian
import kotlin.random.Random

/** Loss years in a row with an empty account that end in insolvency. */
private const val INSOLVENT_AFTER = 2

/** A year as your own boss: profit or loss depends on talent, effort, staff, luck and the economy; profit is taxed as income. */
class BusinessStep(
    private val businesses: Businesses,
    private val taxes: TaxRules,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val business = state.business ?: return state
        val type = businesses.type(business.type)
        val economy =
            when (state.market?.regime) {
                "boom" -> 1.15
                "recession" -> 0.8
                else -> 1.0
            }
        val profit = businesses.profit(state, economy * (1 + type.volatility * random.gaussian()).coerceAtLeast(0.1))
        val tax = if (profit > 0) (taxes.incomeTax(profit / 12) + taxes.soli(profit / 12)) * 12 else 0
        val losses = if (profit < 0) business.losses + 1 else 0
        val booked =
            state
                .copy(money = state.money + Money.euros(profit - tax), business = business.copy(lastProfit = profit, losses = losses))
                .log(
                    if (profit >= 0) {
                        "Firmenjahr ${type.name}: $profit € Gewinn, davon $tax € Steuern."
                    } else {
                        "Firmenjahr ${type.name}: ${-profit} € Verlust."
                    },
                    if (profit >= 0) Tone.GOOD else Tone.BAD,
                )
        if (losses < INSOLVENT_AFTER || booked.money >= Money.ZERO) return booked
        return booked
            .copy(business = null)
            .credit(-30)
            .log("Insolvenz: ${type.name} ist pleite. Die Schufa vergisst das so schnell nicht.", Tone.BAD, Milestone.JOB_END)
    }
}
