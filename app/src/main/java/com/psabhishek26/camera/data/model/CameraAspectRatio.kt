package com.psabhishek26.camera.data.model

enum class CameraAspectRatio(val ratio: String, val value: Float) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_1_1("1:1", 1f),
    RATIO_FULL("Full", 0f)
}