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

import org.gradle.api.Action
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.jooq.meta.jaxb.Database
import org.jooq.meta.jaxb.Generate
import org.jooq.meta.jaxb.Generator
import org.jooq.meta.jaxb.Jdbc
import org.jooq.meta.jaxb.Logging
import org.jooq.meta.jaxb.Target

/**
 * The `jooqDsl` extension. jOOQ configuration uses jOOQ's own configuration types, the same ones as the Maven plugin.
 */
abstract class JooqDslExtension {

    /** Skips code generation. */
    abstract val skip: Property<Boolean>

    abstract val logging: Property<Logging>

    abstract val jdbc: Property<Jdbc>

    abstract val generator: Property<Generator>

    /** Path of the model definition script, relative to the project directory. */
    abstract val definitionFile: Property<String>

    /** Source directories, relative to the project directory, compiled before loading the definition. */
    abstract val additionalSources: ListProperty<String>

    abstract val container: Property<ContainerConfig>

    /** Where the generated sources are written. It is added to the `main` source set. */
    abstract val outputDirectory: DirectoryProperty

    fun jdbc(action: Action<Jdbc>) = jdbc.set(Jdbc().also(action::execute))

    fun generator(action: Action<Generator>) = generator.set(
        Generator().also {
            it.generate = Generate()
            it.database = Database()
            it.target = Target()
            action.execute(it)
        }
    )

    fun container(action: Action<ContainerConfig>) = container.set(ContainerConfig().also(action::execute))
}
