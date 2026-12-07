package finlife.app.config

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import java.nio.file.Path

/** Desktop mode: a real PostgreSQL started from the jar, its data kept in the user's home folder. */
@Configuration
@Profile("desktop")
class DesktopDatabase {
    @Bean(destroyMethod = "close")
    fun embeddedPostgres(
        @Value($$"${finlife.desktop.data-dir}") dataDir: Path,
    ): EmbeddedPostgres =
        EmbeddedPostgres
            .builder()
            .setDataDirectory(dataDir)
            .setCleanDataDirectory(false)
            .setPort(54329)
            .start()

    @Bean
    fun dataSource(postgres: EmbeddedPostgres) = postgres.postgresDatabase
}
