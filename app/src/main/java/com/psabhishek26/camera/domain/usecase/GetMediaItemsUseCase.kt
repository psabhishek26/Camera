package com.psabhishek26.camera.domain.usecase

import com.psabhishek26.camera.data.model.MediaItem
import com.psabhishek26.camera.data.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetMediaItemsUseCase @Inject constructor(
    private val mediaRepository: MediaRepository
) {
    operator fun invoke(limit: Int = 100): Flow<List<MediaItem>> {
        return mediaRepository.getRecentMedia(limit)
    }
}