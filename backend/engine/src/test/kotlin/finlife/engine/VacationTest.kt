package finlife.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class VacationTest {
    private val trip =
        Activity(
            "trip",
            "Insel",
            "",
            ActivityKind.VACATION,
            16,
            1,
            cost = 1000,
            effects = mapOf(Stat.STRESS to -10),
            feedText = "Urlaub.",
            flight = 300,
        )
    private val train = trip.copy(id = "train", flight = 0)
    private val activities = Activities(testContent.copy(activities = listOf(trip, train)))
    private val rich = life(age = 30).copy(money = Money.euros(10_000)).let { it.affect(mapOf(Stat.STRESS to 50)) }

    @Test
    fun `better flight classes cost more and relax more`() {
        val economy = activities.perform(rich, "trip")
        val first = activities.perform(rich, "trip", Travel.FIRST)
        assertEquals(Money.euros(9_000), economy.money)
        assertEquals(Money.euros(10_000 - 1000 - 300 * 8), first.money)
        assertTrue(first.stats[Stat.STRESS] < economy.stats[Stat.STRESS])
        assertFailsWith<RuleViolation> { activities.perform(rich, "train", Travel.BUSINESS) }
    }
}
