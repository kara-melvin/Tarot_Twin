plugins {
    kotlin("jvm")
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
    testImplementation(kotlin("test-junit"))
}

/** Runs the Core's own compiler of what is in content/, with its result in [compiled]. */
fun JavaExec.compilesContent(compiled: Provider<Directory>, vararg more: String) {
    val authored = rootDir.resolve("content")
    inputs.dir(authored)
    outputs.dir(compiled)
    // Only the classes: the main output also holds the compiled content.
    classpath(sourceSets.main.get().output.classesDirs, configurations.runtimeClasspath)
    mainClass = "tarottwin.core.ContentKt"
    args(authored, compiled.get().asFile, *more)
    // It makes thumbnails, for which Java would otherwise look for a screen.
    systemProperty("java.awt.headless", "true")
    doFirst { compiled.get().asFile.deleteRecursively() }
}

/** Checks the text files and artwork in content/ and bundles them with the app. */
val compileContent = tasks.register<JavaExec>("compileContent") {
    compilesContent(layout.buildDirectory.dir("compiled-content"))
}

/** Every task that packages the app for other people depends on this one. */
tasks.register<JavaExec>("checkRelease") {
    description = "Fails unless all 78 Cards are written, valid and have their artwork."
    group = "verification"
    compilesContent(layout.buildDirectory.dir("release-content"), "release")
}

sourceSets.main {
    resources.srcDir(compileContent)
}
