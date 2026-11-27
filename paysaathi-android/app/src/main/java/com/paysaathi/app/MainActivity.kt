package com.paysaathi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.ui.auth.AuthViewModel
import com.paysaathi.app.ui.navigation.PaySaathiNavHost
import com.paysaathi.app.ui.theme.PaySaathiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(applicationContext),
            )
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            PaySaathiTheme(
                darkTheme = false,
                textScaleMode = TextScaleMode.NORMAL,
            ) {
                PaySaathiNavHost(
                    navController = navController,
                    authState = authState,
                    onLoginSubmit = authViewModel::login,
                    onRegisterSubmit = authViewModel::register,
                    onClearLoginError = authViewModel::clearLoginError,
                    onClearRegisterError = authViewModel::clearRegisterError,
                    onClearProfileMessages = authViewModel::clearProfileMessages,
                    onEditProfile = authViewModel::updateProfile,
                    onLogout = authViewModel::logout,
                )
            }
        }
    }
}
