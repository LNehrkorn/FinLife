package finlife.engine

import kotlin.math.roundToInt
import kotlin.random.Random

enum class Track { APPRENTICESHIP, STUDY, JOB }

/** One way to qualify: a degree with at least this grade, and/or years of experience in a profession. */
data class Requirement(
    val degree: String? = null,
    val maxGrade: Double = 4.0,
    val experienceIn: String? = null,
    val years: Int = 0,
) {
    fun metBy(state: GameState) =
        (degree == null || state.degrees.any { it.name == degree && it.grade <= maxGrade }) &&
            (experienceIn == null || (state.experience[experienceIn] ?: 0) >= years)

    fun describe() =
        listOfNotNull(
            degree?.let { if (maxGrade < 4.0) "$it bis Note ${Grades.format(maxGrade)}" else it },
            experienceIn?.let { "$years Jahre Erfahrung" },
        ).joinToString(" und ")
}

/** Something that starts a career: needs any one of its requirements, or none if the list is empty. */
sealed interface Path : Identified {
    val name: String
    val description: String
    val minAge: Int
    val weeklyHours: Int
    val requires: List<Requirement>
    val track: Track

    /** The degree it leads to, null for jobs. */
    val degree: String? get() = null
}

data class Level(
    val title: String,
    val monthlyGross: Int,
)

data class Profession(
    override val id: String,
    override val name: String,
    override val description: String,
    override val weeklyHours: Int,
    val levels: List<Level>,
    override val requires: List<Requirement> = emptyList(),
    override val minAge: Int = 16,
    val yearlyEffects: Effects = emptyMap(),
) : Path {
    override val track get() = Track.JOB
}

data class Apprenticeship(
    override val id: String,
    override val name: String,
    override val description: String,
    val years: Int,
    /** Gross pay per month, one entry per training year. */
    val monthlyPay: List<Int>,
    override val degree: String,
    val profession: String,
    override val requires: List<Requirement> = emptyList(),
    override val weeklyHours: Int = 39,
    override val minAge: Int = 15,
) : Path {
    override val track get() = Track.APPRENTICESHIP
}

data class Study(
    override val id: String,
    override val name: String,
    override val description: String,
    val years: Int,
    override val degree: String,
    override val requires: List<Requirement>,
    val monthlyGrant: Int = 0,
    /** Studied in another city: you move into this home if you still live with your parents. */
    val movesTo: String? = null,
    override val weeklyHours: Int = 30,
    override val minAge: Int = 17,
) : Path {
    override val track get() = Track.STUDY
}

/** What you do after school; for jobs with level, salary and a hidden performance score. */
data class Occupation(
    val track: Track,
    val id: String,
    val since: Int,
    val grades: List<Double> = emptyList(),
    val level: Int = 0,
    val monthlyGross: Int = 0,
    val performance: Int = 50,
    val overtime: Boolean = false,
)

private const val OVERTIME_HOURS = 6
private const val OVERTIME_BONUS = 1.15

private const val SWITCH = "switch"

/** A new employer pays about this much more for the same job. */
private const val SWITCH_RAISE = 1.12

/** Years in a profession that count as one level when you are hired again. */
private const val YEARS_PER_LEVEL = 3

