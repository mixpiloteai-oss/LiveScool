package androidx.datastore.preferences.core

import androidx.datastore.core.DataStore

/** Sous-ensemble de l'API Preferences de DataStore (clés typées, lecture, édition). */
abstract class Preferences internal constructor() {
    class Key<T> internal constructor(val name: String) {
        override fun equals(other: Any?) = other is Key<*> && other.name == name
        override fun hashCode() = name.hashCode()
        override fun toString() = name
    }

    abstract operator fun <T> get(key: Key<T>): T?
    abstract operator fun <T> contains(key: Key<T>): Boolean
    abstract fun asMap(): Map<Key<*>, Any>
    fun toMutablePreferences(): MutablePreferences = MutablePreferences(asMap().toMutableMap())
    fun toPreferences(): Preferences = MutablePreferences(asMap().toMutableMap())
}

class MutablePreferences internal constructor(
    internal val values: MutableMap<Key<*>, Any> = mutableMapOf(),
) : Preferences() {
    @Suppress("UNCHECKED_CAST")
    override fun <T> get(key: Key<T>): T? = values[key] as T?
    override fun <T> contains(key: Key<T>) = values.containsKey(key)
    override fun asMap(): Map<Key<*>, Any> = values.toMap()

    operator fun <T> set(key: Key<T>, value: T) {
        if (value == null) values.remove(key) else values[key] = if (value is Set<*>) value.toSet() as Any else value as Any
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> remove(key: Key<T>): T = values.remove(key) as T

    fun clear() = values.clear()

    override fun equals(other: Any?) = other is MutablePreferences && other.values == values
    override fun hashCode() = values.hashCode()
}

fun emptyPreferences(): Preferences = MutablePreferences()
fun mutablePreferencesOf(): MutablePreferences = MutablePreferences()

fun stringPreferencesKey(name: String): Preferences.Key<String> = Preferences.Key(name)
fun booleanPreferencesKey(name: String): Preferences.Key<Boolean> = Preferences.Key(name)
fun intPreferencesKey(name: String): Preferences.Key<Int> = Preferences.Key(name)
fun longPreferencesKey(name: String): Preferences.Key<Long> = Preferences.Key(name)
fun stringSetPreferencesKey(name: String): Preferences.Key<Set<String>> = Preferences.Key(name)

suspend fun DataStore<Preferences>.edit(transform: suspend (MutablePreferences) -> Unit): Preferences =
    updateData { it.toMutablePreferences().apply { transform(this) } }
