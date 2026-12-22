pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        google()
    }
}

plugins {
    id("com.android.library") version "8.6.1" apply false
    id("io.deepmedia.tools.deployer") version "0.18.0" apply false
    // Code formatter. Version is declared here, applied per-subproject in build.gradle.kts
    id("com.diffplug.spotless") version "8.10.3" apply false
}

rootProject.name = "Marrow"

include(":core")
include(":tools:simulator")
