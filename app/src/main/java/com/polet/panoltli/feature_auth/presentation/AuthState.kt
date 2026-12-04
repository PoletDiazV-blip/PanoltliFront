package com.polet.panoltli.feature_auth.presentation

data class AuthState(
    val isLoginTab: Boolean = true,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isTwoFactorActive: Boolean = false,
    val otpCode: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isAuthenticated: Boolean = false,
    // Recuperación de contraseña por correo:
    // 0 = fuera de recuperación, 1 = pedir correo, 2 = código + contraseña nueva.
    val recoveryStep: Int = 0,
    val recoveryOtp: String = "",
    val newPassword: String = "",
    val confirmNewPassword: String = "",
    val isNewPasswordVisible: Boolean = false
)
