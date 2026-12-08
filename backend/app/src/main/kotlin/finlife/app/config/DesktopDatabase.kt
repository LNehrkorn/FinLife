package finlife.app.config

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import java.nio.file.Path
import java.time.Duration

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
            // ponytail: the 10 s default is too short for the first start after a reboot (virus scan, cold disk)
            .setPGStartupWait(Duration.ofSeconds(60))
            .start()

    @Bean
    fun dataSource(postgres: EmbeddedPostgres) = postgres.postgresDatabase
}
