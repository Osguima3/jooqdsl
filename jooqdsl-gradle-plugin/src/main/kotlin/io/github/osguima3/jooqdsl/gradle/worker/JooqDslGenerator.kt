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

import io.github.osguima3.jooqdsl.core.container.ContainerSettings
import io.github.osguima3.jooqdsl.core.container.start
import io.github.osguima3.jooqdsl.core.generator.generate
import io.github.osguima3.jooqdsl.core.loader.ScriptLoader
import io.github.osguima3.jooqdsl.model.ModelDefinition
import org.jooq.meta.jaxb.Configuration
import java.net.URLClassLoader
import java.util.function.Consumer

/**
 * Runs the generation described by a [GenerateRequest].
 */
class JooqDslGenerator(private val log: Consumer<String>) {

    fun generate(request: GenerateRequest) {
        if (request.additionalSources.isNotEmpty()) {
            request.additionalSources.forEach { log.accept("Precompiling sources from $it") }
            SourceCompiler(request.classpath, log).compile(request.additionalSources, request.precompiledClasses)
        }

        val classLoader = URLClassLoader(arrayOf(request.precompiledClasses.toURI().toURL()), javaClass.classLoader)
        val contextClassLoader = Thread.currentThread().contextClassLoader
        Thread.currentThread().contextClassLoader = classLoader
        try {
            classLoader.use { run(request) }
        } finally {
            Thread.currentThread().contextClassLoader = contextClassLoader
        }
    }

    private fun run(request: GenerateRequest) {
        log.accept("Loading jOOQ model definition from ${request.definitionFile}")
        val modelDefinition = ScriptLoader().loadScript<ModelDefinition>(request.definitionFile)

        val configuration = Configuration().also {
            it.logging = request.logging
            it.jdbc = request.jdbc
            it.generator = request.generator.apply { target.directory = request.outputDirectory.absolutePath }
        }

        request.container?.let {
            log.accept("Starting container from ${it.provider}")
            if (configuration.jdbc?.url != null) {
                log.accept("Warning: provided jdbc url (${configuration.jdbc.url}) will be replaced with container generated one")
            }

            ContainerSettings(
                requireNotNull(it.provider) { "container.provider is required" },
                requireNotNull(it.version) { "container.version is required" },
                it.initScript,
                it.migrationPath,
            ).start(configuration, request.projectDirectory)
        }

        configuration.generate(modelDefinition)
    }
}
