import { useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Cpu,
  Database,
  Mic,
  RotateCcw,
  ShieldAlert,
  ShieldCheck,
  Volume2,
} from 'lucide-react';
import { PAY_GUARD_TEST_PRESETS } from '../data/demoData';
import { TranslationBundle } from '../i18n/translations';
import { evaluatePayGuard } from '../services/fraudEngine';
import { speakText } from '../services/voiceService';
import {
  ActivityRecord,
  AuthorityType,
  LanguageCode,
  PayGuardInput,
  PayGuardResult,
  ReputationRecord,
  SpeechSpeed,
} from '../types/paysaathi';
import { RiskVerdictBanner } from './ui/RiskVerdictBanner';

interface PayGuardViewProps {
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  reputationDb: ReputationRecord[];
  onSaveActivity: (activity: ActivityRecord) => void;
  onAskSaathiWithContext: (question: string, summary: string) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

const EMPTY_INPUT: PayGuardInput = {
  recipientName: '',
  recipientIdentifier: '',
  amount: 0,
  reason: '',
  isNewRecipient: true,
  isOnPhoneCall: false,
  isCallerPressuring: false,
  isUrgent: false,
  isSecrecyRequested: false,
  callerClaimedAuthority: 'none',
  askedForOtpOrPin: false,
  isCollectRequest: false,
};

export function PayGuardView({
  language,
  speechSpeed,
  reputationDb,
  onSaveActivity,
  onAskSaathiWithContext,
  onBackToDashboard,
  t,
}: PayGuardViewProps) {
  const [form, setForm] = useState<PayGuardInput>(EMPTY_INPUT);
  const [amountText, setAmountText] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<PayGuardResult | null>(null);
  const [savedNotice, setSavedNotice] = useState(false);
  const [showArchitecture, setShowArchitecture] = useState(false);

  // Live Reputation DB check while typing recipient identifier
  const liveRepMatch = form.recipientIdentifier.trim()
    ? reputationDb.find(
        (r) =>
          r.identifier.trim().toLowerCase() ===
          form.recipientIdentifier.trim().toLowerCase()
      ) ?? null
    : null;

  const applyPreset = (presetInput: PayGuardInput) => {
    setForm(presetInput);
    setAmountText(String(presetInput.amount));
    setError('');
    setResult(null);
    setSavedNotice(false);
  };

  const handleReset = () => {
    setForm(EMPTY_INPUT);
    setAmountText('');
    setError('');
    setResult(null);
    setSavedNotice(false);
  };

  const handleCheckSafety = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSavedNotice(false);

    const parsedAmount = Number(amountText);
    if (!form.recipientName.trim() && !form.recipientIdentifier.trim()) {
      setError('Please enter the recipient name or UPI ID / phone number.');
      return;
    }
    if (!form.recipientIdentifier.trim()) {
      setError('Please enter a UPI ID or phone number.');
      return;
    }
    if (!amountText || Number.isNaN(parsedAmount) || parsedAmount <= 0) {
      setError('Please enter a valid payment amount greater than ₹0.');
      return;
    }

    const payload: PayGuardInput = {
      ...form,
      recipientName: form.recipientName.trim() || 'Unknown Recipient',
      recipientIdentifier: form.recipientIdentifier.trim(),
      amount: parsedAmount,
      reason: form.reason.trim() || 'Not specified',
    };

    setLoading(true);
    try {
      const response = await fetch('/api/ml/predict-risk', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          input: payload,
          language,
          extraReputation: reputationDb,
        }),
      });
      if (!response.ok) {
        throw new Error('Server check unavailable');
      }
      const data = (await response.json()) as PayGuardResult;
      setResult(data);
    } catch {
      const localResult = evaluatePayGuard(payload, reputationDb, language, 'local-rule-engine');
      setResult(localResult);
    } finally {
      setLoading(false);
    }
  };

  const handleSaveResult = () => {
    if (!result) return;
    onSaveActivity({
      id: `act-${Date.now()}`,
      type: 'Payment Safety Check',
      title: `Checked ${result.input.recipientName} (₹${result.input.amount.toLocaleString('en-IN')})`,
      summary: `${result.verdict} — ${result.explanation}`,
      timestamp: result.checkedAt,
      status: result.verdict === 'RED' ? 'Stopped / High Risk' : 'Completed',
      verdict: result.verdict,
      details: {
        Recipient: `${result.input.recipientName} (${result.input.recipientIdentifier})`,
        Amount: `₹${result.input.amount.toLocaleString('en-IN')}`,
        Reason: result.input.reason,
        RiskScore: `${result.riskScore}/100 (Informational)`,
        MLSimulatedScore: `${result.mlSimulatedScore}/100 (${result.mlModelLabel})`,
        WarningSigns:
          result.ruleTriggers.length > 0
            ? result.ruleTriggers
            : [t.payGuard.noSignsText],
      },
    });
    setSavedNotice(true);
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
          {t.payGuard.title}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">{t.payGuard.subtitle}</p>
      </div>

      {/* Quick Demo Presets */}
      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 hc-card">
        <p className="text-sm font-bold text-slate-800 mb-3">{t.payGuard.presetsLabel}</p>
        <div className="flex flex-wrap gap-2">
          {PAY_GUARD_TEST_PRESETS.map((preset) => (
            <button
              key={preset.id}
              type="button"
              onClick={() => applyPreset(preset.data)}
              className="min-h-[44px] rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm font-semibold text-slate-900 hover:bg-blue-50 hover:border-blue-400 transition-colors"
            >
              {preset.label} · <span className="text-slate-600">{preset.badge}</span>
            </button>
          ))}
        </div>
      </section>

      {result ? (
        <div className="space-y-5">
          <RiskVerdictBanner
            verdict={result.verdict}
            headline={
              result.verdict === 'RED'
                ? t.payGuard.verdictRed
                : result.verdict === 'AMBER'
                ? t.payGuard.verdictAmber
                : t.payGuard.verdictGreen
            }
            explanation={result.explanation}
            riskScore={result.riskScore}
            scoreLabel={t.payGuard.riskScoreLabel}
          />

          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              onClick={() =>
                speakText(
                  `${result.explanation} ${result.recommendedActions[0] || ''}`,
                  language,
                  speechSpeed
                )
              }
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base font-bold text-slate-900 hover:bg-slate-50"
            >
              <Volume2 className="h-5 w-5 text-blue-800" />
              <span>{t.payGuard.readAloud}</span>
            </button>

            <button
              type="button"
              onClick={() =>
                onAskSaathiWithContext(
                  result.verdict === 'RED'
                    ? 'Why is this payment red and what should I do?'
                    : 'Please explain this payment safety result in simple words.',
                  `Pay Guard verdict: ${result.verdict}, Score: ${result.riskScore}/100, Recipient: ${result.input.recipientName}, Amount: ₹${result.input.amount}. ${result.explanation}`
                )
              }
              className="flex min-h-[48px] items-center gap-2 rounded-xl bg-blue-800 px-5 py-2.5 text-base font-bold text-white hover:bg-blue-900"
            >
              <Mic className="h-5 w-5" />
              <span>{t.payGuard.askSaathiResult}</span>
            </button>

            <button
              type="button"
              onClick={handleSaveResult}
              disabled={savedNotice}
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-emerald-700 bg-emerald-50 px-5 py-2.5 text-base font-bold text-emerald-900 hover:bg-emerald-100 disabled:opacity-70"
            >
              <CheckCircle2 className="h-5 w-5" />
              <span>{savedNotice ? t.common.saved : t.payGuard.saveToActivity}</span>
            </button>

            <button
              type="button"
              onClick={() => setResult(null)}
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base font-semibold text-slate-800 hover:bg-slate-50"
            >
              <RotateCcw className="h-5 w-5" />
              <span>{t.payGuard.editAnother}</span>
            </button>

            <button
              type="button"
              onClick={onBackToDashboard}
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base font-semibold text-slate-800 hover:bg-slate-50"
            >
              <span>{t.payGuard.backToHome}</span>
            </button>
          </div>

          <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
              <h2 className="font-display text-lg font-bold text-slate-950">
                {t.payGuard.detectedSigns}
              </h2>
              {result.ruleTriggers.length === 0 ? (
                <p className="text-base text-slate-700">{t.payGuard.noSignsText}</p>
              ) : (
                <ul className="space-y-2.5 list-disc pl-5 text-base text-slate-800">
                  {result.ruleTriggers.map((trigger, i) => (
                    <li key={i} className="leading-relaxed">
                      {trigger}
                    </li>
                  ))}
                </ul>
              )}

              <div className="border-t border-slate-200 pt-4">
                <h3 className="font-display text-lg font-bold text-slate-950 mb-2">
                  {t.payGuard.recommendedActions}
                </h3>
                <ul className="space-y-2 list-disc pl-5 text-base text-slate-800">
                  {result.recommendedActions.map((act, i) => (
                    <li key={i} className="leading-relaxed">
                      {act}
                    </li>
                  ))}
                </ul>
              </div>
            </div>

            <div className="space-y-5">
              <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 hc-card">
                <h2 className="font-display text-lg font-bold text-slate-950 mb-3">
                  {t.payGuard.paymentDetailsTitle}
                </h2>
                <dl className="divide-y divide-slate-100 text-base">
                  <div className="flex justify-between gap-4 py-2">
                    <dt className="text-slate-600">{t.payGuard.recipientLabel}</dt>
                    <dd className="font-bold text-slate-900 text-right">
                      {result.input.recipientName}
                    </dd>
                  </div>
                  <div className="flex justify-between gap-4 py-2">
                    <dt className="text-slate-600">{t.payGuard.upiPhoneLabel}</dt>
                    <dd className="font-mono-tabular font-semibold text-slate-900 text-right">
                      {result.input.recipientIdentifier}
                    </dd>
                  </div>
                  <div className="flex justify-between gap-4 py-2">
                    <dt className="text-slate-600">{t.payGuard.amountLabel}</dt>
                    <dd className="font-bold text-slate-900 tabular-nums text-right">
                      ₹{result.input.amount.toLocaleString('en-IN')}
                    </dd>
                  </div>
                  <div className="flex justify-between gap-4 py-2">
                    <dt className="text-slate-600">{t.payGuard.reasonLabel}</dt>
                    <dd className="font-medium text-slate-900 text-right">
                      {result.input.reason}
                    </dd>
                  </div>
                </dl>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-3 hc-card">
                <div className="flex items-center gap-2 text-slate-900">
                  <Cpu className="h-5 w-5 text-blue-800" />
                  <h2 className="font-display text-lg font-bold">
                    {t.payGuard.hybridTitle}
                  </h2>
                </div>
                <p className="text-sm text-slate-600 hc-muted">
                  {result.mlModelLabel} · {t.payGuard.mlScoreLabel}:{' '}
                  <strong className="tabular-nums text-slate-900">
                    {result.mlSimulatedScore}/100
                  </strong>
                </p>

                <div className="flex items-center gap-2 text-sm text-slate-700 pt-1">
                  <Database className="h-4 w-4 text-slate-500 shrink-0" />
                  <span>
                    {t.payGuard.reputationLabel}:{' '}
                    {result.reputationMatch
                      ? `${result.reputationMatch.status} (${result.reputationMatch.reportCount} report(s))`
                      : t.payGuard.noReputationMatch}
                  </span>
                </div>

                <div className="space-y-1.5 pt-2">
                  {result.mlFeatureContributions
                    .filter((f) => f.active)
                    .map((f) => (
                      <div
                        key={f.feature}
                        className="flex items-center justify-between text-sm bg-slate-50 rounded-lg px-3 py-1.5"
                      >
                        <span className="font-medium text-slate-800">{f.feature}</span>
                        <span className="font-mono-tabular font-bold text-slate-900">
                          +{f.impact} pts
                        </span>
                      </div>
                    ))}
                </div>

                {/* Expandable 5-Layer Architecture & Future FastAPI/scikit-learn Payload Inspector */}
                <button
                  type="button"
                  onClick={() => setShowArchitecture((v) => !v)}
                  className="mt-2 inline-flex min-h-[44px] items-center gap-1.5 text-sm font-bold text-blue-800 hover:underline"
                >
                  <span>{t.payGuard.pipelineToggle}</span>
                  {showArchitecture ? (
                    <ChevronUp className="h-4 w-4" />
                  ) : (
                    <ChevronDown className="h-4 w-4" />
                  )}
                </button>

                {showArchitecture && (
                  <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5 text-xs space-y-2 text-slate-800">
                    <p className="font-bold text-slate-900">
                      5-Layer Fraud Detection Pipeline ({result.source})
                    </p>
                    <ol className="list-decimal pl-4 space-y-1">
                      <li>Rule-Based Safety Engine (authoritative, cannot be downgraded)</li>
                      <li>Behavioral Pressure & Keyword Pattern Analysis</li>
                      <li>Scam Reputation Database Lookup</li>
                      <li>Simulated Logistic Scoring (ready for Python scikit-learn model)</li>
                      <li>Plain-Language Explanation Generator</li>
                    </ol>
                    <pre className="overflow-x-auto rounded-lg bg-slate-900 p-2.5 text-[11px] text-slate-100 font-mono-tabular">
                      {JSON.stringify(
                        {
                          endpoint: 'POST /api/ml/predict-risk',
                          verdict: result.verdict,
                          risk_score: result.riskScore,
                          simulated_ml_score: result.mlSimulatedScore,
                          active_features: result.mlFeatureContributions
                            .filter((f) => f.active)
                            .map((f) => f.feature),
                        },
                        null,
                        2
                      )}
                    </pre>
                  </div>
                )}
              </div>
            </div>
          </div>

          <p className="rounded-xl border border-slate-200 bg-slate-100 px-4 py-3 text-sm font-medium text-slate-700">
            {result.disclaimer}
          </p>
        </div>
      ) : (
        <form
          onSubmit={handleCheckSafety}
          className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-7 space-y-6 shadow-xs hc-card"
        >
          {error && (
            <div
              role="alert"
              className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-base font-semibold text-red-900"
            >
              {error}
            </div>
          )}

          {liveRepMatch && (
            <div
              role="status"
              className={`rounded-xl border p-4 flex items-start gap-3 ${
                liveRepMatch.status === 'Verified Warning'
                  ? 'border-red-300 bg-red-50 text-red-950'
                  : 'border-amber-300 bg-amber-50 text-amber-950'
              }`}
            >
              <ShieldAlert className="h-5 w-5 shrink-0 mt-0.5" />
              <div className="text-sm sm:text-base">
                <p className="font-bold">
                  {t.payGuard.liveRepMatch}: {liveRepMatch.status} ({liveRepMatch.reportCount}{' '}
                  report(s))
                </p>
                <p>{liveRepMatch.summary}</p>
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
            <div>
              <label
                htmlFor="pg-name"
                className="block text-base font-bold text-slate-900 mb-1.5"
              >
                {t.payGuard.recipientName}
              </label>
              <input
                id="pg-name"
                type="text"
                value={form.recipientName}
                onChange={(e) => setForm({ ...form, recipientName: e.target.value })}
                placeholder="e.g., Ramesh Kirana or Unknown Caller"
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base text-slate-950"
              />
            </div>

            <div>
              <label
                htmlFor="pg-id"
                className="block text-base font-bold text-slate-900 mb-1.5"
              >
                {t.payGuard.recipientIdentifier} *
              </label>
              <input
                id="pg-id"
                type="text"
                value={form.recipientIdentifier}
                onChange={(e) =>
                  setForm({ ...form, recipientIdentifier: e.target.value })
                }
                placeholder="e.g., name@okaxis or 9876543210"
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base text-slate-950"
              />
            </div>

            <div>
              <label
                htmlFor="pg-amount"
                className="block text-base font-bold text-slate-900 mb-1.5"
              >
                {t.payGuard.amount} *
              </label>
              <input
                id="pg-amount"
                type="number"
                min="1"
                step="any"
                value={amountText}
                onChange={(e) => setAmountText(e.target.value)}
                placeholder="e.g., 1500"
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base text-slate-950 tabular-nums"
              />
            </div>

            <div>
              <label
                htmlFor="pg-reason"
                className="block text-base font-bold text-slate-900 mb-1.5"
              >
                {t.payGuard.reason}
              </label>
              <input
                id="pg-reason"
                type="text"
                value={form.reason}
                onChange={(e) => setForm({ ...form, reason: e.target.value })}
                placeholder="e.g., Monthly groceries, KYC verify, bill..."
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base text-slate-950"
              />
            </div>
          </div>

          <div className="border-t border-slate-200 pt-5 space-y-4">
            <h2 className="font-display text-lg font-bold text-slate-950">
              {t.payGuard.questionsHeading}
            </h2>

            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              <YesNoToggle
                label={t.payGuard.qNewRecipient}
                value={form.isNewRecipient}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, isNewRecipient: val })}
              />
              <YesNoToggle
                label={t.payGuard.qOnCall}
                value={form.isOnPhoneCall}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, isOnPhoneCall: val })}
              />
              <YesNoToggle
                label={t.payGuard.qPressuring}
                value={form.isCallerPressuring}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, isCallerPressuring: val })}
              />
              <YesNoToggle
                label={t.payGuard.qUrgent}
                value={form.isUrgent}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, isUrgent: val })}
              />
              <YesNoToggle
                label={t.payGuard.qSecrecy}
                value={form.isSecrecyRequested}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, isSecrecyRequested: val })}
              />
              <YesNoToggle
                label={t.payGuard.qOtpPin}
                value={form.askedForOtpOrPin}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, askedForOtpOrPin: val })}
              />
              <YesNoToggle
                label={t.payGuard.qCollectRequest}
                value={form.isCollectRequest}
                yesLabel={t.payGuard.yes}
                noLabel={t.payGuard.no}
                onChange={(val) => setForm({ ...form, isCollectRequest: val })}
              />

              <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
                <label
                  htmlFor="pg-authority"
                  className="block text-base font-semibold text-slate-900 mb-2"
                >
                  {t.payGuard.qAuthority}
                </label>
                <select
                  id="pg-authority"
                  value={form.callerClaimedAuthority}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      callerClaimedAuthority: e.target.value as AuthorityType,
                    })
                  }
                  className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-base font-medium text-slate-900"
                >
                  <option value="none">{t.payGuard.authorityOptions.none}</option>
                  <option value="bank">{t.payGuard.authorityOptions.bank}</option>
                  <option value="electricity">
                    {t.payGuard.authorityOptions.electricity}
                  </option>
                  <option value="police">{t.payGuard.authorityOptions.police}</option>
                  <option value="government">
                    {t.payGuard.authorityOptions.government}
                  </option>
                  <option value="other">{t.payGuard.authorityOptions.other}</option>
                </select>
              </div>
            </div>
          </div>

          <div className="flex flex-col sm:flex-row gap-3 pt-2">
            <button
              type="submit"
              disabled={loading}
              className="flex min-h-[52px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-6 py-3 text-lg font-bold text-white hover:bg-blue-900 transition-colors disabled:opacity-60"
            >
              <ShieldCheck className="h-5 w-5" />
              <span>{loading ? t.common.loading : t.payGuard.checkNow}</span>
            </button>
            <button
              type="button"
              onClick={handleReset}
              className="flex min-h-[52px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-semibold text-slate-800 hover:bg-slate-50"
            >
              <RotateCcw className="h-5 w-5" />
              <span>{t.payGuard.resetForm}</span>
            </button>
          </div>
        </form>
      )}
    </div>
  );
}

