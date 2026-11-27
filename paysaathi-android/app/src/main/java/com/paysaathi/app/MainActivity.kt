package com.paysaathi.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.paysaathi.app.ui.dashboard.DashboardViewModel
import com.paysaathi.app.ui.navigation.PaySaathiNavHost
import com.paysaathi.app.ui.theme.PaySaathiTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val dashboardViewModel: DashboardViewModel = viewModel()
            val state by dashboardViewModel.uiState.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            val baseContext = LocalContext.current

            val localizedContext = remember(state.language) {
                createLocalizedContext(baseContext, state.language.code)
            }

            CompositionLocalProvider(LocalContext provides localizedContext) {
                PaySaathiTheme(
                    darkTheme = state.darkModeEnabled,
                    textScaleMode = state.textScaleMode,
                ) {
                    PaySaathiNavHost(
                        navController = navController,
                        dashboardState = state,
                        onSelectLanguage = dashboardViewModel::selectLanguage,
                        onCycleTextScale = dashboardViewModel::cycleTextScale,
                        onToggleDarkMode = dashboardViewModel::toggleDarkMode,
                        onToggleGuidedEmergency = dashboardViewModel::setGuidedEmergencyMode,
                        onToggleSaathiListening = dashboardViewModel::toggleSaathiListeningDemo,
                        onMarkNotificationsRead = dashboardViewModel::markNotificationsRead,
                    )
                }
            }
        }
    }
}

private fun createLocalizedContext(context: Context, languageCode: String): Context {
    val locale = Locale(languageCode, "IN")
    Locale.setDefault(locale)
    val config = Configuration(context.resources.configuration)
    config.setLocale(locale)
    return context.createConfigurationContext(config)
}
