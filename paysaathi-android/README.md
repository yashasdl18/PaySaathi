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
6. **My UPI Details & Offline Receive Money QR (ISO/IEC 18004 Versions 1–22)**
   - **"My UPI Details"** section in **Profile** lets users locally save, edit, and remove their personal UPI ID and display name in Jetpack DataStore (no bank verification claimed; zero Room schema changes).
   - **Receive Money** screen encodes a standard `upi://pay?...` payload (`PersonalUpiQrBuilder`, strict RFC-3986 `%20` space encoding) using a pure-Kotlin offline ISO/IEC 18004 QR generator (`QrCodeGenerator` — Byte mode UTF-8, Error Correction Level M, Versions 1–22 supporting up to 779 UTF-8 bytes, all 8 ISO mask patterns & penalty scoring, pixel-snapped Canvas rendering, and a mandatory 4-module quiet zone).
   - Generates an open-amount QR by default with optional validated requested INR amount (explicitly marked as a fixed requested amount with payer verification notice) and optional note.
   - Supports **Share QR** (PNG via `FileProvider` with deterministic bitmap cleanup), **Save QR** (Storage Access Framework `CreateDocument` — zero storage permissions), **Copy UPI ID**, **Regenerate QR**, and clear disclaimers that PaySathi does not independently verify incoming payments.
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

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (`PaySaathiTheme` with custom semantic light/dark palettes, `rememberSaveable` configuration-change preservation, and dynamic typography scaling)
- **Architecture:** MVVM + Repository pattern + pure-Kotlin domain engines
- **Local Persistence:** Room (`PaySathiDatabase` v6 with explicit `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6` — non-destructive) & Jetpack DataStore Preferences
- **Security:** `AndroidKeystore` (`AES/GCM/NoPadding`) + salted `PBKDF2WithHmacSHA256`
- **Camera & QR Scanning:** AndroidX CameraX + Google ML Kit Barcode Scanning (on-device bundled model)
- **Offline QR Generation:** Pure-Kotlin `QrCodeGenerator` (ISO/IEC 18004, EC Level M, Versions 1–22, 4-module quiet zone). Release APKs include zero third-party QR encoder libraries; `com.google.zxing:core:3.5.3` (Apache-2.0) is included strictly in `testImplementation` and `androidTestImplementation` for independent decoder verification.
- **Min / Target SDK:** `minSdk 26` · `targetSdk 35` · `compileSdk 35` · JVM 17

### Project Layout (`app/src/main/java/com/paysaathi/app/`)
- `data/local/` — Room database (`PaySathiDatabase` v6), entities (`UserEntity`, `SimulatedTransactionEntity`, `NotificationEntity`, `RealPaymentAttemptEntity`), DAOs, Session & Settings DataStores (including locally saved personal UPI details)
- `data/repository/` — `AuthRepository`, `UserRepository`, `TransactionRepository`, `RealPaymentRepository`, `NotificationRepository`
- `data/upi/` — `AndroidUpiUriHelper` (`Uri.Builder`), `UpiIntentLauncher` / `AndroidUpiIntentLauncher` (UPI payment handoff + safe home-launcher discovery for manual history checks)
- `data/security/` — `PasswordHasher`, `SessionCryptoManager`
- `data/export/` & `data/notifications/` — `AndroidExportHelper` (CSV/PDF/Text + PNG Receive QR cache/SAF export), `SystemNotificationHelper`
- `domain/` — `UpiQrParser`, `ManualUpiPaymentValidator`, `PersonalUpiQrBuilder`, `QrCodeGenerator` (pure-Kotlin offline ISO/IEC 18004 QR encoder), `QrSafetyAnalyzer`, `PaymentAmountValidator`, `RealPaymentIntentBuilder`, `RealUpiResponseParser` (defensive case-insensitive/percent-decoded/conflict-aware parser stripping sensitive keys), `TransactionInsightsCalculator`, `TransactionCsvExporter`, `InsightsReportExporter`, `AuthValidator`, pure models
- `ui/` — Navigation (`PaySathiNavHost`, `MainHomeShell`), ViewModels (including `RealPaymentViewModel` with startup recovery & duplicate-launch locks, `SettingsViewModel`), Dashboard, QR Scanner, `PayByUpiIdScreen`, `ReceiveMoneyScreen`, Demo & Real UPI Payment Flows, `RealPaymentGuidanceScreen`, History/Details, Insights, Notifications, Security Center, Profile (`My UPI Details`), Settings, About, Theme