interface YesNoToggleProps {
  label: string;
  value: boolean;
  yesLabel: string;
  noLabel: string;
  onChange: (val: boolean) => void;
}

function YesNoToggle({
  label,
  value,
  yesLabel,
  noLabel,
  onChange,
}: YesNoToggleProps) {
  return (
    <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 flex flex-col justify-between gap-3">
      <p className="text-base font-semibold text-slate-900 leading-snug">{label}</p>
      <div className="grid grid-cols-2 gap-2.5">
        <button
          type="button"
          onClick={() => onChange(true)}
          aria-pressed={value === true}
          className={`min-h-[46px] rounded-xl border text-base font-bold transition-colors ${
            value === true
              ? 'border-blue-800 bg-blue-800 text-white'
              : 'border-slate-300 bg-white text-slate-800 hover:bg-slate-100'
          }`}
        >
          {yesLabel}
        </button>
        <button
          type="button"
          onClick={() => onChange(false)}
          aria-pressed={value === false}
          className={`min-h-[46px] rounded-xl border text-base font-bold transition-colors ${
            value === false
              ? 'border-slate-800 bg-slate-800 text-white'
              : 'border-slate-300 bg-white text-slate-800 hover:bg-slate-100'
          }`}
        >
          {noLabel}
        </button>
      </div>
    </div>
  );
}
