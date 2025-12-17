package com.psabhishek26.camera.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class MediaItem(
    val id: Long,
    val uri: String,
    val displayName: String,
    val dateAdded: Long,
    val mimeType: String,
    val duration: Long = 0,
    val size: Long = 0
) : Parcelable {
    val isVideo: Boolean
        get() = mimeType.startsWith("video/")

    val isImage: Boolean
        get() = mimeType.startsWith("image/")
}