# jOOQ DSL Maven and Gradle Plugins

These plugins are an extension to [jOOQ's code generation plugin](https://www.jooq.org/doc/3.11/manual/code-generation/codegen-configuration/) that lets you define the user model ([Forced types](https://www.jooq.org/doc/3.11/manual/code-generation/codegen-advanced/codegen-config-database/codegen-database-forced-types/)) from a type-safe `.kts` ([Kotlin script](https://kotlinlang.org/)) file.

## Configuration

To use this plugin, just replace [jOOQ's](https://www.jooq.org/doc/3.11/manual/code-generation/codegen-configuration/) groupId, artifactId and version. You can leave all other configuration untouched.

Here is a basic example:

```xml
<plugin>
  <groupId>io.github.osguima3.jooqdsl</groupId>
  <artifactId>jooqdsl-maven-plugin</artifactId>
  <version>${jooqdsl.version}</version>
  <executions>
    <execution>
      <id>generate-jooq</id>
      <goals>
        <goal>generate-jooq</goal>
      </goals>
    </execution>
  </executions>
  <configuration>
    <jdbc>
      <driver>org.postgresql.Driver</driver>
      <user>my_user</user>
      <password>my_password</password>
    </jdbc>
    <generator>
      <generate>
        <routines>false</routines>
        <pojos>false</pojos>
        <fluentSetters>true</fluentSetters>
        <javaTimeTypes>true</javaTimeTypes>
      </generate>
      <database>
        <name>org.jooq.meta.postgres.PostgresDatabase</name>
        <inputSchema>public</inputSchema>
        <includes>public.*</includes>
        <recordVersionFields>version</recordVersionFields>
      </database>
      <target>
        <packageName>org.example.project.model</packageName>
      </target>
    </generator>
  </configuration>
</plugin>
```

Additionally, you will need to add a dependency to the definition model, like so:

```xml
<dependency>
    <groupId>io.github.osguima3.jooqdsl</groupId>
    <artifactId>jooqdsl-model</artifactId>
    <version>${jooqdsl.version}</version>
</dependency>
```

The main advantage over jOOQ's plugin is the way `ForcedTypes` can be defined:

```kotlin
ModelDefinition {
    tables {
        table("customer") {
            field("id", CustomerId::class) // customer.id will be converted to CustomerId
            field("string", CustomerName::class)
            field("registration", CustomerRegistrationTime::class)
            field("wallet_amount", CustomerWalletAmount::class)

            // Has CustomerRegistrationStatus in java/kotlin, String type in the database 
            field("registration_status") { enum(CustomerRegistrationStatus::class, databaseType = "String") }
            
            // Custom field conversion
            field("address") { custom(converter = CustomerAddressConverter::class) }
        }
    }
}
```

Thanks to Kotlin's type safety, it will verify that the classes you use exist and that custom converters implement the necessary interfaces.

The plugin also provides default converter implementations for types like `java.time.Instant` or value objects (POJOs with a single field), popularly used in Domain-Driven Design.

It also provides a simplified interface to define custom converters, using type reification to infer the `fromType` and `toType` fields required in jOOQ's [`Converter`](http://www.jooq.org/javadoc/3.11.10/org/jooq/Converter.html) so you don't need to add them.

## Gradle

The Gradle plugin offers the same features. Jdbc and generator are configured with jOOQ's own configuration types.

The plugin is published to Maven Central, so add it to the plugin repositories in `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
```

Then apply and configure it in `build.gradle.kts`:

```kotlin
plugins {
    id("io.github.osguima3.jooqdsl") version "<jooqdsl.version>"
}

dependencies {
    implementation("io.github.osguima3.jooqdsl:jooqdsl-model:<jooqdsl.version>")
    implementation("org.jooq:jooq:<jooq.version>")
    implementation("org.postgresql:postgresql:<postgresql.version>")

    // Only visible to the generator, e.g. the database container provider
    jooqdsl("org.testcontainers:testcontainers-postgresql:<testcontainers.version>")
}

jooqDsl {
    jdbc {
        driver = "org.postgresql.Driver"
        user = "my_user"
        password = "my_password"
    }
    generator {
        generate.isRoutines = false
        generate.isPojos = false
        generate.isFluentSetters = true
        generate.isJavaTimeTypes = true

        database.name = "org.jooq.meta.postgres.PostgresDatabase"
        database.inputSchema = "public"
        database.includes = "public.*"
        database.recordVersionFields = "version"

        target.packageName = "org.example.project.model"
    }

    // Defaults to src/main/resources/db/definition/model_definition.kts
    definitionFile = "src/main/resources/db/definition/model_definition.kts"

    // Sources the definition depends on that live in this project. They are compiled before generating
    additionalSources = listOf("src/main/kotlin/org/example/project/converter")

    container {
        provider = "org.testcontainers.containers.PostgreSQLContainerProvider"
        version = "16.11"
        migrationPath = "src/main/resources/db/migration"
    }
}
```

`generateJooqDsl` writes to `build/generated-sources/jooq` (configurable with `outputDirectory`), which is added to the `main` source set, so compiling the project runs it. Set `skip = true` to disable it. The generator runs in its own JVM, with the project's `runtimeClasspath` plus the `jooqdsl` configuration.

## Using jOOQ with test containers

This plugin also integrates with [Test containers](https://www.testcontainers.org/), which starts a small docker container with the needed database implementation, which can run [migration scripts](https://flywaydb.org/documentation/migrations) before executing jOOQ's generator.

This is a sample setup for postgres in Maven (see [Gradle](#gradle) for the equivalent `container` block):

```xml
<plugin>
  <!-- ... -->
  <dependencies>
    <dependency>
      <groupId>org.testcontainers</groupId>
      <artifactId>testcontainers-postgresql</artifactId>
      <version>2.0.3</version>
    </dependency>
  </dependencies>
  <configuration>
    <container>
      <provider>org.testcontainers.containers.PostgreSQLContainerProvider</provider>
      <version>16.11</version>
      <migrationPath>src/main/resources/db/migration</migrationPath>
    </container>
    <!-- ... -->
  </configuration>
</plugin>
```

## License

This project is licensed under the [Apache License](https://www.apache.org/licenses/LICENSE-2.0)
