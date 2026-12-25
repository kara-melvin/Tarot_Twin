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

/** Checks the text files in content/ and bundles them with the app. */
val compileContent = tasks.register<JavaExec>("compileContent") {
    val authored = rootDir.resolve("content")
    val compiled = layout.buildDirectory.dir("compiled-content")
    inputs.dir(authored)
    outputs.dir(compiled)
    // Only the classes: the main output also holds this task's own result.
    classpath(sourceSets.main.get().output.classesDirs, configurations.runtimeClasspath)
    mainClass = "tarottwin.core.ContentKt"
    args(authored, compiled.get().asFile)
    doFirst { compiled.get().asFile.deleteRecursively() }
}

sourceSets.main {
    resources.srcDir(compileContent)
}
