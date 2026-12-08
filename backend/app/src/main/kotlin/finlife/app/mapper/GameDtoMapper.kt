package finlife.app.mapper

import finlife.app.dto.AchievementDto
import finlife.app.dto.AnswerDto
import finlife.app.dto.AthleteDto
import finlife.app.dto.BudgetLineDto
import finlife.app.dto.BusinessDto
import finlife.app.dto.BusinessTypeDto
import finlife.app.dto.BusinessesDto
import finlife.app.dto.CareerDto
import finlife.app.dto.DecisionDto
import finlife.app.dto.EconomyDto
import finlife.app.dto.EstateDto
import finlife.app.dto.GambleDto
import finlife.app.dto.GameDto
import finlife.app.dto.HealthDto
import finlife.app.dto.HeirDto
import finlife.app.dto.IllnessDto
import finlife.app.dto.OptionDto
import finlife.app.dto.PathDto
import finlife.app.dto.PensionDto
import finlife.app.dto.PersonDto
import finlife.app.dto.ProvisionDto
import finlife.app.dto.SchoolDto
import finlife.app.dto.SideJobDto
import finlife.app.dto.SportChoiceDto
import finlife.app.dto.SportsDto
import finlife.engine.ACHIEVEMENTS
import finlife.engine.Activity
import finlife.engine.Apprenticeship
import finlife.engine.Budget
import finlife.engine.Businesses
import finlife.engine.Careers
import finlife.engine.Doctor
import finlife.engine.GameContent
import finlife.engine.GameState
import finlife.engine.Inheritance
import finlife.engine.Investments
import finlife.engine.Path
import finlife.engine.Pensions
import finlife.engine.Person
import finlife.engine.Profession
import finlife.engine.Schedule
import finlife.engine.SideJobs
import finlife.engine.Sports
import finlife.engine.Study
import finlife.engine.blocker
import finlife.engine.usesLeft
import org.springframework.stereotype.Component
import java.util.UUID
import kotlin.math.roundToInt

