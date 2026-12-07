package finlife.app.game

import finlife.engine.GameState
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.util.UUID

@Repository
class GameRepository(
    private val jdbc: JdbcClient,
    private val json: JsonMapper,
) {
    fun createPlayer(): UUID = UUID.randomUUID().also { jdbc.sql("INSERT INTO player_account (id) VALUES (?)").param(it).update() }

    fun playerExists(player: UUID) =
        jdbc
            .sql("SELECT count(*) FROM player_account WHERE id = ?")
            .param(player)
            .query(Int::class.java)
            .single() > 0

    fun createGame(
        player: UUID,
        state: GameState,
    ): UUID =
        UUID.randomUUID().also {
            jdbc.sql("INSERT INTO game (id, player_id) VALUES (?, ?)").params(it, player).update()
            save(it, state)
        }

    fun latestGame(player: UUID): UUID? =
        jdbc
            .sql("SELECT id FROM game WHERE player_id = ? ORDER BY created_at DESC LIMIT 1")
            .param(player)
            .query(UUID::class.java)
            .optional()
            .orElse(null)

    fun load(
        player: UUID,
        game: UUID,
    ): GameState? =
        jdbc
            .sql(
                """
                SELECT s.state FROM game_state s JOIN game g ON g.id = s.game_id
                WHERE g.id = ? AND g.player_id = ? ORDER BY s.age DESC LIMIT 1
                """,
            ).params(game, player)
            .query(String::class.java)
            .optional()
            .map { json.readValue<GameState>(it) }
            .orElse(null)

    fun save(
        game: UUID,
        state: GameState,
    ) {
        jdbc
            .sql(
                """
                INSERT INTO game_state (game_id, age, state) VALUES (?, ?, ?::jsonb)
                ON CONFLICT (game_id, age) DO UPDATE SET state = excluded.state
                """,
            ).params(game, state.age, json.writeValueAsString(state))
            .update()
    }
}
