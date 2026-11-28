package com.doomstation.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DoomRed,
            background = HellBlack,
            surface = Panel,
            onPrimary = Color.White,
            onBackground = Color(0xFFF4EEEE),
            onSurface = Color(0xFFF4EEEE)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(HellBlack)
                .statusBarsPadding().navigationBarsPadding().padding(18.dp)
        ) {
            Text("DOOMSTATION", color = Color(0xFFE5DADA), fontSize = 27.sp,
                fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("RETRO FPS COMMAND CENTER", color = DoomRed, fontSize = 10.sp,
                letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    val active = selectedTab == tab
                    Surface(
                        color = if (active) DoomRed else Panel,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { selectedTab = tab }
                    ) {
                        Text(tab, modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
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
    Column(modifier = Modifier.fillMaxSize()) {
        Text("GAME LIBRARY", fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text("Your classic FPS collection", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            color = Panel,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("☠", color = DoomRed, fontSize = 54.sp)
                Spacer(Modifier.height(12.dp))
                Text("NO GAMES FOUND", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                Text("Import an IWAD to begin building your library.",
                    color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { }, colors = ButtonDefaults.buttonColors(containerColor = DoomRed)) {
                    Text("IMPORT GAME FILES", fontWeight = FontWeight.Bold)
                }
                Text("File importing is planned for the next development step.",
                    color = Muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("DOOMSTATION 0.1.0 • ANDROID", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Text("UNDER CONSTRUCTION", color = DoomRed, fontSize = 11.sp,
            fontWeight = FontWeight.Bold)
    }
}
