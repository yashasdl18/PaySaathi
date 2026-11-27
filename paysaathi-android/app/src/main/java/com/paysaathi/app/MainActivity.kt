package com.paysaathi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.paysaathi.app.data.local.SettingsDataStore
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.ui.auth.AuthViewModel
import com.paysaathi.app.ui.navigation.PaySaathiNavHost
import com.paysaathi.app.ui.theme.PaySaathiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsStorage = remember { SettingsDataStore(applicationContext) }
            val appSettings by settingsStorage.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettings())

            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(applicationContext),
            )
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            val useDarkTheme = when (appSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            PaySaathiTheme(
                darkTheme = useDarkTheme,
                textScaleMode = appSettings.textScaleMode,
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
                    settingsStorage = settingsStorage,
                )
            }
        }
    }
}
