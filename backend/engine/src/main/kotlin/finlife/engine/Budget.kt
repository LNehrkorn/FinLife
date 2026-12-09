package finlife.engine

/** Earned counts for banks, support does not; taxes, costs and savings are negative. */
enum class LineKind { EARNED, SUPPORT, TAX, COST, SAVING }

/** One monthly line; negative for costs. */
data class BudgetLine(
    val label: String,
    val monthly: Money,
    val kind: LineKind,
)

/** Contributes its lines to the monthly budget. */
fun interface BudgetSource {
    fun lines(state: GameState): List<BudgetLine>
}

/** Where the money comes from and goes to each month. */
class Budget(
    private val sources: List<BudgetSource>,
) {
    fun lines(state: GameState) = sources.flatMap { it.lines(state) }.filter { it.monthly != Money.ZERO }

    fun monthly(state: GameState) = lines(state).fold(Money.ZERO) { sum, line -> sum + line.monthly }
}

class PocketMoney(
    private val content: GameContent,
) : BudgetSource {
    override fun lines(state: GameState) =
        content.stagesAt(state.age).map { BudgetLine("Taschengeld", Money.euros(it.pocketMoney), LineKind.SUPPORT) }
}

class SideJobPay(
    private val content: GameContent,
) : BudgetSource {
    override fun lines(state: GameState) =
        state.sideJobs.map(content::sideJob).map { BudgetLine(it.name, Money.euros(it.monthlyPay), LineKind.EARNED) }
}

private const val CHILD_BENEFIT = 255
private const val CHILD_COST = 600
private const val ADULT = 18

/** Kindergeld and what a child costs each month, until it is 18. */
class ChildCosts : BudgetSource {
    override fun lines(state: GameState): List<BudgetLine> {
        val kids = state.people.count { it.role == Role.CHILD && it.age < ADULT }
        return listOf(
            BudgetLine("Kindergeld", Money.euros(state.price(CHILD_BENEFIT) * kids), LineKind.SUPPORT),
            BudgetLine("Kinder", Money.euros(-state.price(CHILD_COST) * kids), LineKind.COST),
        )
    }
}

private const val UNEMPLOYED_BENEFIT = 563

/** Salary or training pay minus social contributions and income tax; grants for students, benefit without work. */
class Salary(
    private val content: GameContent,
    private val careers: Careers,
    private val taxes: TaxRules,
) : BudgetSource {
    override fun lines(state: GameState): List<BudgetLine> {
        val o = state.occupation
        val gross = careers.monthlyGross(state)
        return when {
            o?.track == Track.STUDY ->
                listOf(
                    BudgetLine("BAföG", Money.euros(state.price(content.studies.first { it.id == o.id }.monthlyGrant)), LineKind.SUPPORT),
                )
            o == null && state.business == null && state.school == null && state.age >= 18 && state.retiredAt == null ->
                listOf(
                    BudgetLine("Bürgergeld", Money.euros(state.price(UNEMPLOYED_BENEFIT)), LineKind.SUPPORT),
                )
            else ->
                listOf(
                    BudgetLine(
                        if (o?.track ==
                            Track.APPRENTICESHIP
                        ) {
                            "Ausbildung (brutto)"
                        } else {
                            "Gehalt (brutto)"
                        },
                        Money.euros(gross),
                        LineKind.EARNED,
                    ),
                    BudgetLine("Sozialabgaben", Money.euros(-taxes.social(gross)), LineKind.TAX),
                    BudgetLine("Lohnsteuer", Money.euros(-taxes.incomeTax(gross)), LineKind.TAX),
                    BudgetLine("Solidaritätszuschlag", Money.euros(-taxes.soli(gross)), LineKind.TAX),
                )
        }
    }
}
