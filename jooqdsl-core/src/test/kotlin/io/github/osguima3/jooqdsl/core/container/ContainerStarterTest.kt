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

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.jooq.meta.jaxb.Configuration
import org.jooq.meta.jaxb.Jdbc
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.testcontainers.DockerClientFactory
import java.io.File
import java.sql.DriverManager
import java.sql.SQLException

class ContainerStarterTest {

    @Test
    fun `rejects providers that are not jdbc container providers`() {
        val settings = ContainerSettings(provider = String::class.java.name, version = "1")

        assertThatThrownBy { settings.start(Configuration(), File(".")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("not valid, must implement")
    }

    @Test
    fun `rejects providers that do not exist`() {
        val settings = ContainerSettings(provider = "does.not.Exist", version = "1")

        assertThatThrownBy { settings.start(Configuration(), File(".")) }
            .isInstanceOf(ClassNotFoundException::class.java)
    }

    @Test
    fun `settings are optional except for the provider and version`() {
        val settings = ContainerSettings(provider = "provider", version = "1")

        assertThat(settings.initScript).isNull()
        assertThat(settings.migrationPath).isNull()
    }

    @Test
    fun `starts a database with the migrations and points the configuration to it`(@TempDir directory: File) {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable, "Docker is not available")
        directory.resolve("migration").mkdirs()
        directory.resolve("migration/V000__init.sql")
            .writeText("create table customer (id int primary key, name text not null); insert into customer values (1, 'Ana');")
        val configuration = Configuration().withJdbc(Jdbc().withUser("test_user").withPassword("mysecret"))

        ContainerSettings(POSTGRES_PROVIDER, "16.11", migrationPath = "migration").start(configuration, directory)

        assertThat(configuration.jdbc.url).startsWith("jdbc:postgresql://")
        assertThat(queryNames(configuration.jdbc)).containsExactly("Ana")
    }

    @Test
    fun `starts a database without the optional settings`() {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable, "Docker is not available")
        val configuration = Configuration()

        ContainerSettings(POSTGRES_PROVIDER, "16.11").start(configuration, File("."))

        assertThat(configuration.jdbc.url).startsWith("jdbc:postgresql://")
        assertThat(configuration.jdbc.user).isNotBlank()
        DriverManager.getConnection(configuration.jdbc.url, configuration.jdbc.user, configuration.jdbc.password)
            .use { assertThat(it.isValid(5)).isTrue() }
    }

    @Test
    fun `gives up waiting when the database is not reachable`() {
        assertThatThrownBy { waitForDatabaseReady("jdbc:postgresql://localhost:1/none", "user", "password", maxAttempts = 2) }
            .isInstanceOf(SQLException::class.java)
    }

    private fun queryNames(jdbc: Jdbc): List<String> =
        DriverManager.getConnection(jdbc.url, jdbc.user, jdbc.password).use { connection ->
            connection.createStatement().executeQuery("select name from customer").use {
                generateSequence { if (it.next()) it.getString(1) else null }.toList()
            }
        }
}

private const val POSTGRES_PROVIDER = "org.testcontainers.containers.PostgreSQLContainerProvider"
