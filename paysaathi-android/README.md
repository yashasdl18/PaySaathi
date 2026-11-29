# PaySathi — Digital Payment Safety Companion (Android App)

> **Important Disclaimer:** PaySathi includes **Demo Simulation Mode** (offline local practice payments) and **Real UPI Intent Initiation** (handing off payment authorization to an installed UPI app such as PhonePe, Google Pay, BHIM, or Paytm). PaySathi does not connect to banks, NPCI, or payment gateways, never asks for UPI PINs/OTPs, and cannot independently verify bank settlement.

---

## Overview

**PaySathi** (`v1.0.0`) is a native Kotlin Android application built with Jetpack Compose and Material 3 to help everyday users and senior citizens practice safer digital payment habits. It combines local UPI QR scanning, an explainable offline QR safety analyzer, simulated UPI demo workflows, real Android `upi://pay` Intent handoffs to installed UPI apps, transaction analytics, CSV/PDF/text exports, and scam-awareness guidance inside a high-contrast, accessible interface.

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
4. **Simulated UPI Payment Flow (DEMO) & Real UPI Intent Initiation (REAL)**
   - **Demo Simulation (`DEMO PAYMENT`):** Full local step-by-step practice flow (**Preview → Confirmation → Processing → Receipt Result → History**) stored in Room (`simulated_transactions`, `isDemo = true`). Failed payments can be retried cleanly without creating duplicates, and totals exclude failed attempts.
   - **Real UPI App Initiation (`REAL PAYMENT`):** After QR validation and safety checks (including mandatory high-risk acknowledgment), users can choose **Pay Using UPI App**, review a dedicated real-payment warning screen, and tap **Continue to UPI App** to open any installed compatible UPI app (PhonePe, Google Pay, BHIM, Paytm, etc.) via Android's implicit `ACTION_VIEW` `upi://pay` Intent.
   - **Strict Ledger Separation & Unverified Status Model:** Real UPI initiations are stored separately in Room (`real_upi_attempts`, `isDemo = false`) and never inflate Demo totals, charts, or CSV demo exports. PaySathi classifies returned responses conservatively (`Success Response (Unverified)`, `Failure Response (Unverified)`, `Pending / Unknown`, `Returned Without Confirmation`, `Launch Failed`, `Interrupted — Status Unknown`) and always displays **"Payment status not independently verified"**.
   - **Interrupted Attempt Recovery & Duplicate Prevention:** Duplicate launch locks, reference tracking (`launchedRequestRefs`), and state-guarded DAO updates prevent double launches or duplicate callback overwrites. On startup, unfinished `INITIATED` records left behind by app termination/process death transition idempotently to `UNKNOWN_AFTER_INTERRUPTION` with a Home Dashboard recovery banner.
   - **Safe Manual Verification Guidance & User-Reported Notes:** For ambiguous, pending, interrupted, or unverified outcomes, PaySathi provides step-by-step verification instructions, an **Open UPI App to Check History** shortcut (opening only the external app's home screen with no payment Intent), and an optional **User-Reported Status** checklist (`User-ReportedPaymentStatus` notes) that never overwrites PaySathi's unverified status.
5. **Pay by UPI ID (Manual UPI Entry)**
   - Dedicated dashboard shortcut and **Pay by UPI ID** flow allowing users to manually enter a recipient UPI ID, optional recipient name, INR amount, and optional payment note.
   - Strict `ManualUpiPaymentValidator` checks trim whitespace, reject empty/malformed handles, block arbitrary URI schemes (`http://`, `https://`, `upi://`, `intent:`), reject unsafe query/HTML/control characters, and enforce INR amount limits (`PaymentAmountValidator`).
   - Reuses the full Phase 11/12 Real UPI pipeline (`QrSafetyAnalyzer`, `DraftSafetySignature` high-risk acknowledgment, `RealPaymentIntentBuilder`, `RealPaymentViewModel`, `RealPaymentRepository`, `UpiIntentLauncher`, `RealUpiPreviewScreen`, `RealUpiResultScreen`, duplicate guards, and interruption recovery) while keeping Demo ledgers isolated.
   - Clearly warns: *"Recipient details are provided by the user and have not been independently verified."*
6. **My UPI Details & Offline Receive Money QR**
   - **"My UPI Details"** section in **Profile** lets users locally save, edit, and remove their personal UPI ID and display name in Jetpack DataStore (no bank verification claimed; no Room schema changes).
   - **Receive Money** screen encodes a standard `upi://pay?...` payload (`PersonalUpiQrBuilder`, RFC-3986 `%20` encoding) using a pure-Kotlin offline ISO/IEC 18004 QR generator (`QrCodeGenerator` — zero external QR libraries or network permissions).
   - Generates an open-amount QR by default with optional validated requested INR amount (explicitly marked as a fixed requested amount with payer verification notice) and optional note.
   - Supports **Share QR** (PNG via `FileProvider`), **Save QR** (Storage Access Framework `CreateDocument` — zero storage permissions), **Copy UPI ID**, **Regenerate QR**, and clear disclaimers that PaySathi does not independently verify incoming payments.
7. **Transaction History, Details & Insights Analytics**
   - Separate tabs for **Demo Ledger** and **Real UPI Attempts**.
   - Search across recipient, UPI ID, note, ID, `paySathiRef`, and `externalTxnRef`, filter by Real UPI status (`Interrupted`, `Pending / Unknown`, `Returned`, `Success (Unverified)`, `Failed (Unverified)`, etc.), sort (`Newest`, `Oldest`, `Amount High–Low`, `Amount Low–High`), and filter Demo records by status, risk level, date, and amount.
   - Offline Insights screen with period selectors (`All Time`, `Last 7 Days`, `Last 30 Days`, `This Month`), Canvas bar/risk-breakdown charts, and top metrics (strictly Demo Ledger only).
8. **CSV, PDF & Plain-Text Exports**
   - Export simulated transactions to RFC-4180 CSV (with spreadsheet formula-injection neutralization) and Insights reports to multi-page A4 PDF or plain text via Android Storage Access Framework (SAF) or cache + `FileProvider` share intents—zero external storage permissions required.
9. **Notifications, Security Center & Accessibility Settings**
   - Room-backed in-app notification inbox with deduplication, category filters, unread badges, and optional Android 13+ (`POST_NOTIFICATIONS`) system alerts.
   - Security Center with UPI scam checklists and instant 1930 Cybercrime Helpline / `cybercrime.gov.in` shortcuts.
   - Persistent DataStore settings for **Theme (`System` / `Light` / `Dark`)**, **Text Size (`Normal` / `Large` / `Extra Large`)**, alert toggles, haptic feedback, and **Demo Data Management** (clear transactions/notifications, reset preferences, or generate labeled demo samples).

---

## Architecture & Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (`PaySaathiTheme` with custom semantic light/dark palettes and dynamic typography scaling)
- **Architecture:** MVVM + Repository pattern + pure-Kotlin domain engines
- **Local Persistence:** Room (`PaySathiDatabase` v6 with explicit `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6` — non-destructive) & Jetpack DataStore Preferences
- **Security:** `AndroidKeystore` (`AES/GCM/NoPadding`) + salted `PBKDF2WithHmacSHA256`
- **Camera & QR:** AndroidX CameraX + Google ML Kit Barcode Scanning (on-device bundled model)
- **Min / Target SDK:** `minSdk 26` · `targetSdk 35` · `compileSdk 35` · JVM 17

### Project Layout (`app/src/main/java/com/paysaathi/app/`)
- `data/local/` — Room database (`PaySathiDatabase` v6), entities (`UserEntity`, `SimulatedTransactionEntity`, `NotificationEntity`, `RealPaymentAttemptEntity`), DAOs, Session & Settings DataStores (including locally saved personal UPI details)
- `data/repository/` — `AuthRepository`, `UserRepository`, `TransactionRepository`, `RealPaymentRepository`, `NotificationRepository`
- `data/upi/` — `AndroidUpiUriHelper` (`Uri.Builder`), `UpiIntentLauncher` / `AndroidUpiIntentLauncher` (UPI payment handoff + safe home-launcher discovery for manual history checks)
- `data/security/` — `PasswordHasher`, `SessionCryptoManager`
- `data/export/` & `data/notifications/` — `AndroidExportHelper` (CSV/PDF/Text + PNG Receive QR cache/SAF export), `SystemNotificationHelper`
- `domain/` — `UpiQrParser`, `ManualUpiPaymentValidator`, `PersonalUpiQrBuilder`, `QrCodeGenerator` (pure-Kotlin offline QR encoder), `QrSafetyAnalyzer`, `PaymentAmountValidator`, `RealPaymentIntentBuilder`, `RealUpiResponseParser` (defensive case-insensitive/percent-decoded/conflict-aware parser stripping sensitive keys), `TransactionInsightsCalculator`, `TransactionCsvExporter`, `InsightsReportExporter`, `AuthValidator`, pure models
- `ui/` — Navigation (`PaySathiNavHost`, `MainHomeShell`), ViewModels (including `RealPaymentViewModel` with startup recovery & duplicate-launch locks, `SettingsViewModel`), Dashboard, QR Scanner, `PayByUpiIdScreen`, `ReceiveMoneyScreen`, Demo & Real UPI Payment Flows, `RealPaymentGuidanceScreen`, History/Details, Insights, Notifications, Security Center, Profile (`My UPI Details`), Settings, About, Theme

---

## Real UPI Intent Initiation, Reliability, Permissions & Testing Limitations

- **Zero Network Permission:** PaySathi declares no `INTERNET` permission, runs no backend server, and never connects to bank or NPCI APIs.
- **Compatible UPI App Requirement:** Initiating a real payment requires at least one compatible UPI app (such as PhonePe, Google Pay, BHIM, or Paytm) installed on the user's Android device. PaySathi declares only a minimal `<queries>` entry for `upi://` `ACTION_VIEW` intents in `AndroidManifest.xml` (never `QUERY_ALL_PACKAGES` and never hardcoded package names). If no compatible app is installed, PaySathi shows a safe error message without crashing.
- **Response-Parsing & Verification Limitations:** Android UPI Intent `ActivityResult` extras vary across UPI apps—some return `Status`, `txnId`, or URL-encoded `response` strings, while others return `RESULT_CANCELED` or omit extras even when a transaction was submitted. Because PaySathi has no bank/NPCI/PSP verification API, all returned statuses remain **unverified**, conflicting/ambiguous payloads map to `PENDING_UNVERIFIED`, and interrupted handoffs recover to `UNKNOWN_AFTER_INTERRUPTION`.
- **Duplicate Payment Precautions:** PaySathi disables **Continue to UPI App** once an active request is launched, deduplicates activity callbacks, and warns users to inspect their UPI app or bank passbook using `paySathiRef` before retrying any pending, returned, or interrupted attempt.
- **Pay by UPI ID & Receive Money Limitations:**
  - **Self-Entered Details:** PaySathi has no bank/NPCI/PSP lookup API, so neither manually entered recipient UPI IDs nor the user's saved **"My UPI Details"** ID are verified for bank ownership or spelling. Users are responsible for confirming UPI IDs and names before paying or sharing a Receive QR.
  - **No Incoming Payment Tracking:** When another person scans your PaySathi Receive Money QR from PhonePe, Google Pay, BHIM, Paytm, or another UPI app, the transfer completes exclusively between the payer's UPI app and your bank. PaySathi cannot detect, track, or mark incoming payments as received—always check your own UPI app or bank statement to confirm receipt.
  - **Safety Precautions:** Never share a UPI PIN, OTP, or password to "receive" money (UPI PIN is only required when *sending* money), double-check fixed/requested amount QRs before confirming, and inspect the target UPI ID carefully when paying manually.
- **Testing Limitation:** Android emulators without a real UPI app installed cannot complete external real-money authorization, and UPI app process-death/cancellation behavior differs by vendor. Real UPI handoff, interruption behavior, and cross-app Receive QR scanning should be tested manually on physical devices, while UPI ID validation, personal UPI persistence, `PersonalUpiQrBuilder`, `QrCodeGenerator`, defensive response parsing, interruption recovery, `MIGRATION_5_6`, duplicate guards, and UI states are covered via JVM unit tests and Android instrumentation tests.
- **Minimal Permissions:**
  - `CAMERA` — Required only when opening the QR Scanner.
  - `POST_NOTIFICATIONS` — Optional on Android 13+ when enabling device notification-bar alerts in Settings.
  - Zero storage or network permissions (`INTERNET`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, and `READ_MEDIA_*` are never requested; QR PNG saves use Android Storage Access Framework `CreateDocument`).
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

PaySathi is an individual educational Android application. Simulated demo transactions run locally with no real money transfer, while the optional **Pay Using UPI App** action delegates real UPI payment authorization via standard Android Intent to an installed external UPI application. PaySathi does not connect to banks or payment gateways and cannot verify bank settlement.
