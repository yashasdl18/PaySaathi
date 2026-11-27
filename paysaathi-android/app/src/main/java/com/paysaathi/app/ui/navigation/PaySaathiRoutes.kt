package com.paysaathi.app.ui.navigation

/**
 * Type-safe Navigation Compose routes for PaySaathi Native Android.
 */
sealed class PaySaathiRoute(val route: String, val title: String, val targetPhase: Int) {
    // Phase 1 Core Flow Routes
    data object Splash : PaySaathiRoute("splash", "PaySathi", 1)
    data object Welcome : PaySaathiRoute("welcome", "Welcome", 1)
    data object Login : PaySaathiRoute("login", "Login", 1)
    data object Register : PaySaathiRoute("register", "Create Account", 1)
    data object MainHome : PaySaathiRoute("main_home", "PaySathi Home", 1)

    // Future Phase Routes (Reserved for upcoming phases)
    data object Dashboard : PaySaathiRoute("dashboard", "PaySathi Home", 1)
    data object ScanPay : PaySaathiRoute("scan_pay", "Scan & Pay (CameraX + ML Kit)", 2)
    data object SendMoney : PaySaathiRoute("send_money", "Send Money (Guided Demo)", 2)
    data object PaymentHistory : PaySaathiRoute("payment_history", "Payment History & Receipts", 2)
    data object PayGuard : PaySaathiRoute("pay_guard", "Pay Guard Fraud Check", 3)
    data object ScamRadar : PaySaathiRoute("scam_radar", "Scam Alert Radar & Insights", 3)
    data object SaathiVoice : PaySaathiRoute("saathi_voice", "Saathi AI Voice Assistant", 4)
    data object MessageExplainer : PaySaathiRoute("message_explainer", "Message Explainer & OCR", 4)
    data object ScamGym : PaySaathiRoute("scam_gym", "Scam Gym Simulator", 5)
    data object FraudReputation : PaySaathiRoute("fraud_reputation", "Fraud Reputation Reports", 5)
    data object SafetyKit : PaySaathiRoute("safety_kit", "Safety Kit (Recovery)", 6)
    data object FamilySafetyCircle : PaySaathiRoute("family_circle", "Family Safety Circle", 6)
    data object Settings : PaySaathiRoute("settings", "Security, Biometrics & Settings", 6)
}
