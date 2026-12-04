package com.polet.panoltli.feature_perfil.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val BgColor = Color(0xFF0F0F13)
private val CardBg = Color(0xFF181820)
private val AccentPurple = Color(0xFF7C3AED)
private val AccentLilac = Color(0xFFA78BFA)
private val TextMain = Color(0xFFF3F4F6)
private val TextMuted = Color(0xFF9CA3AF)
private val ErrorRed = Color(0xFFEF4444)
private val SuccessGreen = Color(0xFF10B981)

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onLogout: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showPasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.passwordUpdateSuccess) {
        if (state.passwordUpdateSuccess) {
            delay(3000)
            viewModel.clearPasswordSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColor)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Mi Perfil",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = AccentLilac,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        )

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentLilac)
                }
            }

            state.userProfile != null -> {
                val profile = state.userProfile!!

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CardBg,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Nombre", fontSize = 12.sp, color = TextMuted)
                        Text(
                            text = profile.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMain,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(text = "Correo Electrónico", fontSize = 12.sp, color = TextMuted)
                        Text(text = profile.email, fontSize = 16.sp, color = TextMain)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { showPasswordDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Cambiar contraseña", color = Color.White)
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ErrorRed,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Cerrar sesión")
                }

                if (state.passwordUpdateSuccess) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "¡Contraseña actualizada con éxito!",
                        color = SuccessGreen,
                        fontSize = 13.sp,
                    )
                }

                if (state.errorMessage != null && !showPasswordDialog) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.errorMessage!!,
                        color = ErrorRed,
                        fontSize = 13.sp,
                    )
                }
            }

            state.errorMessage != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = state.errorMessage!!,
                        color = ErrorRed,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            isUpdating = state.isPasswordUpdating,
            errorMessage = state.errorMessage,
            onDismiss = {
                showPasswordDialog = false
                viewModel.clearError()
            },
            onConfirm = { current, new ->
                viewModel.changePassword(current, new)
            },
            onSuccess = {
                showPasswordDialog = false
            },
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    isUpdating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    onSuccess: () -> Unit,
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isUpdating, errorMessage) {
        if (!isUpdating && errorMessage == null && (currentPassword.isNotBlank() || newPassword.isNotBlank())) {
            onSuccess()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        title = { Text(text = "Cambiar contraseña", color = TextMain) },
        containerColor = CardBg,
        text = {
            Column {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; localError = null },
                    label = { Text("Contraseña actual", color = TextMuted) },
                    singleLine = true,
                    visualTransformation = if (currentVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val image = if (currentVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { currentVisible = !currentVisible }) {
                            Icon(imageVector = image, contentDescription = "Mostrar/Ocultar", tint = TextMuted)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUpdating,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        focusedBorderColor = AccentLilac,
                        unfocusedBorderColor = TextMuted,
                        cursorColor = AccentLilac,
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Nueva contraseña (mín. 8)", color = TextMuted) },
                    singleLine = true,
                    visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val image = if (newVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { newVisible = !newVisible }) {
                            Icon(imageVector = image, contentDescription = "Mostrar/Ocultar", tint = TextMuted)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUpdating,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        focusedBorderColor = AccentLilac,
                        unfocusedBorderColor = TextMuted,
                        cursorColor = AccentLilac,
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Confirmar nueva contraseña", color = TextMuted) },
                    singleLine = true,
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val image = if (confirmVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(imageVector = image, contentDescription = "Mostrar/Ocultar", tint = TextMuted)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUpdating,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        focusedBorderColor = AccentLilac,
                        unfocusedBorderColor = TextMuted,
                        cursorColor = AccentLilac,
                    )
                )
                if (localError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = localError!!, color = ErrorRed, fontSize = 12.sp)
                }
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = errorMessage, color = ErrorRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isUpdating,
                onClick = {
                    if (currentPassword.isBlank()) {
                        localError = "La contraseña actual es obligatoria"
                        return@TextButton
                    }
                    if (newPassword.length < 8) {
                        localError = "La nueva contraseña debe tener al menos 8 caracteres"
                        return@TextButton
                    }
                    if (newPassword != confirmPassword) {
                        localError = "Las contraseñas no coinciden"
                        return@TextButton
                    }
                    onConfirm(currentPassword, newPassword)
                },
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        color = AccentLilac,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Actualizar", color = AccentLilac)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isUpdating) {
                Text("Cancelar", color = TextMuted)
            }
        },
    )
}