package com.smartwheelchair.control.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartwheelchair.control.dashboard.DashboardViewModel
import com.smartwheelchair.control.ui.components.*
import com.smartwheelchair.control.ui.theme.AccentCyan
import com.smartwheelchair.control.ui.theme.AppBackground
import com.smartwheelchair.control.ui.theme.AppDivider
import com.smartwheelchair.control.ui.theme.StatusAmber
import com.smartwheelchair.control.ui.theme.TextSecondary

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

    Scaffold(
        containerColor = AppBackground,
        bottomBar = { ContinueToDashboard(onContinue) }
    ) { padding ->
        ConsolePage(Modifier.padding(padding)) {
            Brand()
            Column(
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Device check", style = MaterialTheme.typography.headlineLarge)
                SupportText("Review your phone and wheelchair connection. The dashboard also works offline.")
            }
            ConsoleCard {
                CheckSectionTitle(Icons.Outlined.PhoneAndroid, "Phone access")
                StatusLine("Camera", snapshot.camera.label, snapshot.camera.tint)
                StatusLine("Microphone", snapshot.microphone.label, snapshot.microphone.tint)
                StatusLine("Local Wi-Fi", if (snapshot.wifiConnected) "Connected" else "Not connected",
                    if (snapshot.wifiConnected) AccentCyan else TextSecondary)
                if (snapshot.missingPermissions.isNotEmpty()) {
                    HorizontalDivider(color = AppDivider)
                    SupportText("With permission, the camera and supported on-device voice recognition start on the dashboard.")
                    OutlinedButton(onClick = { permissions.launch(snapshot.missingPermissions.toTypedArray()) }) {
                        Text("Allow access")
                    }
                }
            }
            ConsoleCard {
                CheckSectionTitle(Icons.Outlined.Router, "Wheelchair connection")
                StatusLine("Raspberry Pi", link.phase.label, link.phase.tint)
                val controllerConnected = link.telemetry?.esp32Connected
                StatusLine("ESP32-S3", when (controllerConnected) {
                    true -> "Connected"
                    false -> "Disconnected"
                    null -> "Unknown"
                }, if (controllerConnected == true) AccentCyan else TextSecondary)
                HorizontalDivider(color = AppDivider)
                StatusLine("Control session", "Inactive")
                StatusLine("Sensor health", "Unknown")
                StatusLine("Motor controller", "Unknown")
                StatusLine("Physical emergency stop", "Unknown")
            }
        }
    }
}

@Composable
private fun CheckSectionTitle(icon: ImageVector, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = AccentCyan)
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ContinueToDashboard(onContinue: () -> Unit) {
    Surface(color = AppBackground) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(color = AppDivider)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp).heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Open dashboard")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
    }
}

private enum class PhoneAccess(val label: String) {
    ALLOWED("Allowed"), REQUIRED("Permission required"), UNAVAILABLE("Unavailable");

    val tint
        get() = when (this) {
            ALLOWED -> AccentCyan
            REQUIRED -> StatusAmber
            UNAVAILABLE -> TextSecondary
        }
}

private data class DeviceSnapshot(
    val camera: PhoneAccess,
    val microphone: PhoneAccess,
    val wifiConnected: Boolean,
    val missingPermissions: List<String>
)

private fun inspectDevice(context: Context): DeviceSnapshot {
    val camera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val microphone = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    val missing = mutableListOf<String>()
    fun status(available: Boolean, permission: String): PhoneAccess = when {
        !available -> PhoneAccess.UNAVAILABLE
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> PhoneAccess.ALLOWED
        else -> {
            missing += permission
            PhoneAccess.REQUIRED
        }
    }
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val capabilities = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
    val wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    return DeviceSnapshot(
        camera = status(camera, Manifest.permission.CAMERA),
        microphone = status(microphone, Manifest.permission.RECORD_AUDIO),
        wifiConnected = wifi,
        missingPermissions = missing
    )
}
