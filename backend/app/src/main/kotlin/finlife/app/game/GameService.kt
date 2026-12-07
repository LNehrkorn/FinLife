package finlife.app.game

import finlife.engine.Activities
import finlife.engine.GameState
import finlife.engine.LifeFactory
import finlife.engine.Relationships
import finlife.engine.SideJobs
import finlife.engine.year.YearPipeline
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import kotlin.random.Random

data class Game(
    val id: UUID,
    val state: GameState,
)

/** Loads a life, lets the engine apply one decision, stores the result. No rules live here. */
@Service
class GameService(
    private val games: GameRepository,
    private val lives: LifeFactory,
    private val year: YearPipeline,
    private val activities: Activities,
    private val relationships: Relationships,
    private val sideJobs: SideJobs,
) {
    fun createPlayer() = games.createPlayer()

    fun start(player: UUID): Game {
        if (!games.playerExists(player)) throw notFound("Spieler")
        val state = lives.create(Random.nextInt(Int.MAX_VALUE).toLong())
        return Game(games.createGame(player, state), state)
    }

    fun current(player: UUID) = games.latestGame(player)?.let { load(player, it) } ?: throw notFound("Spielstand")

    fun advance(
        player: UUID,
        game: UUID,
    ) = update(player, game, year::advance)

    fun perform(
        player: UUID,
        game: UUID,
        activity: String,
    ) = update(player, game) { activities.perform(it, activity) }

    fun interact(
        player: UUID,
        game: UUID,
        person: Int,
        action: String,
    ) = update(player, game) { relationships.interact(it, person, action) }

    fun takeSideJob(
        player: UUID,
        game: UUID,
        job: String,
    ) = update(player, game) { sideJobs.take(it, job) }

    fun quitSideJob(
        player: UUID,
        game: UUID,
        job: String,
    ) = update(player, game) { sideJobs.quit(it, job) }

    private fun load(
        player: UUID,
        game: UUID,
    ) = Game(game, games.load(player, game) ?: throw notFound("Spielstand"))

    private fun update(
        player: UUID,
        game: UUID,
        change: (GameState) -> GameState,
    ) = Game(game, change(load(player, game).state)).also { games.save(it.id, it.state) }

    private fun notFound(what: String) = ResponseStatusException(HttpStatus.NOT_FOUND, "$what nicht gefunden.")
}
