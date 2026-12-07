package com.smartwheelchair.control.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartwheelchair.control.camera.WheelchairCameraPreview
import com.smartwheelchair.control.control.DemoScenario
import com.smartwheelchair.control.control.WheelchairCommand
import com.smartwheelchair.control.dashboard.AppMode
import com.smartwheelchair.control.dashboard.CameraFeed
import com.smartwheelchair.control.dashboard.DashboardUiState
import com.smartwheelchair.control.dashboard.DashboardViewModel
import com.smartwheelchair.control.headpose.HeadPoseState
import com.smartwheelchair.control.transport.PiLinkPhase
import com.smartwheelchair.control.transport.PiLinkState
import com.smartwheelchair.control.ui.components.*
import com.smartwheelchair.control.ui.theme.*
import com.smartwheelchair.control.voice.VoiceCommandManager
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(model: DashboardViewModel, onSetup: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val link by model.connection.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val voice = remember(context, model) { VoiceCommandManager(context, model::onVoiceResult, model::onVoiceState) }
    var requestedCamera by remember { mutableStateOf(CameraFeed.OFF) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) model.showCamera(requestedCamera)
        else model.onCameraNote("Camera permission was denied")
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed && model.state.value.demo.active) voice.start()
        else model.onVoiceState("Microphone permission was denied")
    }

    DisposableEffect(owner, voice) {
        val listener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                voice.stop()
                model.endDemo()
            }
        }
        owner.lifecycle.addObserver(listener)
        onDispose {
            owner.lifecycle.removeObserver(listener)
            voice.stop()
            model.leaveDashboard()
        }
    }
    LaunchedEffect(state.demo.active) {
        if (!state.demo.active) voice.stop()
    }

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            if (state.mode == AppMode.DEMO && state.demo.active) {
                DemoStopBar(onEnd = { model.endDemo() }, onEmergency = model::emergencyStop)
            }
        }
    ) { padding ->
        ConsolePage(Modifier.padding(padding)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Brand()
                IconButton(onClick = {
                    model.leaveDashboard()
                    voice.stop()
                    onSetup()
                }) { Icon(Icons.Outlined.Settings, "Raspberry Pi setup") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.mode == AppMode.TELEMETRY,
                    onClick = { model.selectMode(AppMode.TELEMETRY) },
                    label = { Text("Live telemetry") }
                )
                FilterChip(
                    selected = state.mode == AppMode.DEMO,
                    onClick = { model.selectMode(AppMode.DEMO) },
                    label = { Text("Demo Mode") }
                )
            }

            if (state.mode == AppMode.TELEMETRY) {
                LiveDashboard(link, state.savedHost.isNotBlank(), onSetup, model::reconnect, model::disconnect)
            } else {
                DemoDashboard(state, model) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                        == PackageManager.PERMISSION_GRANTED
                    ) voice.start() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            CameraPanel(state, model) { feed ->
                requestedCamera = feed
                if (feed == CameraFeed.OFF || ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED
                ) model.showCamera(feed) else cameraPermission.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

@Composable
private fun LiveDashboard(
    link: PiLinkState,
    saved: Boolean,
    onSetup: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val sample = link.telemetry
    ConsoleCard(color = AppSurfaceElevated) {
        Text(link.phase.label, color = link.phase.tint, style = MaterialTheme.typography.labelLarge)
        Text("Wheelchair monitor", style = MaterialTheme.typography.headlineMedium)
        SupportText(when (link.phase) {
            PiLinkPhase.DISCONNECTED -> "Connect a Raspberry Pi to view sensor and controller feedback."
            PiLinkPhase.RECEIVING -> "Showing feedback reported by the Pi bridge."
            else -> link.note ?: "Listening for fresh data from the Pi bridge."
        })
        if (link.phase == PiLinkPhase.DISCONNECTED) {
            Button(onClick = if (saved) onReconnect else onSetup, modifier = Modifier.heightIn(min = 50.dp)) {
                Text(if (saved) "Reconnect to Pi" else "Set up Raspberry Pi")
            }
            if (saved) TextButton(onClick = onSetup) { Text("Edit bridge address") }
        } else {
            link.endpoint?.let { SupportText(it.display) }
            TextButton(onClick = onDisconnect) { Text("Disconnect") }
        }
    }

    DistancePanel(listOf(sample?.leftDistanceCm, sample?.centerDistanceCm, sample?.rightDistanceCm))

    ConsoleCard {
        Text("Hardware status", style = MaterialTheme.typography.titleMedium)
        StatusLine("ESP32-S3", when (sample?.esp32Connected) {
            true -> "Connected"
            false -> "Disconnected"
            null -> "Unknown"
        })
        StatusLine("Reported safety", sample?.safetyState?.asLabel() ?: "Unknown",
            if (sample?.safetyState in setOf("STOP", "OBSTACLE", "EMERGENCY_STOP", "COMMUNICATION_FAULT"))
                StatusRed else TextSecondary)
        StatusLine("Reported movement", sample?.movement?.asLabel() ?: "Unknown")
        StatusLine("Physical emergency stop", "Unknown")
        StatusLine("Motor controller", "Unknown")
        StatusLine("Watchdog", "Unknown")
        StatusLine("Battery", sample?.batteryPercent?.let { "$it%" } ?: "Unknown")
        HorizontalDivider(color = AppDivider)
        SupportText("Live movement is disabled in this build. Try controls in Demo Mode.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DemoDashboard(state: DashboardUiState, model: DashboardViewModel, onListen: () -> Unit) {
    val demo = state.demo
    ConsoleCard(color = AppSurfaceElevated) {
        Text("Simulated telemetry", color = StatusAmber, style = MaterialTheme.typography.labelLarge)
        Text("Try HEADWAY", style = MaterialTheme.typography.headlineMedium)
        SupportText("Explore the dashboard and recognition tools without connecting to hardware.")
        StatusLine("Session", if (demo.active) "Active demo" else "Inactive")
        StatusLine("Bridge", if (demo.scenario.online) "Simulated connection" else "Simulated disconnect")
        StatusLine("Requested action", demo.command.label, AccentCyan)
        SupportText(demo.status)
        if (demo.appStop) {
            OutlinedButton(onClick = model::resetDemoStop) { Text("Reset demo emergency stop") }
        } else if (!demo.active) {
            Button(onClick = model::startDemo, enabled = demo.canStart, modifier = Modifier.heightIn(min = 50.dp)) {
                Text("Start demo session")
            }
        }
    }

    DistancePanel(demo.scenario.distances, demo.scenario.zoneNames)

    ConsoleCard {
        Text("Demo scenarios", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (scenario in DemoScenario.entries) {
                FilterChip(
                    selected = demo.scenario == scenario,
                    onClick = { model.selectScenario(scenario) },
                    label = { Text(scenario.title) }
                )
            }
        }
    }

    ConsoleCard {
        Text("Voice input", style = MaterialTheme.typography.titleMedium)
        StatusLine("Microphone", state.voiceState)
        state.lastVoice?.takeIf { it.rawText.isNotBlank() }?.let {
            StatusLine("Heard", it.rawText)
            it.confidence?.let { value -> StatusLine("Confidence", "${(value * 100).roundToInt()}%") }
        }
        OutlinedButton(onClick = onListen, enabled = demo.active) {
            Icon(Icons.Rounded.Mic, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Speak a command")
        }
        SupportText(if (demo.active) "Or try a sample command." else "Start a demo session to try voice commands.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (command in listOf(WheelchairCommand.FORWARD, WheelchairCommand.LEFT,
                WheelchairCommand.RIGHT, WheelchairCommand.STOP)) {
                AssistChip(onClick = { model.sampleVoice(command) }, enabled = demo.active,
                    label = { Text(command.label) })
            }
        }
    }
}

@Composable
private fun DistancePanel(distances: List<Int?>, zones: List<String>? = null) {
    ConsoleCard {
        Text("Obstacle distances", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Left", "Centre", "Right").forEachIndexed { index, label ->
                val distance = distances[index]
                val detail = zones?.get(index) ?: if (distance == null) "Unknown" else "Reported"
                Surface(color = AppSurfaceElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SupportText(label)
                        Text(distance?.let { "$it cm" } ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace))
                        Text(detail, color = when (detail) {
                            "Obstacle" -> StatusRed
                            "Warning", "Unavailable" -> StatusAmber
                            "Clear" -> StatusGreen
                            else -> TextSecondary
                        }, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CameraPanel(state: DashboardUiState, model: DashboardViewModel, onCamera: (CameraFeed) -> Unit) {
    ConsoleCard {
        Text("Camera and head pose", style = MaterialTheme.typography.titleMedium)
        if (state.camera != CameraFeed.OFF) {
            WheelchairCameraPreview(
                rear = state.camera == CameraFeed.REAR,
                neutral = state.neutral,
                sensitivity = state.sensitivity,
                onHeadPose = model::onHeadPose,
                onStatus = model::onCameraNote,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp)).background(AppBackground)
            )
        }
        SupportText(state.cameraNote)
        if (state.camera == CameraFeed.FRONT) {
            val pose = state.pose
            StatusLine("Head pose", when (pose?.state) {
                null, HeadPoseState.UNKNOWN -> "Not tracked"
                HeadPoseState.CENTER -> "Centre"
                else -> pose.state.name.asLabel()
            })
            if (pose != null && pose.state != HeadPoseState.UNKNOWN) {
                SupportText("Yaw ${pose.yawDeg.roundToInt()}° · pitch ${pose.pitchDeg.roundToInt()}°")
            }
            state.calibrationNote?.let { SupportText(it, color = AccentCyan) }
            TextButton(onClick = model::calibrate, enabled = state.canCalibrate) {
                Text("Calibrate neutral position")
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.camera != CameraFeed.FRONT) OutlinedButton(onClick = { onCamera(CameraFeed.FRONT) }) {
                Text("Front camera")
            }
            if (state.camera != CameraFeed.REAR) OutlinedButton(onClick = { onCamera(CameraFeed.REAR) }) {
                Text("Rear camera")
            }
            if (state.camera != CameraFeed.OFF) TextButton(onClick = { onCamera(CameraFeed.OFF) }) {
                Text("Turn off")
            }
        }
    }
}

@Composable
private fun DemoStopBar(onEnd: () -> Unit, onEmergency: () -> Unit) {
    Surface(color = AppSurface, shadowElevation = 8.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Button(onClick = onEmergency, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = AppBackground)) {
                    Icon(Icons.Rounded.StopCircle, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Demo emergency stop")
                }
                TextButton(onClick = onEnd, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("End demo session")
                }
            }
        }
    }
}

private fun String.asLabel() = lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
