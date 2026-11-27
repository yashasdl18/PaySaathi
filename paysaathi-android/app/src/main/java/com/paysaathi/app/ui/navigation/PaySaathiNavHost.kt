package com.paysaathi.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.paysaathi.app.domain.model.LanguageOption
import com.paysaathi.app.ui.dashboard.DashboardScreen
import com.paysaathi.app.ui.dashboard.DashboardUiState

@Composable
fun PaySaathiNavHost(
    navController: NavHostController,
    dashboardState: DashboardUiState,
    onSelectLanguage: (LanguageOption) -> Unit,
    onCycleTextScale: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleGuidedEmergency: (Boolean) -> Unit,
    onToggleSaathiListening: () -> Unit,
    onMarkNotificationsRead: () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = PaySaathiRoute.Dashboard.route,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
    ) {
        composable(PaySaathiRoute.Dashboard.route) {
            DashboardScreen(
                state = dashboardState,
                onSelectLanguage = onSelectLanguage,
                onCycleTextScale = onCycleTextScale,
                onToggleDarkMode = onToggleDarkMode,
                onToggleGuidedEmergency = onToggleGuidedEmergency,
                onOpenSaathiAssistant = {
                    onToggleSaathiListening()
                    navController.navigate(PaySaathiRoute.SaathiVoice.route)
                },
                onMarkNotificationsRead = onMarkNotificationsRead,
                onNavigate = { target ->
                    navController.navigate(target.route)
                },
            )
        }

        val moduleRoutes = listOf(
            PaySaathiRoute.ScanPay,
            PaySaathiRoute.SendMoney,
            PaySaathiRoute.PaymentHistory,
            PaySaathiRoute.PayGuard,
            PaySaathiRoute.ScamRadar,
            PaySaathiRoute.SaathiVoice,
            PaySaathiRoute.MessageExplainer,
            PaySaathiRoute.ScamGym,
            PaySaathiRoute.FraudReputation,
            PaySaathiRoute.SafetyKit,
            PaySaathiRoute.FamilySafetyCircle,
            PaySaathiRoute.Settings,
        )

        moduleRoutes.forEach { dest ->
            composable(dest.route) {
                PhaseModuleScaffoldScreen(
                    route = dest,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

/**
 * Honest Phase 1 navigation shell for Phase 2-6 feature modules so every button on the
 * dashboard compiles and navigates cleanly without faking incomplete logic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhaseModuleScaffoldScreen(
    route: PaySaathiRoute,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(route.title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Dashboard",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Scheduled for Phase ${route.targetPhase}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This screen is cleanly wired into Navigation Compose from Phase 1. Request Phase ${route.targetPhase} to generate the complete ViewModel, Compose UI, and FastAPI integration for ${route.title}.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Return to Dashboard", fontWeight = FontWeight.Bold)
            }
        }
    }
}
