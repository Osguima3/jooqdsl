plugins {
    kotlin("jvm")
    id("io.github.osguima3.jooqdsl") version "@project.version@"
}

dependencies {
    implementation(project(":model"))
    implementation(kotlin("stdlib"))
    implementation(kotlin("script-runtime"))
    implementation("tools.jackson.core:jackson-databind:3.3.0")
    implementation("tools.jackson.module:jackson-module-kotlin:3.3.0")
    implementation("org.postgresql:postgresql:42.7.10")
    implementation("io.github.osguima3.jooqdsl:jooqdsl-model:@project.version@")
    implementation("org.jooq:jooq:3.21.10")

    // Provides the database container used by the generator
    jooqdsl("org.testcontainers:testcontainers-postgresql:2.0.5")

    testImplementation("org.junit.jupiter:junit-jupiter-api:6.1.3")
    testImplementation("org.testcontainers:testcontainers-postgresql:2.0.5")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
}

tasks.test {
    useJUnitPlatform()
}

jooqDsl {
    jdbc {
        driver = "org.postgresql.Driver"
        user = "test_user"
        password = "mysecret"
    }
    generator {
        name = "org.jooq.codegen.KotlinGenerator"

        generate.isRoutines = false
        generate.isPojos = false
        generate.isFluentSetters = true
        generate.isJavaTimeTypes = true

        database.name = "org.jooq.meta.postgres.PostgresDatabase"
        database.inputSchema = "public"
        database.includes = "public.*"
        database.excludes = "flyway_schema_history"
        database.recordVersionFields = "version"

        target.packageName = "io.github.osguima3.jooqdsl.it.multimodule.app.model"
    }
    additionalSources = listOf("src/main/kotlin/io/github/osguima3/jooqdsl/it/multimodule/app/converter")
    container {
        provider = "org.testcontainers.containers.PostgreSQLContainerProvider"
        version = "16.11"
        migrationPath = "src/main/resources/db/migration"
    }
}
