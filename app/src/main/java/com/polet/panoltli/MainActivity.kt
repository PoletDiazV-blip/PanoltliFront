package com.polet.panoltli

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.polet.panoltli.core.session.SessionViewModel
import com.polet.panoltli.feature_auth.presentation.AuthScreen
import com.polet.panoltli.feature_auth.presentation.AuthViewModel
import com.polet.panoltli.navigation.MainScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RootNavHost()
        }
    }
}

@Composable
fun RootNavHost(
    sessionViewModel: SessionViewModel = hiltViewModel(),
) {
    val isLoggedIn by sessionViewModel.isLoggedIn.collectAsState()
    val navController = rememberNavController()

    LaunchedEffect(isLoggedIn) {
        val target = if (isLoggedIn) "main" else "auth"
        navController.navigate(target) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (isLoggedIn) "main" else "auth",
    ) {
        composable("auth") {
            val authViewModel = hiltViewModel<AuthViewModel>()
            AuthScreen(
                viewModel = authViewModel,
                onNavigateToDashboard = {
                    sessionViewModel.setLoggedIn(true)
                },
            )
        }
        composable("main") {
            MainScreen(
                onLogout = { sessionViewModel.logout() },
            )
        }
    }
}