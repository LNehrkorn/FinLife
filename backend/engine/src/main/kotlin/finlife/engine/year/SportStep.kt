package finlife.engine.year

import finlife.engine.Athlete
import finlife.engine.GameState
import finlife.engine.Milestone
import finlife.engine.Money
import finlife.engine.Offer
import finlife.engine.Season
import finlife.engine.Sport
import finlife.engine.SportKind
import finlife.engine.Sports
import finlife.engine.Stat
import finlife.engine.TaxRules
import finlife.engine.Team
import finlife.engine.Tone
import finlife.engine.chance
import finlife.engine.gaussian
import kotlin.math.roundToInt
import kotlin.random.Random

private const val DISCOVERY_SKILL = 68
private const val GOOD_RATING = 72
private const val BAD_RATING = 55
private const val MVP_RATING = 93
private const val ROUNDS = 7
private const val CHAMPION = "Meister %s (mit %d)"

/** A sports year: skill grows and later fades, scouts call, seasons are played, contracts run out. */
class SportStep(
    private val sports: Sports,
    private val taxes: TaxRules,
) : YearStep {
    override fun apply(
        state: GameState,
        random: Random,
    ): GameState {
        val athlete = state.athlete?.takeUnless { it.retired } ?: return state
        val sport = sports.sport(athlete.sport)
        val grown = athlete.grow(growth(state, random), random).copy(offers = emptyList(), applied = emptyList())
        val after = if (grown.pro) season(state, sport, grown, random) else scout(state.copy(athlete = grown), sport, grown, random)
        val a = after.athlete ?: return after
        return if (a.pro && (state.age >= 35 || state.age >= 31 && a.skill < 70)) {
            after
                .copy(
                    athlete = Sports.retire(a),
                ).log("Karriereende mit ${state.age}. Danke für alles, ${sport.name}!", Tone.GOOD, Milestone.CAREER_END)
        } else {
            after
        }
    }

    /** Fast progress while young, a plateau in the mid-twenties, decline from 30. Fitness helps. */
    private fun growth(
        state: GameState,
        random: Random,
    ) = when {
        state.age < 23 -> random.nextInt(4)
        state.age < 30 -> random.nextInt(-1, 3)
        else -> -random.nextInt(1, 4) - (state.age - 30) / 2
    } + (state.stats[Stat.HEALTH] - 50) / 25

    private fun scout(
        state: GameState,
        sport: Sport,
        athlete: Athlete,
        random: Random,
    ): GameState {
        if (state.age < 16 ||
            state.age > 23 &&
            athlete.seasons.isEmpty() ||
            athlete.skill < DISCOVERY_SKILL ||
            !random.chance(0.6)
        ) {
            return state
        }
        val offers =
            when (sport.kind) {
                SportKind.SOLO -> listOf(Offer(sport.league, 0, 0))
                SportKind.TEAM ->
                    fitting(
                        sport,
                        athlete.skill,
                        random,
                    ).map { Offer(it.name, sport.salary(athlete.skill, it, athlete.seasons.size), random.nextInt(2, 5)) }
            }
        return state
            .copy(athlete = athlete.copy(offers = offers))
            .log(
                "${if (athlete.seasons.isEmpty()) "Ein Scout hat dich entdeckt!" else "Die Clubs melden sich wieder."} Du hast ${offers.size} Profi-Angebot${if (offers.size > 1) "e" else ""}.",
                Tone.GOOD,
                Milestone.OFFER,
            )
    }

    /** Up to two teams that want a player this good: the stronger the player, the stronger the clubs. */
    private fun fitting(
        sport: Sport,
        skill: Int,
        random: Random,
        except: String? = null,
    ) = sport.teams
        .filter { it.strength <= skill + 8 && it.name != except }
        .shuffled(random)
        .take(2)

    private fun season(
        state: GameState,
        sport: Sport,
        athlete: Athlete,
        random: Random,
    ): GameState {
        val injured = random.chance(0.06 + (state.age - 28).coerceAtLeast(0) * 0.01)
        val rating = (athlete.skill + 5 * random.gaussian() - if (injured) 15 else 0).roundToInt().coerceIn(0, 100)
        val base =
            if (injured) {
                state.affect(mapOf(Stat.HEALTH to -12, Stat.STRESS to 6)).log("Verletzt! Du fällst die halbe Saison aus.", Tone.BAD)
            } else {
                state
            }
        val hurt = if (injured) athlete.shift(-3) else athlete
        return when (sport.kind) {
            SportKind.TEAM -> teamSeason(base, sport, hurt, rating, injured, random)
            SportKind.SOLO -> tour(base, sport, hurt, rating, injured, random)
        }
    }

    private fun teamSeason(
        state: GameState,
        sport: Sport,
        athlete: Athlete,
        rating: Int,
        injured: Boolean,
        random: Random,
    ): GameState {
        val contract = athlete.contract ?: return state.copy(athlete = athlete)
        val table =
            sport.teams
                .map { t -> t.name to t.strength + 6 * random.gaussian() + if (t.name == contract.team) (rating - 70) / 3.0 else 0.0 }
                .sortedByDescending { it.second }
                .map { it.first }
        val rank = table.indexOf(contract.team) + 1
        val mvp = rating >= MVP_RATING + 3 * random.gaussian()
        val trophies =
            listOfNotNull(
                CHAMPION.format(sport.league, state.age).takeIf { rank == 1 },
                "MVP ${sport.league} (mit ${state.age})".takeIf { mvp },
            )
        val season = Season(state.age, contract.team, rank, rating, Math.round(rating * sport.statFactor * 10) / 10.0, injured, table)
        val played =
            athlete.copy(
                seasons = athlete.seasons + season,
                trophies = athlete.trophies + trophies,
                contract =
                    contract.copy(
                        years =
                            contract.years - 1,
                    ),
            )
        val logged =
            state
                .log("Saison mit ${contract.team}: Platz $rank, ${season.stat} ${sport.stat}.", if (rank <= 3) Tone.GOOD else Tone.NEUTRAL)
                .let { s -> trophies.fold(s) { acc, t -> acc.log(trophyText(t, contract.team, sport), Tone.GOOD, Milestone.TITLE) } }
                .let { if (rank == 1) it.affect(mapOf(Stat.HAPPINESS to 10, Stat.STRESS to -5)) else it }
        return contractYear(logged, sport, played, rating, random)
    }

    /** Renewal in the last year if you played well, transfer interest if you are great, release if you are bad. */
    private fun contractYear(
        state: GameState,
        sport: Sport,
        athlete: Athlete,
        rating: Int,
        random: Random,
    ): GameState {
        val contract = athlete.contract!!
        val team = sport.team(contract.team)
        return when {
            rating < BAD_RATING && random.chance(0.5) ->
                state
                    .copy(
                        athlete = athlete.copy(pro = false, contract = null),
                    ).log("${contract.team} hat dich entlassen.", Tone.BAD, Milestone.CONTRACT_END)
            contract.years <= 0 -> expired(state, sport, athlete, team, rating, random)
            else -> {
                val offers =
                    if (rating >= GOOD_RATING + 8 && random.chance(0.4)) {
                        fitting(sport, athlete.skill, random, except = team.name)
                            .filter { it.strength > team.strength }
                            .map { offer(sport, athlete, it, random) }
                    } else {
                        emptyList()
                    }
                state
                    .copy(athlete = athlete.copy(offers = offers))
                    .let {
                        if (offers.isNotEmpty()) {
                            it.log(
                                "Neue Vertragsangebote: ${offers.joinToString { o ->
                                    o.team
                                }}.",
                                Tone.GOOD,
                                Milestone.OFFER,
                            )
                        } else {
                            it
                        }
                    }
            }
        }
    }

    /** The contract ran out: your club offers an extension if you played well enough, other clubs may want you too. */
    private fun expired(
        state: GameState,
        sport: Sport,
        athlete: Athlete,
        team: Team,
        rating: Int,
        random: Random,
    ): GameState {
        val renewal = offer(sport, athlete, team, random).takeIf { rating >= BAD_RATING + 5 }
        val others =
            fitting(sport, athlete.skill, random, except = team.name)
                .filter {
                    random.chance(0.6)
                }.map { offer(sport, athlete, it, random) }
        val offers = listOfNotNull(renewal) + others
        val text =
            listOfNotNull(
                "Dein Vertrag bei ${team.name} ist ausgelaufen.",
                "${team.name} will verlängern.".takeIf { renewal != null },
                others.takeIf { it.isNotEmpty() }?.let { o ->
                    "Auch ${o.joinToString(" und ") { it.team }} ${if (o.size > 1) "wollen" else "will"} dich."
                },
                "Kein Angebot. Du kannst dich bei Teams bewerben.".takeIf { offers.isEmpty() },
            ).joinToString(" ")
        return state
            .copy(athlete = athlete.copy(pro = false, contract = null, offers = offers))
            .log(text, if (offers.isEmpty()) Tone.NEUTRAL else Tone.GOOD, Milestone.CONTRACT_END)
    }

    private fun offer(
        sport: Sport,
        athlete: Athlete,
        team: Team,
        random: Random,
    ) = Offer(team.name, sport.salary(athlete.skill, team, athlete.seasons.size), random.nextInt(2, 5))

    private fun trophyText(
        trophy: String,
        team: String,
        sport: Sport,
    ) = if (trophy.startsWith(CHAMPION.substringBefore(' '))) {
        "Meister! Mit $team gewinnst du die ${sport.league}. Die Stadt feiert euch."
    } else {
        "Titel: $trophy!"
    }

    private fun tour(
        state: GameState,
        sport: Sport,
        athlete: Athlete,
        rating: Int,
        injured: Boolean,
        random: Random,
    ): GameState {
        val played = if (injured) sport.tournaments.take(sport.tournaments.size / 2) else sport.tournaments
        val rounds =
            played.associateWith {
                (1..ROUNDS).takeWhile { round -> random.chance(Sports.winChance(rating, 70 + round * 3)) }.size
            }
        val titles = rounds.filterValues { it == ROUNDS }.keys.map { "Sieg $it (mit ${state.age})" }
        val prize = rounds.values.sumOf { won -> if (won == 0) 0 else sport.prize * ((1 shl won) - 1) }
        val tax = (taxes.incomeTax(prize / 12) + taxes.soli(prize / 12)) * 12
        val rank = (160 - (rating - 50) * 3.5 + 6 * random.gaussian()).roundToInt().coerceIn(1, 999)
        val season = Season(state.age, sport.league, rank, rating, rounds.values.sum().toDouble(), injured, prize = prize)
        return state
            .copy(
                money = state.money + Money.euros(prize - tax),
                athlete = athlete.copy(seasons = athlete.seasons + season, trophies = athlete.trophies + titles),
            ).log(
                "${sport.name}-Saison: Weltrangliste Platz $rank, $prize € Preisgeld, davon $tax € Steuern.",
                if (rank <=
                    20
                ) {
                    Tone.GOOD
                } else {
                    Tone.NEUTRAL
                },
            ).let { s -> titles.fold(s) { acc, t -> acc.log("Titel: $t!", Tone.GOOD, Milestone.TITLE) } }
    }
}
