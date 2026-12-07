package finlife.engine

/** One monthly line; negative for costs. */
data class BudgetLine(
    val label: String,
    val monthly: Money,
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
    override fun lines(state: GameState) = content.stagesAt(state.age).map { BudgetLine("Taschengeld", Money.euros(it.pocketMoney)) }
}

class SideJobPay(
    private val content: GameContent,
) : BudgetSource {
    override fun lines(state: GameState) = state.sideJobs.map(content::sideJob).map { BudgetLine(it.name, Money.euros(it.monthlyPay)) }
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
                listOf(BudgetLine("BAföG", Money.euros(content.studies.first { it.id == o.id }.monthlyGrant)))
            o == null && state.school == null && state.age >= 18 -> listOf(BudgetLine("Bürgergeld", Money.euros(UNEMPLOYED_BENEFIT)))
            else ->
                listOf(
                    BudgetLine(
                        if (o?.track ==
                            Track.APPRENTICESHIP
                        ) {
                            "Ausbildungsvergütung (brutto)"
                        } else {
                            "Gehalt (brutto)"
                        },
                        Money.euros(gross),
                    ),
                    BudgetLine("Sozialabgaben", Money.euros(-taxes.social(gross))),
                    BudgetLine("Lohnsteuer", Money.euros(-taxes.incomeTax(gross))),
                    BudgetLine("Solidaritätszuschlag", Money.euros(-taxes.soli(gross))),
                )
        }
    }
}
