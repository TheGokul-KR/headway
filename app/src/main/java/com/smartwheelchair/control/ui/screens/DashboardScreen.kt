package com.smartwheelchair.control.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
    var resumed by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var cameraGranted by remember(context) { mutableStateOf(hasPermission(context, Manifest.permission.CAMERA)) }
    var microphoneGranted by remember(context) { mutableStateOf(hasPermission(context, Manifest.permission.RECORD_AUDIO)) }
    var requestedCamera by remember { mutableStateOf(CameraFeed.FRONT) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        cameraGranted = allowed
        if (allowed) model.showCamera(requestedCamera)
        else model.onCameraNote("Camera permission was denied")
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        microphoneGranted = allowed
    }

    DisposableEffect(owner, context, voice) {
        val listener = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    cameraGranted = hasPermission(context, Manifest.permission.CAMERA)
                    microphoneGranted = hasPermission(context, Manifest.permission.RECORD_AUDIO)
                    resumed = true
                }
                Lifecycle.Event.ON_PAUSE -> {
                    resumed = false
                    voice.stop()
                    model.leaveDashboard()
                }
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(listener)
        onDispose {
            owner.lifecycle.removeObserver(listener)
            voice.stop()
            model.leaveDashboard()
        }
    }
    val automaticVoiceAvailable = remember(voice, resumed) { voice.isContinuousAvailable() }
    LaunchedEffect(resumed, microphoneGranted, state.microphoneEnabled, automaticVoiceAvailable) {
        if (resumed && microphoneGranted && state.microphoneEnabled && automaticVoiceAvailable) {
            voice.startContinuous()
        } else {
            voice.stop()
        }
    }
    LaunchedEffect(state.demo.active, automaticVoiceAvailable) {
        if (!state.demo.active && !automaticVoiceAvailable) voice.stop()
    }
    val practicing = state.mode == AppMode.DEMO
    val returnToDashboard = { model.selectMode(AppMode.TELEMETRY) }
    BackHandler(enabled = practicing, onBack = returnToDashboard)
    val pageScroll = key(practicing) { rememberScrollState() }

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            if (practicing && state.demo.active) {
                DemoStopBar(onEnd = { model.endDemo() }, onEmergency = model::emergencyStop)
            }
        }
    ) { padding ->
        ConsolePage(Modifier.padding(padding), scrollState = pageScroll) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Brand()
                if (practicing) {
                    TextButton(onClick = returnToDashboard) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dashboard")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { model.selectMode(AppMode.DEMO) }) { Text("Practice") }
                        IconButton(onClick = {
                            model.leaveDashboard()
                            voice.stop()
                            onSetup()
                        }) { Icon(Icons.Outlined.Settings, "Raspberry Pi setup") }
                    }
                }
            }

            if (!practicing) {
                ConnectionOverview(link, state.savedHost.isNotBlank(), onSetup, model::reconnect, model::disconnect)
                val sample = link.telemetry
                DistancePanel(listOf(sample?.leftDistanceCm, sample?.centerDistanceCm, sample?.rightDistanceCm))
            } else {
                PracticeDashboard(state, model)
            }

            CameraPanel(state, model, cameraGranted, resumed) { feed ->
                requestedCamera = feed
                if (feed == CameraFeed.OFF || cameraGranted) model.showCamera(feed)
                else cameraPermission.launch(Manifest.permission.CAMERA)
            }
            VoicePanel(
                state, microphoneGranted, resumed, automaticVoiceAvailable,
                onChange = {
                    if (!microphoneGranted) {
                        model.setMicrophoneEnabled(true)
                        micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        if (state.microphoneEnabled) voice.stop()
                        model.setMicrophoneEnabled(!state.microphoneEnabled)
                    }
                },
                onSpeakOnce = voice::start
            )
            if (!practicing) HardwareStatus(link)
        }
    }
}

