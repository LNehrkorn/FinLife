package finlife.engine.year

import finlife.engine.Careers
import finlife.engine.Decision
import finlife.engine.Enrollment
import finlife.engine.Grades
import finlife.engine.Money
import finlife.engine.Role
import finlife.engine.RuleViolation
import finlife.engine.Schedule
import finlife.engine.SideJob
import finlife.engine.Stat
import finlife.engine.budget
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
    private val school = SchoolStep(testContent, people)

    private val pipeline =
        YearPipeline(
            listOf(
                IncomeStep(testContent, budget),
                AgingStep(testContent),
                PeopleStep(),
                SchoolStep(testContent, people),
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
        val state = IncomeStep(testContent, budget).apply(life(age = 13).copy(sideJobs = listOf("paper")), Random(1))
        assertEquals(Money.euros(90 * 12), state.money)
    }

    @Test
    fun `close classmates become friends after school`() {
        val classmate = people.create(Random(1), 9, Role.CLASSMATE, 10, 60)
        val state = school.apply(life(age = 10).copy(people = listOf(classmate), school = Enrollment("grund", listOf(3.0))), Random(1))
        assertEquals(Role.FRIEND, state.person(9).role)
        assertEquals(3, state.people.count { it.role == Role.CLASSMATE })
    }

    @Test
    fun `good grades lead to the Gymnasium, weak ones to the Hauptschule`() {
        val start = { grade: Double -> school.apply(life(age = 10).copy(school = Enrollment("grund", listOf(grade, grade))), Random(1)) }
        assertEquals("gym", start(2.0).school?.schoolId)
        assertEquals("haupt", start(3.0).school?.schoolId)
    }

    @Test
    fun `every school year ends with a report`() {
        val state = school.apply(life(age = 8).copy(school = Enrollment("grund")), Random(1))
        assertEquals(1, state.school?.grades?.size)
        assertTrue(
            state.feed
                .last()
                .text
                .startsWith("Zeugnis"),
        )
    }

    @Test
    fun `effort improves grades`() {
        val lazy = life(age = 8)
        assertTrue(Grades.yearly(lazy.copy(effort = 9), Random(1)) < Grades.yearly(lazy, Random(1)))
    }

    @Test
    fun `the last school year hands out the degree`() {
        val state = school.apply(life(age = 18).copy(school = Enrollment("gym", listOf(2.0, 2.2))), Random(1))
        assertEquals(null, state.school)
        assertEquals("Abitur", state.degrees.single().name)
    }

    @Test
    fun `lasting stress drops side jobs that no longer fit`() {
        val heavy = testContent.copy(sideJobs = testContent.sideJobs + SideJob("shift", "Schicht", "", 13, 30, 600))
        val step = StressStep(heavy, Schedule(heavy, Careers(heavy, people)))
        val state = step.apply(life(age = 13, stress = 100).copy(sideJobs = listOf("paper", "shift")), Random(1))
        assertTrue(state.stats[Stat.STRESS] < 100)
        assertEquals(listOf("paper"), state.sideJobs)
    }
}
