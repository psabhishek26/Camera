package com.psabhishek26.camera.di

import android.content.Context
import android.hardware.camera2.CameraManager
import com.psabhishek26.camera.data.preferences.CameraPreferences
import com.psabhishek26.camera.data.repository.MediaRepository
import com.psabhishek26.camera.domain.usecase.CaptureImageUseCase
import com.psabhishek26.camera.domain.usecase.GetMediaItemsUseCase
import com.psabhishek26.camera.domain.usecase.RecordVideoUseCase
import com.psabhishek26.camera.util.PermissionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCameraPreferences(
        @ApplicationContext context: Context
    ): CameraPreferences {
        return CameraPreferences(context)
    }

    @Provides
    @Singleton
    fun provideMediaRepository(
        @ApplicationContext context: Context
    ): MediaRepository {
        return MediaRepository(context)
    }

    @Provides
    @Singleton
    fun providePermissionManager(
        @ApplicationContext context: Context
    ): PermissionManager {
        return PermissionManager(context)
    }

    @Provides
    fun provideCaptureImageUseCase(
        @ApplicationContext context: Context
    ): CaptureImageUseCase {
        return CaptureImageUseCase(context)
    }

    @Provides
    fun provideRecordVideoUseCase(
        @ApplicationContext context: Context
    ): RecordVideoUseCase {
        return RecordVideoUseCase(context)
    }

    @Provides
    fun provideGetMediaItemsUseCase(
        mediaRepository: MediaRepository
    ): GetMediaItemsUseCase {
        return GetMediaItemsUseCase(mediaRepository)
    }

    @Provides
    @Singleton
    fun provideCameraManager(
        @ApplicationContext context: Context
    ): CameraManager {
        return context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    }
}