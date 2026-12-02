// ./gradlew -p tools/course-export run  →  plugin/generated/course.json (cours Ableton Live 11 et 12 de l'appli).
plugins {
    kotlin("jvm") version "2.1.20"
    application
}

val appVersion: String = Regex("versionName = \"([0-9.]+)\"")
    .find(file("../../app/build.gradle.kts").readText())!!.groupValues[1]

kotlin {
    jvmToolchain(17)
    sourceSets.main {
        // Contenu des cours de l'appli : Kotlin pur, identique à celui des applis Android et PC.
        kotlin.srcDir("../../app/src/main/java")
        kotlin.include(
            "com/livemachine/academy/export/**",
            "com/livemachine/academy/data/model/**",
            "com/livemachine/academy/data/content/**",
            "com/livemachine/academy/domain/ProgressRules.kt",
        )
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
}

application {
    mainClass.set("com.livemachine.academy.export.ExportCourse")
}

tasks.named<JavaExec>("run") {
    args(file("../../plugin/generated/course.json").absolutePath)
    systemProperty("lma.version", appVersion)
}
