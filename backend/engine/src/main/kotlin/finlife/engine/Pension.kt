package finlife.engine

import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class ProvisionKind { INSURANCE, DEPOT }

/**
 * A private pension contract. The insurance keeps [costShare] of every payment and grows by [rate];
 * the depot follows the world fund and gets a state bonus of [bonusRate] on up to [bonusCap] € a year if you pay at least [minYearly].
 */
data class ProvisionProduct(
    override val id: String,
    val name: String,
    val description: String,
    val kind: ProvisionKind,
    val costShare: Double = 0.0,
    val rate: Double = 0.0,
    /** Share of the value you get back when cancelling early. */
    val surrender: Double = 0.0,
    val bonusRate: Double = 0.0,
    val bonusCap: Int = 0,
    val minYearly: Int = 0,
    /** Index fund the depot tracks. */
    val fund: String? = null,
) : Identified

/** Statutory pension: points for every year's gross compared to the average income, worth [pointValue] € a month each. */
data class PensionRules(
    val averageIncome: Int,
    val pointValue: Int,
    val age: Int,
    val earliest: Int,
    /** Deduction per year retiring early. */
    val deduction: Double,
    /** Years a payout plan or annuity is spread over. */
    val payoutYears: Int,
    val products: List<ProvisionProduct>,
) {
    fun product(id: String) = products.find { it.id == id } ?: throw RuleViolation("Unbekannter Vorsorgevertrag: $id")
}

data class Provision(
    val monthly: Int,
    val valueCents: Long,
    /** Monthly payout in retirement, 0 before. */
    val payout: Int = 0,
)

enum class Payout { PLAN, LUMP_SUM }

