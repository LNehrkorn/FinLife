package finlife.engine

import kotlin.math.roundToInt

enum class Stat { HAPPINESS, HEALTH, INTELLIGENCE, LOOKS, STRESS }

typealias Effects = Map<Stat, Int>

data class Stats(
    val values: Map<Stat, Int>,
) {
    operator fun get(stat: Stat) = values.getValue(stat)

    fun with(
        effects: Effects,
        factor: Double = 1.0,
    ) = Stats(values.mapValues { (stat, v) -> (v + ((effects[stat] ?: 0) * factor).roundToInt()).coerceIn(0, 100) })
}

@JvmInline
value class Money(
    val cents: Long,
) : Comparable<Money> {
    operator fun plus(other: Money) = Money(cents + other.cents)

    operator fun minus(other: Money) = Money(cents - other.cents)

    operator fun times(factor: Int) = Money(cents * factor)

    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    companion object {
        val ZERO = Money(0)

        fun euros(amount: Int) = Money(amount * 100L)
    }
}

enum class Tone { NEUTRAL, GOOD, BAD }

data class FeedEntry(
    val age: Int,
    val text: String,
    val tone: Tone = Tone.NEUTRAL,
)

enum class Role(
    val family: Boolean,
) {
    MOTHER(true),
    FATHER(true),
    SIBLING(true),
    CLASSMATE(false),
    COLLEAGUE(false),
    FRIEND(false),
    ;

    val parent get() = this == MOTHER || this == FATHER
}

data class Person(
    val id: Int,
    val name: String,
    val role: Role,
    val female: Boolean,
    val age: Int,
    val bond: Int,
    val look: Int,
) {
    val firstName get() = name.substringBefore(' ')

    fun bondedBy(delta: Int) = copy(bond = (bond + delta).coerceIn(0, 100))
}

data class GameState(
    val seed: Long,
    val name: String,
    val female: Boolean,
    val look: Int,
    val age: Int,
    val stats: Stats,
    val money: Money,
    val timeLeft: Int,
    val sideJobs: List<String>,
    val uses: Map<String, Int>,
    val people: List<Person>,
    val feed: List<FeedEntry>,
    val alive: Boolean = true,
    val decisions: List<Decision> = emptyList(),
) {
    fun log(
        text: String,
        tone: Tone = Tone.NEUTRAL,
    ) = copy(feed = feed + FeedEntry(age, text, tone))

    fun affect(
        effects: Effects,
        factor: Double = 1.0,
    ) = copy(stats = stats.with(effects, factor))

    fun person(id: Int) = people.find { it.id == id } ?: throw RuleViolation("Diese Person gibt es nicht.")

    fun withPerson(person: Person) = copy(people = people.map { if (it.id == person.id) person else it })
}

/** A question waiting for the player's answer; the options come from the choice event in the content. */
data class Decision(
    val id: Int,
    val eventId: String,
    val text: String,
    val personId: Int? = null,
)

class RuleViolation(
    message: String,
) : RuntimeException(message)

fun rule(
    condition: Boolean,
    message: () -> String,
) {
    if (!condition) throw RuleViolation(message())
}
