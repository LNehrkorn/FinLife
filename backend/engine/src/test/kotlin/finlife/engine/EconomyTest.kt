package finlife.engine

import finlife.engine.year.EconomyStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EconomyTest {
    private val rules =
        MarketRules(
            listOf(
                Regime("normal", "Normal", 0.07, 0.13, 0.75, 0.02, inflation = 0.02),
                Regime("recession", "Rezession", -0.1, 0.2, 0.5, 0.0, inflation = 0.0, layoffChance = 1.0),
            ),
            0.0,
            0.0,
            listOf(Product("cash", "Tagesgeld", "", ProductKind.CASH, 1)),
        )
    private val step = EconomyStep(rules, people)
    private val worker = careers.hire(life(age = 30), "helper")

    @Test
    fun `prices and wages rise with inflation, rents and benefits follow the price level`() {
        val after = step.apply(worker.copy(market = rules.start()), Random(1))
        assertTrue(after.priceLevel in 1.0..1.04)
        assertTrue(after.occupation!!.monthlyGross > 2000)
        val doubled = worker.copy(priceLevel = 2.0)
        val lines = budget.lines(finances.moveTo(doubled, "wg")).associate { it.label to it.monthly }
        assertEquals(Money.euros(-900), lines["Miete WG"])
        assertEquals(4000, careers.hire(doubled, "helper").occupation!!.monthlyGross)
    }

    @Test
    fun `a recession can cost the job`() {
        val market = rules.start().copy(regime = "recession")
        val after = step.apply(worker.copy(market = market), Random(1))
        assertNull(after.occupation)
        assertEquals(Milestone.JOB_END, after.feed.last().milestone)
    }
}
