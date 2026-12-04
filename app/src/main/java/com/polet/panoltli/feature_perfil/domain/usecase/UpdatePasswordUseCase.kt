package com.polet.panoltli.feature_perfil.domain.usecase

import com.polet.panoltli.feature_perfil.data.repository.ProfileRepository
import javax.inject.Inject

class UpdatePasswordUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    suspend operator fun invoke(
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("Las contraseñas no pueden estar vacías"))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("La nueva contraseña debe tener al menos 8 caracteres"))
        }
        return repository.updatePassword(currentPassword, newPassword)
    }
}