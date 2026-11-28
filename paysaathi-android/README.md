# PaySathi — Digital Payment Safety Companion (Demo Android App)

> **Important Disclaimer:** PaySathi is an educational Android application. All payment transactions are simulated. It does not transfer real money or connect to banks or payment gateways.

---

## Overview

**PaySathi** (`v1.0.0`) is a native Kotlin Android application built with Jetpack Compose and Material 3 to help everyday users and senior citizens practice safer digital payment habits. It combines local UPI QR scanning, an explainable offline QR safety analyzer, simulated UPI payment workflows, transaction analytics, CSV/PDF/text exports, and scam-awareness guidance inside a high-contrast, accessible interface.

---

## Key Features

1. **Local Authentication & Encrypted Session Persistence**
   - Registration, login, and profile updates stored locally in Room Database.
   - Passwords hashed with salted `PBKDF2WithHmacSHA256` (120,000 iterations) and constant-time comparison.
   - Active session IDs encrypted with `AES-256-GCM` keys managed by Android Keystore and stored in Jetpack DataStore.
2. **Real CameraX + ML Kit UPI QR Scanner**
   - On-device QR-only scanning (`Barcode.FORMAT_QR_CODE`) with runtime camera permission handling, flashlight toggle, duplicate-scan guard, and clean `Scan Again` / Back reset lifecycle.
   - Strict `UpiQrParser` validating `upi://pay` URIs, rejecting `http://`/`https://` and non-UPI schemes, sanitizing control characters, and preserving `+` inside UPI handles.
3. **Offline Explainable QR Safety & Scam Risk Analyzer**
   - Deterministic, rule-based offline scoring (`0–100`) mapped across `LOW_RISK_INDICATORS`, `CAUTION`, and `HIGH_RISK`.
   - Checks recipient UPI format, missing payee details, impersonation patterns, urgency/OTP/PIN/KYC/remote-access note triggers, high/maximum demo amounts, and metadata mismatches.
   - Blocks proceeding on `HIGH_RISK` QR codes until the user checks an explicit acknowledgment bound to the exact recipient, note, and amount snapshot.
4. **Simulated UPI Payment Flow & Ledger**
   - Full local step-by-step practice flow: **Preview → Confirmation (with optional failure toggle) → Processing → Receipt Result → History**.
   - All transactions are stored in Room (`isDemo = true`, `paymentMethod = "DEMO"`). Failed payments can be retried cleanly without creating duplicates, and totals exclude failed attempts.
5. **Transaction History, Details & Insights Analytics**
   - Search by recipient, UPI ID, note, ID, or PaySathi Demo Reference.
   - Filter by status, risk level, date window, and amount tier, plus multiple sort orders.
   - Offline Insights screen with period selectors (`All Time`, `Last 7 Days`, `Last 30 Days`, `This Month`), Canvas bar/risk-breakdown charts, and top metrics.
6. **CSV, PDF & Plain-Text Exports**
   - Export simulated transactions to RFC-4180 CSV (with spreadsheet formula-injection neutralization) and Insights reports to multi-page A4 PDF or plain text via Android Storage Access Framework (SAF) or cache + `FileProvider` share intents—zero external storage permissions required.
7. **Notifications, Security Center & Accessibility Settings**
   - Room-backed in-app notification inbox with deduplication, category filters, unread badges, and optional Android 13+ (`POST_NOTIFICATIONS`) system alerts.
   - Security Center with UPI scam checklists and instant 1930 Cybercrime Helpline / `cybercrime.gov.in` shortcuts.
   - Persistent DataStore settings for **Theme (`System` / `Light` / `Dark`)**, **Text Size (`Normal` / `Large` / `Extra Large`)**, alert toggles, haptic feedback, and **Demo Data Management** (clear transactions/notifications, reset preferences, or generate labeled demo samples).

---

