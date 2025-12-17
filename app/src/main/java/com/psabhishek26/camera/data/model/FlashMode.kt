package com.psabhishek26.camera.data.model

import androidx.camera.core.ImageCapture

enum class FlashMode(val value: Int) {
    OFF(ImageCapture.FLASH_MODE_OFF),
    ON(ImageCapture.FLASH_MODE_ON),
    AUTO(ImageCapture.FLASH_MODE_AUTO);

    companion object {
        fun fromValue(value: Int): FlashMode {
            return entries.find { it.value == value } ?: OFF
        }
    }

    fun next(): FlashMode {
        return when (this) {
            OFF -> ON
            ON -> AUTO
            AUTO -> OFF
        }
    }
}