---

## Phase 16: How Generic UPI Intent & Payment Reliability Works

### 1. How Generic UPI Intent Works
- PaySathi acts as a **UPI payment launcher** using Android's standard implicit `Intent(Intent.ACTION_VIEW, upiUri)` wrapped in `Intent.createChooser(...)`.
- Standard RFC-3986 percent-encoded parameters are built via `RealPaymentIntentBuilder` and `AndroidUpiUriHelper`:
  - `pa` (Payee UPI ID), `pn` (optional sanitized Payee Name), `am` (validated INR amount), `cu` (`INR`), `tn` (optional sanitized Payment Note), `mc` (optional 4-digit Merchant Code), and `tr` (Transaction Reference / unique `paySathiRef`).
- `AndroidManifest.xml` declares only minimal `<queries>` entries for `upi://` `ACTION_VIEW` intents (never `QUERY_ALL_PACKAGES` and never hardcoded UPI package names). `AndroidUpiIntentLauncher` filters discovered handlers to exported, launchable activities and gracefully handles devices with zero compatible UPI apps (`NoCompatibleApp`, `ActivityNotFoundException`, `SecurityException`).

### 2. Supported Payment Flows & QR Interoperability
1. **QR Payment Flow:** Live CameraX + ML Kit QR Scanner (`QrScannerScreen`) → strict `UpiQrParser` (rejects `http://`/`https://`, non-`pay` actions, malformed/duplicate conflicting parameters) → offline `QrSafetyAnalyzer` (with high-risk acknowledgment lock) → **Preview** (`UpiPaymentPreviewScreen`) → **Real UPI Review** (`RealUpiPreviewScreen` displaying Recipient Name, UPI ID, Amount, Note, and Payment Reference) → external UPI app chooser.
2. **Pay by UPI ID Flow:** Manual recipient UPI ID, optional name, INR amount, and optional note (`ManualUpiPaymentValidator`) → live offline risk check → **Real UPI Review** → external UPI app chooser.
3. **Receive Money QR Flow:** Personal UPI ID saved locally in DataStore → offline ISO/IEC 18004 QR generator (`QrCodeGenerator`, Versions 1–22, 4-module quiet zone) with Share/Save PNG.
4. **Demo Simulation Flow (Isolated):** Separate local practice ledger (`simulated_transactions`) never mixed with real UPI initiation logs (`real_upi_attempts`).

