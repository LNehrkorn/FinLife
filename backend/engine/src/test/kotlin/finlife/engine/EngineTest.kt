package finlife.engine

import finlife.engine.year.ChoiceStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class StatsTest {
    @Test
    fun `stats stay within 0 and 100`() {
        val stats = life().stats.with(mapOf(Stat.HEALTH to 500, Stat.STRESS to -500))
        assertEquals(100, stats[Stat.HEALTH])
        assertEquals(0, stats[Stat.STRESS])
    }
}

class MortalityTest {
    @Test
    fun `curve matches calibration points at average health`() {
        assertEquals(0.001, Mortality.chance(40, 50), 0.0002)
        assertEquals(0.01, Mortality.chance(65, 50), 0.002)
        assertEquals(0.1, Mortality.chance(88, 50), 0.02)
    }

    @Test
    fun `good health lowers and bad health raises the risk`() {
        assertEquals(Mortality.chance(60, 50) * 0.6, Mortality.chance(60, 100), 1e-9)
        assertEquals(Mortality.chance(60, 50) * 3, Mortality.chance(60, 10), 1e-9)
    }
}

class LifeFactoryTest {
    @Test
    fun `same seed creates the same life`() = assertEquals(factory.create(7), factory.create(7))

    @Test
    fun `life starts at birth with parents`() {
        val state = life()
        assertEquals(0, state.age)
        assertTrue(state.people.map { it.role }.containsAll(listOf(Role.MOTHER, Role.FATHER)))
        assertEquals(1, state.feed.size)
    }
}

class ActivitiesTest {
    private val activities = Activities(testContent)

    @Test
    fun `activity costs time and repeats get weaker`() {
        val once = activities.perform(life(age = 5, stress = 50), "walk")
        val twice = activities.perform(once, "walk")
        assertEquals(11, once.timeLeft)
        assertEquals(45, once.stats[Stat.STRESS])
        assertEquals(41, twice.stats[Stat.STRESS])
    }

    @Test
    fun `odd job earns money`() = assertEquals(Money.euros(15), activities.perform(life(age = 10), "lawn").money)

    @Test
    fun `odd jobs are limited per year`() {
        val twice = activities.perform(activities.perform(life(age = 10), "lawn"), "lawn")
        assertEquals(0, twice.usesLeft(testContent.activity("lawn")))
        assertFailsWith<RuleViolation> { activities.perform(twice, "lawn") }
    }

    @Test
    fun `learning needs a school and counts as effort`() {
        assertFailsWith<RuleViolation> { activities.perform(life(age = 8), "study") }
        assertEquals(3, activities.perform(life(age = 8).copy(school = Enrollment("grund")), "study").effort)
    }

    @Test
    fun `too young is refused`() {
        assertFailsWith<RuleViolation> { activities.perform(life(age = 3), "walk") }
    }

    @Test
    fun `no time left is refused`() {
        assertFailsWith<RuleViolation> { activities.perform(life(age = 5).copy(timeLeft = 0), "walk") }
    }
}

class RelationshipsTest {
    @Test
    fun `spending time raises the bond`() {
        val state = Relationships(testContent, people).interact(life(), 1, "talk")
        assertEquals(95, state.person(1).bond)
        assertEquals("Zeit mit ${state.person(1).name.substringBefore(' ')}.", state.feed.last().text)
    }
}

class FamilyOutingTest {
    private val relationships = Relationships(testContent, people)

    @Test
    fun `parents pay for outings, others do not`() {
        val broke = life()
        val sibling = people.create(kotlin.random.Random(1), 9, Role.SIBLING, 4, 50)
        assertEquals(Money.ZERO, relationships.interact(broke, 1, "cinema").money)
        assertFailsWith<RuleViolation> { relationships.interact(broke.copy(people = broke.people + sibling), 9, "cinema") }
    }
}

class SideJobsTest {
    private val jobs = SideJobs(testContent, schedule)

    @Test
    fun `side job fits next to school`() = assertEquals(listOf("paper"), jobs.take(life(age = 13), "paper").sideJobs)

    @Test
    fun `weekly hours are capped by stress`() {
        assertEquals(48, schedule.capacity(life(stress = 10)))
        assertEquals(30, schedule.capacity(life(stress = 100)))
        val busy = testContent.copy(sideJobs = listOf(SideJob("shift", "Schicht", "", 13, 50, 900)))
        assertFailsWith<RuleViolation> { SideJobs(busy, Schedule(busy, Careers(busy, people))).take(life(age = 13), "shift") }
    }
}

class FriendshipTest {
    private val classmate = people.create(kotlin.random.Random(1), 9, Role.CLASSMATE, 8, 30)
    private val school = life(age = 8).let { it.copy(people = it.people + classmate) }

    @Test
    fun `a close classmate accepts a friendship offer`() {
        val state = Relationships(testContent, people).interact(school.withPerson(classmate.copy(bond = 80)), 9, "befriend")
        assertEquals(Role.FRIEND, state.person(9).role)
    }

    @Test
    fun `friendship is offered to classmates only`() {
        assertFailsWith<RuleViolation> { Relationships(testContent, people).interact(school, 1, "befriend") }
    }

    @Test
    fun `answering a request resolves it`() {
        val asked = ChoiceStep(testContent).apply(school, kotlin.random.Random(1))
        val decision = asked.decisions.single()
        assertEquals("Ben will befreundet sein.", decision.text.replace("Mia", "Ben"))
        val answered = Decisions(testContent).answer(asked, decision.id, "yes")
        assertEquals(Role.FRIEND, answered.person(9).role)
        assertEquals(40, answered.person(9).bond)
        assertTrue(answered.decisions.isEmpty())
    }
}
