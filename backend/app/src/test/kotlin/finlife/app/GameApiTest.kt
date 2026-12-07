package finlife.app

import finlife.app.controller.PLAYER
import finlife.app.dto.GameDto
import finlife.app.dto.PlayerDto
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import kotlin.test.Test
import kotlin.test.assertEquals

@TestConfiguration(proxyBeanMethods = false)
class Postgres {
    @Bean(destroyMethod = "close")
    fun postgres(): EmbeddedPostgres = EmbeddedPostgres.start()

    @Bean
    fun dataSource(postgres: EmbeddedPostgres) = postgres.postgresDatabase
}

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(Postgres::class)
class GameApiTest(
    @LocalServerPort port: Int,
) {
    private val api = RestClient.create("http://localhost:$port/api")

    private fun player() =
        api
            .post()
            .uri("/players")
            .retrieve()
            .body<PlayerDto>()!!
            .id

    private fun call(
        method: (RestClient) -> RestClient.RequestHeadersUriSpec<*>,
        uri: String,
        player: Any,
    ) = method(api)
        .uri(uri)
        .header(PLAYER, player.toString())
        .retrieve()
        .body<GameDto>()!!

    @Test
    fun `a life is created, played and found again`() {
        val player = player()
        val born = call(RestClient::post, "/games", player)
        val older = (1..5).fold(born) { game, _ -> call(RestClient::post, "/games/${game.id}/advance", player) }
        val walked = call(RestClient::post, "/games/${born.id}/activities/walk", player)
        val current = call(RestClient::get, "/games/current", player)

        assertEquals(0, born.age)
        assertEquals(5, older.age)
        assertEquals(older.timeLeft - 1, walked.timeLeft)
        assertEquals(walked, current)
    }

    @Test
    fun `rule violations and foreign games are refused`() {
        val owner = player()
        val game = call(RestClient::post, "/games", owner)
        val status = { player: Any ->
            api
                .post()
                .uri("/games/${game.id}/activities/walk")
                .header(PLAYER, player.toString())
                .exchange { _, response -> response.statusCode.value() }
        }
        assertEquals(409, status(owner))
        assertEquals(404, status(player()))
    }
}
