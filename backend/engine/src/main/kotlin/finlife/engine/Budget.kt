package finlife.engine

data class BudgetLine(
    val label: String,
    val monthly: Money,
)

/** Where the money comes from and goes to each month. */
class Budget(
    private val content: GameContent,
) {
    fun lines(state: GameState) =
        content
            .stagesAt(state.age)
            .filter {
                it.pocketMoney > 0
            }.map { BudgetLine("Taschengeld", Money.euros(it.pocketMoney)) } +
            state.sideJobs.map(content::sideJob).map { BudgetLine(it.name, Money.euros(it.monthlyPay)) }

    fun monthly(state: GameState) = lines(state).fold(Money.ZERO) { sum, line -> sum + line.monthly }
}
