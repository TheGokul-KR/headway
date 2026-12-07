package com.smartwheelchair.control.headpose

import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlin.math.abs

data class HeadNeutral(val yaw: Float = 0f, val pitch: Float = 0f)

enum class HeadSensitivity(val title: String, val yawDegrees: Float, val pitchDegrees: Float) {
    STEADY("Steady", 16f, 14f),
    BALANCED("Balanced", 12f, 10f),
    RESPONSIVE("Responsive", 9f, 8f)
}

class HeadPoseAnalyzer(
    private val neutral: () -> HeadNeutral,
    private val sensitivity: () -> HeadSensitivity,
    private val onResult: (HeadPoseResult) -> Unit
) : ImageAnalysis.Analyzer, AutoCloseable {
    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).build()
    )
    private var yaw = 0f
    private var pitch = 0f
    private var hasPose = false

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val image = imageProxy.image
        if (image == null) {
            imageProxy.close()
            lost()
            return
        }
        val input = InputImage.fromMediaImage(image, imageProxy.imageInfo.rotationDegrees)
        try {
            detector.process(input)
                .addOnSuccessListener { faces ->
                    val face = faces.singleOrNull()
                    if (face == null || face.boundingBox.width() < imageProxy.width * 0.12f ||
                        !face.headEulerAngleY.isFinite() || !face.headEulerAngleX.isFinite()
                    ) {
                        lost()
                    } else {
                        yaw = if (hasPose) yaw + 0.35f * (face.headEulerAngleY - yaw) else face.headEulerAngleY
                        pitch = if (hasPose) pitch + 0.35f * (face.headEulerAngleX - pitch) else face.headEulerAngleX
                        hasPose = true
                        val zero = neutral()
                        onResult(HeadPoseResult(classify(yaw - zero.yaw, pitch - zero.pitch), yaw, pitch))
                    }
                }
                .addOnFailureListener { lost() }
                .addOnCompleteListener { imageProxy.close() }
        } catch (_: IllegalStateException) {
            imageProxy.close()
            lost()
        }
    }

    private fun classify(yaw: Float, pitch: Float): HeadPoseState {
        val limits = sensitivity()
        if (abs(yaw) > limits.yawDegrees && abs(pitch) > limits.pitchDegrees) return HeadPoseState.UNKNOWN
        return when {
            pitch > limits.pitchDegrees -> HeadPoseState.UP
            pitch < -limits.pitchDegrees -> HeadPoseState.DOWN
            yaw > limits.yawDegrees -> HeadPoseState.LEFT
            yaw < -limits.yawDegrees -> HeadPoseState.RIGHT
            else -> HeadPoseState.CENTER
        }
    }

    private fun lost() {
        hasPose = false
        onResult(HeadPoseResult(HeadPoseState.UNKNOWN, 0f, 0f))
    }

    override fun close() = detector.close()
}
