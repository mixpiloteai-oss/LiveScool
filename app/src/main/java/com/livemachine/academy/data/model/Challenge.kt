package com.livemachine.academy.data.model

enum class MusicStyle(val label: String, private val keyword: String) {
    HARDTEK("Hardtek", "hardtek"),
    TRIBE("Tribe", "tribe"),
    ACIDCORE("Acidcore", "acidcore"),
    MENTALCORE("Mentalcore", "mental"),
    TRIBECORE("Tribecore", "tribecore"),
    TECHNO("Techno", "techno"),
    ACID_TECHNO("Acid techno", "acid techno"),
    INDUSTRIAL("Industriel", "industriel"),
    HOUSE("House", "house"),
    ELECTRO("Électro", "électro"),
    BREAKBEAT("Breakbeat", "break"),
    DRUM_AND_BASS("Drum & bass / jungle", "drum & bass"),
    HIPHOP_LOFI("Hip-hop / lo-fi", "hip-hop"),
    TRANCE("Trance", "trance"),
    AMBIENT("Ambient", "ambient"),
    EXPERIMENTAL("Expérimental", "expérimental"),
    FREE_PARTY("Free party", "free party"),
    ;

    /** Le texte (indication de style, nom de style) cite-t-il ce style ? */
    fun citedIn(text: String?): Boolean {
        val t = text?.lowercase() ?: return false
        return when (this) {
            // « tribe » ne doit pas compter « tribecore », ni « acid » « acid techno ».
            TRIBE -> Regex("tribe(?!core)").containsMatchIn(t)
            ACIDCORE -> t.contains("acidcore") || Regex("acid(?! techno)").containsMatchIn(t)
            TECHNO -> Regex("(?<!acid )techno").containsMatchIn(t)
            else -> t.contains(keyword)
        }
    }

    companion object {
        /** Style correspondant à un nom de style libre (« Free party (transitions) », « Hip-hop / lo-fi »…). */
        fun fromName(name: String): MusicStyle? {
            val n = name.lowercase()
            return entries.firstOrNull { n == it.label.lowercase() } ?: entries.firstOrNull { n.startsWith(it.keyword) }
        }
    }
}

/** Défi pratique, à réaliser sur la vraie machine, validé par l'utilisateur. */
data class StyleChallenge(
    val id: String,
    val style: MusicStyle,
    val title: String,
    /** Module qu'il faut avoir validé pour débloquer le défi. */
    val requiredModuleId: String,
    val goal: String,
    val steps: List<String>,
    val successCriteria: String,
    val manualRefs: List<ManualRef>,
)

/** Commande à repérer sur la photo de l'utilisateur. */
data class IdentifiableControl(
    val id: String,
    val name: String,
    val hint: String,
    val manualRef: ManualRef,
)

/** Types d'ateliers de création musicale. */
enum class WorkshopKind(val label: String) {
    PATTERN("Programmer un pattern"),
    VARIATION("Créer une variation"),
    AUTOMATION("Modifier une automation"),
    MACROS("Utiliser les macros"),
    TRANSITION("Préparer une transition"),
    LIVE_SEQUENCE("Construire une séquence live"),
}

/**
 * Atelier de création, réalisé sur la vraie machine : étapes cochables
 * (progression « id#index »), puis validation manuelle du résultat.
 */
data class CreativeWorkshop(
    val id: String,
    val kind: WorkshopKind,
    val title: String,
    /** Module qu'il faut avoir validé pour ouvrir l'atelier. */
    val requiredModuleId: String,
    val goal: String,
    val steps: List<String>,
    val successCriteria: String,
    val manualRefs: List<ManualRef>,
)
