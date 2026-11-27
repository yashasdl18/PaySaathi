package com.paysaathi.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.paysaathi.app.ui.auth.AuthUiState
import com.paysaathi.app.ui.auth.DemoUserProfile
import com.paysaathi.app.ui.screens.LoginScreen
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.screens.RegistrationScreen
import com.paysaathi.app.ui.screens.SplashScreen
import com.paysaathi.app.ui.screens.WelcomeScreen

@Composable
fun PaySaathiNavHost(
    navController: NavHostController,
    authState: AuthUiState,
    onLoginSubmit: (mobileNumber: String, password: String) -> Boolean,
    onRegisterSubmit: (
        fullName: String,
        mobileNumber: String,
        email: String,
        password: String,
        confirmPassword: String,
    ) -> Boolean,
    onClearLoginError: () -> Unit,
    onEditProfile: (fullName: String, email: String) -> String?,
    onLogout: () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = PaySaathiRoute.Splash.route,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
    ) {
        composable(PaySaathiRoute.Splash.route) {
            SplashScreen(
                onFinished = {
                    navController.navigate(PaySaathiRoute.Welcome.route) {
                        popUpTo(PaySaathiRoute.Splash.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(PaySaathiRoute.Welcome.route) {
            WelcomeScreen(
                onGetStarted = {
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
                    val success = onLoginSubmit(mobile, password)
                    if (success) {
                        navController.navigate(PaySaathiRoute.MainHome.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onClearError = onClearLoginError,
                onNavigateToRegister = {
                    onClearLoginError()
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
                onRegisterSubmit = { fullName, mobile, email, password, confirmPassword ->
                    val success = onRegisterSubmit(fullName, mobile, email, password, confirmPassword)
                    if (success) {
                        navController.navigate(PaySaathiRoute.Login.route) {
                            popUpTo(PaySaathiRoute.Register.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    success
                },
                onNavigateToLogin = {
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
            val activeUser = authState.currentUser ?: DemoUserProfile(
                fullName = authState.registeredName,
                mobileNumber = authState.registeredMobile,
                email = authState.registeredEmail,
            )
            MainHomeShell(
                user = activeUser,
                onEditProfile = onEditProfile,
                onLogout = {
                    onLogout()
                    navController.navigate(PaySaathiRoute.Welcome.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}
