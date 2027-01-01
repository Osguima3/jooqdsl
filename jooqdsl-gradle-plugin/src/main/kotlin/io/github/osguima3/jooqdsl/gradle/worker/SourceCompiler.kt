/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *  https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Other licenses:
 * -----------------------------------------------------------------------------
 * Commercial licenses for this work are available. These replace the above
 * ASL 2.0 and offer limited warranties, support, maintenance, and commercial
 * database integrations.
 *
 * For more information, please visit: http://www.jooq.org/licenses
 */

package io.github.osguima3.jooqdsl.gradle.worker

import java.util.function.Consumer
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.io.StringWriter
import javax.tools.ToolProvider

/**
 * Compiles the additional sources, which the model definition depends on but which can't be compiled with the
 * project, since the project depends on the generated code.
 */
internal class SourceCompiler(private val classpath: List<File>, private val log: Consumer<String>) {

    fun compile(sourceDirectories: List<File>, outputDirectory: File) {
        outputDirectory.deleteRecursively()
        outputDirectory.mkdirs()

        val kotlinFiles = sourceDirectories.sourceFiles("kt")
        val javaFiles = sourceDirectories.sourceFiles("java")

        if (kotlinFiles.isNotEmpty()) {
            compileKotlin(kotlinFiles + javaFiles, outputDirectory)
        }
        if (javaFiles.isNotEmpty()) {
            compileJava(javaFiles, outputDirectory)
        }
    }

    private fun List<File>.sourceFiles(extension: String) =
        flatMap { it.walkTopDown().filter { file -> file.isFile && file.extension == extension }.toList() }

    private fun compileKotlin(sources: List<File>, outputDirectory: File) {
        val kotlinStdlib = File(Unit::class.java.protectionDomain.codeSource.location.toURI())
        val output = ByteArrayOutputStream()
        val exitCode = K2JVMCompiler().exec(
            PrintStream(output, true, Charsets.UTF_8),
            "-no-stdlib",
            "-no-reflect",
            "-d", outputDirectory.absolutePath,
            "-classpath", (classpath + kotlinStdlib).joinToString(File.pathSeparator),
            *sources.map(File::getAbsolutePath).toTypedArray(),
        )

        check(exitCode == ExitCode.OK) { "Could not compile Kotlin sources:\n$output" }
        log.accept(output.toString(Charsets.UTF_8))
    }

    private fun compileJava(sources: List<File>, outputDirectory: File) {
        val compiler = checkNotNull(ToolProvider.getSystemJavaCompiler()) {
            "Java compiler not found. Make sure Gradle is running on a JDK"
        }
        val output = StringWriter()

        compiler.getStandardFileManager(null, null, Charsets.UTF_8).use { fileManager ->
            val succeeded = compiler.getTask(
                output,
                fileManager,
                null,
                listOf(
                    "-proc:none",
                    "-d", outputDirectory.absolutePath,
                    "-classpath", (classpath + outputDirectory).joinToString(File.pathSeparator),
                ),
                null,
                fileManager.getJavaFileObjectsFromFiles(sources),
            ).call()

            check(succeeded) { "Could not compile Java sources:\n$output" }
        }
    }
}
