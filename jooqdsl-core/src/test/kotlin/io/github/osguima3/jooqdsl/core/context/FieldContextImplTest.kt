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

import io.github.osguima3.jooqdsl.core.converter.CompositeDefinition
import io.github.osguima3.jooqdsl.core.converter.CustomConverterDefinition
import io.github.osguima3.jooqdsl.core.converter.EnumDefinition
import io.github.osguima3.jooqdsl.core.converter.FieldDefinition
import io.github.osguima3.jooqdsl.core.converter.InstantConverterDefinition
import io.github.osguima3.jooqdsl.core.converter.SimpleConverterDefinition
import io.github.osguima3.jooqdsl.core.converter.SkippedDefinition
import io.github.osguima3.jooqdsl.core.converter.ValueObjectDefinition
import io.github.osguima3.jooqdsl.core.types.JavaConverter
import io.github.osguima3.jooqdsl.core.types.JavaInvalidConverter
import io.github.osguima3.jooqdsl.core.types.JavaRecord
import io.github.osguima3.jooqdsl.core.types.JavaRecordWithMethods
import io.github.osguima3.jooqdsl.core.types.JavaUnsupportedObject
import io.github.osguima3.jooqdsl.core.types.JavaValueObject
import io.github.osguima3.jooqdsl.core.types.JavaValueObjectWithMethods
import io.github.osguima3.jooqdsl.core.types.KotlinConverter
import io.github.osguima3.jooqdsl.core.types.KotlinEnum
import io.github.osguima3.jooqdsl.core.types.KotlinInstantValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinInvalidConverter
import io.github.osguima3.jooqdsl.core.types.KotlinJooqConverter
import io.github.osguima3.jooqdsl.core.types.KotlinStringValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinUnsupportedObject
import io.github.osguima3.jooqdsl.core.types.KotlinUnsupportedValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinValueObjectWithMethods
import io.github.osguima3.jooqdsl.core.utils.ArgumentsFrom
import io.github.osguima3.jooqdsl.model.context.converter
import io.github.osguima3.jooqdsl.model.context.valueObject
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.ArgumentsSource
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.reflect.KClass
import io.github.osguima3.jooqdsl.model.converter.Converter as ModelConverter

class FieldContextImplTest {

    private val tableName = "table"
    private val fieldName = "field"

    private val jooqContext = mock<JooqContext>()

    private val context = FieldContextImpl(jooqContext, tableName, fieldName)

    @Nested
    inner class `Type (native)` {

        @ParameterizedTest
        @ArgumentsSource(NativeTypes::class)
        fun `should skip native types`(type: KClass<*>) {
            context.type(type)

            verifyDefinition(SkippedDefinition)
        }

        @Test
        fun `should correctly register Instant type`() {
            context.type(Instant::class)

            verifyDefinition(InstantConverterDefinition)
        }
    }

    @Nested
    inner class TypeJava {

        @ParameterizedTest
        @ArgumentsSource(JavaValueObjects::class)
        fun `should correctly register value object types`(type: KClass<*>) {
            context.type(type)

            verifyDefinition(ValueObjectDefinition(type))
        }
    }

    @Nested
    inner class TypeKotlin {

        @Test
        fun `should correctly register enum types`() {
            context.type(KotlinEnum::class)

            verifyDefinition(EnumDefinition(KotlinEnum::class))
        }

        @ParameterizedTest
        @ArgumentsSource(KotlinValueObjects::class)
        fun `should correctly register value object types`(type: KClass<*>) {
            context.type(type)

            verifyDefinition(ValueObjectDefinition(type))
        }

        @Test
        fun `should correctly register Instant value object types`() {
            context.type(KotlinInstantValueObject::class)

            verifyDefinition(
                CompositeDefinition(InstantConverterDefinition, ValueObjectDefinition(KotlinInstantValueObject::class))
            )
        }
    }

    @Nested
    inner class TypeUnsupported {

        @ParameterizedTest
        @ArgumentsSource(UnsupportedTypes::class)
        fun `should throw IllegalArgumentException if no mapper is available`(type: KClass<*>) {
            assertThrows<IllegalArgumentException> {
                context.type(type)
            }
        }
    }

