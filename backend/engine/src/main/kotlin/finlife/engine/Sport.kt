package finlife.engine

import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

enum class SportKind { TEAM, SOLO }

data class Team(
    val name: String,
    val strength: Int,
)

/** A sport with its invented league: teams for team sports, tournaments for solo sports. */
data class Sport(
    override val id: String,
    val name: String,
    val kind: SportKind,
    val league: String,
    /** What the season stat counts, e.g. "Punkte pro Spiel". */
    val stat: String,
    val statFactor: Double,
    val teams: List<Team> = emptyList(),
    val tournaments: List<String> = emptyList(),
    /** Yearly salary in euros for a rookie and for the best player in the best team. */
    val minSalary: Int = 0,
    val topSalary: Int = 0,
    /** Prize money in euros for the first round won; it doubles each round. */
    val prize: Int = 0,
    /** What makes a player good here, e.g. Wurf, Athletik, Verteidigung. Trained one by one. */
    val attributes: List<String> = emptyList(),
) : Identified {
    fun team(name: String) = teams.first { it.name == name }

    /**
     * What a team pays a player of [skill] per year: steep at the top, scaled by the club's size.
     * Rookies get a fraction of the star premium; after [ROOKIE_SEASONS] seasons the full one.
     */
    fun salary(
        skill: Int,
        team: Team,
        seasons: Int,
    ): Int {
        val experience = ((seasons + 1.0) / ROOKIE_SEASONS).coerceAtMost(1.0).pow(2)
        val premium = (topSalary - minSalary) * ((skill - 60).coerceIn(0, 40) / 40.0).pow(3) * experience
        return ((minSalary + premium) * team.strength / 80).roundToInt()
    }
}

data class Contract(
    val team: String,
    val salary: Int,
    val years: Int,
)

data class Offer(
    val team: String,
    val salary: Int,
    val years: Int,
    val negotiated: Boolean = false,
)

/** One season: where you stood, how you played, and for team sports the final table. */
data class Season(
    val age: Int,
    val team: String,
    val rank: Int,
    val rating: Int,
    val stat: Double,
    val injured: Boolean = false,
    val table: List<String> = emptyList(),
    val prize: Int = 0,
)

/** You in a sport: club player first, maybe a pro later. Tennis pros play the tour without a contract. */
data class Athlete(
    val sport: String,
    val skill: Int,
    val pro: Boolean = false,
    val contract: Contract? = null,
    val offers: List<Offer> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val trophies: List<String> = emptyList(),
    val retired: Boolean = false,
    /** Teams you applied to this year; each takes one application a year. */
    val applied: List<String> = emptyList(),
    /** One value per sport attribute. ponytail: [skill] is stored too and kept as their average, so old saves still load. */
    val attributes: List<Int> = List(ATTRIBUTES) { skill },
) {
    val weeklyHours get() =
        if (retired) {
            0
        } else if (pro) {
            PRO_HOURS
        } else {
            CLUB_HOURS
        }

    fun withAttributes(values: List<Int>) =
        values.map { it.coerceIn(0, 100) }.let { copy(attributes = it, skill = it.average().roundToInt()) }

    /** Age or an injury: moves every attribute alike. */
    fun shift(delta: Int) = withAttributes(attributes.map { it + delta })

    /** Natural growth: like training, it slows down the better you already are; decline hits everyone alike. */
    fun grow(
        delta: Int,
        random: Random,
    ) = if (delta <= 0) shift(delta) else train(delta / TRAINING, random = random)

    /**
     * Training helps a lot at first and hardly at the top: the gain shrinks with the square of what is left to learn.
     * Without [focus] it trains everything, with it one attribute twice as hard. Fractions round by chance.
     */
    fun train(
        gain: Double,
        focus: Int? = null,
        random: Random,
    ) = withAttributes(
        attributes.mapIndexed { i, a ->
            val amount =
                when (focus) {
                    null -> gain
                    i -> FOCUS * gain
                    else -> 0.0
                } * TRAINING * ((100 - a) / ROOM).pow(2)
            a + amount.toInt() + if (random.chance(amount % 1)) 1 else 0
        },
    )
}

