package com.psabhishek26.camera.data.model

data class CameraCapabilities(
    val supportedResolutions: List<VideoResolution> = emptyList(),
    val supportedFrameRates: List<VideoFrameRate> = emptyList(),

    val minZoom: Float = 1f,
    val maxZoom: Float = 1f,

    val ultraWideZoom: Float? = null,
    val telephotoZooms: List<Float> = emptyList(),

    val hasMultipleLenses: Boolean = false
)
