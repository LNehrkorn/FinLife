package finlife.app.repository

import finlife.app.entity.GameEntity
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class GameRepository(
    private val jdbc: JdbcClient,
) {
    fun save(game: GameEntity) = jdbc.sql("INSERT INTO game (id, player_id) VALUES (?, ?)").params(game.id, game.playerId).update()

    fun findLatestByPlayer(playerId: UUID): GameEntity? =
        jdbc
            .sql("SELECT id, player_id FROM game WHERE player_id = ? ORDER BY created_at DESC LIMIT 1")
            .param(playerId)
            .query(GameEntity::class.java)
            .optional()
            .orElse(null)

    fun findByIdAndPlayer(
        id: UUID,
        playerId: UUID,
    ): GameEntity? =
        jdbc
            .sql("SELECT id, player_id FROM game WHERE id = ? AND player_id = ?")
            .params(id, playerId)
            .query(GameEntity::class.java)
            .optional()
            .orElse(null)
}
