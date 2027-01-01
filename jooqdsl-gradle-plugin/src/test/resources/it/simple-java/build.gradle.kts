plugins {
    java
    id("io.github.osguima3.jooqdsl") version "@project.version@"
}

group = "io.github.osguima3.jooqdsl.it"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    mavenLocal {
        content { includeGroup("io.github.osguima3.jooqdsl") }
    }
    mavenCentral()
}

dependencies {
    implementation("jakarta.annotation:jakarta.annotation-api:3.0.0")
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
        generate.isRoutines = false
        generate.isPojos = false
        generate.isFluentSetters = true
        generate.isJavaTimeTypes = true

        database.name = "org.jooq.meta.postgres.PostgresDatabase"
        database.inputSchema = "public"
        database.includes = "public.*"
        database.excludes = "flyway_schema_history"
        database.recordVersionFields = "version"

        target.packageName = "io.github.osguima3.jooqdsl.it.simplejava.model"
    }
    additionalSources = listOf(
        "src/main/java/io/github/osguima3/jooqdsl/it/simplejava/types",
        "src/main/java/io/github/osguima3/jooqdsl/it/simplejava/converter",
    )
    container {
        provider = "org.testcontainers.containers.PostgreSQLContainerProvider"
        version = "16.11"
        migrationPath = "src/main/resources/db/migration"
    }
}
