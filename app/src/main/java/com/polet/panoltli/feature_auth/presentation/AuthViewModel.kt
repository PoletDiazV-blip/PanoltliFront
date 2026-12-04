package com.polet.panoltli.feature_auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polet.panoltli.feature_auth.domain.usecase.ForgotPasswordUseCase
import com.polet.panoltli.feature_auth.domain.usecase.LoginUseCase
import com.polet.panoltli.feature_auth.domain.usecase.RegisterUseCase
import com.polet.panoltli.feature_auth.domain.usecase.ResendOtpUseCase
import com.polet.panoltli.feature_auth.domain.usecase.ResetPasswordUseCase
import com.polet.panoltli.feature_auth.domain.usecase.Verify2FAUseCase
import com.polet.panoltli.feature_auth.domain.usecase.GoogleSignInUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val verify2FAUseCase: Verify2FAUseCase,
    private val googleSignInUseCase: GoogleSignInUseCase,
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase,
    private val resendOtpUseCase: ResendOtpUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    fun onTabChanged(isLogin: Boolean) {
        _state.update { it.copy(isLoginTab = isLogin, errorMessage = null) }
    }

    fun onEmailChanged(email: String) {
        _state.update { it.copy(email = email) }
    }

    fun onPasswordChanged(password: String) {
        _state.update { it.copy(password = password) }
    }

    fun togglePasswordVisibility() {
        _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onNameChanged(name: String) {
        _state.update { it.copy(name = name) }
    }

    fun onOtpChanged(otp: String) {
        _state.update { it.copy(otpCode = otp) }
    }

    fun login() {
        if (_state.value.isLoading) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val result = loginUseCase(_state.value.email, _state.value.password)
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isAuthenticated = true,
                            isTwoFactorActive = true,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Error al iniciar sesión")
                    }
                }
            )
        }
    }

    fun register() {
        if (_state.value.isLoading) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val result = registerUseCase(_state.value.name, _state.value.email, _state.value.password)
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isTwoFactorActive = true,
                            errorMessage = "¡Código OTP enviado a tu correo!"
                        )
                    }
                },
                onFailure = { error ->
                    error.printStackTrace()
                    android.util.Log.e("AuthViewModel", "Fallo en register: ${error.localizedMessage}", error)

                    val rawMessage = error.localizedMessage ?: ""
                    val friendlyMessage = when {
                        rawMessage.contains("ya se encuentra registrado", ignoreCase = true) ||
                                rawMessage.contains("registrado", ignoreCase = true) ->
                            "Este correo electrónico ya se encuentra registrado. Intenta iniciar sesión."
                        rawMessage.contains("correo", ignoreCase = true) ||
                                rawMessage.contains("SMTP", ignoreCase = true) ->
                            "No se pudo enviar el correo de verificación. Inténtalo más tarde."
                        else ->
                            "Ocurrió un error al procesar tu registro. Verifica tus datos."
                    }

                    _state.update {
                        it.copy(isLoading = false, errorMessage = friendlyMessage)
                    }
                }
            )
        }
    }

    fun verify2FA() {
        if (_state.value.isLoading) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val result = verify2FAUseCase(_state.value.email, _state.value.otpCode)
            result.fold(
                onSuccess = { responseDto ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            // Mantenemos isTwoFactorActive intacto para que la UI no regrese al login
                            isAuthenticated = true,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Código incorrecto o expirado")
                    }
                }
            )
        }
    }

    // ---------- RECUPERACIÓN DE CONTRASEÑA POR CORREO ----------

    // Paso 1: abrir la pantalla de recuperación (pide el correo).
    fun startPasswordRecovery() {
        _state.update {
            it.copy(
                recoveryStep = 1,
                recoveryOtp = "",
                newPassword = "",
                confirmNewPassword = "",
                errorMessage = null
            )
        }
    }

    // Salir de la recuperación y volver al login.
    fun cancelPasswordRecovery() {
        _state.update {
            it.copy(
                recoveryStep = 0,
                recoveryOtp = "",
                newPassword = "",
                confirmNewPassword = "",
                errorMessage = null
            )
        }
    }

    fun onRecoveryOtpChanged(otp: String) {
        _state.update { it.copy(recoveryOtp = otp) }
    }

    fun onNewPasswordChanged(password: String) {
        _state.update { it.copy(newPassword = password) }
    }

    fun onConfirmNewPasswordChanged(password: String) {
        _state.update { it.copy(confirmNewPassword = password) }
    }

    fun toggleNewPasswordVisibility() {
        _state.update { it.copy(isNewPasswordVisible = !it.isNewPasswordVisible) }
    }

    // Paso 1: pedir el código al backend y avanzar al paso 2.
    // El mensaje de éxito es el genérico del backend a propósito:
    // no revela si el correo está registrado o no.
    fun requestPasswordReset() {
        if (_state.value.isLoading) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val result = forgotPasswordUseCase(_state.value.email)
            result.fold(
                onSuccess = { message ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            recoveryStep = 2,
                            errorMessage = message
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "No se pudo enviar el código. Inténtalo más tarde.")
                    }
                }
            )
        }
    }

    // Paso 2: código + contraseña nueva. Al terminar, vuelve al login
    // con el mensaje de éxito para que la persona inicie sesión.
    fun resetPassword() {
        if (_state.value.isLoading) return

        if (_state.value.newPassword != _state.value.confirmNewPassword) {
            _state.update { it.copy(errorMessage = "Las contraseñas no coinciden") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val result = resetPasswordUseCase(_state.value.email, _state.value.recoveryOtp, _state.value.newPassword)
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            recoveryStep = 0,
                            recoveryOtp = "",
                            newPassword = "",
                            confirmNewPassword = "",
                            errorMessage = "¡Contraseña cambiada con éxito! Ya puedes iniciar sesión."
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "No se pudo cambiar la contraseña")
                    }
                }
            )
        }
    }

    // Reenvío del código OTP de verificación de registro.
    // Usa el endpoint /resend-otp del backend (antes reutilizaba el
    // registro y siempre fallaba con correos ya registrados).
    fun resendOtp() {
        if (_state.value.isLoading) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }

            val result = resendOtpUseCase(_state.value.email)

            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "¡Nuevo código OTP enviado a tu correo!"
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "No se pudo reenviar el código. Inténtalo más tarde."
                        )
                    }
                }
            )
        }
    }

    fun signInWithGoogle(idToken: String) {
        if (_state.value.isLoading) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }

            val result = googleSignInUseCase(idToken)
            result.fold(
                onSuccess = { responseDto ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "No se pudo iniciar sesión con Google"
                        )
                    }
                }
            )
        }
    }
}
