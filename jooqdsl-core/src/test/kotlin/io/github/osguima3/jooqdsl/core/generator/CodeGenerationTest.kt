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

package io.github.osguima3.jooqdsl.core.generator

import io.github.osguima3.jooqdsl.core.container.ContainerSettings
import io.github.osguima3.jooqdsl.core.container.start
import io.github.osguima3.jooqdsl.core.types.KotlinStringValueObject
import io.github.osguima3.jooqdsl.model.ModelDefinition
import org.assertj.core.api.Assertions.assertThat
import org.jooq.meta.jaxb.Configuration
import org.jooq.meta.jaxb.Database
import org.jooq.meta.jaxb.Generator
import org.jooq.meta.jaxb.Jdbc
import org.jooq.meta.jaxb.Target
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.testcontainers.DockerClientFactory
import java.io.File

class CodeGenerationTest {

    @Test
    fun `generates code using the forced types of the model`(@TempDir directory: File) {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable, "Docker is not available")
        directory.resolve("migration").mkdirs()
        directory.resolve("migration/V000__init.sql")
            .writeText("create table customer (id int primary key, name text not null, nickname text);")

        val output = directory.resolve("generated")
        val configuration = Configuration().apply {
            jdbc = Jdbc().apply {
                driver = "org.postgresql.Driver"
                user = "test_user"
                password = "mysecret"
            }
            generator = Generator().apply {
                name = "org.jooq.codegen.JavaGenerator"
                database = Database().apply {
                    name = "org.jooq.meta.postgres.PostgresDatabase"
                    inputSchema = "public"
                    includes = "public.*"
                }
                target = Target().apply {
                    packageName = "target.pkg"
                    this.directory = output.absolutePath
                }
            }
        }
        ContainerSettings(
            "org.testcontainers.containers.PostgreSQLContainerProvider",
            "16.11",
            migrationPath = "migration",
        ).start(configuration, directory)

        configuration.generate(
            ModelDefinition {
                tables {
                    table("customer") {
                        field("name", KotlinStringValueObject::class)
                    }
                }
            }
        )

        val fields = output.resolve("target/pkg/tables/Customer.java").readLines().map(String::trim)
        assertThat(fields).anyMatch { it.startsWith("public final TableField<CustomerRecord, KotlinStringValueObject> NAME") }
        assertThat(fields).anyMatch { it.startsWith("public final TableField<CustomerRecord, String> NICKNAME") }
    }
}
