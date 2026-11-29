// Build autonome de l'application de bureau (Windows, macOS, Linux) : indépendant du module Android,
// il réutilise les sources Kotlin pures de app/ (contenu des cours, règles, clients réseau).
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "LiveMachineAcademyDesktop"
