package finlife.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FinanceTest {
    private val worker = careers.hire(life(age = 25), "helper")

    @Test
    fun `a loan is paid back in equal rates`() {
        val loan = Loan.annuity("Kredit", 10_000, 0.065, 5)
        assertEquals(19566.0, loan.monthly.cents.toDouble(), 2.0)
        val years = generateSequence(loan) { it.afterYear() }.count()
        assertEquals(5, years)
    }

    @Test
    fun `moving out costs rent and living costs`() {
        val moved = finances.moveTo(worker, "wg")
        val lines = budget.lines(moved).associate { it.label to it.monthly }
        assertEquals(Money.euros(-450), lines["Miete WG"])
        assertEquals(Money.euros(-350), lines["Lebensmittel & Alltag"])
    }

    @Test
    fun `buying needs equity and an income the bank trusts`() {
        val condo = finances.home("condo")
        assertNotNull(finances.homeBlocker(worker, condo))
        val rich = worker.copy(money = Money.euros(100_000))
        assertNotNull(finances.homeBlocker(rich, condo), "2000 brutto tragen keinen Baukredit")
        val wealthy = rich.copy(occupation = rich.occupation!!.copy(monthlyGross = 9000))
        val bought = finances.moveTo(wealthy, "condo")
        assertEquals(Money.euros(40_000), bought.money)
        assertEquals(Money.euros(160_000), bought.loans.single().balance)
    }

    @Test
    fun `paying cash needs the full price but no bank and no loan`() {
        val condo = finances.home("condo")
        val saver = worker.copy(money = Money.euros(219_000))
        assertNotNull(finances.homeBlocker(saver, condo, cash = true), "200.000 plus 10 % Nebenkosten")
        val rich = worker.copy(money = Money.euros(230_000))
        assertNull(finances.homeBlocker(rich, condo, cash = true), "bar fragt niemand die Bank")
        val bought = finances.moveTo(rich, "condo", cash = true)
        assertEquals(Money.euros(10_000), bought.money)
        assertTrue(bought.loans.isEmpty())
        assertNull(finances.debt(bought, condo))
    }

    @Test
    fun `selling the home settles its mortgage`() {
        val wealthy = worker.copy(money = Money.euros(100_000), occupation = worker.occupation!!.copy(monthlyGross = 9000))
        val back = finances.moveHome(finances.moveTo(wealthy, "condo"))
        assertTrue(back.loans.isEmpty())
        assertEquals(Money.euros(80_000), back.money, "Kaufnebenkosten sind weg")
    }

    @Test
    fun `a loan brings money now and a rate every month`() {
        assertNotNull(finances.loanBlocker(life(age = 25), finances.loanOffer("small")))
        val borrowed = finances.borrow(worker, "small")
        assertEquals(Money.euros(10_000), borrowed.money)
        assertTrue(budget.lines(borrowed).any { it.label == "Rate Kleinkredit" })
        assertFailsWith<RuleViolation> { finances.repay(borrowed.copy(money = Money.ZERO), 0) }
    }

    @Test
    fun `a car needs a license and money`() {
        assertNotNull(finances.carBlocker(life(age = 17).copy(money = Money.euros(9000)), finances.car("used")))
        assertNull(finances.carBlocker(worker.copy(money = Money.euros(9000)), finances.car("used")))
    }

    @Test
    fun `studying in another city moves you into a WG`() {
        val student = life(age = 19).copy(degrees = listOf(Degree("Abitur", 1.5, 18)))
        assertEquals("wg", careers.start(student, Track.STUDY, "cs").home)
    }
}

class CreditTest {
    private val worker = careers.hire(life(age = 25), "helper")

    @Test
    fun `the schufa sets the interest and a bad one closes the bank`() {
        val offer = finances.loanOffer("small")
        assertEquals(0.065, finances.offer(worker, offer).rate, 1e-9)
        assertEquals(0.115, finances.offer(worker.copy(creditScore = 50), offer).rate, 1e-9)
        assertEquals("Die Bank sagt nein: Deine Schufa ist zu schlecht.", finances.loanBlocker(worker.copy(creditScore = 30), offer))
    }

    @Test
    fun `an overdrawn account hurts the score, paying on time lifts it`() {
        val step = finlife.engine.year.LoanStep()
        val random = kotlin.random.Random(1)
        assertEquals(Credit.START + 2, step.apply(worker, random).creditScore)
        val broke = finances.borrow(worker, "small").copy(money = Money.euros(-500))
        assertEquals(Credit.START - 3 - 15, step.apply(broke, random).creditScore)
    }
}

class LandlordTest {
    private val rich =
        careers
            .hire(
                life(age = 30),
                "helper",
            ).let { it.copy(money = Money.euros(300_000), occupation = it.occupation!!.copy(monthlyGross = 9000)) }

    @Test
    fun `a home bought to let brings rent, costs Hausgeld and is taxed`() {
        val landlord = finances.buyToLet(rich, "condo", cash = true)
        assertEquals(null, landlord.home)
        assertEquals(Money.euros(80_000), landlord.money)
        val lines =
            budget.lines(landlord).associate { it.label to it.monthly } +
                RentalIncome(testContent, financeRules).lines(landlord).associate { it.label to it.monthly }
        assertEquals(Money.euros(667), lines["Mieteinnahmen Wohnung"])
        assertEquals(Money.euros(-300), lines["Hausgeld Wohnung (vermietet)"])
        assertEquals(Money.euros(-92), lines["Steuer auf Miete Wohnung"])
        assertNotNull(finances.letBlocker(landlord, finances.home("condo")))
        val sold = finances.sellRental(landlord.copy(priceLevel = 1.5), "condo")
        assertEquals(Money.euros(380_000), sold.money, "Wertsteigerung mit den Preisen")
    }

    @Test
    fun `moving out can keep the old home and let it`() {
        val owner = finances.moveTo(rich, "condo", cash = true)
        val moved = finances.moveTo(owner, "wg", letOld = true)
        assertEquals(listOf(Rental("condo")), moved.rentals)
        assertEquals(owner.money, moved.money)
    }
}