    @Nested
    inner class Enum {

        @Test
        fun `should correctly register enum type with custom database type`() {
            context.enum(KotlinEnum::class, "String")

            verifyDefinition(EnumDefinition(KotlinEnum::class, "String"))
        }
    }

    @Nested
    inner class ValueObject {

        @ParameterizedTest
        @ArgumentsSource(ValueObjectConverters::class)
        fun `should correctly register value object type with custom converter`(
            converter: KClass<out ModelConverter<Int, String>>,
            type: KClass<*>,
        ) {
            context.valueObject(converter, type, Int::class, String::class)

            verifyDefinition(
                CompositeDefinition(
                    SimpleConverterDefinition(Int::class, String::class, converter),
                    ValueObjectDefinition(type)
                )
            )
        }

        @Test
        fun `should infer the types of the converter`() {
            context.valueObject(KotlinConverter::class, KotlinStringValueObject::class)

            verifyDefinition(
                CompositeDefinition(
                    SimpleConverterDefinition(Int::class, String::class, KotlinConverter::class),
                    ValueObjectDefinition(KotlinStringValueObject::class)
                )
            )
        }

        @ParameterizedTest
        @ArgumentsSource(InvalidValueObjectConverters::class)
        fun `should throw IllegalArgumentException if type is not a value type matching the converter`(
            converter: KClass<out ModelConverter<Int, String>>,
            type: KClass<*>,
        ) {
            assertThrows<IllegalArgumentException> {
                context.valueObject(converter, type, Int::class, String::class)
            }
        }
    }

    @Nested
    inner class Converter {

        @ParameterizedTest
        @ArgumentsSource(Converters::class)
        fun `should correctly register converter`(converter: KClass<out ModelConverter<Int, String>>) {
            context.converter(converter, Int::class, String::class)

            verifyDefinition(SimpleConverterDefinition(Int::class, String::class, converter))
        }

        @Test
        fun `should infer the types of the converter`() {
            context.converter(KotlinConverter::class)

            verifyDefinition(SimpleConverterDefinition(Int::class, String::class, KotlinConverter::class))
        }

        @ParameterizedTest
        @ArgumentsSource(InvalidConverters::class)
        fun `should throw IllegalArgumentException if converter is not a singleton`(converter: KClass<out ModelConverter<Int, String>>) {
            assertThrows<IllegalArgumentException> {
                context.converter(converter, Int::class, String::class)
            }
        }
    }

    @Nested
    inner class JooqConverter {

        @Test
        fun `should correctly register jOOQ converter`() {
            context.converter(KotlinJooqConverter::class)

            verifyDefinition(CustomConverterDefinition(KotlinJooqConverter::class, String::class))
        }
    }

    @Nested
    inner class Custom {

        @Test
        fun `should correctly register custom converter`() {
            context.custom(Int::class, "custom")

            verifyDefinition(CustomConverterDefinition("custom", Int::class))
        }
    }

    fun verifyDefinition(expected: FieldDefinition) = verify(jooqContext).configureField(tableName, fieldName, expected)
}

class NativeTypes : ArgumentsFrom(Int::class, Integer::class, BigDecimal::class, String::class, UUID::class)

class JavaValueObjects : ArgumentsFrom(
    JavaValueObject::class,
    JavaValueObjectWithMethods::class,
    JavaRecord::class,
    JavaRecordWithMethods::class,
)

class KotlinValueObjects : ArgumentsFrom(KotlinStringValueObject::class, KotlinValueObjectWithMethods::class)

class UnsupportedTypes : ArgumentsFrom(
    JavaUnsupportedObject::class,
    KotlinUnsupportedObject::class,
    KotlinUnsupportedValueObject::class,
)

class ValueObjectConverters : ArgumentsFrom(
    arguments(KotlinConverter::class, KotlinStringValueObject::class),
    arguments(JavaConverter::class, JavaValueObject::class),
    arguments(JavaConverter::class, JavaRecord::class),
)

class InvalidValueObjectConverters : ArgumentsFrom(
    arguments(JavaConverter::class, String::class),
    arguments(KotlinConverter::class, KotlinInstantValueObject::class),
)

class Converters : ArgumentsFrom(KotlinConverter::class, JavaConverter::class)

class InvalidConverters : ArgumentsFrom(KotlinInvalidConverter::class, JavaInvalidConverter::class)