/** Statutory pension and private provision: points, the pension gap, contracts, retiring. */
class Pensions(
    val rules: PensionRules,
    private val careers: Careers,
    private val taxes: TaxRules,
) {
    /** Gross that counts for the pension this year, in euros per month: job, training or pro sport, up to the ceiling. */
    fun insuredGross(state: GameState) = min(careers.monthlyGross(state) + (state.athlete?.contract?.salary ?: 0) / 12, taxes.socialCeiling)

    fun yearlyPoints(state: GameState) = insuredGross(state) * 12.0 / (rules.averageIncome * state.priceLevel)

    fun deduction(age: Int) = (rules.age - age).coerceAtLeast(0) * rules.deduction

    /** Gross monthly pension from [points] when retiring at [age]. */
    fun pension(
        points: Double,
        age: Int,
        priceLevel: Double,
    ) = (points * rules.pointValue * priceLevel * (1 - deduction(age))).roundToInt()

    /** What you would get at the regular age if you keep earning like now. */
    fun expected(state: GameState) =
        pension(state.pensionPoints + yearlyPoints(state) * (rules.age - state.age).coerceAtLeast(0), rules.age, state.priceLevel)

    fun retireBlocker(state: GameState) =
        when {
            !state.alive -> "Dieses Leben ist vorbei."
            state.retiredAt != null -> "Du bist schon in Rente."
            state.age < rules.earliest -> "Frühestens mit ${rules.earliest}."
            else -> null
        }

    fun retire(
        state: GameState,
        payout: Payout,
    ): GameState {
        retireBlocker(state)?.let { throw RuleViolation(it) }
        val gross = pension(state.pensionPoints, state.age, state.priceLevel)
        val cut = deduction(state.age)
        val start =
            state
                .copy(retiredAt = state.age, occupation = null, sideJobs = emptyList(), athlete = state.athlete?.let(Sports::retire))
                .log(
                    "Ruhestand! Deine gesetzliche Rente: $gross € brutto im Monat" +
                        if (cut > 0) ", ${(cut * 100).roundToInt()} % Abschlag für den frühen Start." else ".",
                    Tone.GOOD,
                )
        return state.provisions.entries.fold(start) { s, (id, p) -> payOut(s, rules.product(id), p, payout) }
    }

    private fun payOut(
        state: GameState,
        product: ProvisionProduct,
        provision: Provision,
        payout: Payout,
    ): GameState {
        val euros = (provision.valueCents / 100).toInt()
        return when (payout) {
            Payout.PLAN -> {
                val monthly = euros / (rules.payoutYears * 12)
                state
                    .copy(provisions = state.provisions + (product.id to provision.copy(monthly = 0, payout = monthly)))
                    .log("${product.name}: $monthly € im Monat für ${rules.payoutYears} Jahre.")
            }
            Payout.LUMP_SUM -> {
                val tax = (taxes.incomeTax(euros / 12) + taxes.soli(euros / 12)) * 12
                state
                    .copy(money = state.money + Money.euros(euros - tax), provisions = state.provisions - product.id)
                    .log("${product.name} auf einen Schlag ausgezahlt: $euros €, davon $tax € Steuern.")
            }
        }
    }

    fun provide(
        state: GameState,
        id: String,
        monthly: Int,
    ): GameState {
        val product = rules.product(id)
        rule(state.alive && state.age >= ADULT && state.retiredAt == null) { "Vorsorgeverträge gibt es ab $ADULT bis zur Rente." }
        rule(monthly >= 0) { "Betrag fehlt." }
        val old = state.provisions[id] ?: Provision(0, 0)
        return state
            .copy(provisions = state.provisions + (id to old.copy(monthly = monthly)))
            .log(if (monthly > 0) "${product.name}: Du zahlst $monthly € im Monat ein." else "${product.name}: beitragsfrei gestellt.")
    }

    /** Only the insurance can be cancelled, and it only pays back its surrender value. The depot is locked until retirement. */
    fun cancel(
        state: GameState,
        id: String,
    ): GameState {
        val product = rules.product(id)
        val provision = state.provisions[id] ?: throw RuleViolation("Den Vertrag hast du nicht.")
        rule(product.kind == ProvisionKind.INSURANCE && provision.payout == 0) { "Das Geld ist bis zur Rente gebunden." }
        val back = (provision.valueCents * product.surrender).roundToLong()
        return state
            .copy(money = state.money + Money(back), provisions = state.provisions - id)
            .log("${product.name} gekündigt. Rückkaufswert: ${back / 100} €. Autsch.", Tone.BAD)
    }

    /** One year of a contract: payments in, costs and bonus, growth, payouts out. [growth] is the fund's yearly change for depots. */
    fun grow(
        product: ProvisionProduct,
        provision: Provision,
        growth: Double,
    ): Provision {
        val paid = provision.monthly * 12
        val bonus = if (paid >= product.minYearly) min(paid, product.bonusCap) * product.bonusRate else 0.0
        val rate = if (product.kind == ProvisionKind.DEPOT) growth else product.rate
        val value = provision.valueCents * (1 + rate) + (paid * (1 - product.costShare) + bonus) * 100 - provision.payout * 1200L
        return provision.copy(valueCents = value.roundToLong().coerceAtLeast(0))
    }

    private companion object {
        const val ADULT = 18
    }
}

/** Pension and private payouts in retirement, taxed as income. Payments into contracts before. */
class PensionPay(
    private val pensions: Pensions,
    private val taxes: TaxRules,
) : BudgetSource {
    override fun lines(state: GameState): List<BudgetLine> {
        val paying =
            state.provisions.filterValues { it.monthly > 0 }.map { (id, p) ->
                BudgetLine(pensions.rules.product(id).name, Money.euros(-p.monthly), LineKind.SAVING)
            }
        val at = state.retiredAt ?: return paying
        val pension = pensions.pension(state.pensionPoints, at, state.priceLevel)
        val payouts = state.provisions.filterValues { it.payout > 0 && it.valueCents > 0 }
        val gross = pension + payouts.values.sumOf { it.payout }
        return listOf(BudgetLine("Gesetzliche Rente (brutto)", Money.euros(pension), LineKind.EARNED)) +
            payouts.map { (id, p) -> BudgetLine("Auszahlung ${pensions.rules.product(id).name}", Money.euros(p.payout), LineKind.EARNED) } +
            BudgetLine("Steuer auf Renten", Money.euros(-taxes.incomeTax(gross) - taxes.soli(gross)), LineKind.TAX)
    }
}
