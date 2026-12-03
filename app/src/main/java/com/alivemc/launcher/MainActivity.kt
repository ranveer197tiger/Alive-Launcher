package com.alivemc.launcher

import android.content.Intent
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID
import java.net.HttpURLConnection
import java.net.URL

private val Bg = Color(0xFF101018)
private val Panel = Color(0xFF202031)
private val Accent = Color(0xFF9B75FF)
private val Muted = Color(0xFFB8B6C8)
private val Green = Color(0xFF72D6A0)

data class GameVersion(val id: String)
data class LocalAccount(val name: String, val uuid: String)
data class ModHit(val title: String, val author: String, val description: String, val projectId: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AliveApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AliveApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Ready") }
    val controlsPrefs = remember { context.getSharedPreferences("alive_controls", Context.MODE_PRIVATE) }
    var controlButtons by remember { mutableStateOf(loadControlButtons(controlsPrefs.getString("layout", null))) }
    val exportControls = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(encodeControlButtons(controlButtons)) }
                status = "Control layout exported."
            } catch (_: Exception) { status = "Could not export control layout." }
        }
    }
    val importControls = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Empty file")
                val imported = decodeControlButtons(raw)
                if (imported.isEmpty()) throw IllegalArgumentException("No controls")
                controlButtons = imported
                controlsPrefs.edit().putString("layout", encodeControlButtons(imported)).apply()
                status = "Imported " + imported.size + " control buttons."
            } catch (_: Exception) { status = "Invalid control layout JSON." }
        }
    }
    val accountPrefs = remember { context.getSharedPreferences("alive_local_accounts", android.content.Context.MODE_PRIVATE) }
    var accounts by remember { mutableStateOf(loadLocalAccounts(accountPrefs.getString("accounts", "[]") ?: "[]")) }
    var activeAccount by remember { mutableStateOf(accountPrefs.getString("active_account", null)) }
    var versions by remember { mutableStateOf(emptyList<GameVersion>()) }
    var selected by remember { mutableStateOf("1.21.11") }
    var versionMenu by remember { mutableStateOf(false) }
    var loadingVersions by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var mods by remember { mutableStateOf(emptyList<ModHit>()) }
    var loadingMods by remember { mutableStateOf(false) }
    var modsFolderUri by remember { mutableStateOf(accountPrefs.getString("mods_folder_uri", null)?.let(Uri::parse)) }
    var modInstallStatus by remember { mutableStateOf("Choose your Minecraft game folder, then import .jar mods into its mods folder.") }
    val chooseModsFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                modsFolderUri = uri
                accountPrefs.edit().putString("mods_folder_uri", uri.toString()).apply()
                modInstallStatus = "Game folder saved. Imported mods will go into its mods/ directory."
            } catch (_: Exception) { modInstallStatus = "Couldn't access that folder. Choose another folder." }
        }
    }
    val importMod = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                modInstallStatus = try {
                    if (modsFolderUri == null) "Choose the game folder first." else if (installModJar(context, modsFolderUri!!, uri)) "Mod copied into the selected game's mods/ folder." else "Import failed. Choose the actual game directory and a .jar file."
                } catch (_: Exception) { "Import failed. Check folder permissions and the selected file." }
            }
        }
    }
    var preset by remember { mutableStateOf("Balanced") }
    var ram by remember { mutableFloatStateOf(3f) }
    val pojavInstalled = remember {
        context.packageManager.getLaunchIntentForPackage("com.alivemc.engine.debug") != null ||
            context.packageManager.getLaunchIntentForPackage("com.alivemc.engine") != null
    }

    LaunchedEffect(Unit) {
        try {
            versions = getReleases()
            if (versions.none { it.id == selected }) selected = versions.firstOrNull()?.id ?: "1.21.11"
            status = "Loaded " + versions.size + " official stable releases."
        } catch (_: Exception) {
            status = "Couldn't load versions. Check internet."
        } finally { loadingVersions = false }
    }

    fun play() {
        val intent = context.packageManager.getLaunchIntentForPackage("com.alivemc.engine.debug")
            ?: context.packageManager.getLaunchIntentForPackage("com.alivemc.engine")
        if (intent == null) {
            status = "Alive Java Engine is not installed. Install the companion engine APK, then return here and tap Play."
            return
        }
        if (activeAccount == null) {
            page = 3
            status = "Select or add a profile first. Engine accounts are managed separately for now."
            return
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            status = "Engine opened. Add/select the same local username in its account menu, or use a Microsoft account that already owns Minecraft Java. Select version $selected inside the engine."
        } catch (_: Exception) {
            status = "Could not open Alive Java Engine. Check that the companion engine is installed."
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF05030D), Color(0xFF16082D), Color(0xFF090516))))) {
            CosmicBackdrop(Modifier.fillMaxSize())
            Scaffold(containerColor = Color.Transparent) { _ ->
                Row(Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight().width(82.dp),
                        containerColor = Color(0xCC10091F),
                        header = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 18.dp)) {
                                Text("✦", color = Accent, fontSize = 34.sp, fontWeight = FontWeight.Black)
                                Text("ALIVE", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp, fontSize = 14.sp)
                                Text("LAUNCHER", color = Accent, fontSize = 8.sp, letterSpacing = 1.sp)
                            }
                        }
                    ) {
                        val labels = listOf("Home", "Versions", "Mods", "Accounts", "Controls", "Settings")
                        val icons = listOf(Icons.Default.Home, Icons.Default.ViewList, Icons.Default.Extension, Icons.Default.Person, Icons.Default.Gamepad, Icons.Default.Settings)
                        labels.forEachIndexed { i, label ->
                            NavigationRailItem(
                                selected = page == i,
                                onClick = { page = i },
                                icon = { Icon(icons[i], contentDescription = label) },
                                label = { Text(label, fontSize = 10.sp) },
                                alwaysShowLabel = true,
                                colors = NavigationRailItemDefaults.colors(selectedIconColor = Color(0xFFE5C7FF), selectedTextColor = Color.White, indicatorColor = Color(0xFF7135D5), unselectedTextColor = Muted, unselectedIconColor = Color(0xFFB68BFF))
                            )
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        when (page) {
                            0 -> HomePage(Modifier.fillMaxSize(), selected, pojavInstalled, status, { play() }, { page = 1 }, { page = 2 }, { page = 3 })
                            1 -> VersionsPage(Modifier.fillMaxSize(), versions, selected, loadingVersions, versionMenu, { versionMenu = it }, {
                                selected = it
                                status = "Selected " + it + ". Choose the same version in PojavLauncher."
                            }, { play() })
                            2 -> ModsPage(Modifier.fillMaxSize(), query, { query = it }, mods, loadingMods, modsFolderUri != null, modsFolderUri, selected, modInstallStatus, { chooseModsFolder.launch(null) }, { importMod.launch(arrayOf("application/java-archive", "application/octet-stream")) }) {
                                if (query.isNotBlank()) scope.launch {
                                    loadingMods = true
                                    try { mods = searchMods(query); status = "Found " + mods.size + " projects." }
                                    catch (_: Exception) { status = "Mod search failed. Check internet." }
                                    finally { loadingMods = false }
                                }
                            }
                            3 -> AccountsPage(
                                Modifier.fillMaxSize(), accounts, activeAccount,
                                onAdd = { name ->
                                    val normalized = name.trim()
                                    if (normalized.matches(Regex("[A-Za-z0-9_]{3,16}")) && accounts.none { it.name.equals(normalized, true) }) {
                                        val offlineUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + normalized).toByteArray(Charsets.UTF_8)).toString()
                                        val updated = accounts + LocalAccount(normalized, offlineUuid)
                                        accounts = updated
                                        accountPrefs.edit().putString("accounts", saveLocalAccounts(updated)).apply()
                                        if (activeAccount == null) {
                                            activeAccount = normalized
                                            accountPrefs.edit().putString("active_account", normalized).apply()
                                        }
                                        status = "Added local profile " + normalized + "."
                                        true
                                    } else false
                                },
                                onSelect = { name ->
                                    activeAccount = name
                                    accountPrefs.edit().putString("active_account", name).apply()
                                    status = "Active local profile: " + name
                                },
                                onRemove = { name ->
                                    val updated = accounts.filterNot { it.name == name }
                                    accounts = updated
                                    accountPrefs.edit().putString("accounts", saveLocalAccounts(updated)).apply()
                                    if (activeAccount == name) {
                                        activeAccount = updated.firstOrNull()?.name
                                        if (activeAccount == null) accountPrefs.edit().remove("active_account").apply()
                                        else accountPrefs.edit().putString("active_account", activeAccount).apply()
                                    }
                                    status = "Removed local profile " + name
                                }
                            )
                            4 -> ControlsPage(
                                Modifier.fillMaxSize(), controlButtons,
                                onButtonsChange = { updated ->
                                    controlButtons = updated
                                    controlsPrefs.edit().putString("layout", encodeControlButtons(updated)).apply()
                                },
                                onImport = { importControls.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                onExport = { exportControls.launch("alive-controls.json") }
                            )
                            else -> SettingsPage(Modifier.fillMaxSize(), preset, { preset = it }, ram, { ram = it })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePage(modifier: Modifier, selected: String, pojav: Boolean, status: String, play: () -> Unit, versions: () -> Unit, mods: () -> Unit, accounts: () -> Unit) {
    Row(modifier.fillMaxSize().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.weight(1.55f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ALIVE  /  JAVA EDITION", color = Color(0xFFB98AFF), fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("Your world. Your rules.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                }
                Text("✦  ✧  ☾", color = Color(0xFFB98AFF), fontSize = 22.sp)
            }
            Card(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color(0xCC21113F))) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF35106D), Color(0xFF170D35), Color(0xFF090817))))) {
                    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("✦  ALIVE LAUNCHER", color = Color(0xFFE1C2FF), letterSpacing = 4.sp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("YOUR NEXT\nADVENTURE", color = Color.White, fontSize = 34.sp, lineHeight = 37.sp, fontWeight = FontWeight.Black)
                            Text("MINECRAFT JAVA  •  COSMIC INTERFACE", color = Color(0xFFD0BDEB), fontSize = 10.sp, letterSpacing = 1.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("VERSION", color = Color(0xFFB98AFF), fontSize = 10.sp, letterSpacing = 2.sp)
                                Text(selected, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = versions, shape = RoundedCornerShape(12.dp)) { Text("CHANGE") }
                            Button(onClick = play, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF873BEB)), modifier = Modifier.height(52.dp)) {
                                Icon(Icons.Default.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text("PLAY", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            }
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xCC170F2B)), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (pojav) Icons.Default.CheckCircle else Icons.Default.Info, null, tint = if (pojav) Green else Color(0xFFB98AFF))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(if (pojav) "Pojav engine detected" else "Game engine not detected", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(status, color = Muted, fontSize = 10.sp, maxLines = 2)
                    }
                }
            }
        }
        Column(Modifier.weight(0.85f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("QUICK ACCESS", color = Color(0xFFB98AFF), letterSpacing = 3.sp, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            listOf(
                Triple("MOD LIBRARY", "Discover mods on Modrinth", Icons.Default.Extension),
                Triple("PLAYER PROFILES", "Manage local accounts", Icons.Default.Person),
                Triple("GAME VERSIONS", "Browse stable releases", Icons.Default.ViewList)
            ).forEachIndexed { index, item ->
                Card(onClick = { when (index) { 0 -> mods(); 1 -> accounts(); 2 -> versions() } }, modifier = Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xCC211438))) {
                    Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(item.third, null, tint = Color(0xFFC49AFF), modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(item.first, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(item.second, color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
            Text("REACH FOR THE STARS  ✧", color = Color(0xFFB98AFF), fontSize = 10.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun VersionsPage(modifier: Modifier, versions: List<GameVersion>, selected: String, loading: Boolean, menu: Boolean, setMenu: (Boolean) -> Unit, choose: (String) -> Unit, play: () -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("GAME VERSIONS", fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Official Mojang stable releases. Snapshots are excluded.", color = Muted, fontSize = 12.sp)
            Card(Modifier.padding(top = 12.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SELECTED VERSION", color = Accent, fontWeight = FontWeight.Bold)
                    Text(selected, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Box {
                        Button(onClick = { setMenu(true) }, modifier = Modifier.fillMaxWidth()) { Text("CHOOSE RELEASE"); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(expanded = menu, onDismissRequest = { setMenu(false) }) {
                            versions.take(100).forEach { v -> DropdownMenuItem(text = { Text(v.id) }, onClick = { choose(v.id); setMenu(false) }) }
                        }
                    }
                    OutlinedButton(onClick = play, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PlayArrow, null); Text(" OPEN POJAVLAUNCHER") }
                    Text("The selected release is a version preference in Alive Launcher. Open PojavLauncher, select the same release, install it if needed, then press Play there.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        items(versions.take(60)) { v ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(v.id, Modifier.weight(1f), fontWeight = if (v.id == selected) FontWeight.Bold else FontWeight.Normal)
                    if (v.id == selected) Text("SELECTED", color = Green, fontSize = 10.sp) else TextButton(onClick = { choose(v.id) }) { Text("SELECT") }
                }
            }
        }
    }
}

@Composable
private fun ModsPage(modifier: Modifier, query: String, onQuery: (String) -> Unit, mods: List<ModHit>, loading: Boolean, hasGameFolder: Boolean, gameFolderUri: Uri?, gameVersion: String, installStatus: String, chooseFolder: () -> Unit, importMod: () -> Unit, search: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loader by remember { mutableStateOf("fabric") }
    var installing by remember { mutableStateOf<String?>(null) }
    var downloadStatus by remember { mutableStateOf("Choose a game folder to enable direct installation.") }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("MODRINTH MODS", fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Search and install compatible mod JARs directly.", color = Muted, fontSize = 12.sp)
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GAME MODS FOLDER", color = Accent, fontWeight = FontWeight.Bold)
                    Text(if (hasGameFolder) "Folder access saved" else "No game folder selected", color = Muted, fontSize = 11.sp)
                    Text("Minecraft " + gameVersion, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("fabric", "forge", "neoforge", "quilt").forEach { value ->
                            FilterChip(selected = loader == value, onClick = { loader = value }, label = { Text(value.replaceFirstChar { it.uppercase() }, fontSize = 10.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = chooseFolder, modifier = Modifier.weight(1f)) { Text("CHOOSE GAME FOLDER") }
                        Button(onClick = importMod, enabled = hasGameFolder, modifier = Modifier.weight(1f)) { Text("IMPORT .JAR") }
                    }
                    Text(installStatus, color = Muted, fontSize = 11.sp)
                    Text(downloadStatus, color = Color(0xFFCEB6FF), fontSize = 11.sp)
                    Text("Choose the actual game folder used by Alive Java Engine. Direct install picks the latest Modrinth file matching this version and loader. Dependencies may need separate installation.", color = Muted, fontSize = 10.sp)
                }
            }
            OutlinedTextField(value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Sodium, Lithium, FerriteCore...") }, trailingIcon = { IconButton(onClick = search, enabled = !loading) { Icon(Icons.Default.Search, null, tint = Accent) } })
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (mods.isEmpty() && !loading) item { Text("Search for a mod to list Modrinth projects.", color = Muted) }
        items(mods) { mod ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(mod.title, fontWeight = FontWeight.Bold)
                    Text("by " + mod.author, color = Accent, fontSize = 12.sp)
                    Text(mod.description, color = Muted, fontSize = 12.sp, maxLines = 3)
                    Button(onClick = {
                        val folder = gameFolderUri
                        if (folder != null) scope.launch {
                            installing = mod.projectId
                            downloadStatus = "Downloading " + mod.title + "..."
                            downloadStatus = try {
                                downloadAndInstallMod(context, folder, mod.projectId, gameVersion, loader)
                            } catch (e: Exception) {
                                "Install failed: " + (e.message ?: "network or file error")
                            }
                            installing = null
                        }
                    }, enabled = hasGameFolder && installing == null, modifier = Modifier.fillMaxWidth()) {
                        if (installing == mod.projectId) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Download, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (installing == mod.projectId) "DOWNLOADING..." else "DOWNLOAD & INSTALL")
                    }
                    TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://modrinth.com/mod/" + mod.projectId))) }, modifier = Modifier.fillMaxWidth()) { Text("VIEW PROJECT DETAILS") }
                }
            }
        }
        item { Text("The mod file is installed only. This does not install Fabric/Forge or launch Minecraft yet.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun AccountsPage(
    modifier: Modifier,
    accounts: List<LocalAccount>,
    activeAccount: String?,
    onAdd: (String) -> Boolean,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("LOCAL ACCOUNTS", fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Offline username profiles saved on this device.", color = Muted, fontSize = 12.sp)
            Button(onClick = { username = ""; error = ""; showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PersonAdd, null)
                Spacer(Modifier.width(8.dp))
                Text("ADD LOCAL ACCOUNT")
            }
        }
        if (accounts.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Text("No local profiles yet. Add a username to create your first offline profile.", Modifier.padding(16.dp), color = Muted)
            }
        }
        items(accounts, key = { it.uuid }) { account ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountCircle, null, tint = Accent)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(account.name, fontWeight = FontWeight.Bold)
                            Text(if (account.name == activeAccount) "ACTIVE PROFILE" else "LOCAL PROFILE", color = if (account.name == activeAccount) Green else Muted, fontSize = 10.sp)
                        }
                        if (account.name != activeAccount) TextButton(onClick = { onSelect(account.name) }) { Text("SELECT") }
                    }
                    Text("Offline UUID: " + account.uuid, color = Muted, fontSize = 10.sp)
                    TextButton(onClick = { onRemove(account.name) }) { Text("REMOVE", color = Color(0xFFFF8A8A)) }
                }
            }
        }
        item {
            Text("These profiles are currently stored in Alive Launcher only. Add the same username in the engine using its local/offline account option. Local profiles work only where offline-mode access is allowed; authenticated online-mode servers require a licensed Microsoft account.", color = Muted, fontSize = 11.sp)
        }
    }
    if (showAdd) AlertDialog(
        onDismissRequest = { showAdd = false },
        title = { Text("Add local account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = username, onValueChange = { username = it; error = "" }, singleLine = true, label = { Text("Minecraft username") }, supportingText = { Text("3–16 letters, numbers or underscores") })
                if (error.isNotEmpty()) Text(error, color = Color(0xFFFF8A8A), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = username.trim()
                if (!value.matches(Regex("[A-Za-z0-9_]{3,16}"))) error = "Use 3–16 letters, numbers or underscores."
                else if (!onAdd(value)) error = "That username already exists."
                else showAdd = false
            }) { Text("ADD") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("CANCEL") } }
    )
}

private fun loadLocalAccounts(raw: String): List<LocalAccount> = try {
    val array = JSONArray(raw)
    (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val name = item.optString("name")
        val uuid = item.optString("uuid")
        if (name.matches(Regex("[A-Za-z0-9_]{3,16}")) && uuid.isNotBlank()) LocalAccount(name, uuid) else null
    }
} catch (_: Exception) { emptyList() }

private fun saveLocalAccounts(accounts: List<LocalAccount>): String {
    val array = JSONArray()
    accounts.forEach { account -> array.put(JSONObject().put("name", account.name).put("uuid", account.uuid)) }
    return array.toString()
}

@Composable
private fun SettingsPage(modifier: Modifier, preset: String, setPreset: (String) -> Unit, ram: Float, setRam: (Float) -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("PERFORMANCE", fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Recommendations only. The game engine controls actual JVM settings.", color = Muted, fontSize = 12.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FPS PRESET", color = Accent, fontWeight = FontWeight.Bold)
                    listOf("Battery", "Balanced", "Max FPS").forEach { p -> Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = preset == p, onClick = { setPreset(p) }); Text(p) } }
                    Text(when (preset) { "Battery" -> "Lower render distance and moderate FPS cap."; "Max FPS" -> "Low render distance, fast graphics, fewer particles."; else -> "Balanced graphics and render distance." }, color = Muted, fontSize = 12.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("RAM preference: " + ram.toInt() + " GB", fontWeight = FontWeight.Bold)
                    Slider(value = ram, onValueChange = setRam, valueRange = 1f..6f, steps = 4)
                    Text("This does not change PojavLauncher's memory allocation yet.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("ABOUT ALIVE LAUNCHER", color = Accent, fontWeight = FontWeight.Bold)
                    Text("Version 0.2.0 • Android companion launcher", color = Muted, fontSize = 12.sp)
                    Text("This release builds the launcher interface and external game-engine handoff. A standalone Java runtime, Microsoft sign-in and game installer are separate major components.", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

private suspend fun installModJar(context: Context, gameFolderUri: Uri, sourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
    val gameRoot = DocumentFile.fromTreeUri(context, gameFolderUri) ?: return@withContext false
    val sourceName = context.contentResolver.query(sourceUri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "imported-mod.jar"
    if (!sourceName.endsWith(".jar", ignoreCase = true)) return@withContext false
    val modsDir = gameRoot.findFile("mods")?.takeIf { it.isDirectory } ?: gameRoot.createDirectory("mods") ?: return@withContext false
    val safeName = sourceName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_")
    val existing = modsDir.findFile(safeName)
    if (existing != null && !existing.delete()) return@withContext false
    val target = modsDir.createFile("application/java-archive", safeName) ?: return@withContext false
    context.contentResolver.openInputStream(sourceUri)?.use { input ->
        context.contentResolver.openOutputStream(target.uri, "w")?.use { output -> input.copyTo(output) } ?: return@withContext false
    } ?: return@withContext false
    true
}

private suspend fun downloadAndInstallMod(context: Context, gameFolderUri: Uri, projectId: String, gameVersion: String, loader: String): String = withContext(Dispatchers.IO) {
    val gameRoot = DocumentFile.fromTreeUri(context, gameFolderUri) ?: return@withContext "Game folder access expired. Choose it again."
    val modsDir = gameRoot.findFile("mods")?.takeIf { it.isDirectory } ?: gameRoot.createDirectory("mods") ?: return@withContext "Couldn't create mods folder."
    val gameVersions = java.net.URLEncoder.encode(JSONArray().put(gameVersion).toString(), "UTF-8")
    val loaders = java.net.URLEncoder.encode(JSONArray().put(loader).toString(), "UTF-8")
    val apiUrl = URL("https://api.modrinth.com/v2/project/" + projectId + "/version?game_versions=" + gameVersions + "&loaders=" + loaders)
    val api = (apiUrl.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "AliveLauncher/0.3.0")
        connectTimeout = 15000
        readTimeout = 20000
    }
    val versions = try { JSONArray(api.inputStream.bufferedReader().use { it.readText() }) } finally { api.disconnect() }
    if (versions.length() == 0) return@withContext "No " + loader + " build found for Minecraft " + gameVersion + "."
    val files = versions.getJSONObject(0).getJSONArray("files")
    if (files.length() == 0) return@withContext "Modrinth returned no downloadable file."
    var chosen = files.getJSONObject(0)
    for (i in 0 until files.length()) if (files.getJSONObject(i).optBoolean("primary")) { chosen = files.getJSONObject(i); break }
    val filename = chosen.optString("filename")
    val downloadUrl = chosen.optString("url")
    if (!filename.endsWith(".jar", true) || !downloadUrl.startsWith("https://")) return@withContext "Modrinth did not return a valid JAR."
    val safeName = filename.replace(Regex("[^A-Za-z0-9._ -]"), "_")
    val existing = modsDir.findFile(safeName)
    if (existing != null && !existing.delete()) return@withContext "Couldn't replace existing mod file."
    val target = modsDir.createFile("application/java-archive", safeName) ?: return@withContext "Couldn't create mod file."
    val connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "AliveLauncher/0.3.0")
        connectTimeout = 15000
        readTimeout = 30000
    }
    try {
        connection.inputStream.use { input ->
            context.contentResolver.openOutputStream(target.uri, "w")?.use { output -> input.copyTo(output) }
                ?: return@withContext "Couldn't write downloaded mod."
        }
    } catch (e: Exception) {
        target.delete()
        throw e
    } finally { connection.disconnect() }
    "Installed " + safeName + " into mods/. Restart Minecraft to load it."
}

private suspend fun searchMods(query: String): List<ModHit> = withContext(Dispatchers.IO) {
    val encoded = java.net.URLEncoder.encode(query, "UTF-8")
    val connection = (URL("https://api.modrinth.com/v2/search?query=" + encoded + "&facets=%5B%5B%22project_type%3Amod%22%5D%5D&limit=20").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "AliveLauncher/0.2.0")
        connectTimeout = 12000
        readTimeout = 12000
    }
    try {
        val hits = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getJSONArray("hits")
        (0 until hits.length()).map { i ->
            val item = hits.getJSONObject(i)
            ModHit(item.optString("title"), item.optString("author"), item.optString("description"), item.optString("project_id"))
        }
    } finally { connection.disconnect() }
}

private suspend fun getReleases(): List<GameVersion> = withContext(Dispatchers.IO) {
    val connection = (URL("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("User-Agent", "AliveLauncher/0.2.0")
        connectTimeout = 15000
        readTimeout = 15000
    }
    try {
        val entries = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getJSONArray("versions")
        (0 until entries.length()).mapNotNull { i ->
            val item = entries.getJSONObject(i)
            if (item.optString("type") == "release") GameVersion(item.optString("id")) else null
        }
    } finally { connection.disconnect() }
}

 
@Composable
private fun CosmicBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "cosmic-motion")
    val drift by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "nebula-drift"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "nebula-pulse"
    )
    val stars = remember {
        List(115) { i ->
            val x = ((i * 73 + 19) % 997) / 997f
            val y = ((i * 139 + 47) % 991) / 991f
            val radius = if (i % 13 == 0) 2.0f else if (i % 4 == 0) 1.25f else 0.65f
            Triple(x, y, radius)
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shift = drift * w * 0.16f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x663F168A), Color(0x22210B4D), Color.Transparent),
                center = Offset(w * (0.18f + drift * 0.12f), h * 0.28f),
                radius = w * 0.62f * pulse
            ),
            radius = w * 0.62f,
            center = Offset(w * (0.18f + drift * 0.12f), h * 0.28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x554A1A9B), Color(0x18220C4A), Color.Transparent),
                center = Offset(w * (0.82f - drift * 0.10f), h * 0.82f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * (0.82f - drift * 0.10f), h * 0.82f)
        )
        stars.forEachIndexed { index, star ->
            val twinkle = 0.35f + 0.65f * ((sin((drift * 6.283f + index) * 2f) + 1f) / 2f)
            val x = (star.first * w + shift * (if (index % 2 == 0) 1f else -0.35f)).mod(w)
            val y = (star.second * h + sin(drift * 6.283f + index) * 3f).mod(h)
            drawCircle(
                color = Color(0xFFE9DFFF).copy(alpha = twinkle * if (index % 13 == 0) 0.92f else 0.52f),
                radius = star.third * if (index % 13 == 0) pulse else 1f,
                center = Offset(x, y)
            )
        }
        drawArc(
            color = Color(0x287D50C9),
            startAngle = 205f + drift * 8f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = Offset(w * 0.63f, h * 0.08f),
            size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.72f),
            style = Stroke(width = 1.2f)
        )
    }
}
