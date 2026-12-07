package finlife.engine

import kotlin.math.roundToLong

/** Units of one product and what was paid for them in total. */
data class Holding(
    val units: Double,
    val investedCents: Long,
)

private const val MIN_AGE = 16

/** Buying, selling and savings plans, with Abgeltungsteuer on gains above the yearly allowance. */
class Investments(
    val rules: MarketRules,
    private val taxes: TaxRules,
) {
    fun market(state: GameState) = state.market ?: rules.start()

    fun value(
        state: GameState,
        id: String,
    ) = state.holdings[id]?.let { (it.units * market(state).price(id)).roundToLong() } ?: 0L

    fun depotValue(state: GameState) = state.holdings.keys.sumOf { value(state, it) }

    /** Why [product] cannot be traded at all right now, or null. */
    fun blocker(
        state: GameState,
        product: Product,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.age < MIN_AGE -> "Ein Depot gibt es ab $MIN_AGE Jahren."
        market(state).price(product.id) == 0L -> "Insolvent, nicht mehr handelbar."
        else -> null
    }

    fun buy(
        state: GameState,
        id: String,
        euros: Int,
    ): GameState {
        val product = rules.product(id)
        blocker(state, product)?.let { throw RuleViolation(it) }
        rule(euros > 0) { "Betrag fehlt." }
        rule(state.money >= Money.euros(euros)) { "Nicht genug Geld auf dem Konto." }
        return state
            .copy(money = state.money - Money.euros(euros), holdings = state.holdings + (id to add(state, id, euros * 100L)))
            .log("Für $euros € ${product.name} gekauft.")
    }

    /** Sells up to [euros] worth, everything if that is more than the holding. */
    fun sell(
        state: GameState,
        id: String,
        euros: Int,
    ): GameState {
        val holding = state.holdings[id] ?: throw RuleViolation("Davon hast du nichts.")
        val value = value(state, id)
        val proceeds = minOf(euros * 100L, value)
        rule(proceeds > 0) { "Das ist nichts mehr wert." }
        val share = proceeds.toDouble() / value
        val (taxed, tax) = state.capitalTax(proceeds - (holding.investedCents * share).roundToLong())
        val rest = Holding(holding.units * (1 - share), (holding.investedCents * (1 - share)).roundToLong())
        return taxed
            .copy(
                money = taxed.money + Money(proceeds - tax),
                holdings = if (share >= 0.999) state.holdings - id else state.holdings + (id to rest),
            ).log("${rules.product(id).name} für ${proceeds / 100} € verkauft" + if (tax > 0) ", ${tax / 100} € Abgeltungsteuer." else ".")
    }

    fun plan(
        state: GameState,
        id: String,
        monthly: Int,
    ): GameState {
        val product = rules.product(id)
        blocker(state, product)?.let { throw RuleViolation(it) }
        return if (monthly <= 0) {
            state.copy(plans = state.plans - id).log("Sparplan für ${product.name} beendet.")
        } else {
            state.copy(plans = state.plans + (id to monthly)).log("Sparplan: $monthly € im Monat in ${product.name}.")
        }
    }

    fun add(
        state: GameState,
        id: String,
        cents: Long,
    ): Holding {
        val old = state.holdings[id] ?: Holding(0.0, 0)
        return Holding(old.units + cents.toDouble() / market(state).price(id), old.investedCents + cents)
    }

    /** Abgeltungsteuer plus Soli on the gain above what is left of this year's allowance; returns the state and the tax. */
    fun GameState.capitalTax(gainCents: Long): Pair<GameState, Long> {
        if (gainCents <= 0) return this to 0
        val free = minOf(gainCents, (taxes.saverAllowance - allowanceUsed) * 100L)
        val tax = ((gainCents - free) * taxes.capitalRate * (1 + taxes.soliRate)).roundToLong()
        return copy(allowanceUsed = allowanceUsed + (free / 100).toInt()) to tax
    }
}

/** Monthly savings plans leave the account like any other cost. */
class SavingsPlans(
    private val rules: MarketRules,
) : BudgetSource {
    override fun lines(state: GameState) =
        state.plans.map { (id, monthly) -> BudgetLine("Sparplan ${rules.product(id).name}", Money.euros(-monthly), LineKind.SAVING) }
}
