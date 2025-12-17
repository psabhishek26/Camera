package com.psabhishek26.camera.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.psabhishek26.camera.data.model.CameraAspectRatio
import com.psabhishek26.camera.data.model.CaptureMode
import com.psabhishek26.camera.data.model.FlashMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "camera_preferences")

class CameraPreferences(private val context: Context) {

    companion object {
        private val FLASH_MODE_KEY = stringPreferencesKey("flash_mode")
        private val CAPTURE_MODE_KEY = stringPreferencesKey("capture_mode")
        private val GRID_ENABLED_KEY = booleanPreferencesKey("grid_enabled")
        private val TIMER_SECONDS_KEY = intPreferencesKey("timer_seconds")
        private val FRONT_CAMERA_KEY = booleanPreferencesKey("front_camera")
        private val ASPECT_RATIO_KEY = stringPreferencesKey("aspect_ratio")
    }

    val flashMode: Flow<FlashMode> = context.dataStore.data
        .map { preferences ->
            val mode = preferences[FLASH_MODE_KEY] ?: FlashMode.OFF.name
            FlashMode.valueOf(mode)
        }

    val captureMode: Flow<CaptureMode> = context.dataStore.data
        .map { preferences ->
            val mode = preferences[CAPTURE_MODE_KEY] ?: CaptureMode.PHOTO.name
            CaptureMode.valueOf(mode)
        }

    val gridEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[GRID_ENABLED_KEY] ?: false
        }

    val timerSeconds: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[TIMER_SECONDS_KEY] ?: 0
        }

    val isFrontCamera: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[FRONT_CAMERA_KEY] ?: false
        }

    val aspectRatio: Flow<CameraAspectRatio> = context.dataStore.data
        .map { preferences ->
            val ratio = preferences[ASPECT_RATIO_KEY] ?: CameraAspectRatio.RATIO_4_3.name
            try {
                CameraAspectRatio.valueOf(ratio)
            } catch (e: IllegalArgumentException) {
                CameraAspectRatio.RATIO_4_3
            }
        }

    suspend fun setFlashMode(mode: FlashMode) {
        context.dataStore.edit { preferences ->
            preferences[FLASH_MODE_KEY] = mode.name
        }
    }

    suspend fun setCaptureMode(mode: CaptureMode) {
        context.dataStore.edit { preferences ->
            preferences[CAPTURE_MODE_KEY] = mode.name
        }
    }

    suspend fun setGridEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[GRID_ENABLED_KEY] = enabled
        }
    }

    suspend fun setTimerSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[TIMER_SECONDS_KEY] = seconds
        }
    }

    suspend fun setFrontCamera(isFront: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[FRONT_CAMERA_KEY] = isFront
        }
    }

    suspend fun setAspectRatio(ratio: CameraAspectRatio) {
        context.dataStore.edit { preferences ->
            preferences[ASPECT_RATIO_KEY] = ratio.toString()
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}