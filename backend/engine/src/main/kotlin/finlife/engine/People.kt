package finlife.engine

import kotlin.random.Random

fun <T> Random.pick(items: List<T>) = items[nextInt(items.size)]

fun Random.chance(probability: Double) = nextDouble() < probability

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

fun List<Person>.nextId() = (maxOfOrNull { it.id } ?: 0) + 1
