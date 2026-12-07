package finlife.app.repository

import finlife.app.entity.GameStateEntity
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class GameStateRepository(
    private val jdbc: JdbcClient,
) {
    fun findLatest(gameId: UUID): GameStateEntity =
        jdbc
            .sql("SELECT game_id, age, state FROM game_state WHERE game_id = ? ORDER BY age DESC LIMIT 1")
            .param(gameId)
            .query(GameStateEntity::class.java)
            .single()

    /** Actions within a year overwrite that year's snapshot; a new year adds one. */
    fun save(state: GameStateEntity) =
        jdbc
            .sql(
                """
                INSERT INTO game_state (game_id, age, state) VALUES (?, ?, ?::jsonb)
                ON CONFLICT (game_id, age) DO UPDATE SET state = excluded.state
                """,
            ).params(state.gameId, state.age, state.state)
            .update()
}
