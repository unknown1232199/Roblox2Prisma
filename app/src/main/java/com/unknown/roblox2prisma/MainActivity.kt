package com.unknown.roblox2prisma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Roblox2PrismaApp() }
    }
}

private val AppBackground = Color(0xFF101116)
private val Panel = Color(0xFF1A1C25)
private val Accent = Color(0xFF9B83FF)

@Composable
fun Roblox2PrismaApp() {
    var selectedTab by remember { mutableStateOf(0) }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = AppBackground,
            surface = Panel,
            onBackground = Color(0xFFF4F2FA),
            onSurface = Color(0xFFF4F2FA)
        )
    ) {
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
            when (selectedTab) {
                0 -> HomeScreen(Modifier.padding(padding))
                1 -> PlaceholderScreen("Biblioteca", "Tus avatares y modelos guardados aparecerán aquí.")
                2 -> PlaceholderScreen("Rig Testing Lab", "El laboratorio nativo se conectará al analizador de esqueletos y deformaciones.")
                else -> PlaceholderScreen("Ajustes", "Configuración de calidad, almacenamiento, red y actualizaciones.")
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    var username by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Busca un username público de Roblox para consultar sus metadatos.") }
    var user by remember { mutableStateOf<RobloxUser?>(null) }
    var avatar by remember { mutableStateOf<AvatarMetadata?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("ROBLOX2PRISMA", color = Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text("Convertí avatares en modelos 3D.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Importación, análisis de rigging y exportación pensados para Prisma3D.", color = Color(0xFFB6B3C2))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Buscar avatar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Username de Roblox") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                )
                Button(
                    onClick = {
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
                                message = "Metadatos recibidos. Todavía no se descargó una malla 3D."
                            } catch (error: Exception) {
                                message = error.message ?: "No se pudo consultar el backend."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy && username.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                    Text("@${it.name} · ID ${it.id}", color = Color(0xFFB6B3C2))
                }
                avatar?.let {
                    Text("Tipo de avatar: ${it.rigType}")
                    Text("Recursos informados: ${it.assets.size}")
                }
                Text(message, color = Color(0xFFB6B3C2))
            }
        }
        Spacer(Modifier.size(4.dp))
        Text("La conversión 3D y la exportación se incorporarán como módulos reales; esta base nativa no simula resultados.", color = Color(0xFF8F8C9B), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Box(Modifier.fillMaxSize().background(AppBackground).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(description, color = Color(0xFFB6B3C2))
        }
    }
}
