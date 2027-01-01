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

import org.jooq.codegen.Language
import org.junit.jupiter.params.provider.ArgumentsSource

/** Runs the test once for each language jOOQ DSL can generate code for. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ArgumentsSource(SupportedLanguagesProvider::class)
annotation class SupportedLanguages

/** Runs the test once for each of the rest of jOOQ's languages. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ArgumentsSource(UnsupportedLanguagesProvider::class)
annotation class UnsupportedLanguages

class SupportedLanguagesProvider : ArgumentsFrom(*supportedLanguages.toTypedArray())

class UnsupportedLanguagesProvider : ArgumentsFrom(*(Language.entries - supportedLanguages.toSet()).toTypedArray())

internal val supportedLanguages = listOf(Language.JAVA, Language.KOTLIN)
