package finlife.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class InheritanceTest {
    private val market = MarketRules(listOf(Regime("normal", "Normal", 0.07, 0.1, 1.0, 0.02)), 0.0, 0.0, emptyList())
    private val inheritance = Inheritance(testContent, finances, Investments(market, taxes), Businesses(testContent), factory)
    private val old =
        life(age = 70).let { s ->
            s.copy(
                money = Money.euros(1_000_000),
                people =
                    s.people +
                        Person(10, "Lea Berger", Role.CHILD, true, 40, 70, 1) +
                        Person(11, "Tom Berger", Role.CHILD, false, 12, 70, 2) +
                        Person(12, "Eva Berger", Role.SPOUSE, true, 68, 80, 3, income = 1500),
            )
        }

    @Test
    fun `children share the estate, above the allowance it is taxed`() {
        val shares = inheritance.shares(old)
        assertEquals(Share(Money.euros(500_000), Money.euros(11_000)), shares[10])
        val testament = inheritance.bequeath(old, 11)
        assertEquals(Money.ZERO, inheritance.shares(testament).getValue(10).gross)
        assertEquals(Money.euros(1_000_000), inheritance.shares(testament).getValue(11).gross)
        assertFailsWith<RuleViolation> { inheritance.bequeath(old, 12) }
    }

    @Test
    fun `after death you play on as a child, in the same economy`() {
        assertFailsWith<RuleViolation> { inheritance.continueAs(old, 11) }
        val dead = old.copy(alive = false, priceLevel = 1.3)
        val tom = inheritance.continueAs(dead, 11, seed = 5)
        assertEquals("Tom Berger", tom.name)
        assertEquals(12, tom.age)
        assertEquals(Money.euros(500_000), tom.money, "unter dem mitwachsenden Freibetrag")
        assertEquals(1.3, tom.priceLevel)
        assertTrue(tom.school?.schoolId in setOf("gym", "haupt"))
        assertEquals(setOf(Role.SIBLING, Role.MOTHER), tom.people.map { it.role }.toSet())
        assertEquals(1, tom.ancestors.size)
        assertTrue(tom.alive)
        val lea = inheritance.continueAs(dead, 10, seed = 5)
        assertEquals(listOf("Abitur"), lea.degrees.map { it.name })
    }
}
