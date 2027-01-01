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
import io.github.osguima3.jooqdsl.core.converter.EnumDefinition
import io.github.osguima3.jooqdsl.core.converter.FieldDefinition
import io.github.osguima3.jooqdsl.core.converter.InstantConverterDefinition
import io.github.osguima3.jooqdsl.core.converter.SimpleConverterDefinition
import io.github.osguima3.jooqdsl.core.converter.SkippedDefinition
import io.github.osguima3.jooqdsl.core.converter.ValueObjectDefinition
import io.github.osguima3.jooqdsl.core.types.JavaConverter
import io.github.osguima3.jooqdsl.core.types.JavaRecord
import io.github.osguima3.jooqdsl.core.types.JavaRecordWithMethods
import io.github.osguima3.jooqdsl.core.types.JavaValueObject
import io.github.osguima3.jooqdsl.core.types.JavaValueObjectWithMethods
import io.github.osguima3.jooqdsl.core.types.KotlinBigDecimalValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinConverter
import io.github.osguima3.jooqdsl.core.types.KotlinEnum
import io.github.osguima3.jooqdsl.core.types.KotlinInstantValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinStringValueObject
import io.github.osguima3.jooqdsl.core.types.KotlinValueObjectWithMethods
import io.github.osguima3.jooqdsl.core.utils.ArgumentsFrom
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.jooq.codegen.JooqConfigurator
import org.jooq.meta.jaxb.Configuration
import org.jooq.meta.jaxb.Database
import org.jooq.meta.jaxb.ForcedType
import org.jooq.meta.jaxb.Generator
import org.jooq.meta.jaxb.Target
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.provider.ValueSource

class JooqConfiguratorTest {

    private val forcedTypes = mutableListOf<ForcedType>()

    private val context = JooqConfigurator()

