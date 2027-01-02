import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.maven.plugin.development)
}

// Generate version properties file for runtime use
val generateVersionProperties by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/resources")
    outputs.dir(outputDir)

    doLast {
        val propsFile = outputDir.get().file("maven-versions.properties").asFile
        propsFile.parentFile.mkdirs()
        propsFile.writeText("maven.plugins.version=${libs.versions.maven.plugins.get()}")
    }
}

tasks.named("processResources") {
    dependsOn(generateVersionProperties)
}

sourceSets.main {
    resources.srcDir(generateVersionProperties.map { it.outputs })
}

mavenPlugin {
    goalPrefix = "jooqdsl"
}

// The plugin only scans the Java classes directory, but the mojos are written in Kotlin
tasks.generateMavenPluginDescriptor {
    classesDirs.from(tasks.named<KotlinCompile>("compileKotlin").flatMap { it.destinationDirectory })
}

dependencies {
    implementation(project(":jooqdsl-model"))
    implementation(project(":jooqdsl-core"))
    implementation(libs.bundles.kotlin)
    implementation(libs.bundles.kotlin.scripting)
    implementation(libs.bundles.jooq)
    implementation(libs.mojo.executor)
    implementation(libs.jakarta.xml.bind.api)

    // mojo-executor brings 3.0.24, affected by GHSA-6fmv-xxpf-w3cw
    runtimeOnly(libs.plexus.utils)

    compileOnly(libs.bundles.maven.plugin)

    // Test dependencies
    testImplementation(libs.bundles.testing)
    testImplementation(libs.bundles.jackson)
    testImplementation(libs.bundles.maven.test)
    testImplementation(libs.testcontainers.postgresql)

    testRuntimeOnly(libs.bundles.testing.runtime)
    testRuntimeOnly(libs.slf4j.simple)

    constraints {
        // Maven brings 33.6.0, affected by GHSA-xxph-c9ww-hj94
        testImplementation(libs.guava)
    }
}

// Configure test task to publish to maven local first for integration tests
tasks.test {
    dependsOn(
        "publishToMavenLocal",
        ":jooqdsl-model:publishToMavenLocal",
        ":jooqdsl-core:publishToMavenLocal"
    )

    // Capture and display test output
    testLogging {
        events("passed", "skipped", "failed", "standardOut", "standardError")
        showStandardStreams = true
    }

    // Pass project version to tests
    systemProperty("project.version", project.version)
}
