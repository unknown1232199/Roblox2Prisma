package com.unknown.roblox2prisma

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Roblox2PrismaApp() }
    }

    override fun onResume() {
        super.onResume()
        AppUpdateManager.installPendingIfAllowed(this)
    }
}

private val AppBackground = Color(0xFF101116)
private val Panel = Color(0xFF1A1C25)
private val Accent = Color(0xFF9B83FF)
private val Muted = Color(0xFFB6B3C2)

@Composable
fun Roblox2PrismaApp() {
    var selectedTab by remember { mutableStateOf(0) }
    var refreshKey by remember { mutableStateOf(0) }
    var viewerEntry by remember { mutableStateOf<LibraryEntry?>(null) }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent,
        background = AppBackground,
        surface = Panel,
        onBackground = Color(0xFFF4F2FA),
        onSurface = Color(0xFFF4F2FA)
    )) {
        AppUpdatePrompt()
        Scaffold(
            containerColor = AppBackground,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf("Inicio", "Biblioteca", "Rig Lab", "Ajustes").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(listOf("⌂", "▦", "◇", "⚙")[index]) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            val currentModel = viewerEntry
            if (currentModel != null) {
                ModelViewerScreen(
                    entry = currentModel,
                    modifier = Modifier.padding(padding),
                    onBack = { viewerEntry = null }
                )
            } else {
                when (selectedTab) {
                    0 -> HomeScreen(Modifier.padding(padding), onSaved = { refreshKey++ })
                    1 -> LibraryScreen(Modifier.padding(padding), refreshKey,
                        onChanged = { refreshKey++ }, onOpenModel = { viewerEntry = it })
                    2 -> RigLabScreen(Modifier.padding(padding), refreshKey)
                    else -> SettingsScreen(Modifier.padding(padding), onCleared = { refreshKey++ })
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier, onSaved: () -> Unit) {
    val context = LocalContext.current
    var username by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Ingresá un username público de Roblox para consultar sus metadatos.") }
    var user by remember { mutableStateOf<RobloxUser?>(null) }
    var avatar by remember { mutableStateOf<AvatarMetadata?>(null) }
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("ROBLOX2PRISMA", color = Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("Tu espacio de conversión 3D", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Consultá avatares, guardá referencias y revisá los datos disponibles antes de convertir.", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Buscar avatar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.filterNot(Char::isWhitespace) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Username de Roblox") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                )
                Button(onClick = {
                    if (username.isBlank() || busy) return@Button
                    busy = true
                    user = null
                    avatar = null
                    message = "Consultando el backend…"
                    scope.launch {
                        try {
                            val api = ApiProvider.create()
                            val found = api.resolveUser(username.trim())
                            val details = api.getAvatar(found.id)
                            user = found
                            avatar = details
                            message = "Metadatos recibidos. Guardalos en la biblioteca para consultarlos sin conexión."
                        } catch (error: Exception) {
                            message = error.message ?: "No se pudo consultar el backend."
                        } finally {
                            busy = false
                        }
                    }
                }, enabled = !busy && username.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Buscar avatar")
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Estado de importación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                user?.let {
                    Text(it.label, style = MaterialTheme.typography.titleLarge)
                    Text("@${it.name} · ID ${it.id}", color = Muted)
                }
                avatar?.let {
                    Text("Tipo de avatar: ${it.rigType}")
                    Text("Recursos informados: ${it.assets.size}")
                    Button(onClick = {
                        val currentUser = user ?: return@Button
                        val currentAvatar = avatar ?: return@Button
                        LocalLibraryStore.saveAvatar(context, currentUser, currentAvatar)
                        message = "Avatar guardado en tu biblioteca local."
                        onSaved()
                    }, modifier = Modifier.fillMaxWidth()) { Text("Guardar en biblioteca") }
                }
                Text(message, color = Muted)
            }
        }
        Text("La consulta de Roblox necesita una API publicada. La biblioteca y las herramientas locales funcionan sin backend.",
            color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LibraryScreen(modifier: Modifier = Modifier, refreshKey: Int, onChanged: () -> Unit, onOpenModel: (LibraryEntry) -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(LocalLibraryStore.load(context)) }
    var importMessage by remember { mutableStateOf("Importá archivos GLB, glTF o FBX para registrarlos localmente.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            val name = LocalLibraryStore.displayName(context, uri)
            val extension = name.substringAfterLast('.', "").lowercase()
            if (extension in setOf("glb", "gltf", "fbx")) {
                LocalLibraryStore.saveFile(context, name, uri.toString(), extension)
                entries = LocalLibraryStore.load(context)
                importMessage = "$name agregado. El archivo está registrado; todavía no se analizó su geometría."
                onChanged()
            } else {
                importMessage = "Formato no admitido. Elegí un archivo GLB, glTF o FBX."
            }
        }
    }
    LaunchedEffect(refreshKey) { entries = LocalLibraryStore.load(context) }

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 20.dp)) {
        Text("Biblioteca", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Referencias de Roblox y archivos locales", color = Muted)
        Spacer(Modifier.size(12.dp))
        Button(onClick = { picker.launch(arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "application/vnd.autodesk.fbx")) },
            modifier = Modifier.fillMaxWidth()) { Text("Importar modelo 3D") }
        Text(importMessage, color = Muted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.size(8.dp))
        if (entries.isEmpty()) {
            Text("Todavía no hay elementos guardados.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries, key = { it.id }) { entry ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(entry.subtitle, color = Muted)
                            Text(entry.status, color = Accent, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (entry.kind == "file" && entry.detail.lowercase() in setOf("glb", "gltf")) {
                                    TextButton(onClick = { onOpenModel(entry) }) { Text("Ver en 3D") }
                                } else if (entry.kind == "file") {
                                    TextButton(onClick = {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(Uri.parse(entry.location), "*/*")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            importMessage = "No hay una aplicación compatible para abrir este archivo."
                                        }
                                    }) { Text("Abrir con otra app") }
                                }
                                TextButton(onClick = {
                                    LocalLibraryStore.delete(context, entry.id)
                                    entries = LocalLibraryStore.load(context)
                                    onChanged()
                                }) { Text("Eliminar") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RigLabScreen(modifier: Modifier = Modifier, refreshKey: Int) {
    val context = LocalContext.current
    val entries = remember(refreshKey) { LocalLibraryStore.load(context).filter { it.kind == "avatar" } }
    val selected = entries.firstOrNull()
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Rig Testing Lab", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Diagnóstico basado únicamente en los metadatos guardados. No modifica ni inventa huesos.", color = Muted)
        if (selected == null) {
            Text("Guardá primero un avatar desde Inicio para ejecutar las comprobaciones disponibles.", color = Muted)
        } else {
            Text("Avatar: ${selected.title}", style = MaterialTheme.typography.titleLarge)
            Text(selected.subtitle, color = Muted)
            DiagnosticRow("Metadatos de avatar", true, "Referencia guardada localmente")
            DiagnosticRow("Tipo de rig declarado", selected.detail.contains("R6", true) || selected.detail.contains("R15", true), selected.detail)
            DiagnosticRow("Lista de recursos", selected.assetCount > 0, "${selected.assetCount} recursos informados por Roblox")
            DiagnosticRow("Jerarquía de huesos", false, "No está incluida en la respuesta pública consultada")
            DiagnosticRow("Pesos de skinning y animaciones", false, "Requiere el modelo fuente y datos compatibles")
            DiagnosticRow("Reparación automática", false, "Desactivada hasta disponer de geometría y esqueleto reales")
        }
    }
}

@Composable
private fun DiagnosticRow(title: String, passed: Boolean, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (passed) "✓" else "—", color = if (passed) Color(0xFF78D6A2) else Muted, fontWeight = FontWeight.Bold)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier, onCleared: () -> Unit) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val configured = BuildConfig.API_BASE_URL.startsWith("https://") && BuildConfig.API_BASE_URL.endsWith("/")
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Ajustes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Conexión API", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (configured) "URL HTTPS configurada" else "Backend sin configurar",
                    color = if (configured) Color(0xFF78D6A2) else Color(0xFFFFC078))
                Text("La URL se incorpora durante la compilación mediante ROBLOX2PRISMA_API_BASE_URL.", color = Muted)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Almacenamiento local", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${LocalLibraryStore.load(context).size} elementos guardados en este dispositivo.", color = Muted)
                OutlinedButton(onClick = { confirmClear = true }) { Text("Vaciar biblioteca") }
                if (confirmClear) {
                    Text("Esto elimina las referencias guardadas en la app. Los archivos originales no se borran.", color = Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { confirmClear = false }) { Text("Cancelar") }
                        TextButton(onClick = {
                            LocalLibraryStore.clear(context)
                            confirmClear = false
                            onCleared()
                        }) { Text("Confirmar") }
                    }
                }
            }
        }
        Text("Roblox2Prisma · ${BuildConfig.VERSION_NAME}", color = Muted)
        Text("Los formatos GLB/glTF/FBX se pueden registrar. La conversión, visor 3D y exportador todavía requieren sus motores reales.",
            color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}
