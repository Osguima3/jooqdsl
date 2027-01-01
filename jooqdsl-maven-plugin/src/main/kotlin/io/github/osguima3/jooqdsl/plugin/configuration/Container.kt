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

package io.github.osguima3.jooqdsl.plugin.configuration

import io.github.osguima3.jooqdsl.core.container.ContainerSettings
import io.github.osguima3.jooqdsl.core.container.start
import jakarta.xml.bind.annotation.XmlAccessType
import jakarta.xml.bind.annotation.XmlAccessorType
import jakarta.xml.bind.annotation.XmlElement
import jakarta.xml.bind.annotation.XmlType
import jakarta.xml.bind.annotation.adapters.NormalizedStringAdapter
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter
import org.jooq.meta.jaxb.Configuration
import java.io.File
import java.io.Serializable

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Container")
class Container : Serializable {

    @XmlElement(required = true)
    @XmlJavaTypeAdapter(NormalizedStringAdapter::class)
    internal lateinit var provider: String

    @XmlElement(required = true)
    @XmlJavaTypeAdapter(NormalizedStringAdapter::class)
    private lateinit var version: String

    @XmlJavaTypeAdapter(NormalizedStringAdapter::class)
    private var initScript: String? = null

    @XmlJavaTypeAdapter(NormalizedStringAdapter::class)
    private var migrationPath: String? = null

    internal fun startContainer(configuration: Configuration, path: File) =
        ContainerSettings(provider, version, initScript, migrationPath).start(configuration, path)
}
