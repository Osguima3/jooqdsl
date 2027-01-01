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

package io.github.osguima3.jooqdsl.core.context

import io.github.osguima3.jooqdsl.core.converter.SkippedDefinition
import io.github.osguima3.jooqdsl.core.utils.ArgumentsFrom
import io.github.osguima3.jooqdsl.model.ModelDefinition
import org.assertj.core.api.AssertionsForClassTypes.assertThat
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.ArgumentsSource
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class ModelContextImplTest {

    private val jooqContext = mock<JooqContext>()

    private val context = ModelContextImpl(jooqContext)

    @ParameterizedTest
    @ArgumentsSource(FieldDefinitions::class)
    fun `should call context from field`(definition: ModelDefinition) {
        definition.configure(context)

        verify(jooqContext).configureField("table", "field", SkippedDefinition)
    }

    @ParameterizedTest(name = "[{index}] {argumentSetName}")
    @ArgumentsSource(DuplicatedDefinitions::class)
    fun `should fail if declaration is duplicated`(definition: ModelDefinition, message: String) {
        val e = assertThrows<IllegalArgumentException> {
            definition.configure(context)
        }

        assertThat(e.message).isEqualTo(message)
    }
}

class FieldDefinitions : ArgumentsFrom(
    argumentSet(
        "field(name, type)",
        ModelDefinition {
            tables {
                table("table") {
                    field("field", String::class)
                }
            }
        }
    ),
    argumentSet(
        "field(name) { block }",
        ModelDefinition {
            tables {
                table("table") {
                    field("field") { type(String::class) }
                }
            }
        }
    ),
)

class DuplicatedDefinitions : ArgumentsFrom(
    argumentSet(
        "tables block",
        ModelDefinition {
            tables {}
            tables {}
        },
        "Tables block already declared"
    ),
    argumentSet(
        "table name",
        ModelDefinition {
            tables {
                table("table") {}
                table("table") {}
            }
        },
        "Table 'table' already declared"
    ),
    argumentSet(
        "field name",
        ModelDefinition {
            tables {
                table("table") {
                    field("field") {}
                    field("field") {}
                }
            }
        },
        "Field 'table.field' already declared"
    ),
)
