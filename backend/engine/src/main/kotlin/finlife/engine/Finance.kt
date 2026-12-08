package finlife.engine

import kotlin.math.pow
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
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.age < home.minAge -> "Ab ${home.minAge} Jahren möglich."
        state.home == home.id -> "Hier wohnst du schon."
        state.money + sale(state) < Money.euros(upfront(state, home, cash)) ->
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

    /** Rents, or buys: with [cash] outright, otherwise with equity and a mortgage. */
    fun moveTo(
        state: GameState,
        homeId: String,
        cash: Boolean = false,
    ): GameState {
        val home = home(homeId)
        homeBlocker(state, home, cash)?.let { throw RuleViolation(it) }
        val sold = sellHome(state)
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

    fun moveHome(state: GameState): GameState {
        rule(state.home != null) { "Du wohnst schon bei deinen Eltern." }
        rule(state.people.any { it.role.parent }) { "Bei deinen Eltern kannst du nicht mehr wohnen." }
        return sellHome(state).copy(home = null).log("Zurück ins alte Kinderzimmer. Spart Miete!")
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
    ) = Loan.annuity(offer.name, offer.amount, rate(state, offer.rate), offer.years)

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
                money = state.money + Money.euros(offer.amount),
                loans = state.loans + offer(state, offer),
            ).credit(-3)
            .log("${offer.name} über ${offer.amount} € aufgenommen.")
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
