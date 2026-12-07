package finlife.engine.year

import finlife.engine.GameState
import finlife.engine.mix
import finlife.engine.rule
import kotlin.random.Random

/** One step of the yearly simulation: state in, new state out. */
fun interface YearStep {
    fun apply(
        state: GameState,
        random: Random,
    ): GameState
}

class YearPipeline(
    private val steps: List<YearStep>,
) {
    fun advance(state: GameState): GameState {
        rule(state.alive) { "Dieses Leben ist vorbei." }
        rule(state.decisions.isEmpty()) { "Erst die offenen Fragen beantworten." }
        val random = Random(mix(state.seed * 1_000 + state.age))
        return steps.fold(state) { current, step -> if (current.alive) step.apply(current, random) else current }
    }
}
