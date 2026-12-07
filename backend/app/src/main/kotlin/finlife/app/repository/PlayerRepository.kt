package finlife.app.repository

import finlife.app.entity.PlayerEntity
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class PlayerRepository(
    private val jdbc: JdbcClient,
) {
    fun save(player: PlayerEntity) = jdbc.sql("INSERT INTO player_account (id) VALUES (?)").param(player.id).update()

    fun exists(id: UUID) =
        jdbc
            .sql("SELECT EXISTS (SELECT 1 FROM player_account WHERE id = ?)")
            .param(id)
            .query(Boolean::class.java)
            .single()
}
