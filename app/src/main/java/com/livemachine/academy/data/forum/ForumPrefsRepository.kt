package com.livemachine.academy.data.forum

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class ForumPrefs(val pseudo: String = "", val rulesAccepted: Boolean = false)

/** Pseudo public et acceptation de la charte, stockés sur l'appareil seulement. */
class ForumPrefsRepository(private val dataStore: DataStore<Preferences>) {
    val prefs: Flow<ForumPrefs> = dataStore.data.map { ForumPrefs(it[PSEUDO].orEmpty(), it[RULES] ?: false) }

    suspend fun setPseudo(pseudo: String) = dataStore.edit { it[PSEUDO] = pseudo.trim() }
    suspend fun acceptRules() = dataStore.edit { it[RULES] = true }
    suspend fun clear() = dataStore.edit { it.remove(PSEUDO); it.remove(RULES) }

    private companion object {
        val PSEUDO = stringPreferencesKey("forum_pseudo")
        val RULES = booleanPreferencesKey("forum_rules_accepted")
    }
}
