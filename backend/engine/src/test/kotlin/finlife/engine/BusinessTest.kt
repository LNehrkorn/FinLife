package finlife.engine

import finlife.engine.year.BusinessStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BusinessTest {
    private val content =
        testContent.copy(
            businesses =
                listOf(
                    BusinessType("shop", "Laden", "", 10_000, 50, 30_000, 50_000, 2000, 3, 0.0),
                    BusinessType("burn", "Startup", "", 1000, 60, -50_000, 0, 0, 0, 0.0),
                ),
        )
    private val businesses = Businesses(content)
    private val step = BusinessStep(businesses, taxes)
    private val founder = life(age = 25).copy(money = Money.euros(20_000))

    @Test
    fun `a company costs start capital, binds time and replaces the Bürgergeld`() {
        val founded = businesses.found(founder, "shop")
        assertEquals(Money.euros(10_000), founded.money)
        assertEquals(50, Schedule(content, careers).occupiedHours(founded))
        assertTrue(budget.lines(founded).none { it.label == "Bürgergeld" })
        assertNotNull(businesses.blocker(founded, businesses.type("shop")))
    }

    @Test
    fun `employees bring revenue but cost wages, profit is taxed`() {
        val founded = businesses.staff(businesses.found(founder, "shop"), 1)
        val talent = 0.6 + founded.stats[Stat.INTELLIGENCE] / 250.0
        assertEquals(
            (30_000 + 50_000) * talent - 2000 * 12 * EMPLOYER_COSTS,
            businesses.profit(founded, 1.0).toDouble(),
            absoluteTolerance = 1.0,
        )
        val year = step.apply(founded, Random(1))
        assertTrue(year.money > founded.money)
        assertEquals(year.business!!.lastProfit * 3, businesses.value(year))
    }

    @Test
    fun `two loss years with an empty account end in insolvency`() {
        val broke = businesses.found(founder.copy(money = Money.euros(1000)), "burn")
        val first = step.apply(broke, Random(1))
        assertNotNull(first.business)
        val second = step.apply(first, Random(2))
        assertNull(second.business)
        assertEquals(Credit.START - 30, second.creditScore)
    }
}
