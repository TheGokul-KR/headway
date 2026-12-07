package com.smartwheelchair.control.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartwheelchair.control.dashboard.AppMode
import com.smartwheelchair.control.dashboard.DashboardViewModel
import com.smartwheelchair.control.headpose.HeadSensitivity
import com.smartwheelchair.control.transport.PiEndpoint
import com.smartwheelchair.control.transport.PiLinkPhase
import com.smartwheelchair.control.transport.PiProtocol
import com.smartwheelchair.control.ui.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PiSetupScreen(model: DashboardViewModel, onBack: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val link by model.connection.collectAsStateWithLifecycle()
    var host by rememberSaveable { mutableStateOf(state.savedHost) }
    var port by rememberSaveable { mutableStateOf(state.savedPort) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val endpoint = PiEndpoint.parse(host, port)
    val context = LocalContext.current
    val version = remember(context) {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }

    ConsolePage {
        TextButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Dashboard")
        }
        Text("Raspberry Pi setup", style = MaterialTheme.typography.headlineLarge)
        SupportText("Join the same local network as your Pi, then enter its IP address or hostname and the bridge port.")

        ConsoleCard {
            Text("Bridge address", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                host, { host = it }, Modifier.fillMaxWidth(),
                label = { Text("Pi IP address or hostname") },
                placeholder = { Text("headway-pi.local") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
            )
            OutlinedTextField(
                port, { port = it }, Modifier.fillMaxWidth(),
                label = { Text("TCP port") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            if (attempted && endpoint == null) {
                SupportText("Enter a host and a port between 1 and 65535.", color = MaterialTheme.colorScheme.error)
            }
            if (state.mode == AppMode.DEMO) {
                SupportText("Demo Mode keeps the Pi connection off.")
                Button(onClick = { model.selectMode(AppMode.TELEMETRY) }) { Text("Use live telemetry") }
            } else {
                Button(
                    onClick = {
                        attempted = true
                        endpoint?.let { model.connect(it) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) { Text(if (link.phase == PiLinkPhase.DISCONNECTED) "Save and connect" else "Apply and reconnect") }
                if (link.phase != PiLinkPhase.DISCONNECTED) {
                    TextButton(onClick = model::disconnect) { Text("Disconnect") }
                }
            }
        }

        ConsoleCard {
            StatusLine("Connection", link.phase.label, link.phase.tint)
            link.endpoint?.let { StatusLine("Address", it.display) }
            link.note?.let { SupportText(it) }
            StatusLine("Bridge protocol", "v${PiProtocol.VERSION}")
            StatusLine("App version", version)
        }

        ConsoleCard {
            Text("Head-pose sensitivity", style = MaterialTheme.typography.titleMedium)
            SupportText("Choose how far to move your head before the app detects a direction.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (sensitivity in HeadSensitivity.entries) {
                    FilterChip(
                        selected = state.sensitivity == sensitivity,
                        onClick = { model.setSensitivity(sensitivity) },
                        label = { Text(sensitivity.title) }
                    )
                }
            }
        }
    }
}
