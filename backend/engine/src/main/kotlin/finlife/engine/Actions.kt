package finlife.engine

import kotlin.math.pow
import kotlin.random.Random

private const val DIMINISHING = 0.8

/** Why the action is not possible right now, or null if it is. */
fun GameState.blocker(
    action: Action,
    cost: Int = price(action.cost),
) = when {
    !alive -> "Dieses Leben ist vorbei."
    age < action.minAge -> "Ab ${action.minAge} Jahren möglich."
    action is Activity && action.kind == ActivityKind.SCHOOL && !learning -> "Nur in Schule oder Studium."
    action is Activity && action.kind == ActivityKind.WORK && !working -> "Nur mit Job oder Ausbildung."
    action is Activity && action.kind == ActivityKind.SPORT && (athlete == null || athlete.retired) -> "Nur im Verein."
    usesLeft(action) == 0 -> "Für dieses Jahr ist Schluss, nächstes Jahr wieder."
    timeLeft < action.timeCost -> "Keine Zeit mehr in diesem Jahr."
    money < Money.euros(cost) -> "Nicht genug Geld."
    else -> null
}

fun GameState.usesLeft(action: Action) = action.maxPerYear?.let { it - (uses[action.id] ?: 0) }

/** Pays for the action and returns the effect factor, which shrinks with each repeat in the same year. */
internal fun GameState.spend(
    action: Action,
    cost: Int = price(action.cost),
): Pair<GameState, Double> {
    blocker(action, cost)?.let { throw RuleViolation(it) }
    val used = uses[action.id] ?: 0
    return copy(
        timeLeft = timeLeft - action.timeCost,
        money = money - Money.euros(cost),
        uses = uses + (action.id to used + 1),
    ) to DIMINISHING.pow(used)
}

class Activities(
    private val content: GameContent,
) {
    fun perform(
        state: GameState,
        activityId: String,
        travel: Travel = Travel.ECONOMY,
    ): GameState {
        val activity = content.activity(activityId)
        rule(travel == Travel.ECONOMY || activity.flight > 0) { "Dahin geht es ohne Flug." }
        val (paid, spent) = state.spend(activity, state.price(activity.price(travel)))
        val factor = spent * travel.comfort
        val done =
            paid
                .copy(
                    effort = paid.effort + activity.effort,
                    athlete = paid.athlete?.train(activity.skill * factor, activity.focus, state.random()),
                    people = paid.people.map { if (it.role.circle) it.bondedBy(activity.circleBond) else it },
                ).affect(activity.effects, factor)
                .log(activity.feedText + if (travel == Travel.ECONOMY) "" else " Geflogen in der ${travel.label}.", Tone.GOOD)
        return activity.risk?.takeIf { state.random().chance(it.chance) }?.let { done.suffer(it) } ?: done
    }
}

private const val BABY_CHANCE = 0.3
private const val FERTILE_UNTIL = 45
private const val DIVORCE_COST = 3000

/** Zugewinnausgleich, simplified: the share of your savings the ex gets. */
private const val DIVORCE_SHARE = 0.25
private const val RETIRED = 67

/** Net monthly income of someone new: a job until 67, a pension after. */
fun Random.income(age: Int) = if (age < RETIRED) nextInt(1300, 3800) else nextInt(1100, 1900)

