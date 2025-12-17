package com.psabhishek26.camera.domain.usecase

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.camera.video.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlin.math.abs

sealed class VideoRecordingState {
    object Idle : VideoRecordingState()
    data class Recording(val duration: Long) : VideoRecordingState()
    data class Paused(val duration: Long) : VideoRecordingState()
    data class Finalized(val uri: Uri) : VideoRecordingState()
    data class Error(val message: String) : VideoRecordingState()
}

class RecordVideoUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var activeRecording: Recording? = null

    fun startRecording(videoCapture: VideoCapture<Recorder>): Flow<VideoRecordingState> = callbackFlow {
        val listenerExecutor = Executors.newSingleThreadExecutor()

        val fileName = "VID_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "DCIM/Camera")
        }

        val mediaStoreOutput = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        )
            .setContentValues(contentValues)
            .build()

        val pendingRecording = videoCapture.output
            .prepareRecording(context, mediaStoreOutput)

        var lastEmittedDuration = -1L

        activeRecording = try {
            if (hasAudioPermission()) {
                pendingRecording.withAudioEnabled()
            } else {
                pendingRecording
            }
        } catch (e: SecurityException) {
            pendingRecording
        }.start(listenerExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    trySend(VideoRecordingState.Recording(0))
                }

                is VideoRecordEvent.Status -> {
                    val durationMs = event.recordingStats.recordedDurationNanos / 1_000_000

                    if (abs(durationMs - lastEmittedDuration) >= 100) {
                        trySend(VideoRecordingState.Recording(durationMs))
                        lastEmittedDuration = durationMs
                    }
                }

                is VideoRecordEvent.Pause -> {
                    val durationMs = event.recordingStats.recordedDurationNanos / 1_000_000
                    trySend(VideoRecordingState.Paused(durationMs))
                }

                is VideoRecordEvent.Resume -> {
                    val durationMs = event.recordingStats.recordedDurationNanos / 1_000_000
                    trySend(VideoRecordingState.Recording(durationMs))
                }

                is VideoRecordEvent.Finalize -> {
                    val outputUri = event.outputResults.outputUri
                    val error = event.error

                    if (event.hasError()) {
                        if (error == VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA) {
                            trySend(VideoRecordingState.Error("No video data recorded"))
                        } else {
                            // Recover partial video if possible, otherwise error
                            if (outputUri != Uri.EMPTY) {
                                trySend(VideoRecordingState.Finalized(outputUri))
                            } else {
                                trySend(VideoRecordingState.Error("Video capture failed: ${getErrorString(error)}"))
                            }
                        }
                    } else {
                        trySend(VideoRecordingState.Finalized(outputUri))
                    }
                    close()
                }
            }
        }

        awaitClose {
            activeRecording?.stop()
            activeRecording = null
            listenerExecutor.shutdown()
        }
    }

    fun stopRecording() {
        activeRecording?.stop()
    }

    fun pauseRecording() {
        activeRecording?.pause()
    }

    fun resumeRecording() {
        activeRecording?.resume()
    }

    private fun hasAudioPermission(): Boolean {
        return androidx.core.content.PermissionChecker.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == androidx.core.content.PermissionChecker.PERMISSION_GRANTED
    }

    private fun getErrorString(error: Int): String {
        return when (error) {
            VideoRecordEvent.Finalize.ERROR_ENCODING_FAILED -> "Encoding failed"
            VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED -> "Size limit reached"
            VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE -> "Insufficient storage"
            VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA -> "No valid data"
            VideoRecordEvent.Finalize.ERROR_RECORDER_ERROR -> "Recorder error"
            VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE -> "Source inactive"
            else -> "Unknown error"
        }
    }
}