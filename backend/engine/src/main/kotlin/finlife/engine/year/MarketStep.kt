package finlife.engine.year

import finlife.engine.GameState
import finlife.engine.Grades
import finlife.engine.Investments
import finlife.engine.Money
import finlife.engine.ProductKind
import finlife.engine.Tone
import finlife.engine.nextYear
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.random.Random

/** A stock market year: new prices, savings plans bought, dividends and interest paid, taxed above the allowance. */
class MarketStep(
    private val investments: Investments,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val rules = investments.rules
        val before = investments.market(state)
        val (market, crash) = rules.nextYear(before, random)
        val planned = state.plans.values.sumOf { it * 12L * 100 }
        val bought =
            state.plans.entries.fold(state.copy(market = market)) { s, (id, monthly) ->
                s.copy(holdings = s.holdings + (id to investments.add(s, id, monthly * 12L * 100)))
            }
        val payouts =
            state.holdings.entries.sumOf { (id, h) ->
                val p = rules.product(id)
                val rate = if (p.kind == ProductKind.CASH) rules.regime(before.regime).cashRate else p.dividend
                (h.units * before.price(id) * rate).roundToLong()
            }
        val (taxed, tax) = with(investments) { bought.capitalTax(payouts) }
        val paid = taxed.copy(money = taxed.money + Money(payouts - tax))
        if (state.holdings.isEmpty() && state.plans.isEmpty()) return paid
        val old = investments.depotValue(state)
        val new = investments.depotValue(paid)
        val growth = if (old + planned > 0) (new - old - planned) * 100.0 / (old + planned) else 0.0
        val bankrupt =
            state.holdings.keys
                .filter { before.price(it) > 0 && market.price(it) == 0L }
                .map { rules.product(it).name }
        return paid
            .log(
                "Börsenjahr (${rules.regime(market.regime).name}): Dein Depot ist ${new / 100} € wert, " +
                    "${Grades.format(abs(growth))} % ${if (growth >= 0) "Plus" else "Minus"}" +
                    (if (payouts > 0) ", dazu ${(payouts - tax) / 100} € Zinsen und Dividenden." else "."),
                if (growth >= 0) Tone.GOOD else Tone.BAD,
            ).let { if (crash) it.log("Börsencrash! Die Kurse brechen weltweit ein.", Tone.BAD) else it }
            .let { s -> bankrupt.fold(s) { acc, name -> acc.log("$name ist pleite. Die Aktien sind wertlos.", Tone.BAD) } }
    }
}
