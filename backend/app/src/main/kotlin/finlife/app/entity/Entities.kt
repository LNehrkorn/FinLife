package finlife.app.entity

import java.util.UUID

data class PlayerEntity(
    val id: UUID,
)

data class GameEntity(
    val id: UUID,
    val playerId: UUID,
)

/** One row per year of life; the engine state as JSON. */
data class GameStateEntity(
    val gameId: UUID,
    val age: Int,
    val state: String,
)
