package com.doomstation.launcher

import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val HellBlack = Color(0xFF101012)
private val Panel = Color(0xFF1C1B20)
private val DoomRed = Color(0xFFB3262D)
private val Muted = Color(0xFFAAA5A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DoomStationApp() }
    }
}

@Composable
private fun DoomStationApp() {
    var selectedTab by remember { mutableStateOf("GAMES") }
    val tabs = listOf("GAMES", "ENGINES", "MODS", "SAVES", "SETTINGS")
    MaterialTheme(colorScheme = darkColorScheme(
        primary = DoomRed, background = HellBlack, surface = Panel,
        onPrimary = Color.White, onBackground = Color(0xFFF4EEEE),
        onSurface = Color(0xFFF4EEEE)
    )) {
        Column(Modifier.fillMaxSize().background(HellBlack).statusBarsPadding()
            .navigationBarsPadding().padding(18.dp)) {
            Text("DOOMSTATION", color = Color(0xFFE5DADA), fontSize = 27.sp,
                fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("RETRO FPS COMMAND CENTER", color = DoomRed, fontSize = 10.sp,
                letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { tab ->
                    Surface(color = if (selectedTab == tab) DoomRed else Panel,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { selectedTab = tab }) {
                        Text(tab, Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            color = Color.White, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            when (selectedTab) {
                "GAMES" -> GamesScreen()
                "ENGINES" -> PlaceholderScreen("ENGINE MANAGER", "Game engines will be managed here.")
                "MODS" -> PlaceholderScreen("MOD MANAGER", "Import and organize WAD and PK3 mods here.")
                "SAVES" -> PlaceholderScreen("SAVE ARCHIVE", "Your game saves and backups will appear here.")
                "SETTINGS" -> PlaceholderScreen("SYSTEM SETTINGS", "Language, controls, graphics and audio settings.")
            }
        }
    }
}

@Composable
private fun GamesScreen() {
    val context = LocalContext.current
    val gameDirectory = remember { File(context.filesDir, "games").apply { mkdirs() } }
    val importedFiles = remember { mutableStateListOf<File>() }
    var message by remember { mutableStateOf("Choose a .wad, .pk3 or .zip file.") }

    LaunchedEffect(Unit) {
        importedFiles.clear()
        importedFiles.addAll(gameDirectory.listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList())
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val i = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0 && cursor.moveToFirst()) cursor.getString(i) else null
                } ?: "imported-${System.currentTimeMillis()}.wad"
                val ext = name.substringAfterLast('.', "").lowercase()
                require(ext in setOf("wad", "pk3", "zip")) { "Unsupported file. Choose WAD, PK3 or ZIP." }
                val safeName = name.replace(Regex("[^A-Za-z0-9._ -]"), "_")
                var dest = File(gameDirectory, safeName)
                if (dest.exists()) {
                    val base = safeName.substringBeforeLast('.', safeName)
                    dest = File(gameDirectory, base + "-" + System.currentTimeMillis() + "." + ext)
                }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Could not read the selected file.")
                require(dest.length() > 0L) { "The selected file is empty." }
                dest
            }.onSuccess { file ->
                importedFiles.add(file)
                message = "Imported: ${file.name}"
            }.onFailure { error ->
                message = error.message ?: "Import failed."
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text("GAME LIBRARY", color = Color(0xFFF4EEEE), fontSize = 17.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text("Your classic FPS collection", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        if (importedFiles.isEmpty()) {
            Surface(Modifier.fillMaxWidth().weight(1f), color = Panel,
                shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text("☠", color = DoomRed, fontSize = 54.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("NO GAMES FOUND", color = Color.White,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Import an IWAD to begin building your library.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { picker.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = DoomRed)) {
                        Text("IMPORT GAME FILES", fontWeight = FontWeight.Bold)
                    }
                    Text(message, color = Muted, fontSize = 10.sp)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${importedFiles.size} IMPORTED FILE(S)", color = Muted, fontSize = 11.sp,
                    modifier = Modifier.weight(1f))
                Button(onClick = { picker.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = DoomRed)) {
                    Text("ADD FILE", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(importedFiles, key = { it.name }) { file ->
                    Surface(color = Panel, shape = RoundedCornerShape(8.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(file.name, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${file.length() / 1024} KB • Stored privately in DoomStation",
                                color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
            Text(message, color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text("DOOMSTATION 0.1.1 • ANDROID", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Text("UNDER CONSTRUCTION", color = DoomRed, fontSize = 11.sp,
            fontWeight = FontWeight.Bold)
    }
}
