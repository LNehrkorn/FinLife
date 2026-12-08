package finlife.engine.year

import finlife.engine.ACHIEVEMENTS
import finlife.engine.GameState
import finlife.engine.Inheritance
import finlife.engine.Tone
import finlife.engine.Unlocked
import kotlin.random.Random

/** Year's end: notes the net worth for the chart and unlocks what was reached. */
class AchievementStep(
    private val inheritance: Inheritance,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val worth = inheritance.estate(state)
        val done = state.achievements.map { it.id }.toSet()
        return ACHIEVEMENTS
            .filter { it.id !in done && it.reached(state, worth) }
            .fold(state.copy(worth = state.worth + (state.age to worth.cents))) { s, a ->
                s
                    .copy(
                        achievements = s.achievements + Unlocked(a.id, s.age),
                    ).log("Erfolg freigeschaltet: ${a.title}. ${a.description}", Tone.GOOD)
            }
    }
}
