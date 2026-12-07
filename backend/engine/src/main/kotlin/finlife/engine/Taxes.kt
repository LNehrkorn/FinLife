package finlife.engine

/** From this yearly taxable income on, the marginal income tax rate rises by [extraRate]. */
data class TaxStep(
    val from: Int,
    val extraRate: Double,
)

/** Simplified German taxes, all rates and thresholds from content (taxes.json). Minijobs and odd jobs stay tax-free. */
data class TaxRules(
    val version: String,
    val socialRate: Double,
    /** Monthly gross above which no further social contributions are due. */
    val socialCeiling: Int,
    val incomeTaxSteps: List<TaxStep>,
    val soliRate: Double,
    /** Solidarity surcharge only once the yearly income tax exceeds this. */
    val soliFromTax: Int,
    val capitalRate: Double,
    val saverAllowance: Int,
) {
    fun social(monthlyGross: Int) = (monthlyGross.coerceAtMost(socialCeiling) * socialRate).toInt()

    fun incomeTax(monthlyGross: Int) = yearlyIncomeTax(monthlyGross) / 12

    fun soli(monthlyGross: Int) = yearlyIncomeTax(monthlyGross).takeIf { it > soliFromTax }?.let { (it * soliRate).toInt() / 12 } ?: 0

    private fun yearlyIncomeTax(monthlyGross: Int) =
        ((monthlyGross - social(monthlyGross)) * 12).let { taxable ->
            incomeTaxSteps.sumOf { (taxable - it.from).coerceAtLeast(0) * it.extraRate }.toInt()
        }
}
