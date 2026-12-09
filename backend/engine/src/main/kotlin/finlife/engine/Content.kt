package finlife.engine

interface Identified {
    val id: String
}

/** Something the player spends yearly time and money on. Negative cost means earnings. */
sealed interface Action : Identified {
    val name: String
    val minAge: Int
    val timeCost: Int
    val cost: Int

    /** How often per year, null for no limit. */
    val maxPerYear: Int? get() = null
}

enum class ActivityKind { LEISURE, ODD_JOB, SCHOOL, WORK, SPORT, VACATION, DATING }

/** How you fly on vacation: the flight costs [price] times economy, the trip does [comfort] times as much good. */
enum class Travel(
    val label: String,
    val price: Int,
    val comfort: Double,
) {
    ECONOMY("Economy", 1, 1.0),
    BUSINESS("Business Class", 4, 1.2),
    FIRST("First Class", 9, 1.4),
}

data class Activity(
    override val id: String,
    override val name: String,
    val description: String,
    val kind: ActivityKind,
    override val minAge: Int,
    override val timeCost: Int,
    override val cost: Int = 0,
    val effects: Effects = emptyMap(),
    val feedText: String,
    override val maxPerYear: Int? = null,
    val effort: Int = 0,
    /** Bond gained with everyone in your class or team, e.g. in a school club. */
    val circleBond: Int = 0,
    val risk: Risk? = null,
    /** Sport skill gained, for training in a club. */
    val skill: Int = 0,
    /** Which sport attribute the training targets, by position; null trains all of them. */
    val focus: Int? = null,
    /** For vacations: the economy flight, already part of [cost]; 0 means you go by train. */
    val flight: Int = 0,
    /** For dating: base chance to meet someone who likes you. */
    val matchChance: Double = 0.0,
) : Action {
    fun price(travel: Travel) = cost + flight * (travel.price - 1)
}

/** One way to win: with [chance] the stake comes back [multiplier] times. */
data class Prize(
    val chance: Double,
    val multiplier: Double,
    val text: String,
)

/** Lotto, casino and the like: you bet one of the [stakes] and maybe win one of the [prizes]. */
data class Gamble(
    override val id: String,
    override val name: String,
    val description: String,
    val stakes: List<Int>,
    val prizes: List<Prize>,
    override val minAge: Int = 18,
    override val timeCost: Int = 0,
    override val maxPerYear: Int? = null,
) : Action {
    override val cost get() = stakes.first()

    /** Share of all stakes paid back on average. */
    val payout get() = prizes.sumOf { it.chance * it.multiplier }
}

enum class Romance { ASK_OUT, LOVE, SAFE_LOVE, PROPOSE, BREAK_UP }

data class SocialAction(
    override val id: String,
    override val name: String,
    override val minAge: Int,
    override val timeCost: Int,
    override val cost: Int = 0,
    val bond: Int,
    val effects: Effects = emptyMap(),
    val feedText: String,
    val freeWithFamily: Boolean = false,
    /** Who this action is for, null for everyone. */
    val roles: Set<Role>? = null,
    /** Asks for friendship: the closer you are, the likelier a yes. */
    val befriend: Boolean = false,
    val romance: Romance? = null,
    override val maxPerYear: Int? = null,
) : Action {
    /** Romance is for people old enough themselves. */
    fun appliesTo(person: Person) = (roles == null || person.role in roles) && (romance == null || person.age >= minAge)

    /** Parents pay for family outings. */
    fun costFor(person: Person) = if (freeWithFamily && person.role.parent) 0 else cost
}

data class SideJob(
    override val id: String,
    val name: String,
    val description: String,
    val minAge: Int,
    val weeklyHours: Int,
    val monthlyPay: Int,
    val yearlyEffects: Effects = emptyMap(),
) : Identified

/** A phase of life: applies while the age is in range, announces itself when it starts. */
data class LifeStage(
    val fromAge: Int,
    val untilAge: Int = Int.MAX_VALUE,
    val label: String? = null,
    val text: String? = null,
    val yearlyEffects: Effects = emptyMap(),
    val pocketMoney: Int = 0,
    val weeklyHours: Int = 0,
) {
    fun covers(age: Int) = age in fromAge..untilAge
}

/** A school type; after the last school year it hands out its degree if the average is 4.0 or better. */
data class School(
    override val id: String,
    val name: String,
    val text: String,
    val fromAge: Int,
    val untilAge: Int,
    val weeklyHours: Int,
    val classmates: Int,
    /** Taken only with this average or better from the previous school. */
    val maxEntryGrade: Double = 6.0,
    val degree: String? = null,
    val yearlyEffects: Effects = emptyMap(),
) : Identified

