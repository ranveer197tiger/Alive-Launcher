package com.alivemc.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class ControlButton(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val size: Float,
    val enabled: Boolean = true
)

private val defaultControls = listOf(
    ControlButton("joystick", "MOVE", 0.04f, 0.58f, 72f),
    ControlButton("jump", "JUMP", 0.78f, 0.43f, 54f),
    ControlButton("sneak", "SNEAK", 0.66f, 0.67f, 46f),
    ControlButton("sprint", "SPRINT", 0.04f, 0.43f, 46f),
    ControlButton("attack", "ATTACK", 0.80f, 0.67f, 54f),
    ControlButton("use", "USE", 0.65f, 0.43f, 46f)
)

fun loadControlButtons(raw: String?): List<ControlButton> = try {
    if (raw.isNullOrBlank()) defaultControls else decodeControlButtons(raw).ifEmpty { defaultControls }
} catch (_: Exception) { defaultControls }

fun encodeControlButtons(buttons: List<ControlButton>): String {
    val array = JSONArray()
    buttons.forEach { b ->
        array.put(JSONObject().put("id", b.id).put("label", b.label)
            .put("x", b.x.toDouble()).put("y", b.y.toDouble())
            .put("size", b.size.toDouble()).put("enabled", b.enabled))
    }
    return JSONObject().put("format", "alive-controls-v1").put("buttons", array).toString(2)
}

fun decodeControlButtons(raw: String): List<ControlButton> {
    val root = JSONObject(raw)
    require(root.optString("format") == "alive-controls-v1") { "Unsupported layout format" }
    val array = root.getJSONArray("buttons")
    require(array.length() in 1..24) { "Invalid button count" }
    return (0 until array.length()).map { i ->
        val item = array.getJSONObject(i)
        val id = item.getString("id").take(32)
        val label = item.getString("label").take(12)
        ControlButton(
            id = id, label = label,
            x = item.optDouble("x", 0.5).toFloat().coerceIn(0f, 0.88f),
            y = item.optDouble("y", 0.5).toFloat().coerceIn(0f, 0.82f),
            size = item.optDouble("size", 52.0).toFloat().coerceIn(36f, 90f),
            enabled = item.optBoolean("enabled", true)
        )
    }
}

@Composable
fun ControlsPage(
    modifier: Modifier,
    buttons: List<ControlButton>,
    onButtonsChange: (List<ControlButton>) -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    var selectedId by remember { mutableStateOf(buttons.firstOrNull()?.id ?: "jump") }
    val selected = buttons.firstOrNull { it.id == selectedId } ?: buttons.firstOrNull()
    val accent = Color(0xFFB98AFF)
    val panel = Color(0xCC211438)
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("TOUCH CONTROLS", fontSize = 23.sp, color = Color.White)
            Text("Build and save your own mobile layout.", color = Color(0xFFB8B6C8), fontSize = 12.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LAYOUT PREVIEW", color = accent, fontSize = 11.sp)
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().height(250.dp)
                            .background(Color(0xFF0B0A13), RoundedCornerShape(14.dp))
                    ) {
                        Text("MINECRAFT SCREEN", Modifier.align(Alignment.TopCenter).padding(top = 10.dp), color = Color(0xFF777184), fontSize = 9.sp)
                        buttons.filter { it.enabled }.forEach { control ->
                            Box(
                                Modifier.offset(x = maxWidth * control.x, y = maxHeight * control.y)
                                    .size(control.size.dp)
                                    .background(
                                        if (control.id == selectedId) Color(0xCC874BEA) else Color(0xAA383044),
                                        if (control.id == "joystick") CircleShape else RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedId = control.id },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(control.label, color = Color.White, fontSize = 9.sp)
                            }
                        }
                    }
                    Text("Tap a control in the preview or select it below.", color = Color(0xFFB8B6C8), fontSize = 10.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("BUTTONS", color = accent, fontSize = 11.sp)
                    buttons.forEach { control ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = control.enabled,
                                onCheckedChange = { checked ->
                                    onButtonsChange(buttons.map { if (it.id == control.id) it.copy(enabled = checked) else it })
                                }
                            )
                            Text(control.label, Modifier.weight(1f), color = Color.White)
                            TextButton(onClick = { selectedId = control.id }) { Text(if (selectedId == control.id) "EDITING" else "EDIT") }
                            IconButton(onClick = {
                                if (buttons.size > 1) onButtonsChange(buttons.filterNot { it.id == control.id })
                            }) { Text("×", color = Color(0xFFFF9292), fontSize = 20.sp) }
                        }
                    }
                    var addMenu by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { addMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("ADD BUTTON")
                        }
                        DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                            listOf("JUMP", "SNEAK", "SPRINT", "ATTACK", "USE", "INVENTORY", "DROP").forEach { label ->
                                DropdownMenuItem(text = { Text(label) }, onClick = {
                                    val id = label.lowercase()
                                    val updated = if (buttons.any { it.id == id }) buttons else buttons + ControlButton(id, label, 0.45f, 0.5f, 50f)
                                    onButtonsChange(updated.take(24))
                                    selectedId = id
                                    addMenu = false
                                })
                            }
                        }
                    }
                }
            }
        }
        if (selected != null) item {
            Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EDIT ${selected.label}", color = accent, fontSize = 11.sp)
                    Text("Horizontal position: ${(selected.x * 100).toInt()}%")
                    Slider(value = selected.x, onValueChange = { v -> onButtonsChange(buttons.map { if (it.id == selected.id) it.copy(x = v) else it }) }, valueRange = 0f..0.88f)
                    Text("Vertical position: ${(selected.y * 100).toInt()}%")
                    Slider(value = selected.y, onValueChange = { v -> onButtonsChange(buttons.map { if (it.id == selected.id) it.copy(y = v) else it }) }, valueRange = 0f..0.82f)
                    Text("Button size: ${selected.size.toInt()} dp")
                    Slider(value = selected.size, onValueChange = { v -> onButtonsChange(buttons.map { if (it.id == selected.id) it.copy(size = v) else it }) }, valueRange = 36f..90f)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileUpload, null); Spacer(Modifier.width(5.dp)); Text("IMPORT")
                }
                Button(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(5.dp)); Text("EXPORT")
                }
            }
            Text("Layouts use Alive Controls JSON (alive-controls-v1). Import and export share the complete button positions, sizes and visibility.", color = Color(0xFFB8B6C8), fontSize = 10.sp)
        }
        item {
            Text("ENGINE NOTE: this editor saves layout presets in Alive Launcher. The current project opens a separate Pojav game engine, so these controls will not appear in-game until the engine is connected to this layout format.", color = Color(0xFFFFD18A), fontSize = 11.sp)
        }
    }
}
