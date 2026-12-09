package finlife.app.config

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlin.io.path.exists
import kotlin.io.path.readLines

/** Desktop mode: a real PostgreSQL started from the jar, its data kept in the user's home folder. */
@Configuration
@Profile("desktop")
class DesktopDatabase {
    @Bean(destroyMethod = "close")
    fun embeddedPostgres(
        @Value($$"${finlife.desktop.data-dir}") dataDir: Path,
    ): EmbeddedPostgres {
        stopLeftover(dataDir)
        return EmbeddedPostgres
            .builder()
            .setDataDirectory(dataDir)
            .setCleanDataDirectory(false)
            // ponytail: the 10 s default is too short for the first start after a reboot (virus scan, cold disk)
            .setPGStartupWait(Duration.ofSeconds(60))
            .start()
    }

    /**
     * Closing the game window kills Java hard, and its Postgres can outlive it and keep the data folder locked,
     * so the next start fails. start-finlife.bat only gets here when no game answers, so a Postgres still
     * holding our folder is such a leftover: stop it (Postgres recovers from its log on the next start).
     */
    private fun stopLeftover(dataDir: Path) {
        val lock = dataDir.resolve("postmaster.pid")
        if (!lock.exists()) return
        val pid =
            lock
                .readLines()
                .firstOrNull()
                ?.trim()
                ?.toLongOrNull() ?: return
        ProcessHandle
            .of(pid)
            .filter {
                it
                    .info()
                    .command()
                    .orElse("")
                    .contains("postgres")
            }.ifPresent {
                it.destroy()
                it.onExit().get(15, TimeUnit.SECONDS)
            }
    }

    @Bean
    fun dataSource(postgres: EmbeddedPostgres) = postgres.postgresDatabase
}
