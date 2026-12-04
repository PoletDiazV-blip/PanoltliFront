package com.polet.panoltli.core.session

import androidx.lifecycle.ViewModel
import com.polet.panoltli.core.data.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _isLoggedIn = MutableStateFlow(!tokenManager.getToken().isNullOrEmpty())
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    fun setLoggedIn(value: Boolean) {
        _isLoggedIn.value = value
    }

    fun logout() {
        tokenManager.clearToken()
        _isLoggedIn.value = false
    }
}