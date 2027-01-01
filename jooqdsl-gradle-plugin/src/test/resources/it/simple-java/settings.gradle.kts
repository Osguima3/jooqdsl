pluginManagement {
    repositories {
        mavenLocal {
            content { includeGroup("io.github.osguima3.jooqdsl") }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "simple-java"
