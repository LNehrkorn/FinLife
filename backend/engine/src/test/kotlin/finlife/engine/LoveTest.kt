package finlife.engine

import finlife.engine.year.PeopleStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LoveTest {
    private val content =
        testContent.copy(
            socialActions =
                listOf(
                    SocialAction("ask", "Date", 16, 1, bond = 0, feedText = "", roles = setOf(Role.FRIEND), romance = Romance.ASK_OUT),
                    SocialAction("love", "Liebe", 18, 1, bond = 0, feedText = "", roles = setOf(Role.PARTNER), romance = Romance.LOVE),
                    SocialAction(
                        "safe",
                        "Verhütet",
                        18,
                        1,
                        bond = 0,
                        feedText = "",
                        roles = setOf(Role.PARTNER),
                        romance = Romance.SAFE_LOVE,
                    ),
                ),
        )
    private val love = Relationships(content, people)
    private val adult = life(age = 25)

    private fun with(
        role: Role,
        bond: Int,
        age: Int = 25,
    ) = adult.copy(people = adult.people + Person(9, "Alex Muster", role, !adult.female, age, bond, 1))

    @Test
    fun `a close friend says yes to a date, and then you are taken`() {
        val couple = love.interact(with(Role.FRIEND, 80), 9, "ask")
        assertEquals(Role.PARTNER, couple.person(9).role)
        val other = Person(10, "Kim Muster", Role.FRIEND, true, 25, 80, 1)
        assertFailsWith<RuleViolation> { love.interact(couple.copy(people = couple.people + other), 10, "ask") }
        assertFailsWith<RuleViolation> { love.interact(with(Role.FRIEND, 80, age = 15), 9, "ask") }
    }

    @Test
    fun `without contraception a baby may come, with it never`() {
        val couple = with(Role.PARTNER, 80)
        val kids =
            (0..30).map { seed ->
                love.interact(couple.copy(seed = seed.toLong()), 9, "love").people.count { it.role == Role.CHILD }
            }
        assertTrue(kids.any { it == 1 })
        assertTrue(
            (0..30).none { seed ->
                love.interact(couple.copy(seed = seed.toLong()), 9, "safe").people.any { it.role == Role.CHILD }
            },
        )
        val parents = couple.copy(people = couple.people + Person(11, "Lia Muster", Role.CHILD, true, 2, 90, 1))
        assertEquals(Money.euros(255 - 600), ChildCosts().lines(parents).fold(Money.ZERO) { a, l -> a + l.monthly })
    }

    @Test
    fun `neglected partners may cheat, and leave when nothing is left`() {
        val cold = with(Role.SPOUSE, 30)
        assertTrue(
            (0..60).any {
                PeopleStep()
                    .apply(cold, Random(it))
                    .feed
                    .last()
                    .text
                    .contains("fremdgegangen")
            },
        )
        val gone = PeopleStep().apply(with(Role.SPOUSE, 5), Random(1))
        assertTrue(gone.people.none { it.id == 9 })
        assertTrue(gone.money < cold.money)
    }
}

class DatingTest {
    private val content =
        testContent.copy(
            activities =
                listOf(
                    Activity("bar", "Bar", "", ActivityKind.DATING, 18, 1, cost = 40, feedText = "", matchChance = 1.0),
                ),
        )
    private val love = Relationships(content, people)
    private val adult = life(age = 30).copy(money = Money.euros(1000))

    @Test
    fun `going out can bring someone new to ask out, but not while taken`() {
        val met = love.meet(adult, "bar", female = true)
        val newcomer = met.people.last()
        assertEquals(Role.FRIEND, newcomer.role)
        assertTrue(newcomer.female && newcomer.income > 0 && newcomer.age in 25..35)
        assertEquals(Money.euros(960), met.money)
        val taken = met.withPerson(newcomer.copy(role = Role.PARTNER))
        assertFailsWith<RuleViolation> { love.meet(taken, "bar") }
    }

    @Test
    fun `a spouse shares income and costs, a divorce costs a share of the savings`() {
        val spouse = Person(9, "Alex Muster", Role.SPOUSE, true, 30, 80, 1, income = 2000)
        val married = adult.copy(people = adult.people + spouse)
        val lines = Household(financeRules).lines(married).associate { it.label to it.monthly }
        assertEquals(Money.euros(1000), lines["Beitrag Alex zum Haushalt"])
        assertEquals(Money.euros(-350), lines["Lebenshaltung Alex"])
        assertEquals(Money.euros(1000 - 3000 - 250), Relationships.breakUp(married, spouse, "Aus.").money)
    }
}