## Architecture & Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (`PaySaathiTheme` with custom semantic light/dark palettes and dynamic typography scaling)
- **Architecture:** MVVM + Repository pattern + pure-Kotlin domain engines
- **Local Persistence:** Room (`PaySathiDatabase` v4 with explicit `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4` — non-destructive) & Jetpack DataStore Preferences
- **Security:** `AndroidKeystore` (`AES/GCM/NoPadding`) + salted `PBKDF2WithHmacSHA256`
- **Camera & QR:** AndroidX CameraX + Google ML Kit Barcode Scanning (on-device bundled model)
- **Min / Target SDK:** `minSdk 26` · `targetSdk 35` · `compileSdk 35` · JVM 17

### Project Layout (`app/src/main/java/com/paysaathi/app/`)
- `data/local/` — Room database, entities, DAOs, Session & Settings DataStores
- `data/repository/` — `AuthRepository`, `UserRepository`, `TransactionRepository`, `NotificationRepository`
- `data/security/` — `PasswordHasher`, `SessionCryptoManager`
- `data/export/` & `data/notifications/` — `AndroidExportHelper`, `SystemNotificationHelper`
- `domain/` — `UpiQrParser`, `QrSafetyAnalyzer`, `PaymentAmountValidator`, `TransactionInsightsCalculator`, `TransactionCsvExporter`, `InsightsReportExporter`, `AuthValidator`, pure models
- `ui/` — Navigation (`PaySaathiNavHost`, `MainHomeShell`), ViewModels, Dashboard, QR Scanner, Payment Flow, History/Details, Insights, Notifications, Security Center, Profile, Settings, About, Theme

---

## Offline / Demo Behavior & Permissions

- **100% Offline Operation:** PaySathi declares no network (`INTERNET`) permission, makes zero server/bank/payment gateway calls, and never opens external URLs from scanned QR codes.
- **Minimal Permissions:**
  - `CAMERA` — Required only when opening the QR Scanner.
  - `POST_NOTIFICATIONS` — Optional on Android 13+ when enabling device notification-bar alerts in Settings.
- **Preloaded Demo Login:** Mobile `9876543210` · Password `PaySathi1` (or register any local demo account on the device).

---

## Setup & Build Instructions

### Prerequisites
- Android Studio Ladybug / Meerkat (or newer) with **Android SDK Platform 35** and **JDK 17** installed.
- Gradle Wrapper / Android Gradle Plugin `8.7.2` (internet access required on first Gradle sync to resolve dependencies).

### Opening & Building in Android Studio
1. Open the `paysaathi-android/` directory in Android Studio.
2. Let Gradle sync project dependencies.
3. Run on an Android emulator or physical device (API 26+) via **Run → Run 'app'**.

### Command-Line Verification (in an environment with JDK 17 + Android SDK + Gradle)
```bash
cd paysaathi-android
gradle testDebugUnitTest
gradle assembleDebug
gradle assembleRelease
# Connected device / emulator required for instrumentation tests:
gradle connectedDebugAndroidTest
```

### Release Signing Setup
Release builds enable R8 minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) using `app/proguard-rules.pro`.

To sign a release APK/AAB locally without committing secrets:
1. Create a local `paysaathi-android/keystore.properties` file (already ignored in `.gitignore`):
   ```properties
   storeFile=path/to/your-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```
   Or set environment variables `PAYSAATHI_KEYSTORE_PATH`, `PAYSAATHI_KEYSTORE_PASSWORD`, `PAYSAATHI_KEY_ALIAS`, and `PAYSAATHI_KEY_PASSWORD`.
2. Build with `gradle assembleRelease` or `gradle bundleRelease`.

---

## Screenshots

No image binaries are bundled in the repository. Key user flows can be inspected directly on an emulator or device:
- Welcome, Registration, and Local Demo Login
- Home Dashboard, Quick Safety Actions, and Bottom Navigation (`Home`, `Security`, `History`, `Profile`)
- Live CameraX QR Scanner, UPI Payment Preview with Offline QR Risk Breakdown, and High-Risk Acknowledgment Guard
- Simulated Payment Confirmation, Processing, Receipt Result, and Transaction History / Details
- Offline Transaction Insights Charts, CSV/PDF/Text Export, Notification Inbox, and Theme / Text-Scale Settings

---

## Educational Purpose & Disclaimer

PaySathi is an educational Android application. All payment transactions are simulated. It does not transfer real money or connect to banks or payment gateways.
