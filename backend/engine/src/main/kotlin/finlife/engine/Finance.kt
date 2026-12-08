package finlife.engine

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class HomeKind { RENT, BUY }

/** A place to live: rented for [monthly], or bought for [price] with [monthly] running costs. */
data class Home(
    override val id: String,
    val name: String,
    val description: String,
    val kind: HomeKind,
    val monthly: Int,
    val price: Int = 0,
    val minAge: Int = 18,
) : Identified

data class Car(
    override val id: String,
    val name: String,
    val description: String,
    val price: Int,
    /** Insurance, tax, fuel and repairs. */
    val monthly: Int,
) : Identified

data class LoanOffer(
    override val id: String,
    val name: String,
    val description: String,
    val amount: Int,
    /** Yearly interest, e.g. 0.065. */
    val rate: Double,
    val years: Int,
) : Identified

/** Rules of the money world, from content (finance.json). */
data class FinanceRules(
    /** Food, electricity, phone and the rest once you live on your own. */
    val livingCosts: Int,
    val mortgageRate: Double,
    val mortgageYears: Int,
    /** Share of the price you need in cash, besides purchase costs such as notary and tax. */
    val minEquity: Double,
    val purchaseCosts: Double,
    /** Banks lend only if all rates stay below this share of the net income. */
    val maxRateShare: Double,
    val carResale: Double,
    /** Yearly rent as a share of the price, before costs. */
    val rentYield: Double = 0.04,
    /** Yearly chance that a let home stands empty for a year. */
    val vacancyChance: Double = 0.1,
    /** Yearly chance of a repair, costing [repairShare] of the price. */
    val repairChance: Double = 0.15,
    val repairShare: Double = 0.015,
) {
    /** Monthly rent tenants pay for [home] at today's prices. */
    fun rent(
        state: GameState,
        home: Home,
    ) = (state.price(home.price) * rentYield / 12).roundToInt()
}

/** An own home let to tenants; [vacant] for a year without them. */
data class Rental(
    val homeId: String,
    val vacant: Boolean = false,
)

/** Schufa: banks charge more below a good score and refuse below [REFUSED]. */
object Credit {
    const val START = 85
    const val REFUSED = 40

    fun surcharge(score: Int) =
        when {
            score >= 90 -> -0.005
            score >= 75 -> 0.0
            score >= 60 -> 0.02
            else -> 0.05
        }

    fun label(score: Int) =
        when {
            score >= 90 -> "sehr gut"
            score >= 75 -> "gut"
            score >= 60 -> "mittel"
            score >= REFUSED -> "schlecht"
            else -> "kritisch"
        }
}

fun GameState.credit(delta: Int) = copy(creditScore = (creditScore + delta).coerceIn(0, 100))

/** Money you owe: paid back in equal monthly rates. */
data class Loan(
    val name: String,
    val balance: Money,
    val monthly: Money,
    val rate: Double,
    /** Set for a mortgage, so selling the home settles it. */
    val homeId: String? = null,
) {
    /** One year of rates and interest; null once paid off. */
    fun afterYear(): Loan? {
        val growth = (1 + rate / 12).pow(12)
        val left = balance.cents * growth - monthly.cents * (growth - 1) / (rate / 12)
        return if (left < monthly.cents) null else copy(balance = Money(left.roundToLong()))
    }

    companion object {
        fun annuity(
            name: String,
            amount: Int,
            rate: Double,
            years: Int,
            homeId: String? = null,
        ): Loan {
            val r = rate / 12
            val monthly = amount * 100.0 * r / (1 - (1 + r).pow(-years * 12))
            return Loan(name, Money.euros(amount), Money(monthly.roundToLong()), rate, homeId)
        }
    }
}

