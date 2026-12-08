package finlife.engine

import kotlin.math.pow

private const val DIMINISHING = 0.8

/** Why the action is not possible right now, or null if it is. */
fun GameState.blocker(
    action: Action,
    cost: Int = action.cost,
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
private fun GameState.spend(
    action: Action,
    cost: Int = action.cost,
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
    ): GameState {
        val activity = content.activity(activityId)
        val (paid, factor) = state.spend(activity)
        val done =
            paid
                .copy(
                    effort = paid.effort + activity.effort,
                    athlete = paid.athlete?.train(activity.skill * factor, activity.focus, state.random()),
                    people = paid.people.map { if (it.role.circle) it.bondedBy(activity.circleBond) else it },
                ).affect(activity.effects, factor)
                .log(activity.feedText, Tone.GOOD)
        return activity.risk?.takeIf { state.random().chance(it.chance) }?.let { done.suffer(it) } ?: done
    }
}

class Relationships(
    private val content: GameContent,
) {
    fun interact(
        state: GameState,
        personId: Int,
        actionId: String,
    ): GameState {
        val person = state.person(personId)
        val action = content.socialAction(actionId)
        rule(action.appliesTo(person)) { "Das passt bei ${person.firstName} nicht." }
        val (paid, factor) = state.spend(action, action.costFor(person))
        val bonded = person.bondedBy((action.bond * factor).toInt())
        val done = paid.withPerson(bonded).affect(action.effects, factor)
        return when {
            !action.befriend -> done.log(action.feedText.replace("{name}", person.firstName), Tone.GOOD)
            state.random().chance(bonded.bond / 60.0) ->
                done.withPerson(bonded.copy(role = Role.FRIEND)).log("${person.firstName} ist jetzt mit dir befreundet!", Tone.GOOD)
            else -> done.withPerson(bonded.bondedBy(-10)).log("${person.firstName} möchte lieber nicht. Vielleicht später.", Tone.BAD)
        }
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
