package com.polet.panoltli.feature_auth.domain.usecase

import com.polet.panoltli.feature_auth.data.repository.AuthRepository
import javax.inject.Inject

class ResetPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, otp: String, newPassword: String): Result<String> {
        if (email.isBlank() || otp.isBlank() || newPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("Completa todos los campos"))
        }
        if (otp.trim().length != 6) {
            return Result.failure(IllegalArgumentException("El código debe tener 6 dígitos"))
        }
        if (newPassword.length < 8 || newPassword.length > 72) {
            return Result.failure(IllegalArgumentException("La contraseña debe tener entre 8 y 72 caracteres"))
        }
        return repository.resetPassword(email.trim(), otp.trim(), newPassword)
    }
}
