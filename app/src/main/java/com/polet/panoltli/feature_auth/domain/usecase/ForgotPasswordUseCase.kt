package com.polet.panoltli.feature_auth.domain.usecase

import com.polet.panoltli.feature_auth.data.repository.AuthRepository
import javax.inject.Inject

class ForgotPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String): Result<String> {
        if (email.isBlank()) {
            return Result.failure(IllegalArgumentException("Escribe tu correo electrónico"))
        }
        return repository.forgotPassword(email.trim())
    }
}
