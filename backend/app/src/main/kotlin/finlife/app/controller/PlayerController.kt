package finlife.app.controller

import finlife.app.service.PlayerService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Anonymous browser identity: created once, kept in localStorage, sent as [PLAYER] with every request. */
const val PLAYER = "X-Player-Id"

@RestController
@RequestMapping("/api/players")
class PlayerController(
    private val players: PlayerService,
) {
    @PostMapping
    fun create() = players.create()
}