/** Engine state → what the client gets, including why an option is not available. */
@Component
class GameDtoMapper(
    private val content: GameContent,
    private val schedule: Schedule,
    private val jobs: SideJobs,
    private val budget: Budget,
    private val careers: Careers,
    private val financeMapper: FinanceDtoMapper,
    private val sports: Sports,
    private val doctor: Doctor,
    private val pensions: Pensions,
    private val investments: Investments,
    private val businesses: Businesses,
    private val inheritance: Inheritance,
) {
    fun toDto(
        id: UUID,
        s: GameState,
    ): GameDto {
        val school =
            s.school?.let { e -> content.school(e.schoolId).let { SchoolDto(it.name, e.grades, e.average, it.untilAge, it.degree) } }
        return GameDto(
            id = id,
            seed = s.seed,
            name = s.name,
            female = s.female,
            look = s.look,
            age = s.age,
            stage =
                school?.name ?: content
                    .stagesAt(s.age)
                    .mapNotNull { it.label }
                    .lastOrNull()
                    .orEmpty(),
            alive = s.alive,
            stats = s.stats.values,
            moneyCents = s.money.cents,
            economy =
                investments.market(s).regime.let { id ->
                    EconomyDto(investments.rules.regime(id).name, s.inflation, s.priceLevel)
                },
            budget = budget.lines(s).map { BudgetLineDto(it.label, it.monthly.cents, it.kind) },
            timeLeft = s.timeLeft,
            weeklyHours = schedule.occupiedHours(s),
            weeklyCapacity = schedule.capacity(s),
            feed = s.feed,
            people = s.people.map { person(s, it) },
            school = school,
            degrees = s.degrees,
            career =
                s.occupation?.let { o ->
                    val path = careers.path(o.track, o.id)
                    CareerDto(
                        o.track,
                        path.name,
                        careers.title(o),
                        o.since,
                        years(path),
                        careers.monthlyGross(s),
                        o.overtime,
                        o.grades,
                        careers.switchBlocker(s),
                    )
                },
            finance = financeMapper.toDto(s),
            sport = sport(s),
            pension =
                PensionDto(
                    s.pensionPoints,
                    pensions.pension(s.pensionPoints, s.retiredAt ?: s.age, s.priceLevel),
                    pensions.expected(s),
                    pensions.rules.age,
                    pensions.rules.earliest,
                    s.retiredAt,
                    pensions.retireBlocker(s),
                    pensions.rules.products.map {
                        val p = s.provisions[it.id]
                        ProvisionDto(it.id, it.name, it.description, it.kind, p?.monthly ?: 0, p?.valueCents ?: 0, p?.payout ?: 0)
                    },
                ),
            health =
                HealthDto(
                    s.insurance,
                    doctor.viaParents(s),
                    content.insurance.map { it.copy(monthly = s.price(it.monthly)) },
                    s.illnesses.map(doctor::illness).map { IllnessDto(it.id, it.name, it.cost, doctor.cost(s, it)) },
                    doctor.checkUpCost(s),
                    doctor.checkUpBlocker(s),
                ),
            paths =
                careers.paths().map {
                    PathDto(
                        it.track,
                        it.id,
                        it.name,
                        it.description,
                        years(it),
                        it.weeklyHours,
                        s.price(pay(it)),
                        it.requires.joinToString(" oder ") { r -> r.describe() }.ifEmpty { null },
                        careers.blocker(s, it),
                        (it as? Profession)?.let { job -> (careers.hireChance(s, job) * 100).roundToInt() },
                    )
                },
            decisions =
                s.decisions.map { d ->
                    val person = s.people.find { it.id == d.personId }?.let { person(s, it) }
                    DecisionDto(d.id, d.text, person, content.choice(d.eventId).options.map { AnswerDto(it.id, it.label) })
                },
            activities = content.activities.map { activity(s, it) },
            gambles =
                content.gambles.map {
                    GambleDto(
                        it.id,
                        it.name,
                        it.description,
                        it.stakes,
                        it.timeCost,
                        it.payout,
                        s.usesLeft(it),
                        s.blocker(it, it.stakes.first()),
                    )
                },
            gamblingCents = s.gambling.cents,
            worth = s.worth,
            achievements =
                ACHIEVEMENTS.map { a -> AchievementDto(a.id, a.title, a.description, s.achievements.find { it.id == a.id }?.age) },
            estate =
                inheritance.shares(s).let { shares ->
                    EstateDto(
                        inheritance.estate(s).cents,
                        s.heir,
                        inheritance.children(s).map {
                            val share = shares.getValue(it.id)
                            HeirDto(it.id, it.name, it.age, share.gross.cents, share.tax.cents)
                        },
                        s.ancestors,
                    )
                },
            business =
                BusinessesDto(
                    s.business?.let { b ->
                        val t = businesses.type(b.type)
                        BusinessDto(
                            t.name,
                            b.since,
                            b.employees,
                            t.maxEmployees,
                            s.price(t.wage),
                            b.lastProfit,
                            businesses.value(s),
                            businesses.weeklyHours(s),
                        )
                    },
                    content.businesses.map {
                        BusinessTypeDto(
                            it.id,
                            it.name,
                            it.description,
                            s.price(it.startCost),
                            it.weeklyHours,
                            s.price(it.wage),
                            it.maxEmployees,
                            it.requires.joinToString(" oder ") { r -> r.describe() }.ifEmpty { null },
                            businesses.blocker(s, it),
                        )
                    },
                ),
            sideJobs =
                content.sideJobs.map {
                    val active = it.id in s.sideJobs
                    SideJobDto(
                        it.id,
                        it.name,
                        it.description,
                        it.weeklyHours,
                        it.monthlyPay,
                        active,
                        if (active) null else jobs.blocker(s, it),
                    )
                },
        )
    }

    private fun sport(s: GameState) =
        SportsDto(
            content.sports.map { SportChoiceDto(it.id, it.name, it.kind, it.league) },
            sports.blocker(s),
            s.athlete?.let { a ->
                val sport = sports.sport(a.sport)
                AthleteDto(
                    sport.name,
                    sport.kind,
                    sport.league,
                    sport.stat,
                    a.skill,
                    sport.attributes.zip(a.attributes).toMap(),
                    a.pro,
                    a.retired,
                    a.contract?.team,
                    a.contract?.salary,
                    a.contract?.years,
                    a.offers,
                    a.seasons,
                    a.trophies,
                    sport.teams.associate { it.name to it.strength },
                    a.applied,
                )
            },
        )

    private fun years(path: Path) =
        when (path) {
            is Apprenticeship -> path.years
            is Study -> path.years
            is Profession -> null
        }

    private fun pay(path: Path) =
        when (path) {
            is Apprenticeship -> path.monthlyPay.first()
            is Study -> path.monthlyGrant
            is Profession -> path.levels.first().monthlyGross
        }

    private fun activity(
        s: GameState,
        a: Activity,
    ) = OptionDto(a.id, a.name, a.description, a.kind, a.timeCost, s.price(a.cost), s.blocker(a), s.usesLeft(a), a.focus, s.price(a.flight))

    private fun person(
        s: GameState,
        p: Person,
    ) = PersonDto(
        p.id,
        p.name,
        p.role,
        p.female,
        p.age,
        p.bond,
        p.look,
        s.price(p.income),
        content.socialActions.filter { it.appliesTo(p) }.map {
            val cost = s.price(it.costFor(p))
            OptionDto(it.id, it.name, null, null, it.timeCost, cost, s.blocker(it, cost), s.usesLeft(it))
        },
    )
}
