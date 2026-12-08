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

/** A turning point in life that the player sees as its own pop-up. */
enum class Milestone { SCHOOL, DEGREE, JOB, PROMOTION, JOB_END, OFFER, TITLE, CONTRACT_END, CAREER_END, DEBT_FREE }

data class FeedEntry(
    val age: Int,
    val text: String,
    val tone: Tone = Tone.NEUTRAL,
    val milestone: Milestone? = null,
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
    PARTNER(false),
    SPOUSE(false),
    CHILD(true),
    ;

    val parent get() = this == MOTHER || this == FATHER

    val partner get() = this == PARTNER || this == SPOUSE

    /** Class or team: people you see every day without choosing them. */
    val circle get() = this == CLASSMATE || this == COLLEAGUE
}

data class Person(
    val id: Int,
    val name: String,
    val role: Role,
    val female: Boolean,
    val age: Int,
    val bond: Int,
    val look: Int,
    /** Net monthly income at birth prices; a spouse shares it with you. */
    val income: Int = 0,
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
    val school: Enrollment? = null,
    val degrees: List<Degree> = emptyList(),
    /** Learning or working effort this year, from activities and decisions. */
    val effort: Int = 0,
    val occupation: Occupation? = null,
    /** Years worked per profession. */
    val experience: Map<String, Int> = emptyMap(),
    /** Null while living with the parents. */
    val home: String? = null,
    val car: String? = null,
    val loans: List<Loan> = emptyList(),
    /** Null until the first market year; then prices since birth. */
    val market: Market? = null,
    val holdings: Map<String, Holding> = emptyMap(),
    /** Monthly savings plan in euros per product. */
    val plans: Map<String, Int> = emptyMap(),
    /** Part of this year's tax-free allowance on capital gains already used, in euros. */
    val allowanceUsed: Int = 0,
    val athlete: Athlete? = null,
    /** Illnesses waiting for treatment. */
    val illnesses: List<String> = emptyList(),
    val insurance: String = "basic",
    val pensionPoints: Double = 0.0,
    val retiredAt: Int? = null,
    val provisions: Map<String, Provision> = emptyMap(),
    /** Prices since birth: 1.0 at birth, 1.5 after half again; scales prices, rents, wages and benefits. */
    val priceLevel: Double = 1.0,
    /** Last year's inflation, e.g. 0.021. */
    val inflation: Double = 0.0,
    /** Schufa score from 0 to 100, see [Credit]. */
    val creditScore: Int = Credit.START,
    /** Won minus lost at gambling, over the whole life. */
    val gambling: Money = Money.ZERO,
    /** Homes you own but let to tenants. */
    val rentals: List<Rental> = emptyList(),
    val business: Business? = null,
    /** Testament: the child who inherits everything, or null to split it equally among the children. */
    val heir: Int? = null,
    /** Your forebears in this dynasty, oldest first. */
    val ancestors: List<Ancestor> = emptyList(),
    /** Net worth in cents at the end of each year of age. */
    val worth: Map<Int, Long> = emptyMap(),
    val achievements: List<Unlocked> = emptyList(),
) {
    /** Today's price of something that cost [euros] at birth. */
    fun price(euros: Int) = (euros * priceLevel).roundToInt()

    fun log(
        text: String,
        tone: Tone = Tone.NEUTRAL,
        milestone: Milestone? = null,
    ) = copy(feed = feed + FeedEntry(age, text, tone, milestone))

    fun affect(
        effects: Effects,
        factor: Double = 1.0,
    ) = copy(stats = stats.with(effects, factor))

    /** What happens when a risk comes true. */
    fun suffer(
        risk: Risk,
        name: String = "",
    ) = copy(money = money + Money.euros(risk.money), effort = effort + risk.effort)
        .affect(risk.effects)
        .log(risk.text.replace("{name}", name), Tone.BAD)

    val learning get() = school != null || occupation?.track == Track.STUDY

    val working get() = occupation != null && occupation.track != Track.STUDY || business != null

    fun person(id: Int) = people.find { it.id == id } ?: throw RuleViolation("Diese Person gibt es nicht.")

    fun withPerson(person: Person) = copy(people = people.map { if (it.id == person.id) person else it })
}

/** Someone you played before in this family line, with what they left. */
data class Ancestor(
    val name: String,
    val age: Int,
    val estate: Money,
)

/** A question waiting for the player's answer; the options come from the choice event in the content. */
data class Decision(
    val id: Int,
    val eventId: String,
    val text: String,
    val personId: Int? = null,
)

data class Enrollment(
    val schoolId: String,
    val grades: List<Double> = emptyList(),
) {
    val average get() = grades.takeIf { it.isNotEmpty() }?.average()?.let(Grades::round)
}

/** A finished school or training, e.g. Abitur with 2.1. */
data class Degree(
    val name: String,
    val grade: Double,
    val age: Int,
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
