// Export des cours (Kotlin pur, sans Android ni Compose) pour le plugin VST3.
pluginManagement { repositories { mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { mavenCentral() } }
rootProject.name = "LmaCourseExport"
