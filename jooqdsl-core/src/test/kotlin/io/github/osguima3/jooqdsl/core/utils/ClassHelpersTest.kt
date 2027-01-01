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

package io.github.osguima3.jooqdsl.core.utils

import io.github.osguima3.jooqdsl.core.isEnum
import io.github.osguima3.jooqdsl.core.isObjectType
import io.github.osguima3.jooqdsl.core.isPrimitive
import io.github.osguima3.jooqdsl.core.isValueObject
import io.github.osguima3.jooqdsl.core.javaClassName
import io.github.osguima3.jooqdsl.core.javaClassRef
import io.github.osguima3.jooqdsl.core.javaValueField
import io.github.osguima3.jooqdsl.core.kotlinClassName
import io.github.osguima3.jooqdsl.core.kotlinClassRef
import io.github.osguima3.jooqdsl.core.kotlinValueField
import io.github.osguima3.jooqdsl.core.types.JavaConverter
import io.github.osguima3.jooqdsl.core.types.JavaInvalidConverter
import io.github.osguima3.jooqdsl.core.types.JavaRecord
import io.github.osguima3.jooqdsl.core.types.JavaUnsupportedObject
import io.github.osguima3.jooqdsl.core.types.JavaValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinConverter
import io.github.osguima3.jooqdsl.core.types.KotlinEnum
import io.github.osguima3.jooqdsl.core.types.KotlinStringValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinUnsupportedObject
import io.github.osguima3.jooqdsl.core.valueGetter
import io.github.osguima3.jooqdsl.core.valueType
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.ArgumentsSource
import java.math.BigDecimal
import java.util.UUID
import kotlin.reflect.KClass

class ClassHelpersTest {

    @ParameterizedTest
    @ArgumentsSource(Primitives::class)
    fun `should detect primitives`(type: KClass<*>, expected: Boolean) {
        assertThat(type.isPrimitive).isEqualTo(expected)
    }

    @ParameterizedTest
    @ArgumentsSource(Enums::class)
    fun `should detect enums`(type: KClass<*>, expected: Boolean) {
        assertThat(type.isEnum).isEqualTo(expected)
    }

    @ParameterizedTest
    @ArgumentsSource(ValueObjects::class)
    fun `should detect value objects`(type: KClass<*>, expected: Boolean) {
        assertThat(type.isValueObject).isEqualTo(expected)
    }

    @ParameterizedTest
    @ArgumentsSource(ObjectTypes::class)
    fun `should detect object types`(type: KClass<*>, expected: Boolean) {
        assertThat(type.isObjectType).isEqualTo(expected)
    }

    @ParameterizedTest
    @ArgumentsSource(ClassNames::class)
    fun `should name classes for both languages`(type: KClass<*>, javaName: String, kotlinName: String) {
        assertThat(type.javaClassName).isEqualTo(javaName)
        assertThat(type.javaClassRef).isEqualTo("$javaName.class")
        assertThat(type.kotlinClassName).isEqualTo(kotlinName)
        assertThat(type.kotlinClassRef).isEqualTo("$kotlinName::class.java")
    }

    @ParameterizedTest
    @ArgumentsSource(ValueFields::class)
    fun `should find the value of value objects`(type: KClass<*>, kotlinField: String, javaField: String) {
        assertThat(type.kotlinValueField).isEqualTo(kotlinField)
        assertThat(type.javaValueField).isEqualTo(javaField)
        assertThat(type.valueType).isEqualTo(String::class)
    }

    @Test
    fun `should not find the value of other types`() {
        assertThatThrownBy { KotlinUnsupportedObject::class.valueGetter }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("is not a value object")
    }
}

class Primitives : ArgumentsFrom(
    arguments(String::class, true),
    arguments(BigDecimal::class, true),
    arguments(UUID::class, true),
    arguments(Int::class, true),
    arguments(Boolean::class, true),
    arguments(KotlinEnum::class, false),
    arguments(KotlinStringValueObject::class, false),
)

class ValueObjects : ArgumentsFrom(
    arguments(KotlinStringValueObject::class, true),
    arguments(JavaRecord::class, true),
    arguments(JavaValueObject::class, true),
    arguments(KotlinUnsupportedObject::class, false),
    arguments(JavaUnsupportedObject::class, false),
)

class ObjectTypes : ArgumentsFrom(
    arguments(KotlinConverter::class, true),
    arguments(JavaConverter::class, true),
    arguments(JavaInvalidConverter::class, false),
    arguments(String::class, false),
)

class Enums : ArgumentsFrom(
    arguments(KotlinEnum::class, true),
    arguments(String::class, false),
)

class ClassNames : ArgumentsFrom(
    arguments(String::class, "java.lang.String", "kotlin.String"),
    arguments(Int::class, "java.lang.Integer", "kotlin.Int"),
)

class ValueFields : ArgumentsFrom(
    arguments(KotlinStringValueObject::class, "value", "getValue"),
    arguments(JavaRecord::class, "value", "value"),
    arguments(JavaValueObject::class, "value", "getValue"),
)
