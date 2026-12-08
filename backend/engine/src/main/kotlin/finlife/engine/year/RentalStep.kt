package finlife.engine.year

import finlife.engine.FinanceRules
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.Money
import finlife.engine.Tone
import finlife.engine.chance
import kotlin.math.roundToInt
import kotlin.random.Random

/** A landlord's year: tenants may leave, and something always breaks. */
class RentalStep(
    private val content: GameContent,
    private val rules: FinanceRules,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ) = state.rentals.fold(state.copy(rentals = emptyList())) { s, rental ->
        val home = content.homes.first { it.id == rental.homeId }
        val vacant = random.chance(rules.vacancyChance)
        val let =
            s.copy(rentals = s.rentals + rental.copy(vacant = vacant)).let {
                when {
                    vacant -> it.log("Die Mieter in ${home.name} ziehen aus. Bis neue kommen, steht sie ein Jahr leer.", Tone.BAD)
                    rental.vacant -> it.log("${home.name} ist wieder vermietet.", Tone.GOOD)
                    else -> it
                }
            }
        if (!random.chance(rules.repairChance)) return@fold let
        val repair = (s.price(home.price) * rules.repairShare).roundToInt()
        let
            .copy(
                money = let.money - Money.euros(repair),
            ).log("Reparatur in ${home.name}: $repair € für Heizung, Dach oder Leitungen.", Tone.BAD)
    }
}
