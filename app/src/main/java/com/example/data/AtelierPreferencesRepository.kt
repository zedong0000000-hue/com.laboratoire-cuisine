package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atelierDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "atelier_cuisine_prefs"
)

class AtelierPreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITE_WORKSHOPS = stringSetPreferencesKey("favorite_workshops")
        val COMPLETED_WORKSHOPS = stringSetPreferencesKey("completed_workshops")
        val CHECKED_INGREDIENTS = stringSetPreferencesKey("checked_ingredients")
        val CHECKED_EQUIPMENT = stringSetPreferencesKey("checked_equipment")
    }

    val favoriteWorkshopIds: Flow<Set<String>> =
        context.atelierDataStore.data.map { prefs -> prefs[Keys.FAVORITE_WORKSHOPS] ?: emptySet() }

    val completedWorkshopIds: Flow<Set<String>> =
        context.atelierDataStore.data.map { prefs -> prefs[Keys.COMPLETED_WORKSHOPS] ?: emptySet() }

    val checkedIngredients: Flow<Set<String>> =
        context.atelierDataStore.data.map { prefs -> prefs[Keys.CHECKED_INGREDIENTS] ?: emptySet() }

    val checkedEquipment: Flow<Set<String>> =
        context.atelierDataStore.data.map { prefs -> prefs[Keys.CHECKED_EQUIPMENT] ?: emptySet() }

    suspend fun toggleFavorite(workshopId: String) {
        context.atelierDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_WORKSHOPS] ?: emptySet()
            prefs[Keys.FAVORITE_WORKSHOPS] = if (workshopId in current) {
                current - workshopId
            } else {
                current + workshopId
            }
        }
    }

    suspend fun markWorkshopCompleted(workshopId: String) {
        context.atelierDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_WORKSHOPS] ?: emptySet()
            prefs[Keys.COMPLETED_WORKSHOPS] = current + workshopId
        }
    }

    suspend fun toggleIngredientCheck(workshopId: String, ingredientId: String) {
        val token = "$workshopId:$ingredientId"
        context.atelierDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_INGREDIENTS] ?: emptySet()
            prefs[Keys.CHECKED_INGREDIENTS] = if (token in current) current - token else current + token
        }
    }

    suspend fun toggleEquipmentCheck(workshopId: String, index: Int) {
        val token = "$workshopId:$index"
        context.atelierDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_EQUIPMENT] ?: emptySet()
            prefs[Keys.CHECKED_EQUIPMENT] = if (token in current) current - token else current + token
        }
    }

    suspend fun clearWorkshopChecks(workshopId: String) {
        val prefix = "$workshopId:"
        context.atelierDataStore.edit { prefs ->
            val ing = prefs[Keys.CHECKED_INGREDIENTS] ?: emptySet()
            val eq = prefs[Keys.CHECKED_EQUIPMENT] ?: emptySet()
            prefs[Keys.CHECKED_INGREDIENTS] = ing.filterNot { it.startsWith(prefix) }.toSet()
            prefs[Keys.CHECKED_EQUIPMENT] = eq.filterNot { it.startsWith(prefix) }.toSet()
        }
    }
}
