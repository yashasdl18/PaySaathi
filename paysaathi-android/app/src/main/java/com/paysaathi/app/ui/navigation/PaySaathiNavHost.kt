package com.paysaathi.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.data.repository.NotificationRepository
import com.paysaathi.app.ui.auth.AuthUiState
import com.paysaathi.app.ui.screens.LoginScreen
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.screens.RegistrationScreen
import com.paysaathi.app.ui.screens.SplashScreen
import com.paysaathi.app.ui.screens.WelcomeScreen

@Composable
fun PaySaathiNavHost(
    navController: NavHostController,
    authState: AuthUiState,
    onLoginSubmit: (mobileNumber: String, password: String, onSuccess: () -> Unit) -> Unit,
    onRegisterSubmit: (
        fullName: String,
        mobileNumber: String,
        email: String,
        password: String,
        confirmPassword: String,
        onSuccess: () -> Unit,
    ) -> Unit,
    onClearLoginError: () -> Unit,
    onClearRegisterError: () -> Unit,
    onClearProfileMessages: () -> Unit,
    onEditProfile: (fullName: String, email: String, onResult: (String?) -> Unit) -> Unit,
    onLogout: (onComplete: () -> Unit) -> Unit,
    settingsStorage: SettingsStorage? = null,
    notificationRepository: NotificationRepository? = null,
) {
    NavHost(
        navController = navController,
        startDestination = PaySaathiRoute.Splash.route,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
    ) {
        composable(PaySaathiRoute.Splash.route) {
            SplashScreen(
                isInitializingSession = authState.isInitializingSession,
                onFinished = {
                    val destination = if (authState.isAuthenticated) {
                        PaySaathiRoute.MainHome.route
                    } else {
                        PaySaathiRoute.Welcome.route
                    }
                    navController.navigate(destination) {
                        popUpTo(PaySaathiRoute.Splash.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(PaySaathiRoute.Welcome.route) {
            WelcomeScreen(
                onGetStarted = {
                    onClearRegisterError()
                    navController.navigate(PaySaathiRoute.Register.route) {
                        launchSingleTop = true
                    }
                },
                onLogin = {
                    onClearLoginError()
                    navController.navigate(PaySaathiRoute.Login.route) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(PaySaathiRoute.Login.route) {
            LoginScreen(
                authState = authState,
                onLoginSubmit = { mobile, password ->
                    onLoginSubmit(mobile, password) {
                        navController.navigate(PaySaathiRoute.MainHome.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onClearError = onClearLoginError,
                onNavigateToRegister = {
                    onClearLoginError()
                    onClearRegisterError()
                    navController.navigate(PaySaathiRoute.Register.route) {
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.popBackStack()
                },
            )
        }

        composable(PaySaathiRoute.Register.route) {
            RegistrationScreen(
                isLoading = authState.isLoading,
                registerError = authState.registerError,
                onClearError = onClearRegisterError,
                onRegisterSubmit = { fullName, mobile, email, password, confirmPassword ->
                    onRegisterSubmit(fullName, mobile, email, password, confirmPassword) {
                        navController.navigate(PaySaathiRoute.Login.route) {
                            popUpTo(PaySaathiRoute.Register.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onNavigateToLogin = {
                    onClearRegisterError()
                    navController.navigate(PaySaathiRoute.Login.route) {
                        popUpTo(PaySaathiRoute.Register.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.popBackStack()
                },
            )
        }

        composable(PaySaathiRoute.MainHome.route) {
            val activeUser = authState.currentUser
            if (activeUser == null) {
                LaunchedEffect(Unit) {
                    navController.navigate(PaySaathiRoute.Welcome.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                MainHomeShell(
                    user = activeUser,
                    isSavingProfile = authState.isLoading,
                    profileStatusMessage = authState.profileStatusMessage,
                    profileError = authState.profileError,
                    onClearProfileMessages = onClearProfileMessages,
                    onEditProfile = onEditProfile,
                    onLogout = {
                        onLogout {
                            navController.navigate(PaySaathiRoute.Welcome.route) {
                                popUpTo(navController.graph.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    notificationRepository = notificationRepository,
                    settingsStorage = settingsStorage,
                )
            }
        }
    }
}
