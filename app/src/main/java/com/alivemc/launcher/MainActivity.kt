package com.alivemc.launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

private val Ink = Color(0xFF100D18)
private val Panel = Color(0xFF211A30)
private val Purple = Color(0xFFAA72FF)
private val Muted = Color(0xFFB8ADC9)

data class ModHit(val title: String, val author: String, val description: String, val projectId: String)

data class GameVersion(val id: String, val type: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AliveApp() }
    }
}

@Composable
fun AliveApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var mods by remember { mutableStateOf(listOf<ModHit>()) }
    var status by remember { mutableStateOf("Ready. Search Modrinth for client mods.") }
    var loading by remember { mutableStateOf(false) }
    var fps by remember { mutableStateOf("Balanced") }
    var ram by remember { mutableFloatStateOf(3f) }
    var versions by remember { mutableStateOf(listOf<GameVersion>()) }
    var selectedVersion by remember { mutableStateOf("1.21.11") }
    var versionMenuOpen by remember { mutableStateOf(false) }
    var versionsLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            versions = fetchReleaseVersions()
            if (versions.none { it.id == selectedVersion }) {
                selectedVersion = versions.firstOrNull()?.id ?: "1.21.11"
                status = if (versions.isEmpty()) "Could not load Mojang release list." else "Loaded stable releases. 1.21.11 was not present in the official release manifest; selected latest release."
            } else {
                status = "Loaded ${versions.size} stable Minecraft releases. Snapshots are excluded."
            }
        } catch (e: Exception) {
            status = "Version list unavailable: ${e.message}"
        } finally { versionsLoading = false }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Purple,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 28.dp, bottom = 32.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SportsEsports, null, tint = Purple, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("ALIVE", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text("JAVA LAUNCHER", color = Purple, fontSize = 11.sp, letterSpacing = 3.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        AssistChip(onClick = {}, label = { Text("v0.1.0") })
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("YOUR GAME", color = Muted, fontSize = 12.sp, letterSpacing = 2.sp)
                            Text("Minecraft: Java Edition", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Game engine handoff", color = Muted, fontSize = 13.sp)
                            Button(
                                onClick = {
                                    val launch = context.packageManager.getLaunchIntentForPackage("net.kdt.pojavlaunch")
                                    if (launch != null) context.startActivity(launch)
                                    else status = "PojavLauncher not found. Install a compatible Java launcher first."
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Purple)
                            ) {
                                Icon(Icons.Default.PlayArrow, null)
                                Spacer(Modifier.width(8.dp))
                                Text("OPEN GAME ENGINE")
                            }
                            Text("This opens PojavLauncher if installed. The Java runtime is not bundled in this starter.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Text("GAME VERSION", color = Purple, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Stable releases only", color = Muted, fontSize = 12.sp)
                            Box {
                                OutlinedButton(onClick = { versionMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (versionsLoading) "Loading versions..." else selectedVersion, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ArrowDropDown, null)
                                }
                                DropdownMenu(expanded = versionMenuOpen, onDismissRequest = { versionMenuOpen = false }) {
                                    versions.forEach { version ->
                                        DropdownMenuItem(
                                            text = { Text(version.id) },
                                            onClick = { selectedVersion = version.id; versionMenuOpen = false }
                                        )
                                    }
                                }
                            }
                            Text("Includes 1.21.11 when listed by Mojang, plus newer stable releases. Snapshots and pre-releases are filtered out.", color = Muted, fontSize = 11.sp)
                            Text("Selected version is a launcher preference for now; installing and launching it comes in a later milestone.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Text("FPS BOOSTER", color = Purple, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Performance preset")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Battery", "Balanced", "Max FPS").forEach { preset ->
                                    FilterChip(selected = fps == preset, onClick = { fps = preset }, label = { Text(preset) })
                                }
                            }
                            Text(when (fps) {
                                "Battery" -> "Suggested: 4-6 chunks, particles minimal, 60 FPS cap."
                                "Max FPS" -> "Suggested: 2-4 chunks, fast graphics, lower particles."
                                else -> "Suggested: 6-8 chunks, balanced graphics and particles."
                            }, color = Muted, fontSize = 12.sp)
                            Text("RAM preference: ${ram.toInt()} GB")
                            Slider(value = ram, onValueChange = { ram = it }, valueRange = 1f..6f, steps = 4)
                            Text("Preference only. Actual Java heap is controlled by the game engine.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Text("MODRINTH MODS", color = Purple, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search Sodium, Lithium, FerriteCore...") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(enabled = !loading, onClick = {
                                if (query.isBlank()) return@IconButton
                                loading = true
                                scope.launch {
                                    try { mods = searchMods(query); status = "Found ${mods.size} projects." }
                                    catch (e: Exception) { status = "Search failed: ${e.message}" }
                                    loading = false
                                }
                            }) { Icon(Icons.Default.Search, null, tint = Purple) }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Purple, unfocusedBorderColor = Muted,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )
                }
                if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = Purple) }
                items(mods) { mod ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(mod.title, fontWeight = FontWeight.Bold)
                            Text("by ${mod.author}", color = Purple, fontSize = 12.sp)
                            Text(mod.description, color = Muted, fontSize = 12.sp, maxLines = 3)
                            OutlinedButton(onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://modrinth.com/mod/${mod.projectId}")))
                            }) { Text("VIEW & DOWNLOAD ON MODRINTH") }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("STATUS", color = Purple, fontWeight = FontWeight.Bold)
                            Text(status, color = Muted, fontSize = 12.sp)
                            Text("Downloads currently use Modrinth's website. Direct in-app JAR installation and game-instance integration are planned next.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private suspend fun searchMods(query: String): List<ModHit> = withContext(Dispatchers.IO) {
    val encoded = java.net.URLEncoder.encode(query, "UTF-8")
    val url = URL("https://api.modrinth.com/v2/search?query=$encoded&facets=%5B%5B%22project_type%3Amod%22%5D%5D&limit=15")
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "AliveLauncher/0.1.0 (Android)")
        connectTimeout = 12000
        readTimeout = 12000
    }
    try {
        val json = connection.inputStream.bufferedReader().use { it.readText() }
        val hits = org.json.JSONObject(json).getJSONArray("hits")
        (0 until hits.length()).map { i ->
            val hit = hits.getJSONObject(i)
            ModHit(
                title = hit.optString("title", "Untitled"),
                author = hit.optString("author", "Unknown"),
                description = hit.optString("description", ""),
                projectId = hit.optString("project_id", "")
            )
        }
    } finally { connection.disconnect() }
}


private suspend fun fetchReleaseVersions(): List<GameVersion> = withContext(Dispatchers.IO) {
    val connection = (URL("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "AliveLauncher/0.1.0 (Android)")
        connectTimeout = 15000
        readTimeout = 15000
    }
    try {
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val entries = org.json.JSONObject(body).getJSONArray("versions")
        (0 until entries.length()).mapNotNull { index ->
            val item = entries.getJSONObject(index)
            if (item.optString("type") == "release") GameVersion(item.optString("id"), "release") else null
        }
    } finally { connection.disconnect() }
}
