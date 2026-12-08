package finlife.engine

import finlife.engine.year.AchievementStep
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class AchievementTest {
    private val market = MarketRules(listOf(Regime("normal", "Normal", 0.07, 0.1, 1.0, 0.02)), 0.0, 0.0, emptyList())
    private val step = AchievementStep(Inheritance(testContent, finances, Investments(market, taxes), Businesses(testContent), factory))

    @Test
    fun `the year's end notes the net worth and unlocks each achievement once`() {
        val rich = life(age = 40).copy(money = Money.euros(1_500_000))
        val year = step.apply(rich, Random(1))
        assertEquals(mapOf(40 to 150_000_000L), year.worth)
        assertEquals(listOf("hundred-k", "millionaire"), year.achievements.map { it.id })
        assertEquals("Erfolg freigeschaltet: Millionär:in. Eine Million Euro Vermögen.", year.feed.last().text)
        val next = step.apply(year.copy(age = 41), Random(1))
        assertEquals(2, next.achievements.size)
        assertEquals(2, next.worth.size)
    }
}
