package com.genspark.androidbuilder.core.storage

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userDataStore by preferencesDataStore(name = "user_prefs")

/**
 * Non-secret user preferences (last-selected template, last login name, ...).
 * Stored in DataStore which is coroutine-friendly and queue-backed.
 */
@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val LAST_TEMPLATE = stringPreferencesKey("last_template")

    val lastTemplate: Flow<String> = context.userDataStore.data.map { p: Preferences ->
        p[LAST_TEMPLATE] ?: "COMPOSE_NAVIGATION"
    }

    suspend fun setLastTemplate(value: String) {
        context.userDataStore.edit { it[LAST_TEMPLATE] = value }
    }

    suspend fun currentTemplate(): String = lastTemplate.first()
}
