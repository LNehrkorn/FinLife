package finlife.engine

import finlife.engine.year.PensionStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PensionTest {
    private val insurance =
        ProvisionProduct("ins", "Privatrente", "", ProvisionKind.INSURANCE, costShare = 0.12, rate = 0.01, surrender = 0.7)
    private val depot =
        ProvisionProduct(
            "depot",
            "Vorsorgedepot",
            "",
            ProvisionKind.DEPOT,
            bonusRate = 0.2,
            bonusCap = 1800,
            minYearly = 120,
            fund = "world",
        )
    private val pensions = Pensions(PensionRules(45_000, 40, 67, 63, 0.036, 20, listOf(insurance, depot)), careers, taxes)
    private val market =
        Investments(
            MarketRules(
                listOf(Regime("n", "Normal", 0.0, 0.0, 1.0, 0.0)),
                0.0,
                0.0,
                listOf(Product("world", "Welt", "", ProductKind.FUND, 100)),
            ),
            taxes,
        )
    private val worker =
        careers.hire(life(age = 30), "helper").let {
            it.copy(occupation = it.occupation!!.copy(monthlyGross = 3750))
        }

    @Test
    fun `an average income earns one point a year`() {
        assertEquals(1.0, PensionStep(pensions, market).apply(worker, Random(1)).pensionPoints, 0.001)
    }

    @Test
    fun `retiring early costs a deduction`() {
        assertEquals(1800, pensions.pension(45.0, 67, 1.0))
        assertEquals(1541, pensions.pension(45.0, 63, 1.0))
        assertEquals(2700, pensions.pension(45.0, 67, 1.5), "Renten steigen mit den Preisen")
        assertTrue(pensions.retireBlocker(worker) != null)
    }

    @Test
    fun `the subsidised depot beats the expensive insurance`() {
        assertEquals(105_600L, pensions.grow(insurance, Provision(100, 0), 0.0).valueCents)
        assertEquals(144_000L, pensions.grow(depot, Provision(100, 0), 0.0).valueCents)
    }

    @Test
    fun `only the insurance can be cancelled, at a loss`() {
        val saver =
            pensions.provide(pensions.provide(worker, "ins", 100), "depot", 100).let {
                it.copy(provisions = it.provisions.mapValues { (_, p) -> p.copy(valueCents = 100_000) })
            }
        assertEquals(worker.money + Money.euros(700), pensions.cancel(saver, "ins").money)
        assertFailsWith<RuleViolation> { pensions.cancel(saver, "depot") }
    }

    @Test
    fun `in retirement the pension and payouts replace the salary`() {
        val old =
            worker.copy(age = 67, pensionPoints = 45.0, provisions = mapOf("depot" to Provision(100, 24_000_000)))
        val retired = pensions.retire(old, Payout.PLAN)
        assertEquals(null, retired.occupation)
        val lines = PensionPay(pensions, taxes).lines(retired).associate { it.label to it.monthly }
        assertEquals(Money.euros(1800), lines["Gesetzliche Rente (brutto)"])
        assertEquals(Money.euros(1000), lines["Auszahlung Vorsorgedepot"])
        assertTrue(budget.lines(retired).none { it.label == "Bürgergeld" })
        val lump = pensions.retire(old, Payout.LUMP_SUM)
        assertTrue(lump.provisions.isEmpty())
        assertTrue(lump.money > old.money + Money.euros(150_000))
    }
}
