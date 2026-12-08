package finlife.app.dto

import finlife.engine.ActivityKind
import finlife.engine.Ancestor
import finlife.engine.Degree
import finlife.engine.FeedEntry
import finlife.engine.HomeKind
import finlife.engine.InsurancePlan
import finlife.engine.LineKind
import finlife.engine.Offer
import finlife.engine.ProductKind
import finlife.engine.ProvisionKind
import finlife.engine.Role
import finlife.engine.Season
import finlife.engine.SportKind
import finlife.engine.Stat
import finlife.engine.Track
import java.util.UUID

data class PlayerDto(
    val id: UUID,
)

data class OptionDto(
    val id: String,
    val name: String,
    val description: String?,
    val kind: ActivityKind?,
    val timeCost: Int,
    val cost: Int,
    val blocker: String?,
    val usesLeft: Int?,
    /** For sport training: which of your attributes it trains. */
    val focus: Int? = null,
    /** For vacations: the economy flight price; other classes multiply it. */
    val flight: Int = 0,
)

/** A game of chance with its stakes and how much of all stakes it pays back on average. */
data class GambleDto(
    val id: String,
    val name: String,
    val description: String,
    val stakes: List<Int>,
    val timeCost: Int,
    val payout: Double,
    val usesLeft: Int?,
    val blocker: String?,
)

data class SideJobDto(
    val id: String,
    val name: String,
    val description: String,
    val weeklyHours: Int,
    val monthlyPay: Int,
    val active: Boolean,
    val blocker: String?,
)

data class PersonDto(
    val id: Int,
    val name: String,
    val role: Role,
    val female: Boolean,
    val age: Int,
    val bond: Int,
    val look: Int,
    /** Net monthly income, shared with you once you are married. */
    val income: Int,
    val actions: List<OptionDto>,
)

data class AnswerDto(
    val id: String,
    val label: String,
)

data class DecisionDto(
    val id: Int,
    val text: String,
    val person: PersonDto?,
    val options: List<AnswerDto>,
)

data class SchoolDto(
    val name: String,
    val grades: List<Double>,
    val average: Double?,
    val untilAge: Int,
    val degree: String?,
)

/** What you do now: training, studies or a job. */
data class CareerDto(
    val track: Track,
    val name: String,
    val title: String,
    val since: Int,
    val years: Int?,
    val monthlyGross: Int,
    val overtime: Boolean,
    val grades: List<Double>,
    /** Why you cannot apply at another company now, null if you can. */
    val switchBlocker: String?,
)

/** A training, study or job you could start, with what it needs and pays. */
data class PathDto(
    val track: Track,
    val id: String,
    val name: String,
    val description: String,
    val years: Int?,
    val weeklyHours: Int,
    val monthlyGross: Int,
    val requires: String?,
    val blocker: String?,
    /** Chance in percent that an application is accepted; null for training and studies. */
    val hireChance: Int?,
)

/** A home with what it costs and what would be left each month after moving in. */
data class HomeDto(
    val id: String,
    val name: String,
    val description: String,
    val kind: HomeKind,
    val monthly: Int,
    val price: Int,
    val upfront: Int,
    val mortgageRate: Long?,
    val current: Boolean,
    val leftMonthlyCents: Long?,
    val blocker: String?,
    /** Buying outright: full price plus purchase costs, no mortgage. */
    val cashUpfront: Int,
    val cashLeftMonthlyCents: Long?,
    val cashBlocker: String?,
    /** Mortgage still owed on the home you live in or let. */
    val debtCents: Long?,
    /** Monthly rent tenants would pay or pay. */
    val rentMonthly: Int,
    /** Owned and let to tenants; [vacant] while they are gone. */
    val let: Boolean,
    val vacant: Boolean,
    /** Buying to let, with a mortgage or in cash. */
    val letBlocker: String?,
    val letCashBlocker: String?,
)

data class CarDto(
    val id: String,
    val name: String,
    val description: String,
    val price: Int,
    val monthly: Int,
    val owned: Boolean,
    val blocker: String?,
)

data class LoanDto(
    val name: String,
    val balanceCents: Long,
    val monthlyCents: Long,
    val rate: Double,
)

data class LoanOfferDto(
    val id: String,
    val name: String,
    val description: String,
    val amount: Int,
    val rate: Double,
    val years: Int,
    val monthlyCents: Long,
    val blocker: String?,
)

/** A security with its yearly price history and what you hold of it. */
data class ProductDto(
    val id: String,
    val name: String,
    val description: String,
    val kind: ProductKind,
    val dividend: Double,
    val history: List<Long>,
    val valueCents: Long,
    val investedCents: Long,
    val monthlyPlan: Int,
    val blocker: String?,
)

data class DepotDto(
    val regime: String,
    val valueCents: Long,
    val investedCents: Long,
    val products: List<ProductDto>,
)

data class FinanceDto(
    val homes: List<HomeDto>,
    val cars: List<CarDto>,
    val loans: List<LoanDto>,
    val loanOffers: List<LoanOfferDto>,
    /** Schufa score 0 to 100 and what banks call it. */
    val creditScore: Int,
    val creditLabel: String,
    val depot: DepotDto,
)