/** Moving, buying, borrowing. */
class Finances(
    private val content: GameContent,
    private val rules: FinanceRules,
    private val budget: Budget,
) {
    fun home(id: String) = content.homes.find { it.id == id } ?: throw RuleViolation("Unbekannte Wohnung: $id")

    fun car(id: String) = content.cars.find { it.id == id } ?: throw RuleViolation("Unbekanntes Auto: $id")

    fun loanOffer(id: String) = content.loans.find { it.id == id } ?: throw RuleViolation("Unbekannter Kredit: $id")

    /** Cash needed for buying: equity plus purchase costs, or the full price plus purchase costs when paying [cash]. */
    fun upfront(
        state: GameState,
        home: Home,
        cash: Boolean = false,
    ) = when {
        home.kind == HomeKind.RENT -> 0
        cash -> (state.price(home.price) * (1 + rules.purchaseCosts)).toInt()
        else -> (state.price(home.price) * (rules.minEquity + rules.purchaseCosts)).toInt()
    }

    /** What is still owed on the home, or null if it is not financed. */
    fun debt(
        state: GameState,
        home: Home,
    ) = state.loans.find { it.homeId == home.id }?.balance

    fun mortgage(
        state: GameState,
        home: Home,
    ) = Loan.annuity(
        "Baukredit ${home.name}",
        (state.price(home.price) * (1 - rules.minEquity)).toInt(),
        rate(state, rules.mortgageRate),
        rules.mortgageYears,
        home.id,
    )

    fun homeBlocker(
        state: GameState,
        home: Home,
        cash: Boolean = false,
        letOld: Boolean = false,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.age < home.minAge -> "Ab ${home.minAge} Jahren möglich."
        state.home == home.id -> "Hier wohnst du schon."
        state.rentals.any { it.homeId == home.id } -> "Die gehört dir schon, sie ist vermietet."
        state.money + (if (letOld) Money.ZERO else sale(state)) < Money.euros(upfront(state, home, cash)) ->
            when {
                home.kind == HomeKind.RENT -> "Mit Minus auf dem Konto vermietet dir niemand etwas."
                cash -> "Bar reicht es nicht: ${upfront(state, home, true)} € nötig."
                else -> "Dafür fehlt Eigenkapital: ${upfront(state, home)} € nötig."
            }
        home.kind == HomeKind.BUY && !cash && state.creditScore < Credit.REFUSED -> REFUSED_SCORE
        home.kind == HomeKind.BUY &&
            !cash &&
            !bankAgrees(
                state,
                mortgage(state, home).monthly,
            ) -> "Die Bank sagt nein: Die Rate wäre zu hoch für dein Einkommen."
        else -> null
    }

    /** Rents, or buys: with [cash] outright, otherwise with equity and a mortgage. The old own home is sold, or let with [letOld]. */
    fun moveTo(
        state: GameState,
        homeId: String,
        cash: Boolean = false,
        letOld: Boolean = false,
    ): GameState {
        val home = home(homeId)
        homeBlocker(state, home, cash, letOld)?.let { throw RuleViolation(it) }
        val sold = if (letOld) letOut(state) else sellHome(state)
        val moved = sold.copy(home = home.id, money = sold.money - Money.euros(upfront(state, home, cash)))
        return when {
            home.kind == HomeKind.RENT -> moved.log("Umgezogen: ${home.name}.", Tone.GOOD)
            cash -> moved.log("Bar gekauft: ${home.name}! Schuldenfrei und der Schlüssel gehört dir.", Tone.GOOD)
            else ->
                moved
                    .copy(
                        loans = moved.loans + mortgage(state, home),
                    ).log("Gekauft: ${home.name}! Der Schlüssel gehört dir.", Tone.GOOD)
        }
    }

    fun moveHome(
        state: GameState,
        letOld: Boolean = false,
    ): GameState {
        rule(state.home != null) { "Du wohnst schon bei deinen Eltern." }
        rule(state.people.any { it.role.parent }) { "Bei deinen Eltern kannst du nicht mehr wohnen." }
        return (if (letOld) letOut(state) else sellHome(state)).copy(home = null).log("Zurück ins alte Kinderzimmer. Spart Miete!")
    }

    /** Why [home] cannot be bought to let right now, or null. */
    fun letBlocker(
        state: GameState,
        home: Home,
        cash: Boolean = false,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        home.kind != HomeKind.BUY -> "Vermieten kannst du nur, was dir gehört."
        state.age < LANDLORD_AGE -> "Ab $LANDLORD_AGE Jahren möglich."
        state.home == home.id || state.rentals.any { it.homeId == home.id } -> "Die gehört dir schon."
        state.money < Money.euros(upfront(state, home, cash)) ->
            if (cash) {
                "Bar reicht es nicht: ${upfront(
                    state,
                    home,
                    true,
                )} € nötig."
            } else {
                "Dafür fehlt Eigenkapital: ${upfront(state, home)} € nötig."
            }
        !cash && state.creditScore < Credit.REFUSED -> REFUSED_SCORE
        !cash && !bankAgrees(state, mortgage(state, home).monthly) -> "Die Bank sagt nein: Die Rate wäre zu hoch für dein Einkommen."
        else -> null
    }

    /** Buys a home as an investment: tenants move in, you stay where you are. */
    fun buyToLet(
        state: GameState,
        homeId: String,
        cash: Boolean = false,
    ): GameState {
        val home = home(homeId)
        letBlocker(state, home, cash)?.let { throw RuleViolation(it) }
        val bought =
            state.copy(
                money = state.money - Money.euros(upfront(state, home, cash)),
                rentals = state.rentals + Rental(home.id),
                loans = if (cash) state.loans else state.loans + mortgage(state, home),
            )
        return bought.log("${home.name} als Kapitalanlage gekauft. Die Mieter zahlen ${rules.rent(state, home)} € im Monat.", Tone.GOOD)
    }

    /** Sells a let home at today's price and settles its mortgage. */
    fun sellRental(
        state: GameState,
        homeId: String,
    ): GameState {
        val home = home(homeId)
        rule(state.rentals.any { it.homeId == homeId }) { "Die vermietest du nicht." }
        val proceeds = Money.euros(state.price(home.price)) - (debt(state, home) ?: Money.ZERO)
        return state
            .copy(
                money = state.money + proceeds,
                rentals = state.rentals.filter { it.homeId != homeId },
                loans = state.loans.filter { it.homeId != homeId },
            ).log("${home.name} verkauft, nach Ablösung des Kredits bleiben ${proceeds.cents / 100} €.", Tone.GOOD)
    }

    /** Moving out of the own home without selling: tenants move in. */
    private fun letOut(state: GameState): GameState {
        val owned = state.home?.let(::home)?.takeIf { it.kind == HomeKind.BUY } ?: return state
        return state
            .copy(rentals = state.rentals + Rental(owned.id))
            .log("Du vermietest ${owned.name} für ${rules.rent(state, owned)} € im Monat.", Tone.GOOD)
    }

    fun carBlocker(
        state: GameState,
        car: Car,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.age < 18 -> "Erst mit Führerschein ab 18."
        state.car == car.id -> "Fährst du schon."
        state.money < Money.euros(state.price(car.price)) -> "Nicht genug Geld."
        else -> null
    }

    fun buyCar(
        state: GameState,
        carId: String,
    ): GameState {
        val car = car(carId)
        carBlocker(state, car)?.let { throw RuleViolation(it) }
        return sellCar(state)
            .let {
                it.copy(car = car.id, money = it.money - Money.euros(state.price(car.price)))
            }.log("Neues Auto: ${car.name}. Brumm!", Tone.GOOD)
    }

    fun sellCar(state: GameState): GameState {
        val car = state.car?.let(::car) ?: return state
        val resale = (state.price(car.price) * rules.carResale).toInt()
        return state.copy(car = null, money = state.money + Money.euros(resale)).log("${car.name} für $resale € verkauft.")
    }

    /** The bank's rate for you: the base rate plus your Schufa surcharge. */
    fun rate(
        state: GameState,
        base: Double,
    ) = (base + Credit.surcharge(state.creditScore)).coerceAtLeast(0.005)

    fun offer(
        state: GameState,
        offer: LoanOffer,
    ) = Loan.annuity(offer.name, state.price(offer.amount), rate(state, offer.rate), offer.years)

    fun loanBlocker(
        state: GameState,
        offer: LoanOffer,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.age < 18 -> "Kredite gibt es erst ab 18."
        state.loans.any { it.name == offer.name } -> "Diesen Kredit hast du schon."
        state.creditScore < Credit.REFUSED -> REFUSED_SCORE
        !bankAgrees(state, offer(state, offer).monthly) -> "Die Bank sagt nein: Dein Einkommen reicht nicht für die Rate."
        else -> null
    }

    fun borrow(
        state: GameState,
        offerId: String,
    ): GameState {
        val offer = loanOffer(offerId)
        loanBlocker(state, offer)?.let { throw RuleViolation(it) }
        return state
            .copy(
                money = state.money + Money.euros(state.price(offer.amount)),
                loans = state.loans + offer(state, offer),
            ).credit(-3)
            .log("${offer.name} über ${state.price(offer.amount)} € aufgenommen.")
    }

    /** Pays back the rest at once. */
    fun repay(
        state: GameState,
        index: Int,
    ): GameState {
        val loan = state.loans.getOrNull(index) ?: throw RuleViolation("Diesen Kredit gibt es nicht.")
        rule(state.money >= loan.balance) { "Für die Restschuld reicht dein Konto nicht." }
        return state
            .copy(
                money = state.money - loan.balance,
                loans = state.loans - loan,
            ).credit(3)
            .log("${loan.name} komplett zurückgezahlt. Schuldenfrei!", Tone.GOOD)
    }

    private fun bankAgrees(
        state: GameState,
        extraRate: Money,
    ): Boolean {
        val net = budget.lines(state).filter { it.kind == LineKind.EARNED || it.kind == LineKind.TAX }.sumOf { it.monthly.cents }
        val rates = state.loans.fold(extraRate) { s, l -> s + l.monthly }
        return rates.cents <= net * rules.maxRateShare
    }

    /** What selling the current own home brings after settling its mortgage. */
    private fun sale(state: GameState) =
        state.home
            ?.let(::home)
            ?.takeIf { it.kind == HomeKind.BUY }
            ?.let { h -> Money.euros(state.price(h.price)) - (debt(state, h) ?: Money.ZERO) } ?: Money.ZERO

    private fun sellHome(state: GameState): GameState {
        val owned = state.home?.let(::home)?.takeIf { it.kind == HomeKind.BUY } ?: return state
        return state
            .copy(money = state.money + sale(state), loans = state.loans.filter { it.homeId != owned.id })
            .log("${owned.name} verkauft.")
    }
}

