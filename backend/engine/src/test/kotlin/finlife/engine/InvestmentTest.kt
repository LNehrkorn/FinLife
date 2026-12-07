package finlife.engine

import finlife.engine.year.MarketStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class InvestmentTest {
    private val rules =
        MarketRules(
            listOf(Regime("normal", "Normal", 0.07, 0.13, 0.75, 0.02), Regime("crisis", "Rezession", -0.1, 0.2, 0.5, 0.0)),
            0.04,
            -0.3,
            listOf(
                Product("cash", "Tagesgeld", "", ProductKind.CASH, 1),
                Product("world", "Welt", "", ProductKind.FUND, 100, beta = 1.0, volatility = 0.02),
                Product("moon", "Mondflug", "", ProductKind.STOCK, 10, beta = 2.0, volatility = 0.5, bankruptcy = 1.0),
            ),
        )
    private val investments = Investments(rules, taxes)
    private val adult = life(age = 20).copy(money = Money.euros(10_000))

    @Test
    fun `the market is reproducible from the seed and cash keeps its price`() {
        val a = rules.nextYear(rules.start(), Random(7))
        val b = rules.nextYear(rules.start(), Random(7))
        assertEquals(a, b)
        assertEquals(100L, a.first.price("cash"))
        assertEquals(0L, a.first.price("moon"), "sichere Pleite")
    }

    @Test
    fun `a depot opens at 16`() {
        assertNotNull(investments.blocker(life(age = 15), rules.product("world")))
        assertFailsWith<RuleViolation> { investments.buy(adult, "world", 20_000) }
    }

    @Test
    fun `gains above the allowance pay Abgeltungsteuer`() {
        val bought = investments.buy(adult, "world", 5000)
        assertEquals(Money.euros(5000), bought.money)
        val doubled = bought.copy(market = rules.start().let { it.copy(prices = it.prices + ("world" to listOf(10_000L, 20_000L))) })
        val sold = investments.sell(doubled, "world", 100_000)
        // 5000 € gain, 1000 € free, 4000 × 25 % × 1,055 = 1055 € tax
        assertEquals(Money.euros(5000 + 10_000 - 1055), sold.money)
        assertTrue(sold.holdings.isEmpty())
        assertEquals(1000, sold.allowanceUsed)
    }

    @Test
    fun `savings plans buy every year and cash earns interest`() {
        val saver = investments.plan(investments.buy(adult, "cash", 1000), "world", 100)
        assertEquals(Money.euros(-100), SavingsPlans(rules).lines(saver).single().monthly)
        val next = MarketStep(investments).apply(saver, Random(1))
        assertEquals(120_000L, next.holdings.getValue("world").investedCents)
        assertEquals(Money.euros(9000 + 20), next.money, "2 % Zins auf 1000 €, steuerfrei im Freibetrag")
    }
}
