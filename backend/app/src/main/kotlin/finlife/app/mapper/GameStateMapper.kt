package finlife.app.mapper

import finlife.app.entity.GameStateEntity
import finlife.engine.GameState
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.util.UUID

/** Engine state ⇄ database row. */
@Component
class GameStateMapper(
    private val json: JsonMapper,
) {
    fun toEntity(
        gameId: UUID,
        state: GameState,
    ) = GameStateEntity(gameId, state.age, json.writeValueAsString(state))

    fun toDomain(entity: GameStateEntity): GameState = json.readValue(entity.state)
}
