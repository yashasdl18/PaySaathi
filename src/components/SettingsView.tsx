import { useState } from 'react';
import {
  ArrowLeft,
  Bell,
  CheckCircle2,
  Eye,
  FlaskConical,
  HelpCircle,
  Lock,
  Play,
  Save,
  User,
  Volume2,
} from 'lucide-react';
import {
  INITIAL_REPUTATION_DB,
  MESSAGE_EXPLAINER_SAMPLES,
  PAY_GUARD_TEST_PRESETS,
} from '../data/demoData';
import { DEMO_QR_SAMPLES } from '../data/paymentDemoData';
import { TranslationBundle } from '../i18n/translations';
import {
  analyzeMessageRuleBased,
  evaluatePayGuard,
} from '../services/fraudEngine';
import { parseUpiQrPayload } from '../services/upiQrParser';
import {
  LanguageCode,
  ReputationRecord,
  SpeechSpeed,
  TextScale,
  UserProfile,
  UserSettings,
} from '../types/paysaathi';

interface SettingsViewProps {
  profile: UserProfile;
  settings: UserSettings;
  reputationDb: ReputationRecord[];
  onSaveProfile: (p: UserProfile) => void;
  onUpdateSettings: (s: UserSettings) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

interface SelfTestResult {
  name: string;
  expected: string;
  actual: string;
  passed: boolean;
}

export function SettingsView({
  profile,
  settings,
  reputationDb,
  onSaveProfile,
  onUpdateSettings,
  onBackToDashboard,
  t,
}: SettingsViewProps) {
  const [name, setName] = useState(profile.name);
  const [contactName, setContactName] = useState(profile.emergencyContactName);
  const [contactPhone, setContactPhone] = useState(profile.emergencyContactPhone);
  const [profileSaved, setProfileSaved] = useState(false);
  const [testResults, setTestResults] = useState<SelfTestResult[] | null>(null);

  const handleProfileSave = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveProfile({
      name: name.trim() || 'Friend',
      preferredLanguage: settings.language,
      emergencyContactName: contactName.trim(),
      emergencyContactPhone: contactPhone.trim(),
    });
    setProfileSaved(true);
    setTimeout(() => setProfileSaved(false), 3000);
  };

