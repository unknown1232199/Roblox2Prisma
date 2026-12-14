package com.unknown.roblox2prisma

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.io.File

data class ReleaseAsset(
    val name: String,
    val browser_download_url: String
)

data class GitHubRelease(
    val tag_name: String,
    val name: String?,
    val body: String?,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<ReleaseAsset> = emptyList()
)

data class AppUpdate(
    val version: String,
    val notes: String,
    val apkUrl: String
)

private interface GitHubReleaseApi {
    @GET("repos/unknown1232199/Roblox2Prisma/releases/latest")
    suspend fun latestRelease(): GitHubRelease
}

object AppUpdateManager {
    private const val PREFS = "roblox2prisma_updates"
    private const val KEY_PENDING_DOWNLOAD = "pending_download"
    private const val KEY_PENDING_FILE = "pending_file"
    private const val KEY_LAST_CHECK = "last_check"
    private const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

    private val releaseApi: GitHubReleaseApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GitHubReleaseApi::class.java)
    }

    suspend fun findUpdate(context: Context): AppUpdate? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_LAST_CHECK, 0L) < CHECK_INTERVAL_MS) return@withContext null
        try {
            val release = releaseApi.latestRelease()
            prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
            if (release.draft || release.prerelease || compareVersions(release.tag_name, BuildConfig.VERSION_NAME) <= 0) {
                return@withContext null
            }
            val apk = release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) &&
                    !it.name.contains("debug", ignoreCase = true)
            } ?: return@withContext null
            AppUpdate(
                version = release.name?.takeIf { it.isNotBlank() } ?: release.tag_name,
                notes = release.body?.takeIf { it.isNotBlank() } ?: "Mejoras y correcciones.",
                apkUrl = apk.browser_download_url
            )
        } catch (_: Exception) {
            null
        }
    }

    fun download(context: Context, update: AppUpdate) {
        try {
            val fileName = "Roblox2Prisma-${update.version.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk"
            val request = DownloadManager.Request(Uri.parse(update.apkUrl))
                .setTitle("Roblox2Prisma ${update.version}")
                .setDescription("Descargando actualización…")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = manager.enqueue(request)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_PENDING_DOWNLOAD, id)
                .putString(KEY_PENDING_FILE, fileName)
                .apply()
            Toast.makeText(context, "Descarga iniciada. Android te pedirá confirmar la instalación.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(context, "No se pudo iniciar la descarga: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun onDownloadCompleted(context: Context, downloadId: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_PENDING_DOWNLOAD, -1L) != downloadId) return
        val fileName = prefs.getString(KEY_PENDING_FILE, null) ?: return
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadStatus = manager.query(DownloadManager.Query().setFilterById(downloadId)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else -1
        }
        if (downloadStatus != DownloadManager.STATUS_SUCCESSFUL) {
            Toast.makeText(context, "No se pudo completar la descarga de la actualización.", Toast.LENGTH_LONG).show()
            prefs.edit().remove(KEY_PENDING_DOWNLOAD).remove(KEY_PENDING_FILE).apply()
            return
        }
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
        if (!file.exists() || file.length() < 1024L) {
            Toast.makeText(context, "El APK descargado está incompleto.", Toast.LENGTH_LONG).show()
            prefs.edit().remove(KEY_PENDING_DOWNLOAD).remove(KEY_PENDING_FILE).apply()
            return
        }
        prefs.edit().remove(KEY_PENDING_DOWNLOAD).apply()
        installOrRequestPermission(context, file)
    }

    fun installPendingIfAllowed(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fileName = prefs.getString(KEY_PENDING_FILE, null) ?: return
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
        if (file.exists() && context.packageManager.canRequestPackageInstalls()) {
            prefs.edit().remove(KEY_PENDING_FILE).apply()
            openInstaller(context, file)
        }
    }

    private fun installOrRequestPermission(context: Context, file: File) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_PENDING_FILE, file.name).apply()
            Toast.makeText(context, "Permití instalar actualizaciones para Roblox2Prisma y volvé a la app.", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        openInstaller(context, file)
    }

    private fun openInstaller(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (error: Exception) {
            Toast.makeText(context, "No se pudo abrir el instalador: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun compareVersions(remote: String, local: String): Int {
        fun parts(value: String) = value.trim().removePrefix("v").split(".")
            .map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val left = parts(remote)
        val right = parts(local)
        for (index in 0 until maxOf(left.size, right.size)) {
            val a = left.getOrElse(index) { 0 }
            val b = right.getOrElse(index) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }
}

class UpdateDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (downloadId >= 0L) AppUpdateManager.onDownloadCompleted(context, downloadId)
    }
}

@Composable
fun AppUpdatePrompt() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var downloading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        update = AppUpdateManager.findUpdate(context)
    }

    update?.let { available ->
        AlertDialog(
            onDismissRequest = { if (!downloading) update = null },
            title = { Text("Actualización disponible") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Roblox2Prisma ${available.version} está disponible.")
                    if (available.notes.isNotBlank()) {
                        Text(available.notes.take(900))
                    }
                    if (downloading) Text("Preparando la descarga…")
                }
            },
            confirmButton = {
                Button(
                    enabled = !downloading,
                    onClick = {
                        downloading = true
                        scope.launch {
                            AppUpdateManager.download(context, available)
                            downloading = false
                            update = null
                        }
                    }
                ) { Text(if (downloading) "Preparando…" else "Actualizar ahora") }
            },
            dismissButton = {
                TextButton(onClick = { update = null }, enabled = !downloading) {
                    Text("Más tarde")
                }
            }
        )
    }
}
