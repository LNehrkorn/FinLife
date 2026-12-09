package finlife.engine

import finlife.engine.year.SportStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SportTest {
    private val league = (1..6).map { Team("Team $it", 60 + it * 5) }
    private val content =
        testContent.copy(
            sports =
                listOf(
                    Sport("ball", "Ball", SportKind.TEAM, "Liga", "Tore", 0.2, teams = league, minSalary = 50_000, topSalary = 5_000_000),
                    Sport("tennis", "Tennis", SportKind.SOLO, "Tour", "Siege", 1.0, tournaments = listOf("A", "B"), prize = 10_000),
                ),
        )
    private val sports = Sports(content)
    private val step = SportStep(sports, taxes)
    private val adult = life(age = 19).copy(school = null)

    private fun star(sport: String = "ball") = adult.copy(athlete = Athlete(sport, 90))

    @Test
    fun `clubs take you from 6`() {
        assertNotNull(sports.blocker(life(age = 5)))
        assertEquals("ball", sports.join(life(age = 6), "ball").athlete?.sport)
    }

    @Test
    fun `focused training lifts one attribute and the skill is their average`() {
        val trained = Athlete("ball", 40).train(1.0, focus = 1, random = Random(1))
        assertEquals(listOf(40, 45), trained.attributes.take(2))
        assertEquals(42, trained.skill)
        assertEquals(38, trained.shift(-4).skill)
        val gain = { start: Int -> (0..99).sumOf { Athlete("ball", start).train(1.0, random = Random(it)).skill - start } }
        assertTrue(gain(80) * 5 < gain(40), "oben geht es viel langsamer")
    }

    @Test
    fun `scouts discover good young players`() {
        val scouted = (0..20).map { step.apply(star(), Random(it)) }.first { it.athlete!!.offers.isNotEmpty() }
        val offer = scouted.athlete!!.offers.first()
        assertTrue(offer.salary >= 50_000)
        assertEquals(Milestone.OFFER, scouted.feed.last().milestone)
        val pro = sports.accept(scouted, 0)
        assertEquals(offer.team, pro.athlete!!.contract!!.team)
        assertEquals(Money.euros(offer.salary / 12), SportPay(taxes).lines(pro).first().monthly)
        assertFailsWith<RuleViolation> { careers.start(pro, Track.JOB, "helper") }
    }

    @Test
    fun `a pro contract can be signed during school, which you then drop out of`() {
        val offers = listOf(Offer("Team 1", 100_000, 3))
        val pupil = life(age = 16).copy(school = Enrollment("gym"), athlete = Athlete("ball", 90, offers = offers))
        val pro = sports.accept(pupil, 0)
        assertEquals(null, pro.school)
        assertTrue(pro.athlete!!.pro)
    }

    @Test
    fun `negotiating raises the offer or loses it`() {
        val offered = star().copy(athlete = Athlete("ball", 90, offers = listOf(Offer("Team 1", 100_000, 3))))
        val outcomes = (0..20).map { sports.negotiate(offered, 0, Random(it)).athlete!!.offers }
        assertTrue(outcomes.any { it.isEmpty() })
        assertTrue(outcomes.any { it.singleOrNull()?.salary == 120_000 })
    }

    @Test
    fun `a season fills the table and runs the contract down`() {
        val pro = star().copy(athlete = Athlete("ball", 80, pro = true, contract = Contract("Team 6", 1_000_000, 1)))
        val after = step.apply(pro, Random(3))
        val season = after.athlete!!.seasons.single()
        assertEquals(league.size, season.table.size)
        assertEquals(season.rank, season.table.indexOf("Team 6") + 1)
        assertEquals(null, after.athlete.contract, "letztes Vertragsjahr vorbei")
        assertEquals(Milestone.CONTRACT_END, after.feed.last { it.milestone != Milestone.TITLE }.milestone)
    }

    @Test
    fun `an expiring contract brings an extension or offers from other teams`() {
        val pro = star().copy(athlete = Athlete("ball", 85, pro = true, contract = Contract("Team 4", 1_000_000, 1)))
        val results =
            (0..20).map {
                step
                    .apply(pro, Random(it))
                    .athlete!!
                    .offers
                    .map(Offer::team)
            }
        assertTrue(results.any { "Team 4" in it })
        assertTrue(results.any { it.any { t -> t != "Team 4" } })
    }

    @Test
    fun `without a contract you can apply to each team once a year`() {
        val free = star()
        val outcomes = (0..20).map { sports.apply(free, "Team 6", Random(it)).athlete!! }
        assertTrue(outcomes.any { it.offers.singleOrNull()?.team == "Team 6" })
        assertTrue(outcomes.any { it.offers.isEmpty() })
        assertFailsWith<RuleViolation> { sports.apply(free.copy(athlete = outcomes.first()), "Team 6") }
        assertFailsWith<RuleViolation> { sports.apply(life(age = 15).copy(athlete = Athlete("ball", 90)), "Team 1") }
    }

    @Test
    fun `rookies earn a fraction of a star salary`() {
        val sport = content.sports.first()
        assertTrue(sport.salary(100, league.last(), 0) * 10 < sport.salary(100, league.last(), 5))
    }

    @Test
    fun `careers end in the mid thirties`() {
        val old = star().copy(age = 35, athlete = Athlete("ball", 90, pro = true, contract = Contract("Team 6", 1_000_000, 3)))
        assertTrue(step.apply(old, Random(1)).athlete!!.retired)
    }

    @Test
    fun `tennis pays prize money`() {
        val pro = star("tennis").copy(athlete = Athlete("tennis", 95, pro = true))
        val after = step.apply(pro, Random(2))
        val season = after.athlete!!.seasons.single()
        assertTrue(season.prize > 0)
        assertTrue(after.money > pro.money)
    }
}
