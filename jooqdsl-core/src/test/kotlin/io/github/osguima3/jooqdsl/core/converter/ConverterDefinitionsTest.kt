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

package io.github.osguima3.jooqdsl.core.converter

import io.github.osguima3.jooqdsl.core.types.JavaConverter
import io.github.osguima3.jooqdsl.core.types.JavaInvalidConverter
import io.github.osguima3.jooqdsl.core.types.JavaRecord
import io.github.osguima3.jooqdsl.core.types.JavaValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinConverter
import io.github.osguima3.jooqdsl.core.types.KotlinEnum
import io.github.osguima3.jooqdsl.core.types.KotlinJooqConverter
import io.github.osguima3.jooqdsl.core.types.KotlinStringValueObject
import io.github.osguima3.jooqdsl.core.utils.ArgumentsFrom
import io.github.osguima3.jooqdsl.core.utils.SupportedLanguages
import io.github.osguima3.jooqdsl.core.utils.UnsupportedLanguages
import io.github.osguima3.jooqdsl.core.utils.supportedLanguages
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.jooq.codegen.Language
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.ArgumentsSource
import kotlin.reflect.KClass

class ConverterDefinitionsTest {

    @Nested
    inner class Custom {

        private val definition = CustomConverterDefinition("my.Converter", String::class)

        @ParameterizedTest
        @ArgumentsSource(CustomUserTypes::class)
        fun `should use the user class of each language`(language: Language, expected: String) {
            with(definition) {
                assertThat(language.userType).isEqualTo(expected)
            }
        }

        @ParameterizedTest
        @UnsupportedLanguages
        fun `should reject unsupported languages`(language: Language) {
            assertThatThrownBy { with(definition) { language.userType } }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("Unsupported language")
        }

        @ParameterizedTest
        @ArgumentsSource(LanguagesAndRoots::class)
        fun `should use the converter as is`(language: Language, root: Boolean) {
            with(definition) {
                assertThat(language.converter(TARGET, root)).isEqualTo("my.Converter")
            }
        }

        @ParameterizedTest
        @SupportedLanguages
        fun `should use the name of the converter class`(language: Language) {
            with(CustomConverterDefinition(KotlinJooqConverter::class, String::class)) {
                assertThat(language.converter(TARGET, false)).isEqualTo("$TYPES.KotlinJooqConverter")
            }
        }
    }

    @Nested
    inner class Enum {

        private val definition = EnumDefinition(KotlinEnum::class)

        @ParameterizedTest
        @SupportedLanguages
        fun `should expose the enum as user type`(language: Language) {
            with(definition) {
                assertThat(language.userType).isEqualTo("$TYPES.KotlinEnum")
            }
        }

        @ParameterizedTest
        @ArgumentsSource(EnumConverters::class)
        fun `should convert generated enums`(language: Language, root: Boolean, expected: String) {
            with(definition) {
                assertThat(language.converter(TARGET, root)).isEqualTo(expected)
            }
        }

        @ParameterizedTest
        @ArgumentsSource(EnumFromClasses::class)
        fun `should convert from the given class`(language: Language, expected: String) {
            with(EnumDefinition(KotlinEnum::class, "my.FromEnum")) {
                assertThat(language.converter(TARGET, false)).contains(expected)
            }
        }

        @ParameterizedTest
        @UnsupportedLanguages
        fun `should reject unsupported languages`(language: Language) {
            with(definition) {
                assertThatThrownBy { language.converter(TARGET, false) }.isInstanceOf(IllegalStateException::class.java)
                assertThatThrownBy { language.fromClass(TARGET) }.isInstanceOf(IllegalStateException::class.java)
            }
        }
    }

    @Nested
    inner class Instant {

        @ParameterizedTest
        @ArgumentsSource(InstantConverters::class)
        fun `should convert from offset date time`(language: Language, root: Boolean, expected: String) {
            with(InstantConverterDefinition) {
                assertThat(language.userType).isEqualTo("java.time.Instant")
                assertThat(language.converter(TARGET, root)).isEqualTo(expected)
            }
        }

        @ParameterizedTest
        @UnsupportedLanguages
        fun `should reject unsupported languages`(language: Language) {
            with(InstantConverterDefinition) {
                assertThatThrownBy { language.from }.isInstanceOf(IllegalArgumentException::class.java)
                assertThatThrownBy { language.to }.isInstanceOf(IllegalArgumentException::class.java)
                assertThatThrownBy { language.userType }.isInstanceOf(IllegalArgumentException::class.java)
                assertThatThrownBy { language.asClass(String::class, false) }.isInstanceOf(IllegalArgumentException::class.java)
            }
        }
    }

