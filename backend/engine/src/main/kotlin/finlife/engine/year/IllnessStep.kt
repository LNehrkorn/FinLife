package finlife.engine.year

import finlife.engine.Doctor
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.Stat
import finlife.engine.Tone
import finlife.engine.chance
import kotlin.random.Random

/** Last year's untreated illnesses take their toll, then new ones may come. More likely when stressed or older. */
class IllnessStep(
    private val content: GameContent,
    private val doctor: Doctor,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val suffered =
            state.illnesses.map(doctor::illness).fold(state.copy(illnesses = emptyList())) { s, illness ->
                s.affect(illness.untreated).log("${illness.name} nicht behandelt: Es ist schlimmer geworden.", Tone.BAD)
            }
        val risk = (1 + (state.stats[Stat.STRESS] - 50).coerceAtLeast(0) / 50.0) * (1 + (state.age - 40).coerceAtLeast(0) / 30.0)
        return content.illnesses
            .filter { state.age >= it.minAge && random.chance(it.chance * risk) }
            .fold(
                suffered,
            ) { s, illness -> s.copy(illnesses = s.illnesses + illness.id).affect(illness.effects).log(illness.text, Tone.BAD) }
    }
}
