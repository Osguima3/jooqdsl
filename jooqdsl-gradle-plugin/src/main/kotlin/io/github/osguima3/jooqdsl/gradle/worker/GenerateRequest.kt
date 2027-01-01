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

import io.github.osguima3.jooqdsl.gradle.ContainerConfig
import org.jooq.meta.jaxb.Generator
import org.jooq.meta.jaxb.Jdbc
import org.jooq.meta.jaxb.Logging
import java.io.File
import java.io.Serializable

/**
 * Everything [JooqDslGenerator] needs. It is serialized to cross the class loader boundary.
 */
class GenerateRequest(
    val projectDirectory: File,
    val logging: Logging?,
    val jdbc: Jdbc?,
    val generator: Generator,
    val definitionFile: File,
    val additionalSources: ArrayList<File>,
    val container: ContainerConfig?,
    val outputDirectory: File,
    val precompiledClasses: File,

    /** Compilation classpath of the additional sources. */
    val classpath: ArrayList<File>,
) : Serializable
