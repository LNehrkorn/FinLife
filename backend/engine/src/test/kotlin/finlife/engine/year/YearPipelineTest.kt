package finlife.engine.year

import finlife.engine.Budget
import finlife.engine.Decision
import finlife.engine.Money
import finlife.engine.Role
import finlife.engine.RuleViolation
import finlife.engine.Schedule
import finlife.engine.SideJob
import finlife.engine.Stat
import finlife.engine.life
import finlife.engine.people
import finlife.engine.schedule
import finlife.engine.testContent
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YearPipelineTest {
    private val pipeline =
        YearPipeline(
            listOf(
                IncomeStep(testContent, Budget(testContent)),
                AgingStep(testContent),
                PeopleStep(),
                ClassmatesStep(testContent, people),
                EventStep(testContent),
                StressStep(testContent, schedule),
                MortalityStep(),
                QuietYearStep(testContent),
                NewYearStep(schedule),
            ),
        )

    @Test
    fun `a whole life is reproducible with the same seed`() {
        val run = { generateSequence(life()) { if (it.alive) pipeline.advance(it) else null }.last() }
        val ended = run()
        assertFalse(ended.alive)
        assertEquals(ended, run())
    }

    @Test
    fun `starting school announces itself, brings classmates and binds time`() {
        val state = pipeline.advance(life(age = 5))
        assertEquals("Erster Schultag!", state.feed.last { it.age == 6 }.text)
        assertEquals(4, state.people.count { it.role == Role.CLASSMATE })
        assertEquals(12 - 20 / 8, state.timeLeft)
    }

    @Test
    fun `open questions must be answered before the year ends`() {
        val asked = life().copy(decisions = listOf(Decision(1, "friend-request", "?")))
        assertFailsWith<RuleViolation> { pipeline.advance(asked) }
    }

    @Test
    fun `every age gets at least one feed entry`() {
        val ended = generateSequence(life()) { if (it.alive) pipeline.advance(it) else null }.last()
        assertEquals((0..ended.age).toSet(), ended.feed.map { it.age }.toSet())
    }

    @Test
    fun `pocket money and side job pay arrive monthly`() {
        val state = IncomeStep(testContent, Budget(testContent)).apply(life(age = 13).copy(sideJobs = listOf("paper")), Random(1))
        assertEquals(Money.euros(90 * 12), state.money)
    }

    @Test
    fun `close classmates become friends after school`() {
        val classmate = people.create(Random(1), 9, Role.CLASSMATE, 10, 60)
        val state =
            ClassmatesStep(
                testContent,
                people,
            ).apply(life(age = 10).copy(people = listOf(classmate)), Random(1))
        assertEquals(Role.FRIEND, state.person(9).role)
    }

    @Test
    fun `lasting stress drops side jobs that no longer fit`() {
        val heavy = testContent.copy(sideJobs = testContent.sideJobs + SideJob("shift", "Schicht", "", 13, 30, 600))
        val step = StressStep(heavy, Schedule(heavy))
        val state = step.apply(life(age = 13, stress = 100).copy(sideJobs = listOf("paper", "shift")), Random(1))
        assertTrue(state.stats[Stat.STRESS] < 100)
        assertEquals(listOf("paper"), state.sideJobs)
    }
}