  const runSelfVerification = () => {
    const db = reputationDb.length > 0 ? reputationDb : INITIAL_REPUTATION_DB;
    const checks: SelfTestResult[] = [];

    // Pay Guard tests (covering Section 19 scenarios)
    const pgKnown = evaluatePayGuard(PAY_GUARD_TEST_PRESETS[0].data, db, 'en');
    checks.push({
      name: 'Pay Guard: Normal known recipient',
      expected: 'GREEN',
      actual: pgKnown.verdict,
      passed: pgKnown.verdict === 'GREEN',
    });

    const pgNew = evaluatePayGuard(PAY_GUARD_TEST_PRESETS[1].data, db, 'en');
    checks.push({
      name: 'Pay Guard: New recipient',
      expected: 'AMBER',
      actual: pgNew.verdict,
      passed: pgNew.verdict === 'AMBER',
    });

    const pgHighAmount = evaluatePayGuard(
      { ...PAY_GUARD_TEST_PRESETS[0].data, amount: 25000, isNewRecipient: true },
      db,
      'en'
    );
    checks.push({
      name: 'Pay Guard: High payment amount (₹25,000)',
      expected: 'AMBER or RED',
      actual: pgHighAmount.verdict,
      passed: pgHighAmount.verdict === 'AMBER' || pgHighAmount.verdict === 'RED',
    });

    const pgBankOtp = evaluatePayGuard(PAY_GUARD_TEST_PRESETS[2].data, db, 'en');
    checks.push({
      name: 'Pay Guard: Fake bank call + Urgency + Secrecy + OTP + Reported UPI',
      expected: 'RED',
      actual: pgBankOtp.verdict,
      passed: pgBankOtp.verdict === 'RED',
    });

    const pgCollect = evaluatePayGuard(PAY_GUARD_TEST_PRESETS[4].data, db, 'en');
    checks.push({
      name: 'Pay Guard: UPI Collect Request + Phone Pressure',
      expected: 'RED',
      actual: pgCollect.verdict,
      passed: pgCollect.verdict === 'RED',
    });

    // Message Explainer tests (covering Section 19 samples)
    const msgBank = analyzeMessageRuleBased(MESSAGE_EXPLAINER_SAMPLES[0].text, 'en');
    checks.push({
      name: 'Message Explainer: Genuine-looking Bank Alert',
      expected: 'Bank Alert (GREEN)',
      actual: `${msgBank.classification} (${msgBank.riskLevel})`,
      passed: msgBank.classification === 'Bank Alert' && msgBank.riskLevel === 'GREEN',
    });

    const msgOtp = analyzeMessageRuleBased(MESSAGE_EXPLAINER_SAMPLES[1].text, 'en');
    checks.push({
      name: 'Message Explainer: OTP Message (with masking)',
      expected: 'OTP Message (GREEN)',
      actual: `${msgOtp.classification} (${msgOtp.riskLevel})`,
      passed: msgOtp.classification === 'OTP Message' && msgOtp.riskLevel === 'GREEN',
    });

    const msgLottery = analyzeMessageRuleBased(MESSAGE_EXPLAINER_SAMPLES[3].text, 'en');
    checks.push({
      name: 'Message Explainer: Fake Lottery Scam',
      expected: 'Potential Scam (RED)',
      actual: `${msgLottery.classification} (${msgLottery.riskLevel})`,
      passed: msgLottery.classification === 'Potential Scam' && msgLottery.riskLevel === 'RED',
    });

    const msgKyc = analyzeMessageRuleBased(MESSAGE_EXPLAINER_SAMPLES[4].text, 'en');
    checks.push({
      name: 'Message Explainer: Fake KYC Scam + OTP Masked',
      expected: 'Potential Scam (RED) + Masked',
      actual: `${msgKyc.classification} (${msgKyc.riskLevel}), masked=${msgKyc.maskedPreview.maskedCount}`,
      passed: msgKyc.riskLevel === 'RED' && msgKyc.maskedPreview.maskedCount >= 1,
    });

    const msgCust = analyzeMessageRuleBased(MESSAGE_EXPLAINER_SAMPLES[7].text, 'en');
    checks.push({
      name: 'Message Explainer: Fake Customer Care',
      expected: 'Potential Scam (RED)',
      actual: `${msgCust.classification} (${msgCust.riskLevel})`,
      passed: msgCust.riskLevel === 'RED',
    });

    // QR Parser & Validation tests
    const qrMerchant = parseUpiQrPayload(DEMO_QR_SAMPLES[1].payload);
    checks.push({
      name: 'UPI QR Parser: Fixed amount merchant QR',
      expected: 'Valid UPI, fixed ₹820',
      actual: `valid=${qrMerchant.isValidUpi}, amount=${qrMerchant.amount}, fixed=${qrMerchant.amountFixed}`,
      passed: qrMerchant.isValidUpi && qrMerchant.amount === 820 && qrMerchant.amountFixed,
    });

    const qrScam = parseUpiQrPayload(DEMO_QR_SAMPLES[2].payload);
    checks.push({
      name: 'UPI QR Parser: Suspicious KYC / Prize QR flags warning indicators',
      expected: 'Suspicious indicators >= 1',
      actual: `indicators=${qrScam.suspiciousIndicators.length}`,
      passed: qrScam.suspiciousIndicators.length >= 1,
    });

    const qrPhish = parseUpiQrPayload(DEMO_QR_SAMPLES[3].payload);
    checks.push({
      name: 'UPI QR Parser: Reject external phishing URL QR',
      expected: 'Invalid UPI QR',
      actual: `valid=${qrPhish.isValidUpi}`,
      passed: !qrPhish.isValidUpi && qrPhish.validationIssues.length >= 1,
    });

    setTestResults(checks);
  };

  return (
    <div className="space-y-6">
      <div>
        <button
          type="button"
          onClick={onBackToDashboard}
          className="mb-2 inline-flex min-h-[44px] items-center gap-1.5 text-sm font-bold text-blue-800 hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>{t.common.back}</span>
        </button>
        <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950">
          {t.dashboard.settingsTitle}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">
          {t.dashboard.settingsDesc}
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* User Profile */}
        <form
          onSubmit={handleProfileSave}
          className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card"
        >
          <div className="flex items-center gap-2.5">
            <User className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-xl font-bold text-slate-950">
              {t.settings.profileTitle}
            </h2>
          </div>

