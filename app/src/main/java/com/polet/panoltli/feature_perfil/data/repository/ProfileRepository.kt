package com.polet.panoltli.feature_perfil.data.repository

import com.polet.panoltli.feature_perfil.domain.model.UserProfile

interface ProfileRepository {
    suspend fun getUserProfile(): Result<UserProfile>

    suspend fun updatePassword(
        currentPassword: String,
        newPassword: String,
    ): Result<Unit>
}