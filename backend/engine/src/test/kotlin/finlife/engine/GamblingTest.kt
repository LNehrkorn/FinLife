package finlife.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GamblingTest {
    private val content =
        testContent.copy(
            gambles =
                listOf(
                    Gamble("sure", "Sicher", "", listOf(10), listOf(Prize(1.0, 3.0, "{win} € gewonnen."))),
                    Gamble("never", "Niete", "", listOf(10, 50), emptyList(), maxPerYear = 1),
                ),
        )
    private val gambling = Gambling(content)
    private val adult = life(age = 20).copy(money = Money.euros(100))

    @Test
    fun `a win pays the stake times the multiplier`() {
        val won = gambling.play(adult, "sure", 10)
        assertEquals(Money.euros(120), won.money)
        assertEquals(Money.euros(20), won.gambling)
        assertEquals("Sicher: 30 € gewonnen.", won.feed.last().text)
    }

    @Test
    fun `a loss keeps the stake, only adults play, and only as often as allowed`() {
        val lost = gambling.play(adult, "never", 50)
        assertEquals(Money.euros(50), lost.money)
        assertEquals(Money.euros(-50), lost.gambling)
        assertFailsWith<RuleViolation> { gambling.play(lost, "never", 10) }
        assertFailsWith<RuleViolation> { gambling.play(adult, "never", 20) }
        assertFailsWith<RuleViolation> { gambling.play(life(age = 17).copy(money = Money.euros(100)), "sure", 10) }
        assertTrue(content.gamble("sure").payout > 1)
    }
}