private const val LANDLORD_AGE = 18

/** ponytail: a flat 25 % on rent above the Hausgeld; interest and depreciation are not deducted. */
private const val RENT_TAX = 0.25

/** Rent from tenants, the Hausgeld you still pay as owner, and tax on the surplus. */
class RentalIncome(
    private val content: GameContent,
    private val rules: FinanceRules,
) : BudgetSource {
    override fun lines(state: GameState) =
        state.rentals.flatMap { r ->
            val home = content.homes.first { it.id == r.homeId }
            val rent = if (r.vacant) 0 else rules.rent(state, home)
            val costs = state.price(home.monthly)
            listOf(
                BudgetLine("Mieteinnahmen ${home.name}", Money.euros(rent), LineKind.EARNED),
                BudgetLine("Hausgeld ${home.name} (vermietet)", Money.euros(-costs), LineKind.COST),
                BudgetLine(
                    "Steuer auf Miete ${home.name}",
                    Money.euros(-((rent - costs).coerceAtLeast(0) * RENT_TAX).roundToInt()),
                    LineKind.TAX,
                ),
            )
        }
}

private const val REFUSED_SCORE = "Die Bank sagt nein: Deine Schufa ist zu schlecht."

/** Rent or running costs of the own home, plus living costs once you have moved out. */
class Housing(
    private val content: GameContent,
    private val rules: FinanceRules,
) : BudgetSource {
    override fun lines(state: GameState): List<BudgetLine> {
        val home = state.home?.let { id -> content.homes.first { it.id == id } } ?: return emptyList()
        return listOf(
            BudgetLine(
                if (home.kind ==
                    HomeKind.RENT
                ) {
                    "Miete ${home.name}"
                } else {
                    "Nebenkosten ${home.name}"
                },
                Money.euros(-state.price(home.monthly)),
                LineKind.COST,
            ),
            BudgetLine("Lebensmittel & Alltag", Money.euros(-state.price(rules.livingCosts)), LineKind.COST),
        )
    }
}

class CarCosts(
    private val content: GameContent,
) : BudgetSource {
    override fun lines(state: GameState) =
        listOfNotNull(
            state.car?.let { id ->
                content.cars.first { it.id == id }
            },
        ).map { BudgetLine("Auto: ${it.name}", Money.euros(-state.price(it.monthly)), LineKind.COST) }
}

class LoanRates : BudgetSource {
    override fun lines(state: GameState) = state.loans.map { BudgetLine("Rate ${it.name}", Money(-it.monthly.cents), LineKind.COST) }
}
