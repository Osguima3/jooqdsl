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

import java.io.Serializable

/**
 * Database container started before generating code. Mirrors the `container` configuration of the Maven plugin.
 */
class ContainerConfig : Serializable {

    /** Fully qualified name of a `JdbcDatabaseContainerProvider`, e.g. `org.testcontainers.containers.PostgreSQLContainerProvider`. */
    var provider: String? = null

    /** Image tag of the database, e.g. `16.11`. */
    var version: String? = null

    /** Script to run when the container starts, relative to the project directory. */
    var initScript: String? = null

    /** Directory whose files are copied to the container's init directory, relative to the project directory. */
    var migrationPath: String? = null
}
