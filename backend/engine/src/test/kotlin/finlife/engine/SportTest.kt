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
    fun `scouts discover good young players`() {
        val scouted = (0..20).map { step.apply(star(), Random(it)) }.first { it.athlete!!.offers.isNotEmpty() }
        val offer = scouted.athlete!!.offers.first()
        assertTrue(offer.salary >= 50_000)
        val pro = sports.accept(scouted, 0)
        assertEquals(offer.team, pro.athlete!!.contract!!.team)
        assertEquals(Money.euros(offer.salary / 12), SportPay(taxes).lines(pro).first().monthly)
        assertFailsWith<RuleViolation> { careers.start(pro, Track.JOB, "helper") }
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

    @Test
    fun `even with maximum training few make it to the pros and stars are rare`() {
        val skills =
            (0L until 1000L).map { seed ->
                val random = Random(seed)
                (6 until 23)
                    .fold(sports.join(life(age = 6), "ball", random)) { s, age ->
                        val trained = (0..3).fold(s.athlete!!) { a, i -> a.train(Math.pow(0.8, i.toDouble())) }.train(2.0)
                        step.apply(s.copy(age = age, athlete = trained.copy(offers = emptyList())), random)
                    }.athlete!!
                    .skill
            }
        val pros = skills.count { it >= 68 } / 1000.0
        val stars = skills.count { it >= 90 } / 1000.0
        assertTrue(pros in 0.05..0.35, "Profi-Niveau: $pros")
        assertTrue(stars < 0.03, "Superstars: $stars")
    }
}
