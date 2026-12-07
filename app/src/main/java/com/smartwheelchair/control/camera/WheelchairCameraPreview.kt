package com.smartwheelchair.control.camera

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smartwheelchair.control.headpose.HeadNeutral
import com.smartwheelchair.control.headpose.HeadPoseAnalyzer
import com.smartwheelchair.control.headpose.HeadPoseResult
import com.smartwheelchair.control.headpose.HeadSensitivity

@Composable
fun WheelchairCameraPreview(
    rear: Boolean,
    neutral: HeadNeutral,
    sensitivity: HeadSensitivity,
    onHeadPose: (HeadPoseResult) -> Unit,
    onStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val currentNeutral by rememberUpdatedState(neutral)
    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentPose by rememberUpdatedState(onHeadPose)
    val currentStatus by rememberUpdatedState(onStatus)
    val view = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    AndroidView(factory = { view }, modifier = modifier)

    DisposableEffect(view, lifecycle, rear) {
        val owner = lifecycle
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val useCases = mutableListOf<UseCase>()
        var provider: ProcessCameraProvider? = null
        var analyzer: HeadPoseAnalyzer? = null
        var disposed = false

        future.addListener({
            if (!disposed) {
                try {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    val selector = if (rear) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                    if (!cameraProvider.hasCamera(selector)) {
                        currentStatus(if (rear) "Rear camera unavailable" else "Front camera unavailable")
                    } else {
                        useCases += Preview.Builder().build().apply { setSurfaceProvider(view.surfaceProvider) }
                        if (!rear) {
                            val detector = HeadPoseAnalyzer({ currentNeutral }, { currentSensitivity }) { frame ->
                                if (!disposed) currentPose(frame)
                            }
                            analyzer = detector
                            useCases += ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build().apply { setAnalyzer(executor, detector) }
                        }
                        cameraProvider.bindToLifecycle(owner, selector, *useCases.toTypedArray())
                        currentStatus(if (rear) "Rear preview" else "Front preview · on-device analysis")
                    }
                } catch (_: Exception) {
                    currentStatus("Camera could not start")
                }
            }
        }, executor)

        onDispose {
            disposed = true
            useCases.filterIsInstance<ImageAnalysis>().forEach { it.clearAnalyzer() }
            provider?.unbind(*useCases.toTypedArray())
            analyzer?.close()
        }
    }
}
