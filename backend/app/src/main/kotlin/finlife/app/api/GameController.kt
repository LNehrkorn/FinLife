package finlife.app.api

import finlife.app.game.GameService
import finlife.engine.RuleViolation
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID

/** Anonymous browser identity: created once, kept in localStorage, sent with every request. */
const val PLAYER = "X-Player-Id"

data class PlayerView(
    val id: UUID,
)

@RestController
@RequestMapping("/api")
class GameController(
    private val games: GameService,
    private val views: GameViews,
) {
    @PostMapping("/players")
    fun createPlayer() = PlayerView(games.createPlayer())

    @PostMapping("/games")
    fun start(
        @RequestHeader(PLAYER) player: UUID,
    ) = views.of(games.start(player))

    @GetMapping("/games/current")
    fun current(
        @RequestHeader(PLAYER) player: UUID,
    ) = views.of(games.current(player))

    @PostMapping("/games/{game}/advance")
    fun advance(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = views.of(games.advance(player, game))

    @PostMapping("/games/{game}/activities/{activity}")
    fun perform(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable activity: String,
    ) = views.of(games.perform(player, game, activity))

    @PostMapping("/games/{game}/people/{person}/actions/{action}")
    fun interact(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable person: Int,
        @PathVariable action: String,
    ) = views.of(games.interact(player, game, person, action))

    @PutMapping("/games/{game}/side-jobs/{job}")
    fun takeSideJob(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable job: String,
    ) = views.of(games.takeSideJob(player, game, job))

    @DeleteMapping("/games/{game}/side-jobs/{job}")
    fun quitSideJob(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable job: String,
    ) = views.of(games.quitSideJob(player, game, job))
}

@RestControllerAdvice
class RuleViolationHandler {
    @ExceptionHandler
    fun handle(e: RuleViolation): ProblemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.message)
}
