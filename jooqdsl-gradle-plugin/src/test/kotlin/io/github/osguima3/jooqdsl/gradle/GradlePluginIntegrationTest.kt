package io.github.osguima3.jooqdsl.gradle

import io.github.osguima3.jooqdsl.it.IntegrationProjects
import org.assertj.core.api.Assertions.assertThat
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class GradlePluginIntegrationTest {

    private val projectVersion = System.getProperty("project.version")

    @Test
    fun `gradle can find the plugin`(@TempDir tempDir: Path) {
        val project = setUpProject(tempDir, "simple-java")

        val result = run(project, "tasks", "--all")

        assertThat(result.output).contains("generateJooqDsl")
    }

    @Test
    fun `simple-java project code generation works`(@TempDir tempDir: Path) {
        val project = setUpProject(tempDir, "simple-java")

        val result = run(project, "clean", "test")

        assertThat(result.task(":generateJooqDsl")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
        assertThat(result.task(":test")?.outcome).isEqualTo(TaskOutcome.SUCCESS)

        IntegrationProjects.assertSimpleJavaModel(project.resolve("build/generated-sources/jooq"))
    }

    @Test
    fun `multi-module project code generation works`(@TempDir tempDir: Path) {
        val project = setUpProject(tempDir, "multi-module")

        val result = run(project, "clean", "test")

        assertThat(result.task(":app:generateJooqDsl")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
        assertThat(result.task(":app:test")?.outcome).isEqualTo(TaskOutcome.SUCCESS)

        IntegrationProjects.assertMultiModuleModel(project.resolve("app/build/generated-sources/jooq"))
    }

    @Test
    fun `generation is skipped when the inputs are unchanged`(@TempDir tempDir: Path) {
        val project = setUpProject(tempDir, "simple-java")
        run(project, "generateJooqDsl")

        val result = run(project, "generateJooqDsl")

        assertThat(result.task(":generateJooqDsl")?.outcome).isEqualTo(TaskOutcome.UP_TO_DATE)
    }

    private fun setUpProject(tempDir: Path, name: String): File {
        val buildFiles = File(
            javaClass.getResource("/it/$name")?.toURI()
                ?: error("IT project not found: $name")
        )

        return IntegrationProjects.setUp(name, buildFiles, tempDir.resolve(name).toFile(), projectVersion)
    }

    private fun run(projectDir: File, vararg arguments: String): BuildResult =
        GradleRunner.create()
            .withProjectDir(projectDir)
            .withArguments(*arguments, "--stacktrace")
            .forwardOutput()
            .build()
}
