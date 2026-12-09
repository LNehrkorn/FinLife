package finlife.engine

import kotlin.math.roundToLong
import kotlin.random.Random

/** Tax-free amount per child at birth prices; it grows with the price level. */
private const val CHILD_ALLOWANCE = 400_000

/** Erbschaftsteuer class I, simplified: the rate for the whole taxable amount up to each limit. */
private val TAX_STEPS = listOf(75_000 to 0.07, 300_000 to 0.11, 600_000 to 0.15, 6_000_000 to 0.19, 13_000_000 to 0.23)
private const val TOP_RATE = 0.3

/** One child's part of the estate. */
data class Share(
    val gross: Money,
    val tax: Money,
) {
    val net get() = gross - tax
}

/** What you leave behind, the testament, and continuing the dynasty as one of your children. */
class Inheritance(
    private val content: GameContent,
    private val finances: Finances,
    private val investments: Investments,
    private val businesses: Businesses,
    private val lives: LifeFactory,
) {
    /** Everything you own at today's prices minus all debts. */
    fun estate(state: GameState): Money {
        val homes = listOfNotNull(state.home) + state.rentals.map { it.homeId }
        val property =
            homes
                .map(finances::home)
                .filter { it.kind == HomeKind.BUY }
                .sumOf { state.price(it.price).toLong() }
        val provisions = state.provisions.values.sumOf { it.valueCents }
        return state.money + Money(investments.depotValue(state) + provisions) + Money.euros(businesses.value(state)) +
            Money(property * 100) - Money(state.loans.sumOf { it.balance.cents })
    }

    fun children(state: GameState) = state.people.filter { it.role == Role.CHILD }

    /** Each child's share: all to the heir of the testament, otherwise equal parts. */
    fun shares(state: GameState): Map<Int, Share> {
        val children = children(state)
        val estate = estate(state).cents.coerceAtLeast(0)
        return children.associate { child ->
            val gross =
                when (state.heir) {
                    null -> estate / children.size
                    child.id -> estate
                    else -> 0
                }
            child.id to Share(Money(gross), Money(tax(gross, state.priceLevel)))
        }
    }

    fun tax(
        cents: Long,
        priceLevel: Double,
    ): Long {
        val taxable = cents / 100 - (CHILD_ALLOWANCE * priceLevel).roundToLong()
        if (taxable <= 0) return 0
        val rate = TAX_STEPS.firstOrNull { (limit, _) -> taxable <= limit * priceLevel }?.second ?: TOP_RATE
        return (taxable * rate * 100).roundToLong()
    }

    /** Writes the testament: [childId] gets everything, or null for equal shares. */
    fun bequeath(
        state: GameState,
        childId: Int?,
    ): GameState {
        rule(state.alive) { "Dieses Leben ist vorbei." }
        val child = childId?.let(state::person)
        rule(child == null || child.role == Role.CHILD) { "Erben können nur deine Kinder." }
        return state
            .copy(heir = childId)
            .log(if (child == null) "Testament: Deine Kinder erben zu gleichen Teilen." else "Testament: ${child.firstName} erbt alles.")
    }

    /** After death: play on as [childId], with their inheritance, in the same economy. */
    fun continueAs(
        state: GameState,
        childId: Int,
        seed: Long = Random.nextLong(Int.MAX_VALUE.toLong()),
    ): GameState {
        rule(!state.alive) { "Noch lebst du." }
        val child = state.person(childId)
        rule(child.role == Role.CHILD) { "Weiterspielen kannst du nur als eines deiner Kinder." }
        val share = shares(state).getValue(childId)
        val family =
            state.people.mapNotNull {
                when {
                    it.id == childId -> null
                    it.role == Role.CHILD -> it.copy(role = Role.SIBLING)
                    it.role == Role.SPOUSE -> it.copy(role = if (it.female) Role.MOTHER else Role.FATHER, income = 0)
                    else -> null
                }
            }
        val born = lives.create(seed)
        val young =
            born.copy(
                seed = seed,
                name = child.name,
                female = child.female,
                look = child.look,
                age = child.age,
                people = family,
                feed = emptyList(),
                money = share.net,
                market = state.market,
                priceLevel = state.priceLevel,
                inflation = state.inflation,
                ancestors = state.ancestors + Ancestor(state.name, state.age, estate(state)),
            )
        val schooled = school(young)
        return schooled
            .log(
                "${state.name.substringBefore(
                    ' ',
                )} ist gestorben. Du bist ${child.name}, Generation ${schooled.ancestors.size + 1} der Familie.",
            ).log(
                if (share.gross > Money.ZERO) {
                    "Du erbst ${share.gross.cents / 100} €" +
                        if (share.tax > Money.ZERO) ", davon gehen ${share.tax.cents / 100} € Erbschaftsteuer ab." else "."
                } else {
                    "Laut Testament erbst du nichts."
                },
                if (share.net > Money.ZERO) Tone.GOOD else Tone.BAD,
            )
    }

    /** Children are at the school that fits their age; adult heirs bring an Abitur. */
    private fun school(state: GameState): GameState {
        val schools = content.schools.filter { state.age in it.fromAge..it.untilAge }
        val school =
            if (state.stats[Stat.INTELLIGENCE] >=
                SMART
            ) {
                schools.minByOrNull { it.maxEntryGrade }
            } else {
                schools.maxByOrNull { it.maxEntryGrade }
            }
        return when {
            school != null -> state.copy(school = Enrollment(school.id))
            state.age > ABITUR_AGE -> state.copy(degrees = listOf(Degree("Abitur", 2.5, ABITUR_AGE)))
            else -> state
        }
    }

    private companion object {
        const val SMART = 55
        const val ABITUR_AGE = 18
    }
}
