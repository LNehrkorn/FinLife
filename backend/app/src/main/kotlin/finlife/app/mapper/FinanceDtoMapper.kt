package finlife.app.mapper

import finlife.app.dto.CarDto
import finlife.app.dto.DepotDto
import finlife.app.dto.FinanceDto
import finlife.app.dto.HomeDto
import finlife.app.dto.LoanDto
import finlife.app.dto.LoanOfferDto
import finlife.app.dto.ProductDto
import finlife.engine.Budget
import finlife.engine.Credit
import finlife.engine.FinanceRules
import finlife.engine.Finances
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.HomeKind
import finlife.engine.Investments
import org.springframework.stereotype.Component

/** Homes, cars and loans with their costs, and whether the budget would still work out. */
@Component
class FinanceDtoMapper(
    private val content: GameContent,
    private val finances: Finances,
    private val budget: Budget,
    private val investments: Investments,
    private val rules: FinanceRules,
) {
    fun toDto(s: GameState) =
        FinanceDto(
            homes =
                content.homes.map { h ->
                    val blocker = finances.homeBlocker(s, h)
                    val cashBlocker = if (h.kind == HomeKind.BUY) finances.homeBlocker(s, h, cash = true) else blocker
                    HomeDto(
                        h.id,
                        h.name,
                        h.description,
                        h.kind,
                        s.price(h.monthly),
                        s.price(h.price),
                        finances.upfront(s, h),
                        if (h.kind == HomeKind.BUY) finances.mortgage(s, h).monthly.cents else null,
                        s.home == h.id,
                        if (blocker == null) budget.monthly(finances.moveTo(s, h.id)).cents else null,
                        blocker,
                        finances.upfront(s, h, cash = true),
                        if (cashBlocker == null) budget.monthly(finances.moveTo(s, h.id, cash = true)).cents else null,
                        cashBlocker,
                        finances.debt(s, h)?.cents,
                        rules.rent(s, h),
                        s.rentals.any { it.homeId == h.id },
                        s.rentals.any { it.homeId == h.id && it.vacant },
                        finances.letBlocker(s, h),
                        finances.letBlocker(s, h, cash = true),
                    )
                },
            cars =
                content.cars.map {
                    CarDto(
                        it.id,
                        it.name,
                        it.description,
                        s.price(it.price),
                        s.price(it.monthly),
                        s.car == it.id,
                        finances.carBlocker(s, it),
                    )
                },
            loans = s.loans.map { LoanDto(it.name, it.balance.cents, it.monthly.cents, it.rate) },
            loanOffers =
                content.loans.map {
                    val loan = finances.offer(s, it)
                    LoanOfferDto(
                        it.id,
                        it.name,
                        it.description,
                        s.price(it.amount),
                        loan.rate,
                        it.years,
                        loan.monthly.cents,
                        finances.loanBlocker(s, it),
                    )
                },
            creditScore = s.creditScore,
            creditLabel = Credit.label(s.creditScore),
            depot = depot(s),
        )

    private fun depot(s: GameState): DepotDto {
        val market = investments.market(s)
        return DepotDto(
            investments.rules.regime(market.regime).name,
            investments.depotValue(s),
            s.holdings.values.sumOf { it.investedCents },
            investments.rules.products.map {
                ProductDto(
                    it.id,
                    it.name,
                    it.description,
                    it.kind,
                    it.dividend,
                    market.prices.getValue(it.id).takeLast(30),
                    investments.value(s, it.id),
                    s.holdings[it.id]?.investedCents ?: 0,
                    s.plans[it.id] ?: 0,
                    investments.blocker(s, it),
                )
            },
        )
    }
}