private const val ROOKIE_SEASONS = 5
private const val ATTRIBUTES = 3
private const val FOCUS = 2
private const val TRAINING = 2.5

/** Attribute room at which training works at its base rate: below 40 faster, at 80 about a ninth. */
private const val ROOM = 60.0

private const val CLUB_HOURS = 4
private const val PRO_HOURS = 30
private const val MIN_AGE = 6
private const val NEGOTIATE_CHANCE = 0.55
private const val NEGOTIATE_RAISE = 1.2
private const val APPLY_AGE = 16
private const val APPLY_SKILL = 60

/** Teams want you clearly better than their level before they sign you off a tryout. */
private const val APPLY_MARGIN = 5

/** Joining a club, training, and deciding on offers. The seasons themselves are simulated in SportStep. */
class Sports(
    private val content: GameContent,
) {
    fun sport(id: String) = content.sports.find { it.id == id } ?: throw RuleViolation("Unbekannte Sportart: $id")

    fun blocker(state: GameState) =
        when {
            !state.alive -> "Dieses Leben ist vorbei."
            state.age < MIN_AGE -> "Vereine nehmen dich ab $MIN_AGE Jahren."
            state.athlete?.pro == true -> "Du bist schon Profi."
            else -> null
        }

    fun join(
        state: GameState,
        id: String,
        random: Random = state.random(),
    ): GameState {
        val sport = sport(id)
        blocker(state)?.let { throw RuleViolation(it) }
        rule(state.athlete?.sport != id || state.athlete.retired) { "Da bist du schon im Verein." }
        val talent = 20 + random.nextInt(25) + state.stats[Stat.HEALTH] / 10
        val athlete = Athlete(id, talent).let { a -> a.withAttributes(a.attributes.map { it + random.nextInt(-5, 6) }) }
        return state.copy(athlete = athlete).log("Du spielst jetzt ${sport.name} im Verein.", Tone.GOOD)
    }

    fun quit(state: GameState): GameState {
        val athlete = state.athlete ?: throw RuleViolation("Du bist in keinem Verein.")
        val sport = sport(athlete.sport)
        return if (athlete.pro) {
            state.copy(athlete = retire(athlete)).log("Du beendest deine Profikarriere im ${sport.name}.")
        } else {
            state.copy(athlete = null).log("Du hörst mit ${sport.name} im Verein auf.")
        }
    }

    fun accept(
        state: GameState,
        index: Int,
    ): GameState {
        val athlete = state.athlete ?: throw RuleViolation("Du bist in keinem Verein.")
        val offer = athlete.offers.getOrNull(index) ?: throw RuleViolation("Dieses Angebot gibt es nicht mehr.")
        val quitSchool =
            state.school?.let {
                state
                    .copy(school = null)
                    .leaveCircle(Role.CLASSMATE)
                    .log("Du brichst die Schule ab und setzt alles auf den Sport. Ohne Abschluss wird es danach schwer.", Tone.BAD)
            } ?: state
        val quitJob =
            quitSchool.occupation?.let {
                quitSchool.copy(occupation = null).log("Für den Sport hörst du in deinem bisherigen Job auf.")
            } ?: quitSchool
        val signed =
            athlete.copy(
                pro = true,
                contract = if (offer.years > 0) Contract(offer.team, offer.salary, offer.years) else null,
                offers = emptyList(),
            )
        val text =
            if (offer.years > 0) {
                "Unterschrieben! ${offer.years} Jahre bei ${offer.team} für ${offer.salary} € im Jahr."
            } else {
                "Du spielst ab jetzt auf der ${sport(athlete.sport).league}."
            }
        return quitJob.copy(athlete = signed).log(text, Tone.GOOD)
    }

    fun reject(
        state: GameState,
        index: Int,
    ): GameState {
        val athlete = state.athlete ?: throw RuleViolation("Du bist in keinem Verein.")
        val offer = athlete.offers.getOrNull(index) ?: throw RuleViolation("Dieses Angebot gibt es nicht mehr.")
        return state.copy(athlete = athlete.copy(offers = athlete.offers - offer)).log("Angebot von ${offer.team} abgelehnt.")
    }

    /** Ask for 20 % more: works about every second time, otherwise the offer is gone. Only once per offer. */
    fun negotiate(
        state: GameState,
        index: Int,
        random: Random = state.random(),
    ): GameState {
        val athlete = state.athlete ?: throw RuleViolation("Du bist in keinem Verein.")
        val offer = athlete.offers.getOrNull(index) ?: throw RuleViolation("Dieses Angebot gibt es nicht mehr.")
        rule(offer.years > 0 && !offer.negotiated) { "Hier gibt es nichts mehr zu verhandeln." }
        if (!random.chance(NEGOTIATE_CHANCE)) {
            return state
                .copy(athlete = athlete.copy(offers = athlete.offers - offer))
                .log("${offer.team} zieht das Angebot beleidigt zurück.", Tone.BAD)
        }
        val better = offer.copy(salary = (offer.salary * NEGOTIATE_RAISE).roundToInt(), negotiated = true)
        return state
            .copy(athlete = athlete.copy(offers = athlete.offers.map { if (it == offer) better else it }))
            .log("${offer.team} legt nach: ${better.salary} € im Jahr.", Tone.GOOD)
    }

    /** Without a contract you can try out at any team once a year: the stronger the team compared to you, the slimmer the chance. */
    fun apply(
        state: GameState,
        teamName: String,
        random: Random = state.random(),
    ): GameState {
        val athlete = state.athlete ?: throw RuleViolation("Du bist in keinem Verein.")
        val sport = sport(athlete.sport)
        val team = sport.teams.find { it.name == teamName } ?: throw RuleViolation("Dieses Team gibt es nicht.")
        rule(state.alive && !athlete.retired && athlete.contract == null) { "Bewerben kannst du dich nur ohne Vertrag." }
        rule(state.age >= APPLY_AGE) { "Profiteams nehmen Bewerbungen ab $APPLY_AGE Jahren." }
        rule(athlete.skill >= APPLY_SKILL) { "Unter $APPLY_SKILL Können lädt dich kein Profiteam ein." }
        rule(
            teamName !in athlete.applied &&
                athlete.offers.none {
                    it.team == teamName
                },
        ) { "Bei ${team.name} hast du dich dieses Jahr schon beworben." }
        val tried = athlete.copy(applied = athlete.applied + teamName)
        if (!random.chance(winChance(athlete.skill, team.strength + APPLY_MARGIN))) {
            return state.copy(athlete = tried).log("${team.name} sagt nach dem Probetraining ab.", Tone.BAD)
        }
        val offer = Offer(team.name, sport.salary(athlete.skill, team, athlete.seasons.size), random.nextInt(1, 4))
        return state
            .copy(athlete = tried.copy(offers = tried.offers + offer))
            .log("Probetraining überzeugt! ${team.name} bietet dir ${offer.years} Jahre für ${offer.salary} € im Jahr.", Tone.GOOD)
    }

    companion object {
        fun retire(athlete: Athlete) = athlete.copy(pro = false, contract = null, offers = emptyList(), retired = true)

        /** Chance to win a round against an opponent of [opponent] strength. */
        fun winChance(
            rating: Int,
            opponent: Int,
        ) = 1 / (1 + exp((opponent - rating) / 5.0))
    }
}

/** Pro salary, taxed like any other. Tennis prize money is paid in SportStep. */
class SportPay(
    private val taxes: TaxRules,
) : BudgetSource {
    override fun lines(state: GameState): List<BudgetLine> {
        val gross = (state.athlete?.contract?.salary ?: return emptyList()) / 12
        return listOf(
            BudgetLine("Profigehalt (brutto)", Money.euros(gross), LineKind.EARNED),
            BudgetLine("Sozialabgaben Sport", Money.euros(-taxes.social(gross)), LineKind.TAX),
            BudgetLine("Lohnsteuer Sport", Money.euros(-taxes.incomeTax(gross)), LineKind.TAX),
            BudgetLine("Soli Sport", Money.euros(-taxes.soli(gross)), LineKind.TAX),
        )
    }
}
