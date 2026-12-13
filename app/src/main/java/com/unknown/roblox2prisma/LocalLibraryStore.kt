package com.unknown.roblox2prisma

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

data class LibraryEntry(
    val id: String,
    val kind: String,
    val title: String,
    val subtitle: String,
    val detail: String,
    val status: String,
    val location: String,
    val assetCount: Int = 0
)

object LocalLibraryStore {
    private const val PREFS = "roblox2prisma_library"
    private const val KEY_ENTRIES = "entries"
    private val gson = Gson()

    fun load(context: Context): List<LibraryEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, "[]") ?: "[]"
        return try {
            val type = object : TypeToken<List<LibraryEntry>>() {}.type
            gson.fromJson<List<LibraryEntry>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveAvatar(context: Context, user: RobloxUser, avatar: AvatarMetadata) {
        upsert(context, LibraryEntry(
            id = "avatar-${user.id}",
            kind = "avatar",
            title = user.label,
            subtitle = "@${user.name} · Roblox ID ${user.id}",
            detail = avatar.rigType,
            status = "Metadatos guardados · sin malla 3D",
            location = user.id.toString(),
            assetCount = avatar.assets.size
        ))
    }

    fun saveFile(context: Context, name: String, uri: String, extension: String) {
        upsert(context, LibraryEntry(
            id = "file-${UUID.randomUUID()}",
            kind = "file",
            title = name,
            subtitle = "Archivo local · .${extension.uppercase()}",
            detail = extension,
            status = "Registrado · pendiente de análisis 3D",
            location = uri
        ))
    }

    fun delete(context: Context, id: String) {
        persist(context, load(context).filterNot { it.id == id })
    }

    fun clear(context: Context) = persist(context, emptyList())

    fun displayName(context: Context, uri: Uri): String {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "modelo_3d"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index) ?: name
            }
        }
        return name
    }

    private fun upsert(context: Context, entry: LibraryEntry) {
        persist(context, listOf(entry) + load(context).filterNot { it.id == entry.id })
    }

    private fun persist(context: Context, entries: List<LibraryEntry>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES, gson.toJson(entries))
            .apply()
    }
}
