package finlife.engine

import kotlin.math.roundToInt

/** An illness that waits for treatment; untreated it gets worse by the end of the year. */
data class Illness(
    override val id: String,
    val name: String,
    val text: String,
    val chance: Double,
    val minAge: Int = 0,
    /** Full treatment price in euros; the insurance decides how much of it you pay. */
    val cost: Int,
    val effects: Effects = emptyMap(),
    val healed: Effects = emptyMap(),
    val untreated: Effects = emptyMap(),
) : Identified

/** Health insurance: monthly premium and the share of treatment costs you still pay yourself. */
data class InsurancePlan(
    override val id: String,
    val name: String,
    val description: String,
    val monthly: Int,
    val share: Double,
) : Identified

private const val ADULT = 18
private const val STUDENT_LIMIT = 25
private const val CHECK_UP = "check-up"
private const val CHECK_UP_COST = 120

/** Check-ups, treatments and choosing an insurance. Children are insured through their parents for free. */
class Doctor(
    private val content: GameContent,
) {
    fun illness(id: String) = content.illnesses.find { it.id == id } ?: throw RuleViolation("Unbekannte Krankheit: $id")

    fun plan(id: String) = content.insurance.find { it.id == id } ?: throw RuleViolation("Unbekannter Tarif: $id")

    /** Family insurance: children, and students until 25. */
    fun viaParents(state: GameState) = state.age < ADULT || state.learning && state.age < STUDENT_LIMIT

    fun share(state: GameState) = if (viaParents(state)) 0.0 else plan(state.insurance).share

    fun cost(
        state: GameState,
        illness: Illness,
    ) = (state.price(illness.cost) * share(state)).roundToInt()

    fun checkUpCost(state: GameState) = (state.price(CHECK_UP_COST) * share(state)).roundToInt()

    fun checkUpBlocker(state: GameState) =
        when {
            !state.alive -> "Dieses Leben ist vorbei."
            (state.uses[CHECK_UP] ?: 0) > 0 -> "Einmal im Jahr reicht."
            state.money < Money.euros(checkUpCost(state)) -> "Nicht genug Geld."
            else -> null
        }

    fun checkUp(state: GameState): GameState {
        checkUpBlocker(state)?.let { throw RuleViolation(it) }
        val cost = checkUpCost(state)
        return state
            .copy(money = state.money - Money.euros(cost), uses = state.uses + (CHECK_UP to 1))
            .affect(mapOf(Stat.HEALTH to 3, Stat.STRESS to -2))
            .log("Vorsorge beim Arzt: alles im grünen Bereich." + if (cost > 0) " Kostet dich $cost €." else "", Tone.GOOD)
    }

    fun treat(
        state: GameState,
        id: String,
    ): GameState {
        val illness = illness(id)
        rule(state.alive && id in state.illnesses) { "Das hast du gerade nicht." }
        val cost = cost(state, illness)
        rule(state.money >= Money.euros(cost)) { "Nicht genug Geld für den Eigenanteil von $cost €." }
        return state
            .copy(money = state.money - Money.euros(cost), illnesses = state.illnesses - id)
            .affect(illness.healed)
            .log(
                "${illness.name} behandelt." +
                    if (cost >
                        0
                    ) {
                        " Dein Eigenanteil: $cost €."
                    } else {
                        " Die Versicherung zahlt alles."
                    },
                Tone.GOOD,
            )
    }

    fun insure(
        state: GameState,
        id: String,
    ): GameState {
        val plan = plan(id)
        rule(!viaParents(state)) { "Noch bist du über deine Eltern versichert." }
        rule(state.insurance != id) { "Den Tarif hast du schon." }
        return state.copy(insurance = id).log("Neue Krankenversicherung: ${plan.name} für ${state.price(plan.monthly)} € im Monat.")
    }
}

class InsuranceCost(
    private val doctor: Doctor,
) : BudgetSource {
    override fun lines(state: GameState) =
        if (doctor.viaParents(state)) {
            emptyList()
        } else {
            val plan = doctor.plan(state.insurance)
            listOf(BudgetLine("Krankenversicherung ${plan.name}", Money.euros(-state.price(plan.monthly)), LineKind.COST))
        }
}
