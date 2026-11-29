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
import java.io.RandomAccessFile
import java.util.Locale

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

private data class WadInfo(val title: String, val subtitle: String, val kind: String, val isPlayableIwad: Boolean, val diagnostics: String = "")

private fun inspectGameFile(file: File): WadInfo {
    val extension = file.extension.lowercase(Locale.ROOT)
    if (extension == "pk3" || extension == "zip") return WadInfo(file.nameWithoutExtension, "Archive / mod package", "ARCHIVE", false)
    if (extension != "wad") return WadInfo(file.nameWithoutExtension, "Unsupported file type", "UNKNOWN", false)
    return try {
        RandomAccessFile(file, "r").use { raf ->
            if (raf.length() < 12L) return WadInfo(file.name, "File is too small to be a WAD", "INVALID", false)
            val magic = ByteArray(4)
            raf.readFully(magic)
            val signature = String(magic, Charsets.US_ASCII)
            if (signature != "IWAD" && signature != "PWAD") {
                val raw = magic.joinToString(" ") { "%02X".format(it) }
                return WadInfo(file.name, "Invalid WAD header", "INVALID", false, "HEADER BYTES: $raw")
            }
            fun readLeInt(): Long {
                val b0 = raf.read(); val b1 = raf.read(); val b2 = raf.read(); val b3 = raf.read()
                if (b3 < 0) throw IllegalArgumentException("Unexpected end of file")
                return (b0.toLong() and 255L) or ((b1.toLong() and 255L) shl 8) or
                    ((b2.toLong() and 255L) shl 16) or ((b3.toLong() and 255L) shl 24)
            }
            val lumpCount = readLeInt()
            val directoryOffset = readLeInt()
            val length = raf.length()
            if (lumpCount <= 0L || lumpCount > 200_000L || directoryOffset < 12L ||
                directoryOffset > length || lumpCount * 16L > length - directoryOffset) {
                return WadInfo(file.name, "WAD directory is damaged or invalid", "INVALID", false)
            }
            val names = HashSet<String>()
            raf.seek(directoryOffset)
            repeat(lumpCount.toInt()) {
                val lumpOffset = readLeInt()
                val lumpSize = readLeInt()
                val rawName = ByteArray(8)
                raf.readFully(rawName)
                if (lumpOffset > length || lumpSize > length || lumpOffset + lumpSize > length)
                    throw IllegalArgumentException("WAD contains an invalid lump entry")
                val name = rawName.toString(Charsets.US_ASCII).trim('\u0000', ' ', '\t').uppercase(Locale.ROOT)
                if (name.isNotEmpty()) names.add(name)
            }
            val episodeMaps = names.filter { it.matches(Regex("E[1-4]M[1-9]")) }.sorted()
            val commercialMaps = names.filter { it.matches(Regex("MAP[0-9]{2}")) }.sorted()
            val hasEpisodeMaps = episodeMaps.isNotEmpty()
            val hasCommercialMaps = commercialMaps.isNotEmpty()
            val mapSummary = (episodeMaps + commercialMaps).take(8).joinToString(", ").ifEmpty { "none detected" }
            val diagnostics = "HEADER: $signature • LUMPS: $lumpCount • MAP MARKERS: $mapSummary"
            if (signature == "PWAD") {
                WadInfo(file.nameWithoutExtension, "Patch WAD • load as a mod", "PWAD", false, diagnostics)
            } else if (hasEpisodeMaps) {
                val title = if (file.nameWithoutExtension.contains("doom", true)) "DOOM" else file.nameWithoutExtension
                WadInfo(title, "IWAD verified • episode-based map set", "IWAD", true, diagnostics)
            } else if (hasCommercialMaps) {
                val title = when {
                    file.nameWithoutExtension.contains("tnt", true) -> "DOOM II: TNT"
                    file.nameWithoutExtension.contains("plutonia", true) -> "DOOM II: Plutonia"
                    file.nameWithoutExtension.contains("freedoom", true) -> "Freedoom"
                    file.nameWithoutExtension.contains("doom", true) -> "DOOM II"
                    else -> file.nameWithoutExtension
                }
                WadInfo(title, "IWAD verified • commercial map set", "IWAD", true, diagnostics)
            } else {
                WadInfo(file.nameWithoutExtension, "Valid IWAD container • game family not identified", "IWAD", true, diagnostics)
            }
        }
    } catch (_: Exception) {
        WadInfo(file.name, "Could not read WAD structure", "INVALID", false)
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
            }.onFailure { error -> message = error.message ?: "Import failed." }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Text("GAME LIBRARY", color = Color(0xFFF4EEEE), fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text("Your classic FPS collection", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${importedFiles.size} FILE(S) IN LIBRARY", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Button(onClick = { picker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = DoomRed)) {
                Text("ADD FILE", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (importedFiles.isEmpty()) {
            Surface(Modifier.fillMaxWidth().weight(1f), color = Panel, shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("☠", color = DoomRed, fontSize = 54.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("NO GAMES FOUND", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Import an IWAD to begin building your library.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { picker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = DoomRed)) {
                        Text("IMPORT GAME FILES", fontWeight = FontWeight.Bold)
                    }
                    Text(message, color = Muted, fontSize = 10.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(importedFiles, key = { it.name }) { file ->
                    val info = remember(file.path, file.lastModified(), file.length()) { inspectGameFile(file) }
                    Surface(color = Panel, shape = RoundedCornerShape(10.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Box(Modifier.fillMaxWidth().height(116.dp).background(Color(0xFF292026), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("☠", color = DoomRed, fontSize = 42.sp)
                                    Text("DOOMSTATION", color = Color(0xFFE5DADA), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(info.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                                Surface(color = if (info.kind == "IWAD") DoomRed else Color(0xFF454047), shape = RoundedCornerShape(4.dp)) {
                                    Text(info.kind, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(info.subtitle, color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("${file.name} • ${file.length() / 1024} KB", color = Muted, fontSize = 10.sp)
                            if (info.diagnostics.isNotBlank()) {
                                Spacer(Modifier.height(5.dp))
                                Text(info.diagnostics, color = Color(0xFFCF777B), fontSize = 9.sp)
                            }
                            if (info.isPlayableIwad) {
                                Spacer(Modifier.height(8.dp))
                                Text("ENGINE REQUIRED • PLAY NOT AVAILABLE YET", color = DoomRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Text(message, color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text("DOOMSTATION 0.2.2 • ANDROID", color = Muted, fontSize = 10.sp)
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
