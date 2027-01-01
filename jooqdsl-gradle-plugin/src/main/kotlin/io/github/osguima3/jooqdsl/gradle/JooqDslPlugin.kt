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

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.ConfigurationContainer
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage
import org.gradle.api.plugins.JavaPlugin
import org.gradle.api.plugins.JavaPluginExtension
import java.util.Properties

class JooqDslPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        val extension = project.extensions.create("jooqDsl", JooqDslExtension::class.java)
        extension.definitionFile.convention(DEFAULT_DEFINITION_FILE)
        extension.skip.convention(false)
        extension.outputDirectory.convention(project.layout.buildDirectory.dir("generated-sources/jooq"))

        val configurations = project.configurations
        val generatorClasspath = configurations.createClasspath(GENERATOR_CONFIGURATION, project).apply {
            project.dependencies.add(
                GENERATOR_CONFIGURATION,
                "io.github.osguima3.jooqdsl:jooqdsl-core:${pluginVersion()}"
            )
        }
        val extraClasspath = configurations.createClasspath(EXTRA_CONFIGURATION, project)

        val generate = project.tasks.register(TASK_NAME, JooqDslGenerateTask::class.java) { task ->
            task.group = "build"
            task.description = "Generates jOOQ code using a jOOQ DSL model definition"

            task.skip.set(extension.skip)
            task.jooqLogging.set(extension.logging)
            task.jdbc.set(extension.jdbc)
            task.generator.set(extension.generator)
            task.definitionFile.set(extension.definitionFile)
            task.additionalSources.set(extension.additionalSources)
            task.container.set(extension.container)
            task.outputDirectory.set(extension.outputDirectory)
            task.generatorClasspath.from(generatorClasspath)
            task.classpath.from(extraClasspath)
        }

        project.plugins.withType(JavaPlugin::class.java) {
            // Dependencies only: the project's own output depends on the generated code
            generate.configure { it.classpath.from(configurations.getByName(JavaPlugin.RUNTIME_CLASSPATH_CONFIGURATION_NAME)) }

            project.extensions.getByType(JavaPluginExtension::class.java).sourceSets
                .getByName("main")
                .java
                .srcDir(generate.flatMap { it.outputDirectory })
        }
    }

    private fun ConfigurationContainer.createClasspath(name: String, project: Project): Configuration =
        create(name) { configuration ->
            configuration.isCanBeConsumed = false
            configuration.attributes {
                it.attribute(Usage.USAGE_ATTRIBUTE, project.objects.named(Usage::class.java, Usage.JAVA_RUNTIME))
                it.attribute(Category.CATEGORY_ATTRIBUTE, project.objects.named(Category::class.java, Category.LIBRARY))
            }
        }

    private fun pluginVersion(): String {
        val properties = Properties()
        val stream = javaClass.classLoader.getResourceAsStream("jooqdsl-plugin.properties")
            ?: error("jooqdsl-plugin.properties not found in classpath")
        stream.use(properties::load)
        return properties.getProperty("version") ?: error("version not found in jooqdsl-plugin.properties")
    }

    companion object {
        const val TASK_NAME = "generateJooqDsl"
        const val GENERATOR_CONFIGURATION = "jooqdslGenerator"
        const val EXTRA_CONFIGURATION = "jooqdsl"
        const val DEFAULT_DEFINITION_FILE = "src/main/resources/db/definition/model_definition.kts"
    }
}
