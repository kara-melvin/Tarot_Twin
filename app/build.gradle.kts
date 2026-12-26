plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    jvmToolchain(25)
}

val e2e = sourceSets.create("e2e") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[e2e.implementationConfigurationName].extendsFrom(configurations.testImplementation.get())
configurations[e2e.runtimeOnlyConfigurationName].extendsFrom(configurations.runtimeOnly.get())

dependencies {
    implementation(project(":core"))
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    testImplementation(kotlin("test-junit"))
}

// Skia, which draws the app, is not written in Java. Without this, Java prints a warning about it.
val allowNativeCode = "--enable-native-access=ALL-UNNAMED"

compose.desktop.application {
    mainClass = "tarottwin.shell.MainKt"
    jvmArgs += allowNativeCode
}

// The app for other people, as a folder or an installer, is not built while a Card has no artwork.
tasks.matching { it.name.startsWith("package") || it.name.matches(Regex("create.*Distributable.*")) }.configureEach {
    dependsOn(":core:checkRelease")
}

tasks.register<Test>("e2e") {
    description = "Opens the real app and uses it with real mouse clicks and key presses. Needs a screen."
    group = "verification"
    testClassesDirs = e2e.output.classesDirs
    classpath = e2e.runtimeClasspath
    jvmArgs(allowNativeCode)
    doFirst {
        // Read when the tests run and not before: Gradle would reuse the first screen's name and password for ever.
        setEnvironment(System.getenv())
        // Under Wayland, Java asks the person's permission before it moves the mouse. A virtual screen is never Wayland.
        environment.remove("WAYLAND_DISPLAY")
    }
    // What is on the screen is not an input Gradle can see.
    outputs.upToDateWhen { false }
}
