# PaySaathi — Native Android Architecture & Phased Build Plan

## 1. Reference Analysis & Upgrade Over Existing Prototype

### What We Studied & Kept
The existing PaySaathi web prototype proved the core safety workflows for older adults in India:
- **Pay Guard & Pressure Detector** (rule-based checks + reputation DB + simulated ML + AI explanation)
- **Message Explainer** (PII/OTP masking before AI inference)
- **Scam Gym** (10 interactive fake-money training scenarios across English, Hindi, and Kannada)
- **Safety Kit** (7 emergency steps + 1930 helpline + `cybercrime.gov.in` + local evidence checklist)
- **Fraud Reputation & Saathi Assistant** (non-accusatory single-report `"Under Review"` policy + calm voice Q&A)

### Why Native Android + FastAPI + PostgreSQL + ML Is Superior
1. **Real CameraX + Google ML Kit Barcode Scanning**: Deterministic, offline-first UPI QR parsing (`upi://pay?...`) with altered-parameter and phishing URL inspection.
2. **Real ML Kit On-Device OCR**: Screenshot text extraction inside Message Explainer without uploading raw screenshots to third-party servers before PII masking.
3. **Android `SpeechRecognizer` & `TextToSpeech`**: True bilingual/trilingual voice input and calm slower-paced speech output in English (`en-IN`), Hindi (`hi-IN`), and Kannada (`kn-IN`).
4. **Hardware-Backed Security**: `BiometricPrompt` app lock, `EncryptedSharedPreferences` / Android Keystore for session tokens, and zero storage of OTPs, UPI PINs, or banking passwords.
5. **Real Python FastAPI + PostgreSQL + scikit-learn Backend**: Parameterized SQL storage, rate-limited endpoints, real logistic/gradient-boosted fraud probability scoring with SHAP/feature-weight explanations, and Gemini context interpretation after server-side redaction.

---

## 2. Clean Layered Architecture

```
PaySaathiAndroid (Kotlin + Jetpack Compose + Material 3 + MVVM)
├── presentation / ui
│   ├── theme/          (Senior-friendly High-Contrast Palette, Dark/Light, Text Scale)
│   ├── navigation/     (Navigation Compose routes & animated NavHost)
│   ├── components/     (48dp+ touch targets, VerdictBanner, SaathiVoiceBar)
│   ├── dashboard/      (Smart Home Dashboard & ViewModel)
│   └── [Phase 2-6 Feature Screens]
├── domain
│   ├── model/          (Pure Kotlin data models; zero PIN/OTP/password fields)
│   └── usecase/        (Pay Guard rules, QR validation, PII masking, Safety Score)
└── data
    ├── remote/         (Retrofit + OkHttp TLS + Interceptor for FastAPI)
    ├── local/          (EncryptedSharedPreferences, DataStore accessibility prefs)
    └── repository/     (Single source of truth combining API + offline rules)

PaySaathiBackend (Python FastAPI + PostgreSQL + scikit-learn)
├── app/
│   ├── core/           (Env config, JWT/session security, rate limiter, PII redactor)
│   ├── db/             (Async PostgreSQL parameterized queries)
│   ├── ml/             (Feature extractor, scikit-learn model, explainability)
│   └── routers/        (auth, pay_guard, messages, scam_gym, reputation, payments_demo)
└── sql/
    └── schema.sql      (PostgreSQL tables with zero sensitive banking credentials)
```

---

## 3. Unique Enhancements Beyond the Reference

1. **Family Safety Circle**: Elderly user voluntarily designates a trusted family contact to receive high-risk scam warning alerts—with zero control over the elder's wallet or account.
2. **Scam Alert Radar**: Live feed of active India scam patterns (Digital Arrest, Electricity Disconnect, Fake KYC, Screen-Sharing/AnyDesk, QR Refund trap).
3. **Payment Pause**: Deliberate 5-second reflection timer + verification checklist when AMBER or RED risk indicators trigger.
4. **Local-Language Conversational Risk Explanations**: Natural, respectful Kannada and Hindi risk summaries rather than literal technical text.
5. **Digital Safety Score**: Educational readiness meter based on Scam Gym completion, Safety Kit familiarity, and safe check habits—explicitly labelled *not* a financial guarantee.
6. **Fraud Pattern Insights**: Anonymized aggregate category statistics from verified community warnings.
7. **Voice-First Navigation**: Hands-free voice routing to Scan & Pay, Pay Guard, Message Explainer, or Emergency Mode.
8. **Guided Emergency Mode**: One-tap UI simplification converting the dashboard into a calm, large-button recovery checklist (`Hang Up -> Call Bank -> Call 1930 -> cybercrime.gov.in`).

---

## 4. Phased Implementation Roadmap

- **Phase 1 (Delivered Now)**: Architecture, Gradle & Android Studio project setup, Manifest & permissions, English/Hindi/Kannada string resources, Senior Material 3 Theme (Light/Dark + font scaling), Navigation Compose graph, Smart Home Dashboard (`DashboardScreen` + `DashboardViewModel`), and PostgreSQL + FastAPI foundation.
- **Phase 2**: Advanced Payment Experience (`Scan & Pay` with CameraX + ML Kit QR, `Payment Review`, `Payment Pause`, `Send Money`, `Payment History` demo ledger).
- **Phase 3**: Multi-Layer `Pay Guard`, FastAPI `scikit-learn` ML pipeline + PostgreSQL integration, and `Scam Alert Radar` + `Fraud Pattern Insights`.
- **Phase 4**: `Saathi AI Voice Assistant` (SpeechRecognizer + TTS + Voice-First Navigation) & `Message Explainer` (ML Kit on-device OCR + PII masking).
- **Phase 5**: `Scam Gym` (11+ interactive scenarios, difficulty levels, achievements) & `Community Fraud Reputation` (multi-report threshold, expiry, appeals).
- **Phase 6**: `Safety Kit` + `Guided Emergency Mode`, `Family Safety Circle`, `BiometricPrompt` App Lock, and End-to-End Test Suite.
