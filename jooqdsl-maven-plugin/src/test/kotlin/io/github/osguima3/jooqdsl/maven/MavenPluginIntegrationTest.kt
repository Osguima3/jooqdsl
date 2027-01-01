package io.github.osguima3.jooqdsl.maven

import io.github.osguima3.jooqdsl.it.IntegrationProjects
import org.apache.maven.cli.MavenCli
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.nio.file.Path

class MavenPluginIntegrationTest {

    private val projectVersion = System.getProperty("project.version")

    @Test
    fun `maven can find the plugin`(@TempDir tempDir: Path) =
        runTest(
            tempDir,
            "simple-java",
            "help:describe",
            "-Dplugin=io.github.osguima3.jooqdsl:jooqdsl-maven-plugin"
        ) {
            assertThat(exitCode).withFailMessage { "Task failed: $output" }.isEqualTo(0)
            assertThat(output).contains("jooqdsl-maven-plugin")
            assertThat(output).contains("generate-jooq")
        }

    @Test
    fun `simple-java project code generation works`(@TempDir tempDir: Path) =
        runTest(tempDir, "simple-java", "clean", "test") {
            assertThat(exitCode).withFailMessage { "Task failed: $output" }.isEqualTo(0)
            assertThat(output).contains("BUILD SUCCESS")
            assertThat(output).contains("generate-jooq")

            IntegrationProjects.assertSimpleJavaModel(generatedSources())
        }

    @Test
    fun `multi-module project code generation works`(@TempDir tempDir: Path) =
        runTest(tempDir, "multi-module", "clean", "test") {
            assertThat(exitCode).withFailMessage { "Task failed: $output" }.isEqualTo(0)
            assertThat(output).contains("BUILD SUCCESS")
            assertThat(output).contains("generate-jooq")

            IntegrationProjects.assertMultiModuleModel(generatedSources("app"))
        }

    fun runTest(tempDir: Path, testProjectName: String, vararg goals: String, block: MavenResult.() -> Unit) {
        val buildFiles = File(
            javaClass.getResource("/it/$testProjectName")?.toURI()
                ?: error("IT project not found: $testProjectName")
        )

        val workingDir = IntegrationProjects.setUp(
            testProjectName,
            buildFiles,
            tempDir.resolve(testProjectName).toFile(),
            projectVersion,
        )
        val result = runMaven(workingDir, goals)
        block(result)
    }

    private fun runMaven(workingDir: File, args: Array<out String>): MavenResult {
        System.setProperty("maven.multiModuleProjectDirectory", workingDir.absolutePath)

        val outputStream = ByteArrayOutputStream()
        val errorStream = ByteArrayOutputStream()
        val exitCode = MavenCli().doMain(
            args,
            workingDir.absolutePath,
            PrintStream(outputStream, true, "UTF-8"),
            PrintStream(outputStream, true, "UTF-8")
        )

        return MavenResult(
            workingDir = workingDir,
            exitCode = exitCode,
            output = outputStream.toString("UTF-8"),
            error = errorStream.toString("UTF-8"),
        )
    }

    private fun MavenResult.generatedSources(subModule: String = ""): File =
        workingDir.resolve(subModule).resolve("target/generated-sources/jooq")

    data class MavenResult(
        val workingDir: File,
        val exitCode: Int,
        val output: String,
        val error: String,
    )
}
