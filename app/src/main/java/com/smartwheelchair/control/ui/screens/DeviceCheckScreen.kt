package com.smartwheelchair.control.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartwheelchair.control.dashboard.DashboardViewModel
import com.smartwheelchair.control.ui.components.*

@Composable
fun DeviceCheckScreen(model: DashboardViewModel, onContinue: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val link by model.connection.collectAsStateWithLifecycle()
    var snapshot by remember(context) { mutableStateOf(inspectDevice(context)) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        snapshot = inspectDevice(context)
    }
    DisposableEffect(owner, context) {
        val listener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) snapshot = inspectDevice(context)
        }
        owner.lifecycle.addObserver(listener)
        onDispose { owner.lifecycle.removeObserver(listener) }
    }

    ConsolePage {
        Brand()
        Text("Device check", style = MaterialTheme.typography.headlineLarge)
        SupportText("You can open the dashboard offline. Camera and microphone access are optional for the demo.")
        ConsoleCard {
            Text("This phone", style = MaterialTheme.typography.titleMedium)
            StatusLine("Camera", snapshot.camera)
            StatusLine("Microphone", snapshot.microphone)
            StatusLine("Local Wi-Fi", snapshot.wifi)
            if (snapshot.missingPermissions.isNotEmpty()) {
                OutlinedButton(onClick = { permissions.launch(snapshot.missingPermissions.toTypedArray()) }) {
                    Text("Grant camera and microphone access")
                }
            }
        }
        ConsoleCard {
            Text("Wheelchair link", style = MaterialTheme.typography.titleMedium)
            StatusLine("Raspberry Pi", link.phase.label, link.phase.tint)
            StatusLine("ESP32-S3", when (link.telemetry?.esp32Connected) {
                true -> "Connected"
                false -> "Disconnected"
                null -> "Unknown"
            })
            StatusLine("Control session", "Inactive")
            StatusLine("Sensor health", "Unknown")
            StatusLine("Motor controller", "Unknown")
            StatusLine("Physical emergency stop", "Unknown")
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text("Open dashboard")
        }
    }
}

private data class DeviceSnapshot(
    val camera: String,
    val microphone: String,
    val wifi: String,
    val missingPermissions: List<String>
)

private fun inspectDevice(context: Context): DeviceSnapshot {
    val camera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val microphone = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    val missing = mutableListOf<String>()
    fun status(available: Boolean, permission: String): String = when {
        !available -> "Unavailable"
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> "Allowed"
        else -> {
            missing += permission
            "Permission required"
        }
    }
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val capabilities = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
    val wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    return DeviceSnapshot(
        camera = status(camera, Manifest.permission.CAMERA),
        microphone = status(microphone, Manifest.permission.RECORD_AUDIO),
        wifi = if (wifi) "Connected" else "Not connected",
        missingPermissions = missing
    )
}
