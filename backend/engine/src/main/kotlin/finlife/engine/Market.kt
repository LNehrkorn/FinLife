package finlife.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.random.Random

enum class ProductKind { FUND, STOCK, BOND, CASH }

/** A market phase: expected market return, its spread, how likely it lasts, and what Tagesgeld pays. */
data class Regime(
    override val id: String,
    val name: String,
    val marketReturn: Double,
    val volatility: Double,
    val stay: Double,
    val cashRate: Double,
    /** Yearly rise of prices and wages in this phase. */
    val inflation: Double = 0.02,
    /** Yearly chance to lose your job to cuts. */
    val layoffChance: Double = 0.0,
) : Identified

/**
 * Something to invest in. Yearly price return: [drift] + [beta] × market + own noise ([volatility]) − [dividend],
 * because the dividend is paid out. The noise is lifted by half its variance, so it spreads outcomes without eating the median. Cash keeps its price and pays the regime's interest.
 */
data class Product(
    override val id: String,
    val name: String,
    val description: String,
    val kind: ProductKind,
    val startPrice: Int,
    val beta: Double = 0.0,
    val volatility: Double = 0.0,
    val drift: Double = 0.0,
    val dividend: Double = 0.0,
    /** Yearly chance to go bankrupt: the price drops to zero for good. */
    val bankruptcy: Double = 0.0,
) : Identified

/** The simulated capital market, from content (markets.json). */
data class MarketRules(
    val regimes: List<Regime>,
    val crashChance: Double,
    val crashSize: Double,
    val products: List<Product>,
) {
    fun product(id: String) = products.find { it.id == id } ?: throw RuleViolation("Unbekanntes Wertpapier: $id")

    fun regime(id: String) = regimes.first { it.id == id }

    fun start() = Market(regimes.first().id, products.associate { it.id to listOf(it.startPrice * 100L) })
}

/** Phase and the yearly price history in cents per product, the last entry is today's price. */
data class Market(
    val regime: String,
    val prices: Map<String, List<Long>>,
) {
    fun price(id: String) = prices.getValue(id).last()
}

/** Normal distribution by Box–Muller. */
fun Random.gaussian() = sqrt(-2 * ln(1 - nextDouble())) * cos(2 * PI * nextDouble())

/** One year of the market: maybe a new phase, maybe a crash, new prices for everything. */
fun MarketRules.nextYear(
    market: Market,
    random: Random,
): Pair<Market, Boolean> {
    val current = regime(market.regime)
    val next = if (random.chance(current.stay)) current else regimes.filter { it != current }.random(random)
    val crash = random.chance(crashChance)
    val marketReturn = next.marketReturn + next.volatility * random.gaussian() + if (crash) crashSize else 0.0
    val prices =
        products.associate { p ->
            val history = market.prices[p.id] ?: listOf(p.startPrice * 100L)
            val old = history.last()
            val bankrupt = old == 0L || random.chance(p.bankruptcy)
            val change = p.drift + p.beta * marketReturn + p.volatility * (random.gaussian() + p.volatility / 2) - p.dividend
            val price =
                if (p.kind == ProductKind.CASH) {
                    old
                } else if (bankrupt) {
                    0
                } else {
                    (old * (1 + change).coerceAtLeast(0.05)).roundToLong()
                }
            p.id to history + price
        }
    return Market(next.id, prices) to crash
}