          <div>
            <label htmlFor="prof-name" className="block text-sm font-bold text-slate-900 mb-1">
              {t.settings.nameLabel}
            </label>
            <input
              id="prof-name"
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div>
            <label htmlFor="prof-fam-name" className="block text-sm font-bold text-slate-900 mb-1">
              {t.settings.familyNameLabel}
            </label>
            <input
              id="prof-fam-name"
              type="text"
              value={contactName}
              onChange={(e) => setContactName(e.target.value)}
              placeholder="e.g., Priya Sharma (Daughter)"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div>
            <label htmlFor="prof-fam-phone" className="block text-sm font-bold text-slate-900 mb-1">
              {t.settings.familyPhoneLabel}
            </label>
            <input
              id="prof-fam-phone"
              type="tel"
              value={contactPhone}
              onChange={(e) => setContactPhone(e.target.value)}
              placeholder="e.g., +91 98XXXXXXXX"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base tabular-nums"
            />
          </div>

          <button
            type="submit"
            className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-2.5 text-base font-bold text-white hover:bg-blue-900"
          >
            {profileSaved ? <CheckCircle2 className="h-5 w-5" /> : <Save className="h-5 w-5" />}
            <span>{profileSaved ? t.settings.profileSaved : t.settings.saveProfileBtn}</span>
          </button>
        </form>

