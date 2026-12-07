import com.github.gradle.node.npm.task.NpmTask
import org.springframework.boot.gradle.plugin.SpringBootPlugin
import org.springframework.boot.gradle.tasks.run.BootRun

plugins {
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.node)
}

dependencies {
    implementation(project(":engine"))
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation(libs.springdoc)
    implementation(libs.embedded.postgres)
    runtimeOnly("org.postgresql:postgresql")

    testImplementation(platform(SpringBootPlugin.BOM_COORDINATES))
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
}

sourceSets.main {
    resources.srcDir(rootDir.resolve("../content"))
}

val frontend = rootDir.resolve("../frontend")

node {
    download = true
    version = "22.21.1"
    nodeProjectDir = frontend
}

val buildFrontend by tasks.registering(NpmTask::class) {
    dependsOn(tasks.npmInstall)
    args = listOf("run", "build")
    inputs.dir(frontend.resolve("src"))
    inputs.files(frontend.resolve("index.html"), frontend.resolve("package-lock.json"))
    outputs.dir(frontend.resolve("dist"))
}

tasks.register<BootRun>("desktop") {
    description = "Plays locally: embedded database, frontend served by the backend."
    group = "application"
    dependsOn(buildFrontend)
    mainClass = "finlife.app.FinLifeApplicationKt"
    classpath = sourceSets.main.get().runtimeClasspath
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
    args("--spring.profiles.active=desktop", "--spring.web.resources.static-locations=file:${frontend.resolve("dist")}/")
}
