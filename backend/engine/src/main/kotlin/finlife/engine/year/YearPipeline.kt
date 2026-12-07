package finlife.engine.year

import finlife.engine.GameState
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
        val random = Random(mix(state.seed * 1_000 + state.age))
        return steps.fold(state) { current, step -> if (current.alive) step.apply(current, random) else current }
    }
}

/** SplitMix64 finalizer: neighbouring seeds (consecutive years) must not give similar random streams. */
private fun mix(seed: Long) =
    (seed + -0x61c8864680b583ebL)
        .let { (it xor (it ushr 30)) * -0x40a7b892e31b1a47L }
        .let {
            (it xor (it ushr 27)) * -0x6b2fb644ecceee15L
        }.let { it xor (it ushr 31) }
