package com.polet.panoltli.feature_auth.data.dto

data class ForgotPasswordRequestDto(
    val email: String
)

data class ResetPasswordRequestDto(
    val email: String,
    val otp: String,
    val newPassword: String
)
