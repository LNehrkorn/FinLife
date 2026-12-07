package finlife.app.controller

import finlife.app.service.GameService
import finlife.engine.Track
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/games")
class GameController(
    private val games: GameService,
) {
    @PostMapping
    fun start(
        @RequestHeader(PLAYER) player: UUID,
    ) = games.start(player)

    @GetMapping("/current")
    fun current(
        @RequestHeader(PLAYER) player: UUID,
    ) = games.current(player)

    @PostMapping("/{game}/advance")
    fun advance(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.advance(player, game)

    @PostMapping("/{game}/activities/{activity}")
    fun perform(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable activity: String,
    ) = games.perform(player, game, activity)

    @PostMapping("/{game}/people/{person}/actions/{action}")
    fun interact(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable person: Int,
        @PathVariable action: String,
    ) = games.interact(player, game, person, action)

    @PostMapping("/{game}/decisions/{decision}/{option}")
    fun answer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable decision: Int,
        @PathVariable option: String,
    ) = games.answer(player, game, decision, option)

    @PutMapping("/{game}/career/{track}/{path}")
    fun startCareer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable track: Track,
        @PathVariable path: String,
    ) = games.startCareer(player, game, track, path)

    @DeleteMapping("/{game}/career")
    fun quitCareer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.quitCareer(player, game)

    @PutMapping("/{game}/career/overtime/{on}")
    fun overtime(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable on: Boolean,
    ) = games.overtime(player, game, on)

    @PutMapping("/{game}/side-jobs/{job}")
    fun takeSideJob(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable job: String,
    ) = games.takeSideJob(player, game, job)

    @DeleteMapping("/{game}/side-jobs/{job}")
    fun quitSideJob(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable job: String,
    ) = games.quitSideJob(player, game, job)
}