### 3. External UPI Application Requirements & Status Limitations
- **Zero Network Permission:** PaySathi declares no `INTERNET` permission, runs no backend payment server, and never connects to bank, PSP, or NPCI APIs.
- **Compatible UPI App Requirement:** Initiating a real payment requires at least one compatible UPI app (such as PhonePe, Google Pay, BHIM, or Paytm) installed on the user's Android device. If none is installed, PaySathi displays a clear fallback message without crashing.
- **Response-Parsing & Verification Limitations:** Android UPI Intent `ActivityResult` extras vary across UPI apps—some return `Status`, `txnId`, or URL-encoded `response` strings, while others return `RESULT_CANCELED`, explicit `CANCELLED`/`ABORTED` tokens, or omit extras even when a transaction was submitted. Because PaySathi has no bank/NPCI/PSP verification API, all returned statuses remain **unverified** (`Success Response (Unverified)`, `Failure Response (Unverified)`, `Pending / Unknown`, `Returned Without Confirmation`, `Launch Failed`, `Interrupted — Status Unknown`), conflicting/ambiguous payloads map to `PENDING_UNVERIFIED`, and interrupted handoffs recover to `UNKNOWN_AFTER_INTERRUPTION`.
- **Duplicate Payment Protection & Security:** PaySathi generates unique internal attempt IDs (`PS-REAL-...`) and `paySathiRef` references, disables **Continue to UPI App** after launch, deduplicates activity callbacks, never auto-retries real payments, strips sensitive keys (`pin`, `mpin`, `otp`, `password`, `cvv`, `token`) from parsed responses, and never asks for or collects UPI PINs, OTPs, or banking passwords.
- **Pay by UPI ID & Receive Money Limitations:**
  - **Self-Entered Details:** PaySathi has no bank/NPCI/PSP lookup API, so neither manually entered recipient UPI IDs nor the user's saved **"My UPI Details"** ID are verified for bank ownership or spelling. Users are responsible for confirming UPI IDs and names before paying or sharing a Receive QR.
  - **No Incoming Payment Tracking:** When another person scans your PaySathi Receive Money QR from PhonePe, Google Pay, BHIM, Paytm, or another UPI app, the transfer completes exclusively between the payer's UPI app and your bank. PaySathi cannot detect, track, or mark incoming payments as received—always check your own UPI app or bank statement to confirm receipt.
  - **Safety Precautions:** Never share a UPI PIN, OTP, or password to "receive" money (UPI PIN is only required when *sending* money), double-check fixed/requested amount QRs before confirming, and inspect the target UPI ID carefully when paying manually.
- **QR Interoperability & Automated Verification:**
  - Automated unit (`Phase14QrInteroperabilityTest`, `Phase16UpiReliabilityTest`) and Android bitmap (`PaySathiPhase14UiAndBitmapTest`) tests encode QR payloads across Versions 1–22 and verify URI generation, special-character encoding, validation, duplicate protection, and conservative external response parsing.
- **Testing Limitation:** Android emulators without a real UPI app installed cannot complete external real-money authorization, and UPI app process-death/cancellation behavior differs by vendor. Real UPI handoff, interruption behavior, and cross-app Receive QR scanning should be tested manually on physical devices.
- **Minimal Permissions:**
  - `CAMERA` — Required only when opening the QR Scanner.
  - `POST_NOTIFICATIONS` — Optional on Android 13+ when enabling device notification-bar alerts in Settings.
  - Zero storage or network permissions (`INTERNET`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, and `READ_MEDIA_*` are never requested; QR PNG saves use Android Storage Access Framework `CreateDocument`).
- **Preloaded Demo Login:** Mobile `9876543210` · Password `PaySathi1` (or register any local demo account on the device).

---

## Setup, Building & Installing the APK

### Prerequisites
- **Android Studio** Ladybug / Meerkat (or newer) with **Android SDK Platform 35** (`compileSdk 35`, `targetSdk 35`, `minSdk 26`) and **JDK 17**.
- **Gradle `8.9+`** / Android Gradle Plugin `8.7.2` (internet access required on first Gradle sync to download dependencies).

### Building in Android Studio
1. Open the `paysaathi-android/` directory in Android Studio.
2. Allow Gradle to finish syncing project dependencies.
3. To install directly over USB/Wi-Fi debugging, select your physical device (`API 26+`) and click **Run → Run 'app'**.
4. To generate a standalone **Debug APK** for manual phone installation, click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
   - Output file: `paysaathi-android/app/build/outputs/apk/debug/app-debug.apk`

### Command-Line Verification & APK Generation (JDK 17 + Android SDK + Gradle)
```bash
cd paysaathi-android
gradle testDebugUnitTest      # Run all JVM unit tests (includes Phase 14 ZXing QR round-trip verification)
gradle assembleDebug          # Outputs app/build/outputs/apk/debug/app-debug.apk
gradle assembleRelease        # Builds release APK with R8 minification + resource shrinking
# Connected device or emulator required for instrumentation tests:
gradle connectedDebugAndroidTest
```
*(If your cloned repository includes the Gradle wrapper, you may substitute `./gradlew` for `gradle`.)*

