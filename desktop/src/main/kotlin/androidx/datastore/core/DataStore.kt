package androidx.datastore.core

import kotlinx.coroutines.flow.Flow

/**
 * Version bureau minimale de l'API DataStore utilisée par les sources partagées avec l'app Android
 * (mêmes noms de paquets : le code partagé compile sans modification). Implémentation : DesktopFileStore.
 */
interface DataStore<T> {
    val data: Flow<T>
    suspend fun updateData(transform: suspend (t: T) -> T): T
}