data class BudgetLineDto(
    val label: String,
    val monthlyCents: Long,
    val kind: LineKind,
)

data class SportChoiceDto(
    val id: String,
    val name: String,
    val kind: SportKind,
    val league: String,
)

/** Your sport: skill, contract, offers, seasons with tables, trophies. */
data class AthleteDto(
    val sport: String,
    val kind: SportKind,
    val league: String,
    val stat: String,
    val skill: Int,
    /** Sport attributes like Wurf or Tempo with your value; skill is their average. */
    val attributes: Map<String, Int>,
    val pro: Boolean,
    val retired: Boolean,
    val team: String?,
    val salary: Int?,
    val yearsLeft: Int?,
    val offers: List<Offer>,
    val seasons: List<Season>,
    val trophies: List<String>,
    /** Team strengths for the league table, by name. */
    val strengths: Map<String, Int>,
    /** Teams you already applied to this year. */
    val applied: List<String>,
)

data class SportsDto(
    val choices: List<SportChoiceDto>,
    val blocker: String?,
    val athlete: AthleteDto?,
)

/** An illness with your share of the treatment cost under the current insurance. */
data class IllnessDto(
    val id: String,
    val name: String,
    val fullCost: Int,
    val cost: Int,
)

data class HealthDto(
    val insurance: String,
    val viaParents: Boolean,
    val plans: List<InsurancePlan>,
    val illnesses: List<IllnessDto>,
    val checkUpCost: Int,
    val checkUpBlocker: String?,
)

data class ProvisionDto(
    val id: String,
    val name: String,
    val description: String,
    val kind: ProvisionKind,
    val monthly: Int,
    val valueCents: Long,
    val payout: Int,
)

/** Statutory pension so far and as expected, retiring, and private contracts. */
data class PensionDto(
    val points: Double,
    /** Gross pension if you retired now, with deduction. */
    val now: Int,
    val expected: Int,
    val regularAge: Int,
    val earliestAge: Int,
    val retiredAt: Int?,
    val retireBlocker: String?,
    val products: List<ProvisionDto>,
)

/** A company you could found, with why not if you cannot. */
data class BusinessTypeDto(
    val id: String,
    val name: String,
    val description: String,
    val startCost: Int,
    val weeklyHours: Int,
    val wage: Int,
    val maxEmployees: Int,
    val requires: String?,
    val blocker: String?,
)

/** Your company now. */
data class BusinessDto(
    val name: String,
    val since: Int,
    val employees: Int,
    val maxEmployees: Int,
    /** Monthly gross per employee, employer costs come on top. */
    val wage: Int,
    val lastProfit: Int,
    val value: Int,
    val weeklyHours: Int,
)

data class BusinessesDto(
    val current: BusinessDto?,
    val types: List<BusinessTypeDto>,
)

/** A child's part of what you leave behind, after Erbschaftsteuer. */
data class HeirDto(
    val id: Int,
    val name: String,
    val age: Int,
    val grossCents: Long,
    val taxCents: Long,
)

/** What you would leave behind today, the testament and your forebears. */
data class EstateDto(
    val valueCents: Long,
    /** Child who inherits all, null for equal shares. */
    val heir: Int?,
    val heirs: List<HeirDto>,
    val ancestors: List<Ancestor>,
)

/** An achievement; [age] is when you reached it, null while still open. */
data class AchievementDto(
    val id: String,
    val title: String,
    val description: String,
    val age: Int?,
)

/** Economic phase, last year's inflation and prices compared to birth (1.0). */
data class EconomyDto(
    val phase: String,
    val inflation: Double,
    val priceLevel: Double,
)

/** Everything the main screen shows, with the server deciding what is possible. */
data class GameDto(
    val id: UUID,
    val seed: Long,
    val name: String,
    val female: Boolean,
    val look: Int,
    val age: Int,
    val stage: String,
    val alive: Boolean,
    val stats: Map<Stat, Int>,
    val moneyCents: Long,
    val economy: EconomyDto,
    val budget: List<BudgetLineDto>,
    val timeLeft: Int,
    val weeklyHours: Int,
    val weeklyCapacity: Int,
    val feed: List<FeedEntry>,
    val people: List<PersonDto>,
    val decisions: List<DecisionDto>,
    val school: SchoolDto?,
    val degrees: List<Degree>,
    val career: CareerDto?,
    val paths: List<PathDto>,
    val finance: FinanceDto,
    val sport: SportsDto,
    val health: HealthDto,
    val pension: PensionDto,
    val activities: List<OptionDto>,
    val sideJobs: List<SideJobDto>,
    val gambles: List<GambleDto>,
    val business: BusinessesDto,
    val estate: EstateDto,
    /** Net worth in cents at the end of each year of age, by age. */
    val worth: Map<Int, Long>,
    val achievements: List<AchievementDto>,
    /** Won minus lost at gambling over the whole life. */
    val gamblingCents: Long,
)