    @Nested
    inner class Simple {

        private val definition = SimpleConverterDefinition(Int::class, String::class, KotlinConverter::class)

        @ParameterizedTest
        @ArgumentsSource(KotlinObjectReferences::class)
        fun `should reference kotlin objects`(language: Language, from: String, to: String) {
            with(definition) {
                assertThat(language.from).isEqualTo(from)
                assertThat(language.to).isEqualTo(to)
            }
        }

        @ParameterizedTest
        @ArgumentsSource(JavaSingletonReferences::class)
        fun `should reference java singletons`(language: Language, from: String, to: String) {
            with(SimpleConverterDefinition(Int::class, String::class, JavaConverter::class)) {
                assertThat(language.from).isEqualTo(from)
                assertThat(language.to).isEqualTo(to)
            }
        }

        @ParameterizedTest
        @ArgumentsSource(ConverterStarts::class)
        fun `should reference the types of each language`(language: Language, expectedStart: String) {
            with(definition) {
                assertThat(language.converter(TARGET, false)).startsWith(expectedStart)
            }
        }

        @ParameterizedTest
        @ArgumentsSource(BasicTypes::class)
        fun `should use class references for basic types in kotlin`(type: KClass<*>) {
            with(definition) {
                assertThat(Language.KOTLIN.asClass(type, false)).isEqualTo("${type.simpleName}::class.java")
            }
        }

        @Test
        fun `should use qualified class references for other types in kotlin`() {
            with(definition) {
                assertThat(Language.KOTLIN.asClass(KotlinEnum::class, false)).isEqualTo("$TYPES.KotlinEnum::class.java")
                assertThat(Language.KOTLIN.asClass(KotlinEnum::class, true)).isEqualTo("KotlinEnum::class.java")
            }
        }

        @Test
        fun `should reject converters that are not singletons`() {
            assertThatThrownBy { SimpleConverterDefinition(Int::class, String::class, JavaInvalidConverter::class) }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("should be a kotlin `object`")
        }

        @ParameterizedTest
        @UnsupportedLanguages
        fun `should reject unsupported languages`(language: Language) {
            with(definition) {
                assertThatThrownBy { language.from }.isInstanceOf(IllegalArgumentException::class.java)
                assertThatThrownBy { language.to }.isInstanceOf(IllegalArgumentException::class.java)
            }
        }
    }

    @Nested
    inner class ValueObject {

        @ParameterizedTest
        @ArgumentsSource(ValueObjects::class)
        fun `should wrap value objects`(type: KClass<*>, language: Language, from: String, to: String) {
            with(ValueObjectDefinition(type)) {
                assertThat(language.from).isEqualTo(from)
                assertThat(language.to).isEqualTo(to)
            }
        }

        @Test
        fun `should use the type of the value`() {
            assertThat(ValueObjectDefinition(KotlinStringValueObject::class).fromType).isEqualTo(String::class)
        }

        @Test
        fun `should reject types that do not match the value`() {
            assertThatThrownBy { ValueObjectDefinition(Int::class, KotlinStringValueObject::class) }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("does not match expected type")
        }

        @ParameterizedTest
        @UnsupportedLanguages
        fun `should reject unsupported languages`(language: Language) {
            with(ValueObjectDefinition(KotlinStringValueObject::class)) {
                assertThatThrownBy { language.from }.isInstanceOf(IllegalArgumentException::class.java)
                assertThatThrownBy { language.to }.isInstanceOf(IllegalArgumentException::class.java)
            }
        }
    }
}

class BasicTypes : ArgumentsFrom(
    String::class, Int::class, Long::class, Short::class, Byte::class,
    Float::class, Double::class, Boolean::class, Char::class,
)