@Composable
private fun ConnectionOverview(
    link: PiLinkState,
    saved: Boolean,
    onSetup: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = AppSurfaceElevated,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, AppDivider)
    ) {
        Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFF153339), AppSurface)))) {
            SignalMark(Modifier.align(Alignment.TopEnd).padding(end = 15.dp, top = 16.dp).size(112.dp))
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AppBackground.copy(alpha = 0.54f),
                    contentColor = link.phase.tint
                ) {
                    Text(
                        "Raspberry Pi · ${link.phase.label}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text("Wheelchair dashboard", style = MaterialTheme.typography.headlineLarge)
                SupportText(when (link.phase) {
                    PiLinkPhase.DISCONNECTED -> "Connect your Pi to see obstacle distances and wheelchair status."
                    PiLinkPhase.RECEIVING -> "Showing sensor and hardware feedback reported by the Pi."
                    else -> link.note ?: "Waiting for fresh data from the Pi bridge."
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
                HorizontalDivider(color = AppDivider)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, null, Modifier.size(16.dp), tint = TextSecondary)
                    Text("Live movement disabled", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SignalMark(modifier: Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width * 0.50f, size.height * 0.74f)
        for (fraction in listOf(0.22f, 0.36f, 0.49f)) {
            val radius = size.minDimension * fraction
            drawArc(
                color = AccentCyan.copy(alpha = 0.19f),
                startAngle = 215f, sweepAngle = 110f, useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(1.5.dp.toPx())
            )
        }
        drawCircle(AccentCyan.copy(alpha = 0.30f), radius = size.minDimension * 0.043f, center = center)
    }
}

@Composable
private fun HardwareStatus(link: PiLinkState) {
    val sample = link.telemetry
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeDashboard(state: DashboardUiState, model: DashboardViewModel) {
    val demo = state.demo
    ConsoleCard(color = AppSurfaceElevated) {
        Text("Simulated telemetry", color = StatusAmber, style = MaterialTheme.typography.labelLarge)
        Text("Practice workspace", style = MaterialTheme.typography.headlineMedium)
        SupportText("Rehearse head and voice commands with the simulator.")
        StatusLine("Session", if (demo.active) "Active practice" else "Inactive")
        StatusLine("Bridge", if (demo.scenario.online) "Simulated connection" else "Simulated disconnect")
        StatusLine("Requested action", demo.command.label, AccentCyan)
        SupportText(demo.status)
        if (demo.appStop) {
            OutlinedButton(onClick = model::resetDemoStop) { Text("Reset simulated stop") }
        } else if (!demo.active) {
            Button(onClick = model::startDemo, enabled = demo.canStart, modifier = Modifier.heightIn(min = 50.dp)) {
                Text("Start practice session")
            }
        }
    }

    DistancePanel(demo.scenario.distances, demo.scenario.zoneNames)

    ConsoleCard {
        Text("Simulated conditions", style = MaterialTheme.typography.titleMedium)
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
        Text("Sample commands", style = MaterialTheme.typography.titleMedium)
        if (!demo.active) SupportText("Start a practice session to try these commands.")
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
private fun VoicePanel(
    state: DashboardUiState,
    permissionGranted: Boolean,
    resumed: Boolean,
    automaticAvailable: Boolean,
    onChange: () -> Unit,
    onSpeakOnce: () -> Unit
) {
    ConsoleCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Mic, null, Modifier.size(20.dp), tint = AccentCyan)
            Text("Voice commands", style = MaterialTheme.typography.titleMedium)
        }
        val status = when {
            !permissionGranted -> "Permission required"
            !state.microphoneEnabled -> "Paused"
            !resumed -> "Paused"
            !automaticAvailable && state.mode == AppMode.TELEMETRY -> "On-device service unavailable"
            !automaticAvailable && state.voiceState == "Microphone paused" -> "Manual voice only"
            else -> state.voiceState
        }
        StatusLine("Microphone", status)
        state.lastVoice?.let {
            StatusLine("Recognized command", it.command?.label.orEmpty())
            it.confidence?.let { value -> StatusLine("Confidence", "${(value * 100).roundToInt()}%") }
        }
        OutlinedButton(onClick = onChange) {
            Text(when {
                !permissionGranted -> "Allow microphone access"
                state.microphoneEnabled -> "Pause microphone"
                else -> "Enable microphone"
            })
        }
        if (!automaticAvailable && permissionGranted && state.microphoneEnabled && state.demo.active) {
            TextButton(onClick = onSpeakOnce, enabled = resumed) { Text("Speak a command") }
        }
    }
}

@Composable
private fun DistancePanel(distances: List<Int?>, zones: List<String>? = null) {
    ConsoleCard {
        Text("Obstacle sensors", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Left", "Centre", "Right").forEachIndexed { index, label ->
                val distance = distances[index]
                val detail = zones?.get(index) ?: if (distance == null) "Unknown" else "Reported"
                Surface(color = AppSurfaceElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SupportText(label)
                        Text(distance?.let { "$it cm" } ?: "—", color = TextPrimary,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace))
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
private fun CameraPanel(
    state: DashboardUiState,
    model: DashboardViewModel,
    permissionGranted: Boolean,
    resumed: Boolean,
    onCamera: (CameraFeed) -> Unit
) {
    ConsoleCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Videocam, null, Modifier.size(20.dp), tint = AccentCyan)
            Text("Camera and head pose", style = MaterialTheme.typography.titleMedium)
        }
        if (resumed && permissionGranted && state.camera != CameraFeed.OFF) {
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
        SupportText(when {
            !permissionGranted -> "Camera permission required"
            !resumed && state.camera != CameraFeed.OFF -> "Camera paused"
            else -> state.cameraNote
        })
        if (permissionGranted && resumed && state.camera == CameraFeed.FRONT) {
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
            if (!permissionGranted) {
                OutlinedButton(onClick = { onCamera(CameraFeed.FRONT) }) { Text("Allow camera access") }
            } else if (state.camera != CameraFeed.FRONT) OutlinedButton(onClick = { onCamera(CameraFeed.FRONT) }) {
                Text("Front camera")
            }
            if (permissionGranted && state.camera != CameraFeed.REAR) OutlinedButton(onClick = { onCamera(CameraFeed.REAR) }) {
                Text("Rear camera")
            }
            if (permissionGranted && state.camera != CameraFeed.OFF) TextButton(onClick = { onCamera(CameraFeed.OFF) }) {
                Text("Turn off")
            }
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
private fun DemoStopBar(onEnd: () -> Unit, onEmergency: () -> Unit) {
    Surface(color = AppSurface, shadowElevation = 8.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Button(onClick = onEmergency, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = AppBackground)) {
                    Icon(Icons.Rounded.StopCircle, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Simulated emergency stop")
                }
                TextButton(onClick = onEnd, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("End practice session")
                }
            }
        }
    }
}

private fun String.asLabel() = lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
