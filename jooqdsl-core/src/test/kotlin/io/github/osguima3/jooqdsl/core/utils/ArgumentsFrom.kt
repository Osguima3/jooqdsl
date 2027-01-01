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

import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.support.ParameterDeclarations
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import java.util.Arrays
import java.util.stream.Stream

/**
 * Provides the rows of a parameterized test, for use with `@ArgumentsSource`. Values that are not [Arguments] are
 * the only argument of their row.
 */
abstract class ArgumentsFrom(private vararg val rows: Any) : ArgumentsProvider {

    /**
     * Provides the cross product of the rows: one row for each [first] and [second] pair, with the arguments of
     * both. Values that are not [Arguments] count as a single argument.
     */
    constructor(first: List<Any>, second: List<Any>) : this(
        *first.flatMap { a -> second.map { b -> arguments(*a.values(), *b.values()) } }.toTypedArray()
    )

    override fun provideArguments(parameters: ParameterDeclarations, context: ExtensionContext): Stream<out Arguments> =
        Arrays.stream(rows).map { it as? Arguments ?: arguments(it) }
}

private fun Any.values(): Array<Any?> = (this as? Arguments)?.get() ?: arrayOf(this)
