package finlife.engine

import kotlin.math.roundToLong

/** Big wins this many times the stake make you very happy. */
private const val BIG_WIN = 100

/** Bets on lotto and casino games; the house always wins on average. */
class Gambling(
    private val content: GameContent,
) {
    fun play(
        state: GameState,
        id: String,
        stake: Int,
    ): GameState {
        val gamble = content.gamble(id)
        rule(stake in gamble.stakes) { "Diesen Einsatz gibt es hier nicht." }
        val (paid) = state.spend(gamble, stake)
        val roll = state.random().nextDouble()
        val prize =
            gamble.prizes
                .runningFold(0.0 to null as Prize?) { (sum, _), p -> sum + p.chance to p }
                .firstOrNull { (sum, p) -> p != null && roll < sum }
                ?.second
        if (prize == null) {
            return paid
                .copy(gambling = paid.gambling - Money.euros(stake))
                .affect(mapOf(Stat.HAPPINESS to -1, Stat.STRESS to 1))
                .log("${gamble.name}: $stake € gesetzt und verloren.", Tone.BAD)
        }
        val win = Money((stake * prize.multiplier * 100).roundToLong())
        return paid
            .copy(money = paid.money + win, gambling = paid.gambling + win - Money.euros(stake))
            .affect(mapOf(Stat.HAPPINESS to if (prize.multiplier >= BIG_WIN) 20 else 3))
            .log("${gamble.name}: ${prize.text.replace("{win}", "${win.cents / 100}")}", Tone.GOOD)
    }
}
