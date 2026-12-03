package com.lumenlab.app.ui

import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumenlab.app.camera.CameraInfo
import com.lumenlab.app.camera.ExposureProbe
import com.lumenlab.app.camera.ProbeDepth
import com.lumenlab.app.camera.ProbeResult
import com.lumenlab.app.camera.manualHonored
import com.lumenlab.app.camera.ProfileStore
import com.lumenlab.app.camera.RequestMode
import com.lumenlab.app.camera.VerifiedLimit

/**
 * Finds the longest exposure each rear camera really allows. It runs by itself the first time the camera can be
 * used, before any camera screen opens the camera, and the result is stored. Skipping it asks again next time.
 */
@Composable
fun CalibrationScreen(
    cameras: List<CameraInfo>,
    onDone: (Map<String, VerifiedLimit>) -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    var progress by remember { mutableStateOf("Starting") }

    // The screen stays on while the camera is being checked.
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(Unit) {
        val collected = mutableListOf<ProbeResult>()
        val targets = cameras.filter { it.facing == "Back" && !ProfileStore.checked(context, it.id) }
        for (camera in targets) {
            try {
                // A single still request is tried first, then full manual mode for phones that ignore it.
                var result = ExposureProbe.run(context, camera, ProbeDepth.Extended, RequestMode.Standard, true) { progress = it }
                if (!result.manualHonored) {
                    result = ExposureProbe.run(context, camera, ProbeDepth.Extended, RequestMode.ManualTemplate, true) { progress = it }
                }
                collected += result
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                // The camera could not be opened. It is not tried again, so the app never gets stuck on this screen.
            }
            ProfileStore.markChecked(context, camera.id)
        }
        onDone(ProfileStore.merge(context, collected))
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.background).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator()
        Text("Getting your camera ready", style = MaterialTheme.typography.titleLarge, color = colors.onBackground)
        Text(
            "Lumenlab is finding the longest exposure this camera allows. This happens once and takes up to two minutes. " +
                "Keep the phone still with the lens covered or pointed at something dark.",
            textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant,
        )
        Text(progress, textAlign = TextAlign.Center, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onSkip) { Text("Skip for now") }
    }
}
