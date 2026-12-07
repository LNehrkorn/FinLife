package finlife.engine

val testContent =
    GameContent(
        stages =
            listOf(
                LifeStage(fromAge = 6, untilAge = 17, pocketMoney = 10, yearlyEffects = mapOf(Stat.INTELLIGENCE to 2)),
                LifeStage(fromAge = 30, yearlyEffects = mapOf(Stat.HEALTH to -1)),
            ),
        activities =
            listOf(
                Activity(
                    "walk",
                    "Spazieren",
                    "",
                    ActivityKind.LEISURE,
                    4,
                    1,
                    effects = mapOf(Stat.STRESS to -5),
                    feedText = "Spaziert.",
                ),
                Activity("study", "Lernen", "", ActivityKind.SCHOOL, 6, 1, feedText = "Gelernt.", effort = 3),
                Activity("lawn", "Rasenmähen", "", ActivityKind.ODD_JOB, 10, 1, cost = -15, feedText = "Gemäht.", maxPerYear = 2),
            ),
        socialActions =
            listOf(
                SocialAction("talk", "Zeit verbringen", 0, 1, bond = 10, feedText = "Zeit mit {name}."),
                SocialAction("cinema", "Kino", 0, 1, cost = 15, bond = 10, feedText = "Kino.", freeWithFamily = true),
                SocialAction("befriend", "Freundschaft", 0, 1, bond = 0, feedText = "", roles = setOf(Role.CLASSMATE), befriend = true),
            ),
        choices =
            listOf(
                ChoiceEvent(
                    "friend-request",
                    "{name} will befreundet sein.",
                    chance = 1.0,
                    person = Role.CLASSMATE,
                    options =
                        listOf(
                            ChoiceOption("yes", "Ja", "Freunde mit {name}.", bond = 10, befriend = true),
                            ChoiceOption("no", "Nein", "Abgelehnt.", bond = -10),
                        ),
                ),
            ),
        sideJobs = listOf(SideJob("paper", "Zeitung austragen", "", 13, 6, 80, mapOf(Stat.STRESS to 2))),
        events = emptyList(),
        names = NamePool(listOf("Mia"), listOf("Ben"), listOf("Berger")),
        schools =
            listOf(
                School("grund", "Grundschule", "Erster Schultag!", 6, 9, weeklyHours = 20, classmates = 4),
                School("gym", "Gymnasium", "Gymnasium!", 10, 17, 32, 3, maxEntryGrade = 2.5, degree = "Abitur"),
                School("haupt", "Hauptschule", "Hauptschule!", 10, 14, 30, 3, degree = "Hauptschulabschluss"),
            ),
        quietYears = listOf(QuietYear("Ein ruhiges Jahr.")),
    )

val schedule = Schedule(testContent)
val people = PeopleFactory(testContent.names)
val factory = LifeFactory(people, testContent.names)

fun life(
    age: Int = 0,
    stress: Int = 10,
) = factory.create(42).let { it.copy(age = age, stats = it.stats.with(mapOf(Stat.STRESS to stress - 10))) }
