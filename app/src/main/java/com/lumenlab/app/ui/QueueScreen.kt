package com.lumenlab.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumenlab.app.camera.AppSettings
import com.lumenlab.app.camera.ProcessQueue
import com.lumenlab.app.camera.QueueItem
import com.lumenlab.app.camera.QueuePolicy
import com.lumenlab.app.camera.QueueSpeed
import com.lumenlab.app.camera.QueueState
import com.lumenlab.app.camera.RecentCapture
import com.lumenlab.app.camera.VideoStore

/** Shots waiting to be merged, saved or encoded in the background, and how hard the phone works on them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(settings: AppSettings, onSettings: (AppSettings) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val items by ProcessQueue.items.collectAsState()

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Queue") },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.onBackground),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "When a mode has taken its photos, the merging, saving and encoding go here and run in the background. " +
                    "The preview stays on, so you can shoot again. The progress also shows in a notification.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitle("Speed")
                    QueueSpeed.values().forEach { speed ->
                        OptionRow(
                            selected = settings.queueSpeed == speed,
                            title = speed.label,
                            detail = speed.detail,
                        ) { onSettings(settings.copy(queueSpeed = speed)) }
                    }
                }
            }

            SectionTitle("Shots")
            if (items.isEmpty()) {
                Text("Nothing in the queue.", color = colors.onSurfaceVariant)
            } else {
                items.asReversed().forEach { item -> QueueCard(item) { loc -> open(context, loc) } }
                if (items.any { it.state != QueueState.Waiting && it.state != QueueState.Running }) {
                    TextButton(onClick = { ProcessQueue.clearFinished() }) { Text("Clear finished") }
                }
            }
        }
    }
}

private fun open(context: android.content.Context, location: String) {
    if (location.endsWith(".mp4") || location.contains("/video/")) VideoStore.open(context, location)
    else RecentCapture.open(context, location)
}

@Composable
private fun QueueCard(item: QueueItem, onOpen: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(item.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    when (item.state) {
                        QueueState.Waiting -> "Waiting"
                        QueueState.Running -> "${QueuePolicy.percent(item.progress)}%"
                        QueueState.Done -> "Done"
                        QueueState.Failed -> "Failed"
                        QueueState.Cancelled -> "Cancelled"
                    },
                    color = if (item.state == QueueState.Failed) colors.error else colors.onSurfaceVariant,
                )
            }
            if (item.state == QueueState.Running) {
                LinearProgressIndicator(progress = item.progress.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
            }
            val detail = item.waitReason ?: item.label.ifBlank { item.message }
            if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            if (item.state == QueueState.Done || item.state == QueueState.Failed) {
                if (item.message.isNotBlank() && item.message != detail) {
                    Text(item.message, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.state == QueueState.Waiting || item.state == QueueState.Running) {
                    OutlinedButton(onClick = { ProcessQueue.cancel(item.id) }) { Text("Cancel") }
                }
                val loc = item.location
                if (item.state == QueueState.Done && loc != null) {
                    Button(onClick = { onOpen(loc) }) { Text("Open") }
                }
            }
        }
    }
}
