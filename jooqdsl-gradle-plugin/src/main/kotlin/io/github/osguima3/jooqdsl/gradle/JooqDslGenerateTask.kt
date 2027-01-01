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

package io.github.osguima3.jooqdsl.gradle

import io.github.osguima3.jooqdsl.gradle.worker.GenerateRequest
import io.github.osguima3.jooqdsl.gradle.worker.JooqDslGeneratorMain
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.ProjectLayout
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jooq.meta.jaxb.Generator
import org.jooq.meta.jaxb.Jdbc
import org.jooq.meta.jaxb.Logging
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.ObjectOutputStream
import javax.inject.Inject

@DisableCachingByDefault(because = "Starts a database container and generates code from its state")
abstract class JooqDslGenerateTask : DefaultTask() {

    @get:Inject
    protected abstract val layout: ProjectLayout

    @get:Inject
    protected abstract val execOperations: ExecOperations

    @get:Input
    abstract val skip: Property<Boolean>

    @get:Input
    @get:Optional
    abstract val jooqLogging: Property<Logging>

    @get:Input
    @get:Optional
    abstract val jdbc: Property<Jdbc>

    @get:Input
    abstract val generator: Property<Generator>

    @get:Input
    abstract val definitionFile: Property<String>

    @get:Input
    abstract val additionalSources: ListProperty<String>

    @get:Input
    @get:Optional
    abstract val container: Property<ContainerConfig>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    /** Dependencies of the definition: model types, jdbc driver, container providers... */
    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    /** jooqdsl-core and its dependencies, loaded in the worker's class loader. */
    @get:Classpath
    abstract val generatorClasspath: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val definitionInputs
        get() = layout.files(definitionFile.map { layout.projectDirectory.file(it) })

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val sourceInputs
        get() = layout.files(additionalSources.map { dirs -> dirs.map { layout.projectDirectory.dir(it).asFileTree } })

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val containerInputs
        get() = layout.files(
            container.map { config ->
                listOfNotNull(config.initScript, config.migrationPath).map { layout.projectDirectory.dir(it).asFileTree }
            }
        )

    @TaskAction
    fun generate() {
        if (skip.get()) {
            logger.info("Skipping jOOQ code generation")
            return
        }

        val request = GenerateRequest(
            projectDirectory = layout.projectDirectory.asFile,
            logging = jooqLogging.orNull,
            jdbc = jdbc.orNull,
            generator = generator.get(),
            definitionFile = layout.projectDirectory.file(definitionFile).get().asFile,
            additionalSources = ArrayList(additionalSources.get().map { layout.projectDirectory.dir(it).asFile }),
            container = container.orNull,
            outputDirectory = outputDirectory.get().asFile,
            precompiledClasses = temporaryDir.resolve("classes"),
            classpath = ArrayList(classpath.files),
        )

        val requestFile = temporaryDir.resolve("request.bin").apply { writeBytes(request.serialize()) }

        // jOOQ and the Kotlin compiler don't get along with Gradle's own Kotlin, nor fit in the daemon's metaspace,
        // so the generator runs in a JVM of its own
        val output = ByteArrayOutputStream()
        val result = execOperations.javaexec {
            it.classpath(pluginLocation(), scriptEngineServices(), generatorClasspath, classpath)
            it.mainClass.set(JooqDslGeneratorMain::class.java.name)
            it.args(requestFile.absolutePath)
            it.standardOutput = output
            it.errorOutput = output
            it.isIgnoreExitValue = true
        }

        logger.info(output.toString(Charsets.UTF_8))
        if (result.exitValue != 0) {
            throw GradleException("jOOQ code generation failed:\n${output.toString(Charsets.UTF_8)}")
        }
    }

    private fun GenerateRequest.serialize() = ByteArrayOutputStream().also { bytes ->
        ObjectOutputStream(bytes).use { it.writeObject(this) }
    }.toByteArray()

    private fun pluginLocation() = File(JooqDslGeneratorMain::class.java.protectionDomain.codeSource.location.toURI())

    /** Registers Kotlin's script engine, which the model definition is loaded with. */
    private fun scriptEngineServices(): File = temporaryDir.resolve("services").also {
        val services = it.resolve("META-INF/services").apply { mkdirs() }
        services.resolve("javax.script.ScriptEngineFactory")
            .writeText("kotlin.script.experimental.jsr223.KotlinJsr223DefaultScriptEngineFactory\n")
    }
}
