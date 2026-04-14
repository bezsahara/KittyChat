pluginManagement {
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.bezsahara.jsonlan") {
                useModule("org.bezsahara:JsonLan:${requested.version}")
            }
        }
    }
    repositories {
        maven(url = file("gradle/plugin-repo"))
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "KittyChat"
