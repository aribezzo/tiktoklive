package com.livecatcher.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.dataStore by preferencesDataStore(name = "livecatcher_prefs")

/**
 * Gestisce la persistenza della lista creator monitorati.
 * La libreria delle registrazioni invece viene letta direttamente dal filesystem
 * (cartella dedicata dell'app), così è sempre in sync con quello che c'è davvero sul disco.
 */
class AppRepository(private val context: Context) {

    private val creatorsKey = stringSetPreferencesKey("monitored_creators")

    val creatorsFlow: Flow<List<Creator>> = context.dataStore.data.map { prefs ->
        val raw = prefs[creatorsKey] ?: emptySet()
        raw.map { entry ->
            // formato salvato: "username|PLATFORM"
            val parts = entry.split("|")
            val username = parts.getOrElse(0) { entry }
            val platform = parts.getOrNull(1)?.let {
                runCatching { Platform.valueOf(it) }.getOrDefault(Platform.BOTH)
            } ?: Platform.BOTH
            Creator(username, platform)
        }.sortedBy { it.username.lowercase() }
    }

    suspend fun addCreator(creator: Creator) {
        context.dataStore.edit { prefs ->
            val current = prefs[creatorsKey] ?: emptySet()
            val entry = "${creator.username}|${creator.platform.name}"
            // rimuove eventuale voce precedente con lo stesso username
            val filtered = current.filterNot { it.startsWith("${creator.username}|") }.toSet()
            prefs[creatorsKey] = filtered + entry
        }
    }

    suspend fun removeCreator(username: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[creatorsKey] ?: emptySet()
            prefs[creatorsKey] = current.filterNot { it.startsWith("$username|") }.toSet()
        }
    }

    /** Cartella dove vengono salvate tutte le registrazioni. */
    fun recordingsDir(): File {
        val dir = File(context.getExternalFilesDir(null), "recordings")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun listRecordings(): List<SavedRecording> {
        val dir = recordingsDir()
        val files = dir.listFiles { f -> f.extension.equals("mp4", ignoreCase = true) } ?: emptyArray()
        return files.map { f ->
            // nome file atteso: username_timestamp.mp4
            val nameParts = f.nameWithoutExtension.split("_")
            val username = nameParts.getOrElse(0) { "sconosciuto" }
            val timestamp = nameParts.getOrNull(1)?.toLongOrNull() ?: f.lastModified()
            SavedRecording(
                filePath = f.absolutePath,
                creatorUsername = username,
                timestampMillis = timestamp
            )
        }.sortedByDescending { it.timestampMillis }
    }

    fun deleteRecording(filePath: String): Boolean {
        return File(filePath).delete()
    }
}