/** Starting, quitting and shaping a career. */
class Careers(
    private val content: GameContent,
    private val factory: PeopleFactory,
) {
    fun path(
        track: Track,
        id: String,
    ): Path =
        when (track) {
            Track.APPRENTICESHIP -> content.apprenticeships.find { it.id == id }
            Track.STUDY -> content.studies.find { it.id == id }
            Track.JOB -> content.professions.find { it.id == id }
        } ?: throw RuleViolation("Unbekannter Weg: $id")

    fun paths() = content.apprenticeships + content.studies + content.professions

    /** Why this path cannot be started now, or null if it can. */
    fun blocker(
        state: GameState,
        path: Path,
    ) = when {
        !state.alive -> "Dieses Leben ist vorbei."
        state.school != null -> "Erst die Schule beenden."
        state.athlete?.pro == true -> "Du bist Profisportler."
        state.business != null -> "Du führst deine eigene Firma."
        state.age < path.minAge -> "Ab ${path.minAge} Jahren möglich."
        state.occupation?.id == path.id -> "Machst du gerade."
        state.degrees.any { it.name == path.degree } -> "Diesen Abschluss hast du schon."
        applied(path.id) in state.uses -> "Absage bekommen. Nächstes Jahr kannst du es wieder versuchen."
        path.requires.isNotEmpty() && path.requires.none { it.metBy(state) } ->
            "Voraussetzung: ${path.requires.joinToString(" oder ") { it.describe() }}."
        else -> null
    }

    /** Starts training or studies; for a job you apply and may be turned down. */
    fun start(
        state: GameState,
        track: Track,
        id: String,
        random: Random = state.random(),
    ): GameState {
        val path = path(track, id)
        blocker(state, path)?.let { throw RuleViolation(it) }
        if (path is Profession) {
            if (random.chance(hireChance(state, path))) return hire(state, id, random)
            return state
                .copy(uses = state.uses + (applied(id) to 1))
                .log("Absage für ${path.name}. Jemand anderes hat die Stelle bekommen.", Tone.BAD)
        }
        val movesOut = (path as? Study)?.movesTo?.takeIf { state.home == null }
        val started =
            state.copy(occupation = Occupation(track, id, state.age), home = movesOut ?: state.home).let {
                if (movesOut != null) it.log("Die Uni ist in einer anderen Stadt: Du ziehst in eine WG.") else it
            }
        return when (path) {
            is Apprenticeship -> started.log("Deine Ausbildung zur ${path.name} beginnt.", Tone.GOOD)
            else -> started.log("Erstes Semester ${path.name}. Willkommen an der Uni!", Tone.GOOD)
        }.newCircle(Role.COLLEAGUE, 3, factory, random)
    }

    /** Takes the job without applying; years in the profession let you start a level higher. */
    fun hire(
        state: GameState,
        id: String,
        random: Random = state.random(),
    ): GameState {
        val job = path(Track.JOB, id) as Profession
        val level = ((state.experience[id] ?: 0) / YEARS_PER_LEVEL).coerceAtMost(job.levels.lastIndex)
        return state
            .copy(
                occupation =
                    Occupation(
                        Track.JOB,
                        id,
                        state.age,
                        level = level,
                        monthlyGross = state.price(job.levels[level].monthlyGross),
                    ),
            ).log("Neuer Job: ${job.levels[level].title}. Auf gute Zusammenarbeit!", Tone.GOOD)
            .newCircle(Role.COLLEAGUE, 4, factory, random)
    }

    /**
     * Chance that an application succeeds: a good grade in the required degree and experience help.
     * ponytail: one linear formula for all jobs; per-job difficulty in the content if they feel too alike.
     */
    fun hireChance(
        state: GameState,
        job: Profession,
    ): Double {
        val grade = job.requires.mapNotNull { r -> state.degrees.filter { it.name == r.degree }.minOfOrNull { it.grade } }.minOrNull()
        val years = (state.experience[job.id] ?: 0).coerceAtMost(4)
        val talent = (state.stats[Stat.INTELLIGENCE] + state.stats[Stat.LOOKS] - 100) / 1000.0
        return ((grade?.let { 0.55 + (3.0 - it) * 0.15 } ?: 0.75) + years * 0.05 + talent).coerceIn(0.1, 0.95)
    }

    /** Why you cannot apply at another company right now, or null if you can. */
    fun switchBlocker(state: GameState): String? {
        val o = state.occupation
        return when {
            o?.track != Track.JOB -> "Nur mit Job."
            state.age - o.since < 1 -> "Bleib erst mal ein Jahr."
            SWITCH in state.uses -> "Absage bekommen. Nächstes Jahr kannst du es wieder versuchen."
            else -> null
        }
    }

    /** Same job and level at another company: more pay and new colleagues, if they take you. */
    fun switchEmployer(
        state: GameState,
        random: Random = state.random(),
    ): GameState {
        switchBlocker(state)?.let { throw RuleViolation(it) }
        val o = state.occupation!!
        val job = path(Track.JOB, o.id) as Profession
        if (!random.chance(hireChance(state, job))) {
            return state.copy(uses = state.uses + (SWITCH to 1)).log("Absage. Die andere Firma hat sich gegen dich entschieden.", Tone.BAD)
        }
        val gross = (o.monthlyGross * SWITCH_RAISE).roundToInt()
        return state
            .copy(occupation = o.copy(since = state.age, monthlyGross = gross, performance = 50, overtime = false))
            .log("Neuer Arbeitgeber, gleicher Job als ${job.levels[o.level].title}: 12 Prozent mehr Gehalt.", Tone.GOOD)
            .newCircle(Role.COLLEAGUE, 4, factory, random)
    }

    private fun applied(id: String) = "apply:$id"

    fun quit(state: GameState): GameState {
        val occupation = state.occupation ?: throw RuleViolation("Du hast gerade nichts zum Kündigen.")
        return state
            .copy(occupation = null)
            .log("Du hörst auf: ${path(occupation.track, occupation.id).name}.")
            .newCircle(Role.COLLEAGUE, 0, factory, state.random())
    }

    fun overtime(
        state: GameState,
        on: Boolean,
    ): GameState {
        val job = state.occupation?.takeIf { it.track == Track.JOB } ?: throw RuleViolation("Überstunden gibt es nur im Job.")
        return state.copy(occupation = job.copy(overtime = on)).log(if (on) "Du machst jetzt Überstunden." else "Schluss mit Überstunden.")
    }

    fun weeklyHours(state: GameState) =
        state.occupation?.let { o -> path(o.track, o.id).weeklyHours + if (o.overtime) OVERTIME_HOURS else 0 } ?: 0

    /** Gross pay per month: salary with overtime bonus, or the current training year's pay. */
    fun monthlyGross(state: GameState): Int {
        val o = state.occupation ?: return 0
        return when (val path = path(o.track, o.id)) {
            is Profession -> if (o.overtime) (o.monthlyGross * OVERTIME_BONUS).toInt() else o.monthlyGross
            is Apprenticeship -> state.price(path.monthlyPay[(state.age - o.since).coerceIn(0, path.monthlyPay.lastIndex)])
            is Study -> 0
        }
    }

    fun title(o: Occupation) =
        when (val path = path(o.track, o.id)) {
            is Profession -> path.levels[o.level].title
            else -> path.name
        }
}
