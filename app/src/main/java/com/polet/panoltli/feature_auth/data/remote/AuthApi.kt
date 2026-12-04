package com.polet.panoltli.feature_auth.data.remote

import com.polet.panoltli.feature_auth.data.dto.ForgotPasswordRequestDto
import com.polet.panoltli.feature_auth.data.dto.LoginRequestDto
import com.polet.panoltli.feature_auth.data.dto.LoginResponseDto
import com.polet.panoltli.feature_auth.data.dto.RegisterRequestDto
import com.polet.panoltli.feature_auth.data.dto.ResetPasswordRequestDto
import com.polet.panoltli.feature_auth.data.dto.VerifyOtpRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import com.polet.panoltli.feature_auth.data.dto.GoogleLoginRequestDto

interface AuthApi {
    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): Response<String>

    @POST("api/v1/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequestDto): Response<LoginResponseDto>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @POST("api/v1/auth/google")
    suspend fun googleSignIn(@Body request: GoogleLoginRequestDto): Response<LoginResponseDto>

    // --- RECUPERACIÓN DE CONTRASEÑA POR CORREO ---

    // Paso 1: pedir el código de recuperación (respuesta genérica del backend).
    @POST("api/v1/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequestDto): Response<String>

    // Paso 2: código + contraseña nueva.
    @POST("api/v1/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequestDto): Response<String>

    // Reenvío del código OTP de verificación de registro (cuentas sin verificar).
    @POST("api/v1/auth/resend-otp")
    suspend fun resendOtp(@Body request: ForgotPasswordRequestDto): Response<String>
}
