package com.livemachine.academy.domain.forum

/**
 * Règles du forum côté app (mêmes limites que le serveur, qui revalide tout et filtre les propos interdits).
 */
object ForumRules {
    const val TITLE_MIN = 4
    const val TITLE_MAX = 100
    const val BODY_MIN = 2
    const val BODY_MAX = 2000
    const val PSEUDO_MIN = 2
    const val PSEUDO_MAX = 24

    private val PSEUDO = Regex("^[\\p{L}\\p{N}][\\p{L}\\p{N} _.'-]*$")
    private val LINK = Regex("(https?://|www\\.)", RegexOption.IGNORE_CASE)

    fun pseudoError(pseudo: String): String? {
        val p = pseudo.trim()
        return when {
            p.length < PSEUDO_MIN || p.length > PSEUDO_MAX -> "Pseudo de $PSEUDO_MIN à $PSEUDO_MAX caractères."
            !PSEUDO.matches(p) -> "Pseudo : lettres, chiffres, espace, _ . ' - seulement."
            else -> null
        }
    }

    fun titleError(title: String): String? {
        val t = title.trim()
        return if (t.length < TITLE_MIN || t.length > TITLE_MAX) "Titre de $TITLE_MIN à $TITLE_MAX caractères." else null
    }

    fun bodyError(body: String): String? {
        val b = body.trim()
        return when {
            b.length < BODY_MIN || b.length > BODY_MAX -> "Message de $BODY_MIN à $BODY_MAX caractères."
            LINK.containsMatchIn(b) -> "Les liens ne sont pas autorisés sur le forum."
            else -> null
        }
    }

    /** « à l'instant », « il y a 5 min », « il y a 3 h », « il y a 2 j », puis « il y a N sem. ». */
    fun ago(timestamp: Long, now: Long): String {
        val s = ((now - timestamp) / 1000).coerceAtLeast(0)
        return when {
            s < 60 -> "à l'instant"
            s < 3600 -> "il y a ${s / 60} min"
            s < 86_400 -> "il y a ${s / 3600} h"
            s < 7 * 86_400 -> "il y a ${s / 86_400} j"
            else -> "il y a ${s / (7 * 86_400)} sem."
        }
    }

    /** Charte affichée et acceptée avant la première publication. */
    val CHARTER = listOf(
        "Les messages sont publics : visibles par tous les utilisateurs de l'app, avec ton pseudo.",
        "Respect : pas d'insultes, de propos haineux, de harcèlement ni de contenu illégal.",
        "Pas de liens, d'adresse e-mail, de numéro de téléphone ni d'infos personnelles.",
        "Les fonctions des machines citées par d'autres membres ne sont pas vérifiées : le cours et le manuel font foi.",
        "Un message signalé par 3 personnes est masqué ; la modération peut supprimer tout message.",
        "Limites : 5 sujets et 40 réponses par jour et par appareil.",
    )
}
