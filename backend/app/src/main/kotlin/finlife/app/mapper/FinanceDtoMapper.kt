package finlife.app.mapper

import finlife.app.dto.CarDto
import finlife.app.dto.FinanceDto
import finlife.app.dto.HomeDto
import finlife.app.dto.LoanDto
import finlife.app.dto.LoanOfferDto
import finlife.engine.Budget
import finlife.engine.Finances
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.HomeKind
import finlife.engine.Loan
import org.springframework.stereotype.Component

/** Homes, cars and loans with their costs, and whether the budget would still work out. */
@Component
class FinanceDtoMapper(
    private val content: GameContent,
    private val finances: Finances,
    private val budget: Budget,
) {
    fun toDto(s: GameState) =
        FinanceDto(
            homes =
                content.homes.map { h ->
                    val blocker = finances.homeBlocker(s, h)
                    HomeDto(
                        h.id,
                        h.name,
                        h.description,
                        h.kind,
                        h.monthly,
                        h.price,
                        finances.upfront(h),
                        if (h.kind == HomeKind.BUY) finances.mortgage(h).monthly.cents else null,
                        s.home == h.id,
                        if (blocker == null) budget.monthly(finances.moveTo(s, h.id)).cents else null,
                        blocker,
                    )
                },
            cars =
                content.cars.map {
                    CarDto(
                        it.id,
                        it.name,
                        it.description,
                        it.price,
                        it.monthly,
                        s.car == it.id,
                        finances.carBlocker(s, it),
                    )
                },
            loans = s.loans.map { LoanDto(it.name, it.balance.cents, it.monthly.cents, it.rate) },
            loanOffers =
                content.loans.map {
                    val monthly = Loan.annuity(it.name, it.amount, it.rate, it.years).monthly.cents
                    LoanOfferDto(it.id, it.name, it.description, it.amount, it.rate, it.years, monthly, finances.loanBlocker(s, it))
                },
        )
}