/** A situation that asks the player what to do, e.g. a classmate wanting to be friends. */
data class ChoiceEvent(
    override val id: String,
    val text: String,
    val chance: Double,
    val minAge: Int = 0,
    val maxAge: Int = Int.MAX_VALUE,
    /** Someone with this role and at least [minBond] asks; the text can use {name}. */
    val person: Role? = null,
    val minBond: Int = 0,
    /** Only while you go to school. */
    val school: Boolean = false,
    val options: List<ChoiceOption>,
) : Identified {
    fun option(id: String) = options.find { it.id == id } ?: throw RuleViolation("Diese Antwort gibt es nicht.")
}

data class ChoiceOption(
    val id: String,
    val label: String,
    val text: String,
    val tone: Tone = Tone.NEUTRAL,
    val effects: Effects = emptyMap(),
    val money: Int = 0,
    val bond: Int = 0,
    val befriend: Boolean = false,
    val effort: Int = 0,
    /** Something may go wrong afterwards, e.g. getting caught. */
    val risk: Risk? = null,
)

data class Risk(
    val chance: Double,
    val text: String,
    val effects: Effects = emptyMap(),
    val money: Int = 0,
    val effort: Int = 0,
)

data class RandomEvent(
    override val id: String,
    val text: String,
    val chance: Double,
    val minAge: Int = 0,
    val effects: Effects = emptyMap(),
    val money: Int = 0,
    val tone: Tone = Tone.NEUTRAL,
) : Identified

/** Fills a year in which nothing else happened, so every age has its line in the feed. */
data class QuietYear(
    val text: String,
    val fromAge: Int = 0,
    val untilAge: Int = Int.MAX_VALUE,
)

data class NamePool(
    val female: List<String>,
    val male: List<String>,
    val last: List<String>,
) {
    fun first(female: Boolean) = if (female) this.female else male
}

data class GameContent(
    val stages: List<LifeStage>,
    val activities: List<Activity>,
    val socialActions: List<SocialAction>,
    val sideJobs: List<SideJob>,
    val events: List<RandomEvent>,
    val names: NamePool,
    val quietYears: List<QuietYear> = emptyList(),
    val choices: List<ChoiceEvent> = emptyList(),
    val schools: List<School> = emptyList(),
    val professions: List<Profession> = emptyList(),
    val apprenticeships: List<Apprenticeship> = emptyList(),
    val studies: List<Study> = emptyList(),
    val homes: List<Home> = emptyList(),
    val cars: List<Car> = emptyList(),
    val loans: List<LoanOffer> = emptyList(),
    val sports: List<Sport> = emptyList(),
    val illnesses: List<Illness> = emptyList(),
    val insurance: List<InsurancePlan> = emptyList(),
    val gambles: List<Gamble> = emptyList(),
    val businesses: List<BusinessType> = emptyList(),
) {
    init {
        listOf(
            activities,
            socialActions,
            sideJobs,
            events,
            choices,
            schools,
            professions,
            apprenticeships,
            studies,
            homes,
            cars,
            loans,
            sports,
            illnesses,
            insurance,
            gambles,
            businesses,
        ).map { list -> list.map(Identified::id) }
            .forEach { ids -> require(ids.size == ids.toSet().size) { "Doppelte Inhalts-IDs: $ids" } }
        require(listOf(names.female, names.male, names.last).none { it.isEmpty() }) { "Namensliste ist leer" }
    }

    fun stagesAt(age: Int) = stages.filter { it.covers(age) }

    fun activity(id: String) = activities.find { it.id == id } ?: throw RuleViolation("Unbekannte Aktivität: $id")

    fun socialAction(id: String) = socialActions.find { it.id == id } ?: throw RuleViolation("Unbekannte Aktion: $id")

    fun school(id: String) = schools.find { it.id == id } ?: throw RuleViolation("Unbekannte Schule: $id")

    fun choice(id: String) = choices.find { it.id == id } ?: throw RuleViolation("Unbekannte Frage: $id")

    fun gamble(id: String) = gambles.find { it.id == id } ?: throw RuleViolation("Unbekanntes Glücksspiel: $id")

    fun sideJob(id: String) = sideJobs.find { it.id == id } ?: throw RuleViolation("Unbekannter Nebenjob: $id")
}
