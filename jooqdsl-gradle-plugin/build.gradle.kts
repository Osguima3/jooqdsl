plugins {
    `java-gradle-plugin`
}

gradlePlugin {
    plugins {
        create("jooqdsl") {
            id = "io.github.osguima3.jooqdsl"
            displayName = "jOOQ DSL"
            description = "Type-safe extension to jOOQ's generator plugin"
            implementationClass = "io.github.osguima3.jooqdsl.gradle.JooqDslPlugin"
        }
    }
}

dependencies {
    // Part of the plugin's public API (jdbc, generator and logging configuration)
    api(libs.jooq.meta)

    // Used by the worker only. It runs on its own class loader, resolved from the `jooqdslGenerator` configuration
    compileOnly(project(":jooqdsl-model"))
    compileOnly(project(":jooqdsl-core"))
    compileOnly(libs.bundles.kotlin)
    compileOnly(libs.jooq.codegen)
    compileOnly(libs.kotlin.compiler.embeddable)

    // Test dependencies
    testImplementation(gradleTestKit())
    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.bundles.testing.runtime)
    testRuntimeOnly(libs.slf4j.simple)
}

// Tells the plugin which version of jooqdsl-core to resolve for the generator
tasks.processResources {
    inputs.property("version", project.version.toString())
    filesMatching("jooqdsl-plugin.properties") {
        expand("version" to project.version.toString())
    }
}

// Integration tests resolve the plugin and its generator from maven local
tasks.test {
    dependsOn(
        "publishToMavenLocal",
        ":jooqdsl-model:publishToMavenLocal",
        ":jooqdsl-core:publishToMavenLocal"
    )

    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
        showStandardStreams = true
    }

    systemProperty("project.version", project.version)
}
