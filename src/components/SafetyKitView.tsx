import { useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  ClipboardCheck,
  Copy,
  Download,
  ExternalLink,
  PhoneCall,
  Save,
  Volume2,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { speakText } from '../services/voiceService';
import {
  ActivityRecord,
  LanguageCode,
  SafetyKitEvidence,
  SpeechSpeed,
} from '../types/paysaathi';

interface SafetyKitViewProps {
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  evidence: SafetyKitEvidence;
  onSaveEvidence: (ev: SafetyKitEvidence, activity?: ActivityRecord) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

export function SafetyKitView({
  language,
  speechSpeed,
  evidence,
  onSaveEvidence,
  onBackToDashboard,
  t,
}: SafetyKitViewProps) {
  const [form, setForm] = useState<SafetyKitEvidence>(evidence);
  const [savedFeedback, setSavedFeedback] = useState(false);
  const [copiedFeedback, setCopiedFeedback] = useState(false);

  const buildSummaryText = () =>
    [
      'PaySaathi Fraud Incident Notes (For Bank / 1930 / cybercrime.gov.in)',
      'Note: Saving or exporting these notes does NOT file an official complaint.',
      '------------------------------------------------------------',
      `Date & Time: ${form.dateTime || 'Not entered'}`,
      `Amount: ${form.amount ? `Rs. ${form.amount}` : 'Not entered'}`,
      `Transaction ID / UTR: ${form.transactionId || 'Not entered'}`,
      `Suspected Caller Number: ${form.suspectedCallerNumber || 'Not entered'}`,
      `Suspected UPI ID: ${form.suspectedUpiId || 'Not entered'}`,
      `Description: ${form.incidentDescription || 'Not entered'}`,
      `Notes: ${form.notes || 'None'}`,
    ].join('\n');

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const activity: ActivityRecord = {
      id: `act-${Date.now()}`,
      type: 'Safety Kit',
      title: 'Updated Fraud Evidence Notes & Checklist',
      summary: form.suspectedUpiId
        ? `Recorded notes for ${form.suspectedUpiId}`
        : 'Saved emergency checklist progress locally.',
      timestamp: new Date().toISOString(),
      status: 'Saved Locally',
      details: {
        SuspectedCaller: form.suspectedCallerNumber || 'Not entered',
        SuspectedUPI: form.suspectedUpiId || 'Not entered',
        TransactionID: form.transactionId || 'Not entered',
        Amount: form.amount ? `₹${form.amount}` : 'Not entered',
      },
    };
    onSaveEvidence(form, activity);
    setSavedFeedback(true);
    setTimeout(() => setSavedFeedback(false), 3000);
  };

  const handleCopySummary = async () => {
    try {
      await navigator.clipboard.writeText(buildSummaryText());
      setCopiedFeedback(true);
      setTimeout(() => setCopiedFeedback(false), 3000);
    } catch {
      // ignore clipboard restriction
    }
  };

  const handleDownloadNotes = () => {
    const blob = new Blob([buildSummaryText()], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `paysaathi-incident-notes-${new Date().toISOString().slice(0, 10)}.txt`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const checklistItems: Array<{
    key: keyof SafetyKitEvidence['checklist'];
    label: string;
  }> = [
    { key: 'stoppedContact', label: t.safetyKit.checklistLabels.stoppedContact },
    { key: 'securedPinOtp', label: t.safetyKit.checklistLabels.securedPinOtp },
    { key: 'savedScreenshots', label: t.safetyKit.checklistLabels.savedScreenshots },
    { key: 'notedTransactionId', label: t.safetyKit.checklistLabels.notedTransactionId },
    { key: 'calledBank', label: t.safetyKit.checklistLabels.calledBank },
    { key: 'called1930', label: t.safetyKit.checklistLabels.called1930 },
    { key: 'visitedPortal', label: t.safetyKit.checklistLabels.visitedPortal },
  ];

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
          {t.safetyKit.title}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">{t.safetyKit.subtitle}</p>
      </div>

      <div className="rounded-2xl border border-amber-300 bg-amber-50 p-4 text-base font-semibold text-amber-950">
        {t.safetyKit.disclaimer}
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <a
          href="tel:1930"
          className="flex min-h-[54px] items-center justify-center gap-2.5 rounded-2xl bg-red-700 px-5 py-3 text-lg font-extrabold text-white hover:bg-red-800"
        >
          <PhoneCall className="h-5 w-5" />
          <span>{t.dashboard.call1930}</span>
        </a>
        <a
          href="https://cybercrime.gov.in"
          target="_blank"
          rel="noopener noreferrer"
          className="flex min-h-[54px] items-center justify-center gap-2.5 rounded-2xl border border-blue-800 bg-blue-50 px-5 py-3 text-lg font-extrabold text-blue-950 hover:bg-blue-100"
        >
          <ExternalLink className="h-5 w-5" />
          <span>{t.dashboard.visitPortal}</span>
        </a>
      </div>

      {/* 7-Step Emergency Guide */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-display text-xl font-bold text-slate-950">
            {t.safetyKit.stepsHeading}
          </h2>
          <button
            type="button"
            onClick={() => speakText(t.safetyKit.steps.join(' '), language, speechSpeed)}
            className="inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-slate-300 bg-slate-50 px-4 py-2 text-sm font-bold text-slate-900 hover:bg-slate-100"
          >
            <Volume2 className="h-4 w-4 text-blue-800" />
            <span>{t.payGuard.readAloud}</span>
          </button>
        </div>

        <ol className="space-y-3">
          {t.safetyKit.steps.map((step, index) => (
            <li
              key={index}
              className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-base font-medium text-slate-900 leading-relaxed"
            >
              {step}
            </li>
          ))}
        </ol>
      </section>

      {/* Evidence Recorder & Checklist */}
      <form
        onSubmit={handleSave}
        className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-5 hc-card"
      >
        <div className="flex items-center gap-2.5">
          <ClipboardCheck className="h-6 w-6 text-blue-800" />
          <h2 className="font-display text-xl font-bold text-slate-950">
            {t.safetyKit.evidenceHeading}
          </h2>
        </div>

        <div className="space-y-2.5">
          {checklistItems.map((item) => {
            const checked = form.checklist[item.key];
            return (
              <label
                key={item.key}
                className={`flex min-h-[52px] cursor-pointer items-center gap-3 rounded-xl border p-3.5 transition-colors ${
                  checked
                    ? 'border-emerald-300 bg-emerald-50 text-emerald-950'
                    : 'border-slate-200 bg-slate-50 text-slate-900'
                }`}
              >
                <input
                  type="checkbox"
                  checked={checked}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      checklist: { ...form.checklist, [item.key]: e.target.checked },
                    })
                  }
                  className="h-5 w-5 rounded border-slate-400 text-emerald-700"
                />
                <span className="text-base font-medium">{item.label}</span>
              </label>
            );
          })}
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 pt-2">
          <div>
            <label htmlFor="ev-caller" className="block text-sm font-bold text-slate-900 mb-1">
              {t.safetyKit.fields.callerNumber}
            </label>
            <input
              id="ev-caller"
              type="text"
              value={form.suspectedCallerNumber}
              onChange={(e) =>
                setForm({ ...form, suspectedCallerNumber: e.target.value })
              }
              placeholder="e.g., +91 98XXXXXXXX"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div>
            <label htmlFor="ev-upi" className="block text-sm font-bold text-slate-900 mb-1">
              {t.safetyKit.fields.upiId}
            </label>
            <input
              id="ev-upi"
              type="text"
              value={form.suspectedUpiId}
              onChange={(e) => setForm({ ...form, suspectedUpiId: e.target.value })}
              placeholder="e.g., fraud@okicici"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div>
            <label htmlFor="ev-txn" className="block text-sm font-bold text-slate-900 mb-1">
              {t.safetyKit.fields.transactionId}
            </label>
            <input
              id="ev-txn"
              type="text"
              value={form.transactionId}
              onChange={(e) => setForm({ ...form, transactionId: e.target.value })}
              placeholder="12-digit UTR / Ref ID"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base tabular-nums"
            />
          </div>

          <div>
            <label htmlFor="ev-amount" className="block text-sm font-bold text-slate-900 mb-1">
              {t.safetyKit.fields.amount}
            </label>
            <input
              id="ev-amount"
              type="text"
              value={form.amount}
              onChange={(e) => setForm({ ...form, amount: e.target.value })}
              placeholder="e.g., 5000"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base tabular-nums"
            />
          </div>

          <div>
            <label htmlFor="ev-dt" className="block text-sm font-bold text-slate-900 mb-1">
              {t.safetyKit.fields.dateTime}
            </label>
            <input
              id="ev-dt"
              type="datetime-local"
              value={form.dateTime}
              onChange={(e) => setForm({ ...form, dateTime: e.target.value })}
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div>
            <label htmlFor="ev-desc" className="block text-sm font-bold text-slate-900 mb-1">
              {t.safetyKit.fields.description}
            </label>
            <input
              id="ev-desc"
              type="text"
              value={form.incidentDescription}
              onChange={(e) =>
                setForm({ ...form, incidentDescription: e.target.value })
              }
              placeholder="What happened?"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>
        </div>

        <div>
          <label htmlFor="ev-notes" className="block text-sm font-bold text-slate-900 mb-1">
            {t.safetyKit.fields.notes}
          </label>
          <textarea
            id="ev-notes"
            rows={3}
            value={form.notes}
            onChange={(e) => setForm({ ...form, notes: e.target.value })}
            placeholder="Record bank reference number or 1930 acknowledgement number here..."
            className="w-full rounded-xl border border-slate-300 p-3.5 text-base"
          />
        </div>

        <div className="flex flex-col sm:flex-row flex-wrap gap-3">
          <button
            type="submit"
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
          >
            {savedFeedback ? <CheckCircle2 className="h-5 w-5" /> : <Save className="h-5 w-5" />}
            <span>{savedFeedback ? t.safetyKit.savedLocally : t.safetyKit.saveEvidence}</span>
          </button>

          <button
            type="button"
            onClick={handleCopySummary}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-bold text-slate-900 hover:bg-slate-50"
          >
            <Copy className="h-5 w-5" />
            <span>{copiedFeedback ? t.safetyKit.copied : t.safetyKit.copySummary}</span>
          </button>

          <button
            type="button"
            onClick={handleDownloadNotes}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-bold text-slate-900 hover:bg-slate-50"
          >
            <Download className="h-5 w-5" />
            <span>{t.safetyKit.downloadNotes}</span>
          </button>
        </div>
      </form>
    </div>
  );
}
