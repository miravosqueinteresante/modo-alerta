package com.modoalerta.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

interface SelectedLocationStore {
    val selectedId: Flow<String?>
    suspend fun set(id: String)
}

private val Context.modoAlertaDataStore by preferencesDataStore(name = "modo_alerta_prefs")

class DataStoreSelectedLocationStore(private val context: Context) : SelectedLocationStore {
    private val key = stringPreferencesKey("selected_location_id")

    override val selectedId: Flow<String?> = context.modoAlertaDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences[key] }

    override suspend fun set(id: String) {
        context.modoAlertaDataStore.edit { preferences ->
            preferences[key] = id
        }
    }
}
