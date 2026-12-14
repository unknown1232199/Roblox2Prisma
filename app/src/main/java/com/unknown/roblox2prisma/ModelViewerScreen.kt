package com.unknown.roblox2prisma

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.sceneview.SceneView
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader

@Composable
fun ModelViewerScreen(
    entry: LibraryEntry,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val supported = entry.detail.lowercase() in setOf("glb", "gltf")

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Volver a biblioteca") }
        Text(entry.title, style = MaterialTheme.typography.headlineSmall)
        Text(
            if (supported) "Visor 3D nativo · GLB/glTF · Filament"
            else "Este formato todavía no tiene visor integrado.",
            color = Color(0xFFB6B3C2)
        )

        if (supported) {
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C25))
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    key(entry.location) {
                        val instance = rememberModelInstance(modelLoader, entry.location)
                        SceneView(
                            modifier = Modifier.fillMaxSize(),
                            engine = engine,
                            modelLoader = modelLoader
                        ) {
                            instance?.let {
                                ModelNode(modelInstance = it, scaleToUnits = 1.0f, autoAnimate = true)
                            }
                        }
                        if (instance == null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator()
                                Text("Cargando modelo…", color = Color(0xFFB6B3C2))
                            }
                        }
                    }
                }
            }
            Text(
                "Un dedo: orbitar. Pellizcar: acercar o alejar. La carga depende de que el archivo y sus recursos sean accesibles.",
                color = Color(0xFFB6B3C2),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C25))
            ) {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "FBX se conserva en la biblioteca y puede abrirse con una aplicación externa. El visor integrado todavía no interpreta FBX.",
                        color = Color(0xFFB6B3C2)
                    )
                }
            }
        }
    }
}
