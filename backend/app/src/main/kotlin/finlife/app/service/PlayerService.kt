package finlife.app.service

import finlife.app.dto.PlayerDto
import finlife.app.entity.PlayerEntity
import finlife.app.repository.PlayerRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class PlayerService(
    private val players: PlayerRepository,
) {
    fun create() = PlayerEntity(UUID.randomUUID()).also(players::save).let { PlayerDto(it.id) }
}
