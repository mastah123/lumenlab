package com.lumenlab.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.RawOn
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Tonality
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.collectAsState
import com.lumenlab.app.camera.ProcessQueue
import com.lumenlab.app.camera.QueueState
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumenlab.app.camera.AppSettings
import com.lumenlab.app.camera.CameraInfo
import com.lumenlab.app.camera.CaptureLog
import com.lumenlab.app.camera.DeviceProfile
import com.lumenlab.app.camera.Thermal
import com.lumenlab.app.camera.assessReadiness
import com.lumenlab.app.camera.bestBackLimit
import com.lumenlab.app.camera.describe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The MORE tab: a grid of the other camera modes and the tools, like a phone camera's MORE page, then the phone check. */
@Composable
fun MoreScreen(
    cameras: List<CameraInfo>,
    profile: DeviceProfile,
    settings: AppSettings,
    onOpenGallery: () -> Unit,
    onOpenStack: () -> Unit,
    onOpenTester: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenSky: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onMode: (Mode) -> Unit,
    tabs: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val readiness = remember(cameras) { assessReadiness(cameras) }
    val best = remember(profile) { profile.bestBackLimit() }
    var captures by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        captures = withContext(Dispatchers.IO) { CaptureLog.sessions(context).size }
    }
    val thermal by rememberThermal(5000L)
    val rawStates = profile.cameras.filter { it.facing == "Back" }.mapNotNull { it.rawVerified }
    val rawText = when {
        rawStates.any { it } -> "Passed"
        rawStates.isNotEmpty() -> "Failed"
        else -> "Not tested"
    }
    val cardColors = CardDefaults.cardColors(containerColor = colors.surface)

    Scaffold(containerColor = colors.background) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("Lumenlab", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Version ${profile.appVersion.ifEmpty { "unknown" }}", style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, "Settings") }
                        TempChip(thermal, Thermal.level(thermal, settings.tempPreset)) {}
                    }
                }

                val queued by ProcessQueue.items.collectAsState()
                val waiting = queued.count { it.state == QueueState.Waiting || it.state == QueueState.Running }
                val items = listOf(
                    GridItem(Icons.Filled.Queue, if (waiting == 0) "QUEUE" else "QUEUE ($waiting)", onOpenQueue),
                    GridItem(Icons.Filled.Panorama, "PANO") { onMode(Mode.Pano) },
                    GridItem(Icons.Filled.FilterNone, "DOUBLE") { onMode(Mode.DoubleExp) },
                    GridItem(Icons.Filled.ZoomIn, "SUPER") { onMode(Mode.Super) },
                    GridItem(Icons.Filled.CenterFocusStrong, "FOCUS") { onMode(Mode.Focus) },
                    GridItem(Icons.Filled.HdrOn, "HDR") { onMode(Mode.Hdr) },
                    GridItem(Icons.Filled.Brightness3, "MOON") { onMode(Mode.Moon) },
                    GridItem(Icons.Filled.Brush, "PAINT") { onMode(Mode.Paint) },
                    GridItem(Icons.Filled.AutoAwesome, "MILKY WAY") { onMode(Mode.Milky) },
                    GridItem(Icons.Filled.Bolt, "METEOR") { onMode(Mode.Meteor) },
                    GridItem(Icons.Filled.Tonality, "FLAT FRAMES") { onMode(Mode.Flat) },
                    GridItem(Icons.Filled.Timelapse, "TIME-LAPSE") { onMode(Mode.Lapse) },
                    GridItem(Icons.Filled.RawOn, "RAW STACK") { onMode(Mode.RawStack) },
                    GridItem(Icons.Filled.PhotoLibrary, "GALLERY", onOpenGallery),
                    GridItem(Icons.Filled.Layers, if (captures == 0) "STUDIO" else "STUDIO ($captures)", onOpenStack),
                    GridItem(Icons.Filled.NightsStay, "MOON AND SKY", onOpenSky),
                    GridItem(Icons.Filled.Schedule, "PLANNER", onOpenPlanner),
                    GridItem(Icons.Filled.PhotoCamera, "TESTER", onOpenTester),
                    GridItem(Icons.Filled.Settings, "SETTINGS", onOpenSettings),
                )
                items.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        row.forEach { item ->
                            Column(
                                modifier = Modifier.weight(1f).clickable(onClick = item.onClick).padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(item.icon, null, tint = colors.onBackground, modifier = Modifier.size(34.dp))
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    color = colors.onBackground,
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Phone check", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        StatusRow("Manual control", readiness.title)
                        StatusRow("Exposure", best?.describe() ?: "Not tested")
                        StatusRow("RAW capture", rawText)
                        StatusRow("Live stacking", profile.liveTest?.verdict ?: "Not tested")
                        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            Icon(Icons.Filled.Science, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tests and settings")
                        }
                    }
                }
            }
            tabs()
        }
    }
}

private class GridItem(val icon: ImageVector, val label: String, val onClick: () -> Unit)

@Composable
private fun StatusRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(0.4f), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        Text(value, modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.bodyMedium)
    }
}
