plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "1.13.0"
}

dependencies {
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
}

compose.desktop.application {
    mainClass = (findProperty("main") as String?) ?: "MainKt"
    // For example: ./gradlew run -Pcards-only -Pmotion=off
    if (hasProperty("cards-only")) jvmArgs += "-Dtarot.cards-only=yes"
    listOf("motion", "notes", "shots").forEach { name -> findProperty(name)?.let { jvmArgs += "-Dtarot.$name=$it" } }
}
