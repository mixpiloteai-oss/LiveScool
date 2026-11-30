package com.livemachine.academy.desktop

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Fichier de réglages/progression sur le disque (JSON typé), écrit de façon atomique (fichier temporaire + renommage).
 * Format : { "clé": { "t": "s|b|i|l|ss", "v": … } }.
 */
class DesktopFileStore(private val file: File) : DataStore<Preferences> {
    private val mutex = Mutex()
    private val state = MutableStateFlow(load())
    override val data: StateFlow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = mutex.withLock {
        val next = transform(state.value)
        if (next != state.value) {
            withContext(Dispatchers.IO) { save(next) }
            state.value = next
        }
        next
    }

    private fun load(): Preferences {
        val prefs = mutablePreferencesOf()
        if (!file.exists()) return prefs
        runCatching {
            Json.parseToJsonElement(file.readText()).jsonObject.forEach { (name, el) ->
                val o = el.jsonObject
                val v = o["v"] ?: return@forEach
                when (o["t"]?.jsonPrimitive?.content) {
                    "s" -> prefs[stringPreferencesKey(name)] = v.jsonPrimitive.content
                    "b" -> prefs[booleanPreferencesKey(name)] = v.jsonPrimitive.boolean
                    "i" -> prefs[intPreferencesKey(name)] = v.jsonPrimitive.int
                    "l" -> prefs[longPreferencesKey(name)] = v.jsonPrimitive.long
                    "ss" -> prefs[stringSetPreferencesKey(name)] = v.jsonArray.map { it.jsonPrimitive.content }.toSet()
                }
            }
        }
        return prefs
    }

    private fun save(prefs: Preferences) {
        val json = buildJsonObject {
            prefs.asMap().forEach { (key, value) ->
                put(
                    key.name,
                    when (value) {
                        is String -> JsonObject(mapOf("t" to JsonPrimitive("s"), "v" to JsonPrimitive(value)))
                        is Boolean -> JsonObject(mapOf("t" to JsonPrimitive("b"), "v" to JsonPrimitive(value)))
                        is Int -> JsonObject(mapOf("t" to JsonPrimitive("i"), "v" to JsonPrimitive(value)))
                        is Long -> JsonObject(mapOf("t" to JsonPrimitive("l"), "v" to JsonPrimitive(value)))
                        is Set<*> -> JsonObject(mapOf("t" to JsonPrimitive("ss"), "v" to JsonArray(value.map { JsonPrimitive(it.toString()) })))
                        else -> return@forEach
                    },
                )
            }
        }
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.toString())
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

}

/** Dossier des données de l'application selon le système (Windows, macOS, Linux). */
object DesktopPaths {
    val dataDir: File by lazy {
        // Dossier imposé (tests et autotest) : propriété lma.dataDir ou variable LMA_DATA_DIR.
        (System.getProperty("lma.dataDir") ?: System.getenv("LMA_DATA_DIR"))?.takeIf { it.isNotBlank() }?.let { return@lazy File(it).apply { mkdirs() } }
        val home = System.getProperty("user.home")
        val os = System.getProperty("os.name").lowercase()
        val dir = when {
            os.contains("win") -> File(System.getenv("APPDATA") ?: "$home\\AppData\\Roaming", "LiveMachineAcademy")
            os.contains("mac") -> File(home, "Library/Application Support/LiveMachineAcademy")
            else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "LiveMachineAcademy")
        }
        dir.mkdirs()
        dir
    }

    fun store(name: String) = DesktopFileStore(File(dataDir, "$name.json"))
}