        {/* Language, Accessibility & Notification Controls */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-5 hc-card">
          <div className="flex items-center gap-2.5">
            <Eye className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-xl font-bold text-slate-950">
              {t.settings.accessibilityTitle}
            </h2>
          </div>

          <div>
            <p className="text-sm font-bold text-slate-900 mb-2">
              {t.settings.preferredLanguage}
            </p>
            <div className="grid grid-cols-3 gap-2">
              {(
                [
                  { code: 'en', label: 'English' },
                  { code: 'hi', label: 'हिन्दी' },
                  { code: 'kn', label: 'ಕನ್ನಡ' },
                ] as Array<{ code: LanguageCode; label: string }>
              ).map((lang) => (
                <button
                  key={lang.code}
                  type="button"
                  onClick={() =>
                    onUpdateSettings({ ...settings, language: lang.code })
                  }
                  className={`min-h-[46px] rounded-xl border text-base font-bold ${
                    settings.language === lang.code
                      ? 'border-blue-800 bg-blue-800 text-white'
                      : 'border-slate-300 bg-white text-slate-800'
                  }`}
                >
                  {lang.label}
                </button>
              ))}
            </div>
          </div>

          <div>
            <p className="text-sm font-bold text-slate-900 mb-2">
              {t.settings.textSize}
            </p>
            <div className="grid grid-cols-3 gap-2">
              {(
                [
                  { id: 'normal', label: 'Normal' },
                  { id: 'large', label: 'Large' },
                  { id: 'xlarge', label: 'Extra Large' },
                ] as Array<{ id: TextScale; label: string }>
              ).map((sz) => (
                <button
                  key={sz.id}
                  type="button"
                  onClick={() =>
                    onUpdateSettings({ ...settings, textScale: sz.id })
                  }
                  className={`min-h-[46px] rounded-xl border text-sm font-bold ${
                    settings.textScale === sz.id
                      ? 'border-blue-800 bg-blue-800 text-white'
                      : 'border-slate-300 bg-white text-slate-800'
                  }`}
                >
                  {sz.label}
                </button>
              ))}
            </div>
          </div>

          <div>
            <div className="flex items-center gap-2 mb-2">
              <Volume2 className="h-4 w-4 text-slate-700" />
              <p className="text-sm font-bold text-slate-900">
                {t.settings.speechSpeed}
              </p>
            </div>
            <div className="grid grid-cols-3 gap-2">
              {(
                [
                  { id: 'slow', label: 'Slow' },
                  { id: 'normal', label: 'Normal' },
                  { id: 'fast', label: 'Fast' },
                ] as Array<{ id: SpeechSpeed; label: string }>
              ).map((sp) => (
                <button
                  key={sp.id}
                  type="button"
                  onClick={() =>
                    onUpdateSettings({ ...settings, speechSpeed: sp.id })
                  }
                  className={`min-h-[46px] rounded-xl border text-sm font-bold ${
                    settings.speechSpeed === sp.id
                      ? 'border-blue-800 bg-blue-800 text-white'
                      : 'border-slate-300 bg-white text-slate-800'
                  }`}
                >
                  {sp.label}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-3 pt-1">
            <SettingToggle
              label={t.settings.highContrastToggle}
              checked={settings.highContrast}
              onChange={(val) =>
                onUpdateSettings({ ...settings, highContrast: val })
              }
            />
            <SettingToggle
              label={t.settings.voiceAutoReadToggle}
              checked={settings.voiceAssistance}
              onChange={(val) =>
                onUpdateSettings({ ...settings, voiceAssistance: val })
              }
            />
            <div className="flex items-center gap-2 pt-2">
              <Bell className="h-4 w-4 text-slate-700" />
              <p className="text-sm font-bold text-slate-900">
                {t.settings.notificationsHeading}
              </p>
            </div>
            <SettingToggle
              label={t.settings.scamRemindersToggle}
              checked={settings.scamAlertReminders}
              onChange={(val) =>
                onUpdateSettings({ ...settings, scamAlertReminders: val })
              }
            />
            <SettingToggle
              label={t.settings.saathiSimpleToggle}
              checked={settings.saathiSimpleMode}
              onChange={(val) =>
                onUpdateSettings({ ...settings, saathiSimpleMode: val })
              }
            />
          </div>
        </section>
      </div>

      {/* Privacy & Architecture Information */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-3 hc-card">
          <div className="flex items-center gap-2">
            <Lock className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-lg font-bold text-slate-950">
              {t.settings.privacyTitle}
            </h2>
          </div>
          <ul className="list-disc pl-5 space-y-1.5 text-sm sm:text-base text-slate-700 leading-relaxed">
            <li>PaySaathi never connects to real bank accounts or UPI payment rails.</li>
            <li>The app never asks for your UPI PIN, ATM PIN, OTP, or banking password.</li>
            <li>OTPs, phone numbers, and account numbers are masked before AI analysis.</li>
            <li>Raw SMS texts are not stored permanently; only masked summaries are saved if you choose to save to Recent Activity.</li>
          </ul>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-3 hc-card">
          <div className="flex items-center gap-2">
            <HelpCircle className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-lg font-bold text-slate-950">
              {t.settings.aboutTitle}
            </h2>
          </div>
          <p className="text-sm sm:text-base text-slate-700 leading-relaxed">
            This interactive mobile-first web prototype demonstrates all PaySaathi modules using React, TypeScript, and an Express API server. The intended production architecture pairs a native Kotlin Jetpack Compose Android app with a Python FastAPI backend, PostgreSQL database, and scikit-learn fraud classifier.
          </p>
          <p className="text-sm text-slate-600">
            Demo disclosures: ML scoring runs a simulated logistic scoring engine (`POST /api/ml/predict-risk`), screenshot OCR uses demo mode, and fraud reports are saved locally in the prototype database.
          </p>
        </section>
      </div>

      {/* Interactive Self-Verification Test Suite for Viva / QA */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <FlaskConical className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-lg font-bold text-slate-950">
              {t.settings.testSuiteTitle}
            </h2>
          </div>
          <button
            type="button"
            onClick={runSelfVerification}
            className="flex min-h-[44px] items-center gap-2 rounded-xl bg-blue-800 px-4 py-2 text-sm font-bold text-white hover:bg-blue-900"
          >
            <Play className="h-4 w-4" />
            <span>{t.settings.runTestsBtn}</span>
          </button>
        </div>

        {testResults && (
          <div className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-slate-50 px-4">
            {testResults.map((tr) => (
              <div
                key={tr.name}
                className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 py-3 text-sm"
              >
                <div>
                  <p className="font-bold text-slate-900">{tr.name}</p>
                  <p className="text-slate-600">
                    Expected: {tr.expected} · Actual: {tr.actual}
                  </p>
                </div>
                <span
                  className={`font-bold shrink-0 ${
                    tr.passed ? 'text-emerald-700' : 'text-red-700'
                  }`}
                >
                  {tr.passed ? 'PASS' : 'FAIL'}
                </span>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

interface SettingToggleProps {
  label: string;
  checked: boolean;
  onChange: (val: boolean) => void;
}

function SettingToggle({ label, checked, onChange }: SettingToggleProps) {
  return (
    <label className="flex min-h-[48px] cursor-pointer items-center justify-between gap-3 rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5">
      <span className="text-sm sm:text-base font-semibold text-slate-900">{label}</span>
      <input
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="h-5 w-5 rounded border-slate-400 text-blue-800"
      />
    </label>
  );
}
