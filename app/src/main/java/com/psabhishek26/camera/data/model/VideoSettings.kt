package com.psabhishek26.camera.data.model

import androidx.camera.video.Quality

enum class VideoResolution(val quality: Quality, val label: String, val pixelCount: Int) {
    SD(Quality.SD, "480p", 720 * 480),
    HD(Quality.HD, "720p", 1280 * 720),
    FHD(Quality.FHD, "1080p", 1920 * 1080),
    UHD(Quality.UHD, "4K", 3840 * 2160)
}

enum class VideoFrameRate(val value: Int, val label: String) {
    FPS_30(30, "30 fps"),
    FPS_60(60, "60 fps")
}

data class VideoConfig(
    val resolution: VideoResolution,
    val frameRate: VideoFrameRate
)