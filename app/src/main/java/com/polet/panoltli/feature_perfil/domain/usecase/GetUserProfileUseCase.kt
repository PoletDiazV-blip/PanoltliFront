package com.polet.panoltli.feature_perfil.domain.usecase

import com.polet.panoltli.feature_perfil.data.repository.ProfileRepository
import com.polet.panoltli.feature_perfil.domain.model.UserProfile
import javax.inject.Inject

class GetUserProfileUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    suspend operator fun invoke(): Result<UserProfile> {
        return repository.getUserProfile()
    }
}
