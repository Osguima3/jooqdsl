plugins {
    kotlin("jvm") version "2.5.0" apply false
}

allprojects {
    group = "io.github.osguima3.jooqdsl.it"
    version = "1.0.0"

    repositories {
        mavenLocal {
            content { includeGroup("io.github.osguima3.jooqdsl") }
        }
        mavenCentral()
    }
}
