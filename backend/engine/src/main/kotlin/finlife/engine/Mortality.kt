package finlife.engine

import kotlin.math.exp

/** Gompertz curve (~0.1 % at 40, ~1 % at 65, ~10 % at 88), scaled by health. */
object Mortality {
    private val healthFactors = listOf(0 to 4.0, 10 to 3.0, 50 to 1.0, 100 to 0.6)

    fun chance(
        age: Int,
        health: Int,
    ) = (0.0000216 * exp(0.0959 * age) * healthFactor(health)).coerceAtMost(1.0)

    private fun healthFactor(health: Int) =
        healthFactors.zipWithNext().first { (_, upper) -> health <= upper.first }.let { (lo, hi) ->
            lo.second + (hi.second - lo.second) * (health - lo.first) / (hi.first - lo.first)
        }
}
