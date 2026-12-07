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

enum class ActivityKind { LEISURE, ODD_JOB }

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
) : Action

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
) : Action {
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
    val classmates: Int = 0,
) {
    fun covers(age: Int) = age in fromAge..untilAge
}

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
) {
    init {
        listOf(activities, socialActions, sideJobs, events)
            .map { list -> list.map(Identified::id) }
            .forEach { ids -> require(ids.size == ids.toSet().size) { "Doppelte Inhalts-IDs: $ids" } }
        require(listOf(names.female, names.male, names.last).none { it.isEmpty() }) { "Namensliste ist leer" }
    }

    fun stagesAt(age: Int) = stages.filter { it.covers(age) }

    fun activity(id: String) = activities.find { it.id == id } ?: throw RuleViolation("Unbekannte Aktivität: $id")

    fun socialAction(id: String) = socialActions.find { it.id == id } ?: throw RuleViolation("Unbekannte Aktion: $id")

    fun sideJob(id: String) = sideJobs.find { it.id == id } ?: throw RuleViolation("Unbekannter Nebenjob: $id")
}
