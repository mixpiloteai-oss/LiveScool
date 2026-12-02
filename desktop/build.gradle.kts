import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.1.20"
    kotlin("plugin.serialization") version "2.1.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20"
    id("org.jetbrains.compose") version "1.8.0"
}

/** Même numéro que l'app Android (app/build.gradle.kts). */
val appVersion: String = Regex("versionName = \"([0-9.]+)\"")
    .find(file("../app/build.gradle.kts").readText())!!.groupValues[1]
version = appVersion

/** Adresse publique du backend (aucun secret) : propriété lmaAssistantUrl ou variable LMA_ASSISTANT_URL. */
val assistantUrl: String = (findProperty("lmaAssistantUrl") as String?) ?: System.getenv("LMA_ASSISTANT_URL") ?: ""

val generateConfig by tasks.registering {
    val out = layout.buildDirectory.dir("generated/config")
    inputs.property("url", assistantUrl)
    inputs.property("version", appVersion)
    outputs.dir(out)
    doLast {
        val f = out.get().file("com/livemachine/academy/desktop/DesktopConfig.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(
            """
            package com.livemachine.academy.desktop

            object DesktopConfig {
                const val ASSISTANT_URL = "${assistantUrl.replace("\"", "")}"
                const val VERSION = "$appVersion"
            }
            """.trimIndent(),
        )
    }
}

kotlin {
    jvmToolchain(17)
    sourceSets.main {
        kotlin.srcDir(generateConfig)
        // Sources partagées avec l'app Android : uniquement du Kotlin pur (aucune API Android).
        kotlin.srcDir("../app/src/main/java")
        kotlin.srcDir("src/main/kotlin")
        kotlin.include(
            "com/livemachine/academy/desktop/**",
            "androidx/datastore/**",
            "com/livemachine/academy/data/model/**",
            "com/livemachine/academy/data/content/**",
            "com/livemachine/academy/domain/ProgressRules.kt",
            "com/livemachine/academy/domain/result/**",
            "com/livemachine/academy/domain/account/**",
            "com/livemachine/academy/domain/forum/**",
            "com/livemachine/academy/domain/sync/**",
            "com/livemachine/academy/domain/assistant/**",
            "com/livemachine/academy/data/assistant/**",
            "com/livemachine/academy/data/net/**",
            "com/livemachine/academy/data/account/**",
            "com/livemachine/academy/data/sync/**",
            "com/livemachine/academy/data/forum/**",
            "com/livemachine/academy/data/admin/**",
            "com/livemachine/academy/data/repository/CourseRepository.kt",
            "com/livemachine/academy/data/repository/ProgressRepository.kt",
            "com/livemachine/academy/data/repository/SettingsRepository.kt",
            "com/livemachine/academy/data/commerce/InstallIdRepository.kt",
            "com/livemachine/academy/data/services/**",
            "com/livemachine/academy/data/audio/AudioAnalysisModels.kt",
            "com/livemachine/academy/data/audio/AudioClip.kt",
            "com/livemachine/academy/data/audio/WavCodec.kt",
            "com/livemachine/academy/data/audio/HttpAudioAnalysisClient.kt",
            "com/livemachine/academy/domain/audio/**",
            "com/livemachine/academy/data/lives/**",
            "com/livemachine/academy/ui/theme/**",
            "com/livemachine/academy/ui/components/Components.kt",
            "com/livemachine/academy/ui/components/MachineArt.kt",
        )
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    testImplementation(kotlin("test"))
    @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
    testImplementation(compose.uiTest)
    testImplementation("junit:junit:4.13.2")
}

compose.desktop {
    application {
        mainClass = "com.livemachine.academy.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            // Modules Java embarqués en plus de ceux détectés : HTTPS vers le serveur (courbes elliptiques),
            // dates et nombres en français (jdk.localedata), Unsafe utilisé par certaines bibliothèques.
            modules("java.instrument", "jdk.crypto.ec", "jdk.localedata", "jdk.unsupported", "java.net.http", "java.naming")
            packageName = "Live Machine Academy"
            packageVersion = appVersion
            description = "Apprendre ta vraie machine de musique, leçon par leçon."
            vendor = "Live Machine Academy"
            copyright = "© 2026 Live Machine Academy"
            windows {
                menuGroup = "Live Machine Academy"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                // Identifiant fixe : les mises à jour remplacent la version installée.
                upgradeUuid = "6b5f2a3e-6c0e-4f7e-9d0b-2f1c9a7e4d21"
                iconFile.set(project.file("icons/icon.ico"))
            }
            macOS {
                bundleID = "com.livemachine.academy.desktop"
                // Le micro sert uniquement à l'analyse audio, après un clic sur « Enregistrer ».
                infoPlist {
                    extraKeysRawXml = """
                        <key>NSMicrophoneUsageDescription</key>
                        <string>Le micro sert uniquement à enregistrer un extrait pour l'analyse audio, quand tu cliques sur « Enregistrer ».</string>
                    """.trimIndent()
                }
                iconFile.set(project.file("icons/icon.icns"))
            }
            linux {
                iconFile.set(project.file("icons/icon.png"))
            }
        }
    }
}

// Détail de chaque test d'interface dans le journal de CI (réussi / échoué / ignoré).
tasks.withType<Test> {
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

