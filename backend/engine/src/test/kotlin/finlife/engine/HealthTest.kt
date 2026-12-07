package finlife.engine

import finlife.engine.year.IllnessStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HealthTest {
    private val flu =
        Illness(
            "flu",
            "Grippe",
            "Grippe!",
            1.0,
            cost = 1000,
            effects = mapOf(Stat.HEALTH to -4),
            untreated =
                mapOf(
                    Stat.HEALTH to -10,
                ),
        )
    private val content =
        testContent.copy(
            illnesses = listOf(flu),
            insurance = listOf(InsurancePlan("none", "Keine", "", 0, 1.0), InsurancePlan("basic", "Basis", "", 90, 0.3)),
        )
    private val doctor = Doctor(content)
    private val step = IllnessStep(content, doctor)
    private val adult = life(age = 30).copy(money = Money.euros(5000))

    @Test
    fun `the insurance decides the share you pay`() {
        val sick = step.apply(adult, Random(1))
        assertEquals(listOf("flu"), sick.illnesses)
        assertEquals(300, doctor.cost(sick, flu))
        val treated = doctor.treat(sick, "flu")
        assertEquals(Money.euros(4700), treated.money)
        assertTrue(treated.illnesses.isEmpty())
        assertEquals(1000, doctor.cost(doctor.insure(sick, "none"), flu))
    }

    @Test
    fun `children are insured through their parents`() {
        val child = life(age = 8)
        assertEquals(0, doctor.cost(child, flu))
        assertTrue(InsuranceCost(doctor).lines(child).isEmpty())
        assertFailsWith<RuleViolation> { doctor.insure(child, "none") }
        assertEquals(Money.euros(-90), InsuranceCost(doctor).lines(adult).single().monthly)
    }

    @Test
    fun `untreated illnesses get worse`() {
        val sick = adult.copy(illnesses = listOf("flu"))
        val health = sick.stats[Stat.HEALTH]
        val next = step.apply(sick, Random(1))
        assertEquals(health - 10 - 4, next.stats[Stat.HEALTH], "schlimmer geworden und gleich wieder angesteckt")
    }

    @Test
    fun `a check up once a year`() {
        val checked = doctor.checkUp(adult)
        assertEquals(Money.euros(5000 - 36), checked.money)
        assertFailsWith<RuleViolation> { doctor.checkUp(checked) }
    }
}
