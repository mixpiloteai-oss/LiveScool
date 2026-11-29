package com.livemachine.academy.domain.account

/** Règles des comptes côté app (le serveur revalide tout). */
object AccountRules {
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 128
    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")

    fun emailError(email: String): String? =
        if (email.trim().length > 254 || !EMAIL.matches(email.trim())) "Adresse e-mail invalide." else null

    fun passwordError(password: String): String? = when {
        password.length < PASSWORD_MIN || password.length > PASSWORD_MAX -> "Mot de passe de $PASSWORD_MIN à $PASSWORD_MAX caractères."
        password.none { it.isLetter() } || password.none { it.isDigit() } -> "Au moins une lettre et un chiffre."
        else -> null
    }

    fun codeError(code: String): String? = if (Regex("^\\d{6}$").matches(code.trim())) null else "Le code reçu par e-mail a 6 chiffres."
}
