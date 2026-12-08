package finlife.engine

import kotlin.math.roundToInt

/**
 * A kind of company. A year brings [baseProfit] from your own work, more with talent and effort, and [revenuePerEmployee]
 * per employee, who each cost [wage] a month plus employer contributions; everything swings by [volatility].
 */
data class BusinessType(
    override val id: String,
    val name: String,
    val description: String,
    val startCost: Int,
    val weeklyHours: Int,
    val baseProfit: Int,
    val revenuePerEmployee: Int,
    val wage: Int,
    val maxEmployees: Int,
    val volatility: Double,
    val requires: List<Requirement> = emptyList(),
    val minAge: Int = 18,
) : Identified

/** Your company: employees, last year's profit and how many loss years in a row. */
data class Business(
    val type: String,
    val since: Int,
    val employees: Int = 0,
    val lastProfit: Int = 0,
    val losses: Int = 0,
)

/** Employer contributions on top of the gross wage. */
const val EMPLOYER_COSTS = 1.2

/** A buyer pays this many years of profit. */
private const val PROFIT_MULTIPLE = 3

/** Each employee takes this many weekly hours off you. */
private const val HOURS_PER_EMPLOYEE = 3
private const val MIN_HOURS = 20

/** Founding, staffing and selling a company. Profits come once a year, see the BusinessStep. */
class Businesses(
    private val content: GameContent,
) {
    fun type(id: String) = content.businesses.find { it.id == id } ?: throw RuleViolation("Unbekannte Firma: $id")

    fun weeklyHours(state: GameState) =
        state.business?.let { b -> (type(b.type).weeklyHours - b.employees * HOURS_PER_EMPLOYEE).coerceAtLeast(MIN_HOURS) } ?: 0

    /** What a buyer pays: a few years of profit, nothing for a company that loses money. */
    fun value(state: GameState) = state.business?.let { (it.lastProfit * PROFIT_MULTIPLE).coerceAtLeast(0) } ?: 0

    fun blocker(
        state: GameState,
        type: BusinessType,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.age < type.minAge -> "Ab ${type.minAge} Jahren möglich."
        state.business != null -> "Du hast schon eine Firma."
        state.school != null -> "Erst die Schule beenden."
        state.occupation != null -> "Erst den jetzigen Job oder die Ausbildung beenden."
        type.requires.isNotEmpty() && type.requires.none { it.metBy(state) } ->
            "Voraussetzung: ${type.requires.joinToString(" oder ") { it.describe() }}."
        state.money < Money.euros(state.price(type.startCost)) -> "Startkapital fehlt: ${state.price(type.startCost)} € nötig."
        else -> null
    }

    fun found(
        state: GameState,
        id: String,
    ): GameState {
        val type = type(id)
        blocker(state, type)?.let { throw RuleViolation(it) }
        return state
            .copy(money = state.money - Money.euros(state.price(type.startCost)), business = Business(id, state.age))
            .log("Du gründest: ${type.name}! Ab jetzt bist du dein eigener Chef.", Tone.GOOD, Milestone.JOB)
    }

    /** Changes the staff by [delta] people. */
    fun staff(
        state: GameState,
        delta: Int,
    ): GameState {
        val business = state.business ?: throw RuleViolation("Du hast keine Firma.")
        val type = type(business.type)
        val employees = business.employees + delta
        rule(employees in 0..type.maxEmployees) { if (employees < 0) "Niemand mehr da." else "Mehr Leute braucht ${type.name} nicht." }
        return state
            .copy(business = business.copy(employees = employees))
            .log(
                if (delta > 0) {
                    "Neu eingestellt: Jetzt arbeiten $employees Leute für dich, für ${state.price(type.wage)} € brutto im Monat."
                } else {
                    "Du entlässt jemanden. Noch $employees Leute im Team."
                },
            )
    }

    /** Sells the company for its value, or closes it for nothing. */
    fun sell(state: GameState): GameState {
        val business = state.business ?: throw RuleViolation("Du hast keine Firma.")
        val value = value(state)
        val name = type(business.type).name
        return state
            .copy(business = null, money = state.money + Money.euros(value))
            .log(
                if (value >
                    0
                ) {
                    "$name für $value € verkauft."
                } else {
                    "$name abgemeldet. Für eine Firma ohne Gewinn zahlt niemand etwas."
                },
                Tone.GOOD,
            )
    }

    /** Next year's profit before tax, as the BusinessStep would find it for a [factor] of luck and economy. */
    fun profit(
        state: GameState,
        factor: Double,
    ): Int {
        val business = state.business ?: return 0
        val type = type(business.type)
        val talent = 0.6 + state.stats[Stat.INTELLIGENCE] / 250.0 + state.effort * 0.02
        val revenue = (type.baseProfit * talent + business.employees * type.revenuePerEmployee) * factor
        val wages = business.employees * type.wage * 12 * EMPLOYER_COSTS
        return state.price((revenue - wages).roundToInt())
    }
}
