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

package io.github.osguima3.jooqdsl.core.loader

import io.github.osguima3.jooqdsl.model.ModelDefinition
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.File
import java.net.URLClassLoader

class ScriptLoaderTest {

    private val fileLoader by lazy { ScriptLoader() }

    @Nested
    inner class LoadScript {

        @Test
        fun `should successfully load script`() {
            this::class.java.getResource("/loader/model_definition.kts")!!.openStream().reader().use {
                val modelDefinition = fileLoader.loadScript<ModelDefinition>(it)
                assertThat(modelDefinition.configure).isNotNull
            }
        }

        @Test
        fun `should load script from a file`() {
            val file = File(this::class.java.getResource("/loader/model_definition.kts")!!.toURI())

            assertThat(fileLoader.loadScript<ModelDefinition>(file).configure).isNotNull
        }

        @Test
        fun `should load definition relative to a directory`() {
            val directory = File(this::class.java.getResource("/loader/model_definition.kts")!!.toURI()).parentFile.parentFile

            assertThat("loader/model_definition.kts".loadDefinition(directory).configure).isNotNull
        }

        @Test
        fun `should fail when there is no kts engine`() {
            val contextClassLoader = Thread.currentThread().contextClassLoader
            Thread.currentThread().contextClassLoader = URLClassLoader(emptyArray(), ClassLoader.getPlatformClassLoader())
            try {
                assertThatThrownBy { ScriptLoader() }
                    .isInstanceOf(IllegalStateException::class.java)
                    .hasMessage("KTS engine not found")
            } finally {
                Thread.currentThread().contextClassLoader = contextClassLoader
            }
        }

        @Test
        fun `should fail with the cause when the script is invalid`() {
            assertThatThrownBy { fileLoader.loadScript<ModelDefinition>("this is not kotlin".reader()) }
                .isInstanceOf(ScriptLoadingException::class.java)
                .hasMessage("Cannot eval script")
                .hasCauseInstanceOf(Exception::class.java)
        }
    }
}