### Automated GitHub Actions CI
A minimal workflow at `.github/workflows/android-ci.yml` automatically runs `testDebugUnitTest` and `assembleDebug` on pushes/pull requests touching `paysaathi-android/` and uploads `app-debug.apk` as a workflow artifact (`paysaathi-debug-apk`).

### Release Signing Setup
Release builds enable R8 code minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) using `app/proguard-rules.pro`.

To sign a release APK/AAB locally without committing credentials:
1. Create a local `paysaathi-android/keystore.properties` file (already ignored in `.gitignore`):
   ```properties
   storeFile=path/to/your-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```
   Or set environment variables `PAYSAATHI_KEYSTORE_PATH`, `PAYSAATHI_KEYSTORE_PASSWORD`, `PAYSAATHI_KEY_ALIAS`, and `PAYSAATHI_KEY_PASSWORD`.
2. Build with `gradle assembleRelease` (outputs `app/build/outputs/apk/release/app-release.apk` when signed, or `app-release-unsigned.apk` if no keystore is configured) or `gradle bundleRelease`.

---

## Installing PaySathi on a Real Android Phone (Android 11+ Sideloading Guide)

Follow these steps to install `app-debug.apk` on a physical Android phone:

1. **Obtain the APK:**
   - Build `app-debug.apk` in Android Studio or via `gradle assembleDebug` (found at `paysaathi-android/app/build/outputs/apk/debug/app-debug.apk`), or download the `paysaathi-debug-apk` artifact from GitHub Actions.
2. **Transfer the APK to your Android Phone:**
   - Copy `app-debug.apk` to your phone's **Downloads** folder via USB cable, or transfer it using Google Drive / local file sharing.
3. **Open the APK in Your File Manager:**
   - Open the **Files** (or **My Files**) app on your phone, navigate to **Downloads**, and tap `app-debug.apk`.
4. **Allow "Install Unknown Apps" (Android 11+):**
   - If Android displays *"For your security, your phone isn't allowed to install unknown apps from this source"*, tap **Settings** on the dialog (or go to **Settings → Apps → Special app access → Install unknown apps**), choose your File Manager app, and turn on **Allow from this source**.
   - Return and tap **Install** when prompted.
5. **Launch & Initial Setup:**
   - Tap **Open** to launch **PaySathi**.
   - Register a new local account or sign in with the preloaded demo login (`9876543210` / `PaySathi1`).
   - Grant **Camera** permission only when opening **Scan QR** (and optional **Notifications** permission on Android 13+ if you turn on device alerts in Settings).
   - *(Recommended after installation)*: Turn **"Allow from this source"** back off in Android Settings once installed.

---

## Key User Flows

Key flows available on a physical device or emulator:
- Welcome, Registration, and Local Demo Login
- Home Dashboard, Quick Safety Actions, Interrupted Real UPI Recovery Banner, and Bottom Navigation (`Home`, `Security`, `History`, `Profile`)
- Live CameraX QR Scanner, UPI Payment Preview with Offline QR Risk Breakdown, and High-Risk Acknowledgment Guard
- Simulated Demo Flow (`Preview → Confirmation → Processing → Receipt → History`) and Real UPI App Intent Flow (`Preview → Real UPI Review → External UPI App → Result & Safe Verification Guide`)
- Pay by UPI ID (`Manual Entry → Live Safety Check → Real UPI Review → External UPI App`)
- My UPI Details in Profile & Offline Receive Money QR (`Open/Fixed Amount → 4-Module Quiet Zone QR → Share PNG / Save PNG / Copy / Regenerate`)
- Offline Transaction Insights Charts, CSV/PDF/Text Export, Notification Inbox, Security Center, and Theme / Text-Scale Settings

---

## Manual Physical-Device Testing Checklist

Use this checklist when testing the installed APK on a real Android phone for the first time:

1. **Launch, Auth & Persistence**
   - [ ] App launches cleanly on Android 11+ without crashes.
   - [ ] Register a local account (or log in with `9876543210` / `PaySathi1`), close the app completely, reopen it, and confirm session persistence.
