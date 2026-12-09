package finlife.app.config

import finlife.engine.Activities
import finlife.engine.Budget
import finlife.engine.Businesses
import finlife.engine.CarCosts
import finlife.engine.Careers
import finlife.engine.ChildCosts
import finlife.engine.Decisions
import finlife.engine.Doctor
import finlife.engine.FinanceRules
import finlife.engine.Finances
import finlife.engine.Gambling
import finlife.engine.GameContent
import finlife.engine.Household
import finlife.engine.Housing
import finlife.engine.Inheritance
import finlife.engine.InsuranceCost
import finlife.engine.Investments
import finlife.engine.LifeFactory
import finlife.engine.LoanRates
import finlife.engine.MarketRules
import finlife.engine.PensionPay
import finlife.engine.PensionRules
import finlife.engine.Pensions
import finlife.engine.PeopleFactory
import finlife.engine.PocketMoney
import finlife.engine.Relationships
import finlife.engine.RentalIncome
import finlife.engine.Salary
import finlife.engine.SavingsPlans
import finlife.engine.Schedule
import finlife.engine.SideJobPay
import finlife.engine.SideJobs
import finlife.engine.SportPay
import finlife.engine.Sports
import finlife.engine.TaxRules
import finlife.engine.year.AchievementStep
import finlife.engine.year.AgingStep
import finlife.engine.year.BusinessStep
import finlife.engine.year.CareerStep
import finlife.engine.year.ChoiceStep
import finlife.engine.year.EconomyStep
import finlife.engine.year.EventStep
import finlife.engine.year.IllnessStep
import finlife.engine.year.IncomeStep
import finlife.engine.year.LoanStep
import finlife.engine.year.MarketStep
import finlife.engine.year.MortalityStep
import finlife.engine.year.NewYearStep
import finlife.engine.year.PensionStep
import finlife.engine.year.PeopleStep
import finlife.engine.year.QuietYearStep
import finlife.engine.year.RentalStep
import finlife.engine.year.SchoolStep
import finlife.engine.year.SportStep
import finlife.engine.year.StressStep
import finlife.engine.year.TaxReportStep
import finlife.engine.year.YearPipeline
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.io.ClassPathResource
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue

private inline fun <reified T> JsonMapper.load(file: String): T = readValue(ClassPathResource(file).getContentAsString(Charsets.UTF_8))

/** Wires the framework-free engine: content from the JSON files in /content, rules as plain objects. */
@Configuration
class EngineConfig {
    @Bean
    fun content(json: JsonMapper) =
        GameContent(
            stages = json.load("stages.json"),
            activities = json.load("activities.json"),
            socialActions = json.load("social-actions.json"),
            sideJobs = json.load("side-jobs.json"),
            events = json.load("events.json"),
            names = json.load("names.json"),
            quietYears = json.load("quiet-years.json"),
            choices = json.load("choices.json"),
            schools = json.load("schools.json"),
            professions = json.load("professions.json"),
            apprenticeships = json.load("apprenticeships.json"),
            studies = json.load("studies.json"),
            homes = json.load("homes.json"),
            cars = json.load("cars.json"),
            loans = json.load("loans.json"),
            sports = json.load("sports.json"),
            illnesses = json.load("illnesses.json"),
            insurance = json.load("insurance.json"),
            gambles = json.load("gambles.json"),
            businesses = json.load("businesses.json"),
        )

    @Bean
    fun careers(
        content: GameContent,
        people: PeopleFactory,
    ) = Careers(content, people)

    @Bean
    fun taxes(json: JsonMapper): TaxRules = json.load("taxes.json")

    @Bean
    fun financeRules(json: JsonMapper): FinanceRules = json.load("finance.json")

    @Bean
    fun marketRules(json: JsonMapper): MarketRules = json.load("markets.json")

    @Bean
    fun investments(
        market: MarketRules,
        taxes: TaxRules,
    ) = Investments(market, taxes)

    @Bean
    fun pensions(
        json: JsonMapper,
        careers: Careers,
        taxes: TaxRules,
    ) = Pensions(json.load<PensionRules>("pension.json"), careers, taxes)

    @Bean
    fun budget(
        content: GameContent,
        careers: Careers,
        taxes: TaxRules,
        finance: FinanceRules,
        market: MarketRules,
        doctor: Doctor,
        pensions: Pensions,
    ) = Budget(
        listOf(
            PocketMoney(content),
            SideJobPay(content),
            Salary(content, careers, taxes),
            Housing(content, finance),
            RentalIncome(content, finance),
            Household(finance),
            CarCosts(content),
            LoanRates(),
            SavingsPlans(market),
            SportPay(taxes),
            ChildCosts(),
            InsuranceCost(doctor),
            PensionPay(pensions, taxes),
        ),
    )

    @Bean
    fun finances(
        content: GameContent,
        finance: FinanceRules,
        budget: Budget,
    ) = Finances(content, finance, budget)

    @Bean
    fun schedule(
        content: GameContent,
        careers: Careers,
    ) = Schedule(content, careers)

    @Bean
    fun peopleFactory(content: GameContent) = PeopleFactory(content.names)

    @Bean
    fun lifeFactory(
        people: PeopleFactory,
        content: GameContent,
    ) = LifeFactory(people, content.names)

    @Bean
    fun activities(content: GameContent) = Activities(content)

    @Bean
    fun businesses(content: GameContent) = Businesses(content)

    @Bean
    fun inheritance(
        content: GameContent,
        finances: Finances,
        investments: Investments,
        businesses: Businesses,
        lives: LifeFactory,
    ) = Inheritance(content, finances, investments, businesses, lives)

    @Bean
    fun gambling(content: GameContent) = Gambling(content)

    @Bean
    fun doctor(content: GameContent) = Doctor(content)

    @Bean
    fun sports(content: GameContent) = Sports(content)

    @Bean
    fun decisions(content: GameContent) = Decisions(content)

    @Bean
    fun relationships(
        content: GameContent,
        people: PeopleFactory,
    ) = Relationships(content, people)

    @Bean
    fun sideJobs(
        content: GameContent,
        schedule: Schedule,
    ) = SideJobs(content, schedule)

    @Bean
    fun yearPipeline(
        content: GameContent,
        schedule: Schedule,
        people: PeopleFactory,
        budget: Budget,
        careers: Careers,
        taxes: TaxRules,
        investments: Investments,
        sports: Sports,
        doctor: Doctor,
        pensions: Pensions,
        finance: FinanceRules,
        businesses: Businesses,
        inheritance: Inheritance,
    ) = YearPipeline(
        listOf(
            // First, so what the year brought is credited at the age it happened.
            AchievementStep(inheritance),
            IncomeStep(content, budget),
            TaxReportStep(careers, taxes),
            LoanStep(),
            RentalStep(content, finance),
            MarketStep(investments),
            EconomyStep(investments.rules, people),
            PensionStep(pensions, investments),
            AgingStep(content),
            PeopleStep(),
            SchoolStep(content, people),
            CareerStep(careers, people),
            BusinessStep(businesses, taxes),
            SportStep(sports, taxes),
            EventStep(content),
            IllnessStep(content, doctor),
            ChoiceStep(content),
            StressStep(content, schedule),
            MortalityStep(),
            QuietYearStep(content),
            NewYearStep(schedule),
        ),
    )
}