class Relationships(
    private val content: GameContent,
    private val factory: PeopleFactory,
) {
    fun interact(
        state: GameState,
        personId: Int,
        actionId: String,
    ): GameState {
        val person = state.person(personId)
        val action = content.socialAction(actionId)
        rule(action.appliesTo(person)) { "Das passt bei ${person.firstName} nicht." }
        if (action.romance == Romance.ASK_OUT) rule(state.people.none { it.role.partner }) { "Du bist schon vergeben." }
        val (paid, factor) = state.spend(action, state.price(action.costFor(person)))
        val bonded = person.bondedBy((action.bond * factor).toInt())
        val done = paid.withPerson(bonded).affect(action.effects, factor)
        action.romance?.let { return romance(state, done, bonded, it) }
        return when {
            !action.befriend -> done.log(action.feedText.replace("{name}", person.firstName), Tone.GOOD)
            state.random().chance(bonded.bond / 60.0) ->
                done.withPerson(bonded.copy(role = Role.FRIEND)).log("${person.firstName} ist jetzt mit dir befreundet!", Tone.GOOD)
            else -> done.withPerson(bonded.bondedBy(-10)).log("${person.firstName} möchte lieber nicht. Vielleicht später.", Tone.BAD)
        }
    }

    /** Fade to black: the feed tells what happened, never how. */
    private fun romance(
        before: GameState,
        state: GameState,
        person: Person,
        romance: Romance,
    ): GameState {
        val random = before.random()
        val name = person.firstName
        return when (romance) {
            Romance.ASK_OUT ->
                if (random.chance(person.bond / 80.0)) {
                    state.withPerson(person.copy(role = Role.PARTNER)).log("$name sagt ja! Ihr seid jetzt ein Paar.", Tone.GOOD)
                } else {
                    state.withPerson(person.bondedBy(-15)).log("$name möchte lieber nur befreundet bleiben.", Tone.BAD)
                }
            Romance.LOVE ->
                if (canConceive(state, person) && random.chance(BABY_CHANCE)) {
                    baby(state, person, random)
                } else {
                    state.log("Eine schöne Nacht mit $name.", Tone.GOOD)
                }
            Romance.SAFE_LOVE -> state.log("Eine schöne Nacht mit $name, natürlich verhütet.", Tone.GOOD)
            Romance.PROPOSE ->
                if (random.chance(person.bond / 90.0)) {
                    val income = person.income.takeIf { it > 0 } ?: random.income(person.age)
                    state
                        .withPerson(person.copy(role = Role.SPOUSE, income = income))
                        .log("$name sagt ja! Ihr seid jetzt verheiratet und teilt euch den Haushalt.", Tone.GOOD)
                } else {
                    state.withPerson(person.bondedBy(-10)).log("$name ist noch nicht so weit.", Tone.BAD)
                }
            Romance.BREAK_UP -> breakUp(state, person, "Du machst mit $name Schluss.")
        }
    }

    /** A night out or a dating app: maybe you meet someone ([female] or any if null) who becomes a friend to ask out. */
    fun meet(
        state: GameState,
        activityId: String,
        female: Boolean? = null,
    ): GameState {
        val activity = content.activity(activityId)
        rule(activity.kind == ActivityKind.DATING) { "Hier lernt man niemanden kennen." }
        rule(state.people.none { it.role.partner }) { "Du bist schon vergeben." }
        val (paid, factor) = state.spend(activity)
        val random = state.random()
        val done = paid.affect(activity.effects, factor)
        val chance =
            (activity.matchChance + (state.stats[Stat.LOOKS] - 50) / 200.0 + (state.stats[Stat.HAPPINESS] - 50) / 400.0)
                .coerceIn(0.05, 0.8)
        if (!random.chance(chance)) return done.log("${activity.name}: nette Gespräche, aber es hat nicht gefunkt.")
        val age = (state.age + random.nextInt(-5, 6)).coerceAtLeast(ADULT)
        val person =
            factory
                .create(random, state.people.nextId(), Role.FRIEND, age, MET_BOND, female ?: random.nextBoolean())
                .copy(income = random.income(age))
        return done
            .copy(people = done.people + person)
            .log("${activity.name}: Du lernst ${person.name} kennen, ${person.age}, und es knistert. Frag nach einem Date!", Tone.GOOD)
    }

    private fun canConceive(
        state: GameState,
        person: Person,
    ) = state.female != person.female && (if (state.female) state.age else person.age) <= FERTILE_UNTIL

    private fun baby(
        state: GameState,
        partner: Person,
        random: Random,
    ): GameState {
        val child = factory.create(random, state.people.nextId(), Role.CHILD, 0, 90, lastName = state.name.substringAfter(' '))
        return state
            .copy(people = state.people + child)
            .affect(mapOf(Stat.HAPPINESS to 10, Stat.STRESS to 5))
            .log("Du und ${partner.firstName} bekommt ein Baby: ${child.firstName}!", Tone.GOOD)
    }

    companion object {
        /** Ends it with a partner, or divorces a spouse, which costs lawyers. */
        fun breakUp(
            state: GameState,
            person: Person,
            text: String,
        ) = if (person.role == Role.SPOUSE) {
            val cost = Money.euros(DIVORCE_COST) + Money((state.money.cents.coerceAtLeast(0) * DIVORCE_SHARE).toLong())
            state
                .copy(people = state.people.filter { it.id != person.id }, money = state.money - cost)
                .affect(mapOf(Stat.HAPPINESS to -10, Stat.STRESS to 10))
                .log("$text Anwälte und Zugewinnausgleich kosten dich ${cost.cents / 100} €.", Tone.BAD)
        } else {
            state.copy(people = state.people.filter { it.id != person.id }).affect(mapOf(Stat.HAPPINESS to -5)).log(text, Tone.BAD)
        }
    }
}

private const val ADULT = 18

/** Someone you just met likes you this much. */
private const val MET_BOND = 50

/** A spouse puts half their net income into the household, keeps the rest for themselves, and eats too. */
class Household(
    private val rules: FinanceRules,
) : BudgetSource {
    override fun lines(state: GameState) =
        state.people.filter { it.role == Role.SPOUSE }.flatMap {
            listOf(
                BudgetLine("Beitrag ${it.firstName} zum Haushalt", Money.euros(state.price(it.income) / 2), LineKind.EARNED),
                BudgetLine("Lebenshaltung ${it.firstName}", Money.euros(-state.price(rules.livingCosts)), LineKind.COST),
            )
        }
}

class SideJobs(
    private val content: GameContent,
    private val schedule: Schedule,
) {
    /** Why the job cannot be taken right now, or null if it can. */
    fun blocker(
        state: GameState,
        job: SideJob,
    ): String? {
        val (used, capacity) = schedule.occupiedHours(state) to schedule.capacity(state)
        return when {
            !state.alive -> "Dieses Leben ist vorbei."
            state.age < job.minAge -> "Ab ${job.minAge} Jahren möglich."
            job.id in state.sideJobs -> "Diesen Job hast du schon."
            used + job.weeklyHours > capacity -> "Dafür fehlt dir die Zeit: $used von $capacity Std. pro Woche sind belegt."
            else -> null
        }
    }

    fun take(
        state: GameState,
        jobId: String,
    ): GameState {
        val job = content.sideJob(jobId)
        blocker(state, job)?.let { throw RuleViolation(it) }
        return state.copy(sideJobs = state.sideJobs + jobId).log("Neuer Nebenjob: ${job.name}.", Tone.GOOD)
    }

    fun quit(
        state: GameState,
        jobId: String,
    ): GameState {
        rule(jobId in state.sideJobs) { "Diesen Job hast du nicht." }
        return state.copy(sideJobs = state.sideJobs - jobId).log("Du hörst mit ${content.sideJob(jobId).name} auf.")
    }
}