2. **Permissions & CameraX QR Scanner**
   - [ ] Open **Scan QR**: confirm runtime Camera permission prompt appears cleanly; test both denying (opens safe guidance/Settings shortcut) and granting permission.
   - [ ] Scan a standard `upi://pay?...` QR code, toggle flashlight, verify non-UPI/URL QRs are blocked safely, and tap **Scan Again** / Back.
3. **QR Safety Analyzer & High-Risk Guard**
   - [ ] Verify risk breakdown card appears before payment and `HIGH_RISK` QRs block proceeding until the explicit acknowledgment checkbox is ticked.
4. **Demo Simulation Mode & Exports**
   - [ ] Complete a Demo payment (`Preview → Confirmation → Processing → Receipt`), including simulating a failed demo attempt and retrying without duplicate records.
   - [ ] Open **History → Demo Ledger** and **Insights**; export CSV, PDF, and plain-text reports via Share / Save (confirming no storage permission prompt is needed).
5. **Pay by UPI ID**
   - [ ] Open **Pay by UPI ID** from the dashboard, test malformed UPI IDs / `http://` rejection, enter a valid handle + amount, confirm the *"Recipient details are provided by the user and have not been independently verified"* disclaimer is visible, and review safety score.
6. **Real UPI Intent Initiation (Cautious Voluntary Test)**
   - [ ] Tap **Pay Using UPI App** on Preview or Pay by UPI ID, inspect the **Real UPI Payment Review** warning screen, and tap **Continue to UPI App**.
   - [ ] Confirm Android shows the system UPI app chooser / installed UPI app (PhonePe, Google Pay, BHIM, Paytm).
   - [ ] Cancel inside the UPI app before entering your PIN and verify PaySathi handles the return conservatively (`Returned Without Confirmation` / `Pending / Unknown`) with **"Payment status not independently verified"** displayed.
   - [ ] *(Optional & strictly voluntary)* Only if you choose to test a real transfer, send a tiny amount (e.g., `₹1`) to your own secondary/trusted UPI ID, confirm the returned status remains labeled **unverified**, and verify `paySathiRef` in **History → Real UPI Attempts** (note: Demo Ledger totals must remain unchanged).
7. **Interrupted-Payment Recovery**
   - [ ] Initiate a Real UPI handoff (`Continue to UPI App`), switch to or stay in the external UPI app, and force-close/swipe away **PaySathi** from Android Recents *without* returning a result.
   - [ ] Reopen PaySathi and verify the Home Dashboard shows the **Interrupted Real UPI Attempt** recovery banner (`UNKNOWN_AFTER_INTERRUPTION`), verification checklist, and **Open UPI App to Check History** shortcut.
   - [ ] Record a manual **User-Reported Status** note and verify PaySathi's own unverified status label stays conservative.
8. **My UPI Details & Receive Money QR**
   - [ ] Open **Profile → My UPI Details**, save your personal UPI ID and display name, restart PaySathi, and confirm they persist.
   - [ ] Open **Receive Money**: verify open-amount QR generation, toggle a requested fixed amount + note, copy UPI ID, **Share QR** PNG, and **Save QR** PNG to Downloads via SAF.
   - [ ] Display or share the generated Receive Money QR and scan it using another phone's UPI app (PhonePe / Google Pay / BHIM / Paytm) to verify clean QR recognition and accurate payee/amount decoding.
9. **Security Center, Notifications, Accessibility & Cleanup**
   - [ ] Check **Security Center** (`1930` dialer and `cybercrime.gov.in` links), **Notifications**, **Settings** (Light/Dark/System theme, Normal/Large/Extra Large text scale, Android 13+ notification toggle), and **Demo Data Management** reset options.

---

## Educational Purpose & Disclaimer

PaySathi is an individual educational Android application. Simulated demo transactions run locally with no real money transfer, while the optional **Pay Using UPI App** action delegates real UPI payment authorization via standard Android Intent to an installed external UPI application. PaySathi does not connect to banks or payment gateways and cannot verify bank settlement.


