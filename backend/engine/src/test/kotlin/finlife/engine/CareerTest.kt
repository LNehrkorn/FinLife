package finlife.engine

import finlife.engine.year.CareerStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TaxesTest {
    @Test
    fun `an average salary keeps about two thirds net`() {
        val gross = 3500
        val net = gross - taxes.social(gross) - taxes.incomeTax(gross) - taxes.soli(gross)
        assertTrue(net in 2250..2500, "netto $net")
        assertEquals(0, taxes.incomeTax(1000))
    }

    @Test
    fun `contributions stop at the ceiling and the surcharge hits top earners only`() {
        assertEquals(taxes.social(8450), taxes.social(20000))
        assertEquals(0, taxes.soli(5000))
        assertTrue(taxes.soli(20000) > 0)
    }
}

class CareerTest {
    private val adult = life(age = 19)
    private val withAbitur = { grade: Double -> adult.copy(degrees = listOf(Degree("Abitur", grade, 18))) }
    private val step = CareerStep(careers, people)

    @Test
    fun `studies need a good enough Abitur`() {
        assertNotNull(careers.blocker(withAbitur(2.5), careers.path(Track.STUDY, "cs")))
        assertNull(careers.blocker(withAbitur(1.5), careers.path(Track.STUDY, "cs")))
    }

    @Test
    fun `a degree is earned only once`() {
        val graduate = withAbitur(1.5).let { it.copy(degrees = it.degrees + Degree("Bachelor Informatik", 2.0, 22)) }
        assertNotNull(careers.blocker(graduate, careers.path(Track.STUDY, "cs")))
    }

    @Test
    fun `a job brings salary, taxes and colleagues`() {
        val job = careers.hire(adult, "helper")
        assertEquals(4, job.people.count { it.role == Role.COLLEAGUE })
        val lines = budget.lines(job).associate { it.label to it.monthly }
        assertEquals(Money.euros(2000), lines["Gehalt (brutto)"])
        assertEquals(Money.euros(-420), lines["Sozialabgaben"])
    }

    @Test
    fun `finished studies end with the degree`() {
        val studying = careers.start(withAbitur(1.5), Track.STUDY, "cs")
        val done = step.apply(studying.copy(age = 22), Random(1))
        assertNull(done.occupation)
        assertEquals("Bachelor Informatik", done.degrees.last().name)
    }

    @Test
    fun `good apprentices are taken on, weak ones must apply elsewhere`() {
        val training = careers.start(withAbitur(3.0), Track.APPRENTICESHIP, "elec")
        val good = training.copy(age = 22, occupation = training.occupation!!.copy(grades = listOf(1.0, 1.0, 1.0)))
        assertEquals("helper", step.apply(good, Random(1)).occupation?.id)
        val weak = training.copy(age = 22, occupation = training.occupation.copy(grades = List(9) { 3.8 }))
        val done = step.apply(weak, Random(1))
        assertNull(done.occupation)
        assertEquals(Milestone.JOB_END, done.feed.last().milestone)
    }

    @Test
    fun `applications can be rejected, then only next year again`() {
        val graduate = withAbitur(1.0).let { it.copy(degrees = it.degrees + Degree("Bachelor Informatik", 4.0, 22)) }
        val dev = careers.path(Track.JOB, "dev") as Profession
        assertTrue(
            careers.hireChance(graduate, dev) <
                careers.hireChance(graduate.copy(degrees = graduate.degrees.map { it.copy(grade = 1.0) }), dev),
        )
        val tries = (1..20).map { careers.start(graduate, Track.JOB, "dev", Random(it)) }
        val rejected = tries.first { it.occupation == null }
        assertNotNull(careers.blocker(rejected, dev))
        assertTrue(tries.any { it.occupation?.id == "dev" })
    }

    @Test
    fun `experience lets you start higher and a new employer pays more`() {
        val veteran = careers.hire(adult.copy(experience = mapOf("helper" to 6)), "helper")
        assertEquals(1, veteran.occupation!!.level)
        val year = veteran.copy(age = adult.age + 1)
        assertNotNull(careers.switchBlocker(veteran))
        val switched = (1..20).map { careers.switchEmployer(year, Random(it)) }.first { it.occupation!!.since == year.age }
        assertEquals(3360, switched.occupation!!.monthlyGross)
    }

    @Test
    fun `good work pays off and counts as experience`() {
        val job = careers.hire(adult, "helper")
        val year = step.apply(job.copy(occupation = job.occupation!!.copy(performance = 90), effort = 9), Random(1))
        assertTrue(year.occupation!!.monthlyGross > 2000)
        assertEquals(1, year.experience["helper"])
    }

    @Test
    fun `overtime adds hours and pay`() {
        val job = careers.overtime(careers.hire(adult, "helper"), true)
        assertEquals(46, careers.weeklyHours(job))
        assertEquals(2300, careers.monthlyGross(job))
    }
}