class ValueObjects : ArgumentsFrom(
    arguments(
        KotlinStringValueObject::class,
        Language.JAVA,
        "KotlinStringValueObject::new",
        "KotlinStringValueObject::getValue",
    ),
    arguments(
        KotlinStringValueObject::class,
        Language.KOTLIN,
        "::KotlinStringValueObject",
        "KotlinStringValueObject::value",
    ),
    arguments(
        JavaRecord::class,
        Language.JAVA,
        "JavaRecord::new",
        "JavaRecord::value",
    ),
    arguments(
        JavaRecord::class,
        Language.KOTLIN,
        "::JavaRecord",
        "JavaRecord::value",
    ),
    arguments(
        JavaValueObject::class,
        Language.JAVA,
        "JavaValueObject::new",
        "JavaValueObject::getValue",
    ),
    arguments(
        JavaValueObject::class,
        Language.KOTLIN,
        "::JavaValueObject",
        "JavaValueObject::value",
    ),
)

class LanguagesAndRoots : ArgumentsFrom(supportedLanguages, listOf(false, true))

class CustomUserTypes : ArgumentsFrom(
    arguments(Language.JAVA, "java.lang.String"),
    arguments(Language.KOTLIN, "kotlin.String"),
)

class EnumConverters : ArgumentsFrom(
    arguments(
        Language.JAVA,
        false,
        "new org.jooq.impl.EnumConverter<>($TARGET.enums.KotlinEnum.class, $TYPES.KotlinEnum.class)",
    ),
    arguments(
        Language.JAVA,
        true,
        "new org.jooq.impl.EnumConverter<>($TARGET.enums.KotlinEnum.class, KotlinEnum.class)",
    ),
    arguments(
        Language.KOTLIN,
        false,
        "org.jooq.impl.EnumConverter($TARGET.enums.KotlinEnum::class.java, $TYPES.KotlinEnum::class.java)",
    ),
    arguments(
        Language.KOTLIN,
        true,
        "org.jooq.impl.EnumConverter($TARGET.enums.KotlinEnum::class.java, KotlinEnum::class.java)",
    ),
)

class EnumFromClasses : ArgumentsFrom(
    arguments(Language.JAVA, "my.FromEnum.class"),
    arguments(Language.KOTLIN, "my.FromEnum::class.java"),
)

class InstantConverters : ArgumentsFrom(
    arguments(
        Language.JAVA,
        false,
        "org.jooq.Converter.ofNullable(java.time.OffsetDateTime.class, java.time.Instant.class, " +
            "java.time.OffsetDateTime::toInstant, i -> java.time.OffsetDateTime.ofInstant(i, java.time.ZoneOffset.UTC))",
    ),
    arguments(
        Language.JAVA,
        true,
        "org.jooq.Converter.ofNullable(java.time.OffsetDateTime.class, Instant.class, " +
            "java.time.OffsetDateTime::toInstant, i -> java.time.OffsetDateTime.ofInstant(i, java.time.ZoneOffset.UTC))",
    ),
    arguments(
        Language.KOTLIN,
        false,
        "org.jooq.Converter.ofNullable(java.time.OffsetDateTime::class.java, java.time.Instant::class.java, " +
            "java.time.OffsetDateTime::toInstant, { java.time.OffsetDateTime.ofInstant(it, java.time.ZoneOffset.UTC) })",
    ),
    arguments(
        Language.KOTLIN,
        true,
        "org.jooq.Converter.ofNullable(java.time.OffsetDateTime::class.java, Instant::class.java, " +
            "java.time.OffsetDateTime::toInstant, { java.time.OffsetDateTime.ofInstant(it, java.time.ZoneOffset.UTC) })",
    ),
)

class KotlinObjectReferences : ArgumentsFrom(
    arguments(Language.JAVA, "$TYPES.KotlinConverter.INSTANCE::from", "$TYPES.KotlinConverter.INSTANCE::to"),
    arguments(Language.KOTLIN, "$TYPES.KotlinConverter::from", "$TYPES.KotlinConverter::to"),
)

class JavaSingletonReferences : ArgumentsFrom(
    arguments(Language.JAVA, "$TYPES.JavaConverter.INSTANCE::from", "$TYPES.JavaConverter.INSTANCE::to"),
    arguments(Language.KOTLIN, "$TYPES.JavaConverter::from", "$TYPES.JavaConverter::to"),
)

class ConverterStarts : ArgumentsFrom(
    arguments(Language.JAVA, "org.jooq.Converter.ofNullable(java.lang.Integer.class, java.lang.String.class, "),
    arguments(Language.KOTLIN, "org.jooq.Converter.ofNullable(Int::class.java, String::class.java, "),
)

private const val TYPES = "io.github.osguima3.jooqdsl.core.types"
private const val TARGET = "target.pkg"
