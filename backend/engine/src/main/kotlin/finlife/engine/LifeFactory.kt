package finlife.engine

import kotlin.random.Random

class LifeFactory(
    private val people: PeopleFactory,
    private val names: NamePool,
) {
    fun create(seed: Long): GameState {
        val random = Random(seed)
        val lastName = random.pick(names.last)
        val parents =
            listOf(
                people.create(random, 1, Role.MOTHER, random.nextInt(24, 38), 85, true, lastName),
                people.create(random, 2, Role.FATHER, random.nextInt(25, 40), 80, false, lastName),
            )
        val family =
            if (random.chance(0.5)) {
                parents +
                    people.create(random, 3, Role.SIBLING, random.nextInt(2, 8), 70, lastName = lastName)
            } else {
                parents
            }
        val stats =
            Stats(
                mapOf(
                    Stat.HAPPINESS to random.nextInt(65, 86),
                    Stat.HEALTH to random.nextInt(75, 96),
                    Stat.INTELLIGENCE to random.nextInt(35, 71),
                    Stat.LOOKS to random.nextInt(40, 81),
                    Stat.STRESS to 10,
                ),
            )
        val (mother, father) = parents
        val female = random.nextBoolean()
        return GameState(
            seed = seed,
            name = "${random.pick(names.first(female))} $lastName",
            female = female,
            look = random.nextInt(Int.MAX_VALUE),
            age = 0,
            stats = stats,
            money = Money.ZERO,
            timeLeft = 12,
            sideJobs = emptyList(),
            uses = emptyMap(),
            people = family,
            feed = emptyList(),
        ).log("Du kommst zur Welt. ${mother.name} und ${father.name} sind überglücklich.", Tone.GOOD)
    }
}
