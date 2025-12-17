package com.psabhishek26.camera.util

import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture

data class CameraState(
    val imageCapture: ImageCapture? = null,
    val videoCapture: VideoCapture<Recorder>? = null,
    val preview: Preview? = null,
    val cameraProvider: ProcessCameraProvider? = null,
    val camera: Camera? = null,
    val isInitialized: Boolean = false
)