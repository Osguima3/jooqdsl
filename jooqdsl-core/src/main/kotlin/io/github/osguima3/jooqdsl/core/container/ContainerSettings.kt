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

package io.github.osguima3.jooqdsl.core.container

/**
 * Database container started before generating code.
 *
 * @property provider fully qualified name of a `JdbcDatabaseContainerProvider`
 * @property version image tag of the database
 * @property initScript script to run when the container starts, relative to the base directory
 * @property migrationPath directory whose files are copied to the container's init directory, relative to the base directory
 */
class ContainerSettings(
    val provider: String,
    val version: String,
    val initScript: String? = null,
    val migrationPath: String? = null,
)
