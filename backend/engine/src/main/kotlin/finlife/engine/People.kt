package finlife.engine

import kotlin.random.Random

fun <T> Random.pick(items: List<T>) = items[nextInt(items.size)]

fun Random.chance(probability: Double) = nextDouble() < probability

/** SplitMix64 finalizer: neighbouring seeds (consecutive years) must not give similar random streams. */
fun mix(seed: Long) =
    (seed + -0x61c8864680b583ebL)
        .let { (it xor (it ushr 30)) * -0x40a7b892e31b1a47L }
        .let {
            (it xor (it ushr 27)) * -0x6b2fb644ecceee15L
        }.let { it xor (it ushr 31) }

/** Dice for decisions within a year: reproducible, but different for every step of the story. */
fun GameState.random() = Random(mix(seed * 1_000_003 + age * 1_000L + feed.size))

/** Creates people with names from the content pool and a random portrait. */
class PeopleFactory(
    private val names: NamePool,
) {
    fun create(
        random: Random,
        id: Int,
        role: Role,
        age: Int,
        bond: Int,
        female: Boolean = random.nextBoolean(),
        lastName: String = random.pick(names.last),
    ) = Person(
        id,
        "${random.pick(names.first(female))} $lastName",
        role,
        female,
        age,
        bond,
        random.nextInt(Int.MAX_VALUE),
    )
}

/** A new class or workplace: see [leaveCircle], then [count] newcomers arrive. */
fun GameState.newCircle(
    role: Role,
    count: Int,
    factory: PeopleFactory,
    random: Random,
): GameState {
    val kept = leaveCircle(role).people
    val newcomers = (0 until count).map { factory.create(random, kept.nextId() + it, role, age + random.nextInt(-1, 2), 20) }
    return copy(people = kept + newcomers)
}

/** Leaving a class or workplace: close ones of [role] stay as friends, the rest go. */
fun GameState.leaveCircle(role: Role) =
    copy(
        people =
            people.mapNotNull {
                when {
                    it.role != role -> it
                    it.bond >= 50 -> it.copy(role = Role.FRIEND)
                    else -> null
                }
            },
    )

fun List<Person>.nextId() = (maxOfOrNull { it.id } ?: 0) + 1