    private fun buildConfiguration(generatorName: String): Configuration = Configuration().apply {
        generator = Generator().apply {
            name = generatorName
            database = Database().also { it.forcedTypes = forcedTypes }
            target = Target().apply { packageName = TARGET_PACKAGE }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = [DEFAULT_GENERATOR, JAVA_GENERATOR, KOTLIN_GENERATOR])
    fun `should not configure skipped definitions`(generatorName: String) {
        configure(SkippedDefinition, buildConfiguration(generatorName))

        assertThat(forcedTypes).isEmpty()
    }

    @ParameterizedTest(name = "{0}: {1}")
    @ArgumentsSource(JavaDefinitions::class)
    @ArgumentsSource(KotlinDefinitions::class)
    fun `should correctly configure definition`(
        generatorName: String,
        definition: FieldDefinition,
        userType: String,
        converter: String,
    ) {
        configure(definition, buildConfiguration(generatorName))

        assertThat(forcedTypes).containsExactly(
            ForcedType().also {
                it.includeExpression = ".*\\.$TABLE_NAME\\.$FIELD_NAME"
                it.userType = userType
                it.converter = converter
            },
        )
    }

    @ParameterizedTest
    @ValueSource(strings = ["org.jooq.codegen.Scala3Generator", "org.jooq.codegen.XMLGenerator"])
    fun `should reject unsupported languages`(generatorName: String) {
        val configuration = buildConfiguration(generatorName)

        assertThatThrownBy { context.apply(configuration) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("is not supported by jOOQ DSL")
    }

    private fun configure(definition: FieldDefinition, configuration: Configuration) {
        context.configureField(TABLE_NAME, FIELD_NAME, definition)
        context.apply(configuration)
    }
}

class JavaDefinitions : ArgumentsFrom(
    listOf(named("Default", DEFAULT_GENERATOR), named("Java", JAVA_GENERATOR)),
    listOf(
        arguments(
            named("enum", EnumDefinition(KotlinEnum::class)),
            "$SOURCE_PACKAGE.KotlinEnum",
            "new org.jooq.impl.EnumConverter<>($TARGET_PACKAGE.enums.KotlinEnum.class, KotlinEnum.class)",
        ),
        arguments(
            named("enum with custom database type", EnumDefinition(KotlinEnum::class, "String")),
            "$SOURCE_PACKAGE.KotlinEnum",
            "new org.jooq.impl.EnumConverter<>(String.class, KotlinEnum.class)",
        ),
        arguments(
            named("instant", InstantConverterDefinition),
            "java.time.Instant",
            "org.jooq.Converter.ofNullable(java.time.OffsetDateTime.class, Instant.class, " +
                "java.time.OffsetDateTime::toInstant, " +
                "i -> java.time.OffsetDateTime.ofInstant(i, java.time.ZoneOffset.UTC))",
        ),
        arguments(
            named("class value object", ValueObjectDefinition(JavaValueObject::class)),
            "$SOURCE_PACKAGE.JavaValueObject",
            "org.jooq.Converter.ofNullable(java.lang.String.class, JavaValueObject.class, " +
                "JavaValueObject::new, JavaValueObject::getValue)",
        ),
        arguments(
            named(
                "class value object with additional methods",
                ValueObjectDefinition(JavaValueObjectWithMethods::class),
            ),
            "$SOURCE_PACKAGE.JavaValueObjectWithMethods",
            "org.jooq.Converter.ofNullable(java.lang.String.class, JavaValueObjectWithMethods.class, " +
                "JavaValueObjectWithMethods::new, JavaValueObjectWithMethods::getValue)",
        ),
        arguments(
            named("record", ValueObjectDefinition(JavaRecord::class)),
            "$SOURCE_PACKAGE.JavaRecord",
            "org.jooq.Converter.ofNullable(java.lang.String.class, JavaRecord.class, " +
                "JavaRecord::new, JavaRecord::value)",
        ),
        arguments(
            named("record with additional methods", ValueObjectDefinition(JavaRecordWithMethods::class)),
            "$SOURCE_PACKAGE.JavaRecordWithMethods",
            "org.jooq.Converter.ofNullable(java.lang.String.class, JavaRecordWithMethods.class, " +
                "JavaRecordWithMethods::new, JavaRecordWithMethods::value)",
        ),
        arguments(
            named(
                "converter",
                SimpleConverterDefinition(Int::class, String::class, KotlinConverter::class),
            ),
            "java.lang.String",
            "org.jooq.Converter.ofNullable(java.lang.Integer.class, String.class, " +
                "$SOURCE_PACKAGE.KotlinConverter.INSTANCE::from, $SOURCE_PACKAGE.KotlinConverter.INSTANCE::to)",
        ),
        arguments(
            named(
                "composite value object + instant",
                CompositeDefinition(InstantConverterDefinition, ValueObjectDefinition(KotlinInstantValueObject::class)),
            ),
            "$SOURCE_PACKAGE.KotlinInstantValueObject",
            "org.jooq.Converters.of(" +
                "org.jooq.Converter.ofNullable(java.time.OffsetDateTime.class, java.time.Instant.class, " +
                "java.time.OffsetDateTime::toInstant, " +
                "i -> java.time.OffsetDateTime.ofInstant(i, java.time.ZoneOffset.UTC)), " +
                "org.jooq.Converter.ofNullable(java.time.Instant.class, KotlinInstantValueObject.class, " +
                "KotlinInstantValueObject::new, KotlinInstantValueObject::getValue))",
        ),
        arguments(
            named(
                "composite value object + converter",
                CompositeDefinition(
                    SimpleConverterDefinition(Int::class, String::class, JavaConverter::class),
                    ValueObjectDefinition(JavaValueObject::class),
                ),
            ),
            "$SOURCE_PACKAGE.JavaValueObject",
            "org.jooq.Converters.of(" +
                "org.jooq.Converter.ofNullable(java.lang.Integer.class, java.lang.String.class, " +
                "$SOURCE_PACKAGE.JavaConverter.INSTANCE::from, $SOURCE_PACKAGE.JavaConverter.INSTANCE::to), " +
                "org.jooq.Converter.ofNullable(java.lang.String.class, JavaValueObject.class, " +
                "JavaValueObject::new, JavaValueObject::getValue))",
        ),
    ),
)

class KotlinDefinitions : ArgumentsFrom(
    listOf(named("Kotlin", KOTLIN_GENERATOR)),
    listOf(
        arguments(
            named("enum", EnumDefinition(KotlinEnum::class)),
            "$SOURCE_PACKAGE.KotlinEnum",
            "org.jooq.impl.EnumConverter($TARGET_PACKAGE.enums.KotlinEnum::class.java, KotlinEnum::class.java)",
        ),
        arguments(
            named("enum with custom database type", EnumDefinition(KotlinEnum::class, "String")),
            "$SOURCE_PACKAGE.KotlinEnum",
            "org.jooq.impl.EnumConverter(String::class.java, KotlinEnum::class.java)",
        ),
        arguments(
            named("instant", InstantConverterDefinition),
            "java.time.Instant",
            "org.jooq.Converter.ofNullable(java.time.OffsetDateTime::class.java, Instant::class.java, " +
                "java.time.OffsetDateTime::toInstant, " +
                "{ java.time.OffsetDateTime.ofInstant(it, java.time.ZoneOffset.UTC) })",
        ),
        arguments(
            named("java value object", ValueObjectDefinition(JavaValueObject::class)),
            "$SOURCE_PACKAGE.JavaValueObject",
            "org.jooq.Converter.ofNullable(String::class.java, JavaValueObject::class.java, " +
                "::JavaValueObject, JavaValueObject::value)",
        ),
        arguments(
            named("java record", ValueObjectDefinition(JavaRecord::class)),
            "$SOURCE_PACKAGE.JavaRecord",
            "org.jooq.Converter.ofNullable(String::class.java, JavaRecord::class.java, " +
                "::JavaRecord, JavaRecord::value)",
        ),
        arguments(
            named("kotlin value object", ValueObjectDefinition(KotlinStringValueObject::class)),
            "$SOURCE_PACKAGE.KotlinStringValueObject",
            "org.jooq.Converter.ofNullable(String::class.java, KotlinStringValueObject::class.java, " +
                "::KotlinStringValueObject, KotlinStringValueObject::value)",
        ),
        arguments(
            named("kotlin value object for big decimal", ValueObjectDefinition(KotlinBigDecimalValueObject::class)),
            "$SOURCE_PACKAGE.KotlinBigDecimalValueObject",
            "org.jooq.Converter.ofNullable(java.math.BigDecimal::class.java, KotlinBigDecimalValueObject::class.java, " +
                "::KotlinBigDecimalValueObject, KotlinBigDecimalValueObject::value)",
        ),
        arguments(
            named("kotlin value object with additional methods", ValueObjectDefinition(KotlinValueObjectWithMethods::class)),
            "$SOURCE_PACKAGE.KotlinValueObjectWithMethods",
            "org.jooq.Converter.ofNullable(String::class.java, KotlinValueObjectWithMethods::class.java, " +
                "::KotlinValueObjectWithMethods, KotlinValueObjectWithMethods::value)",
        ),
        arguments(
            named("converter", SimpleConverterDefinition(Int::class, String::class, KotlinConverter::class)),
            "kotlin.String",
            "org.jooq.Converter.ofNullable(Int::class.java, String::class.java, " +
                "$SOURCE_PACKAGE.KotlinConverter::from, $SOURCE_PACKAGE.KotlinConverter::to)",
        ),
        arguments(
            named("composite value object + instant", CompositeDefinition(InstantConverterDefinition, ValueObjectDefinition(KotlinInstantValueObject::class))),
            "$SOURCE_PACKAGE.KotlinInstantValueObject",
            "org.jooq.Converters.of(" +
                "org.jooq.Converter.ofNullable(java.time.OffsetDateTime::class.java, " +
                "java.time.Instant::class.java, java.time.OffsetDateTime::toInstant, " +
                "{ java.time.OffsetDateTime.ofInstant(it, java.time.ZoneOffset.UTC) }), " +
                "org.jooq.Converter.ofNullable(java.time.Instant::class.java, " +
                "KotlinInstantValueObject::class.java, " +
                "::KotlinInstantValueObject, KotlinInstantValueObject::value))",
        ),
        arguments(
            named(
                "composite value object + converter",
                CompositeDefinition(
                    SimpleConverterDefinition(Int::class, String::class, KotlinConverter::class),
                    ValueObjectDefinition(KotlinStringValueObject::class),
                ),
            ),
            "$SOURCE_PACKAGE.KotlinStringValueObject",
            "org.jooq.Converters.of(" +
                "org.jooq.Converter.ofNullable(Int::class.java, String::class.java, " +
                "$SOURCE_PACKAGE.KotlinConverter::from, $SOURCE_PACKAGE.KotlinConverter::to), " +
                "org.jooq.Converter.ofNullable(String::class.java, KotlinStringValueObject::class.java, " +
                "::KotlinStringValueObject, KotlinStringValueObject::value))",
        ),
    ),
)

private const val TABLE_NAME = "table"
private const val FIELD_NAME = "field"
private const val SOURCE_PACKAGE = "io.github.osguima3.jooqdsl.core.types"
private const val TARGET_PACKAGE = "io.github.osguima3.target.package"

private const val DEFAULT_GENERATOR = "org.jooq.codegen.DefaultGenerator"
private const val JAVA_GENERATOR = "org.jooq.codegen.JavaGenerator"
private const val KOTLIN_GENERATOR = "org.jooq.codegen.KotlinGenerator"
