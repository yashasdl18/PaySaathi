import { useState } from 'react';
import {
  AlertTriangle,
  Check,
  CheckCircle2,
  Copy,
  Download,
  Share2,
  ShieldAlert,
  ShieldCheck,
  Volume2,
  X,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { speakText } from '../services/voiceService';
import {
  LanguageCode,
  PaymentStatus,
  PaymentTransaction,
  SpeechSpeed,
} from '../types/paysaathi';

interface ReceiptModalProps {
  transaction: PaymentTransaction | null;
  onClose: () => void;
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  t: TranslationBundle;
}

function statusDisplay(status: PaymentStatus) {
  switch (status) {
    case 'Successful':
      return {
        label: 'Successful (Demo)',
        color: 'border-emerald-300 bg-emerald-50 text-emerald-900',
        Icon: CheckCircle2,
      };
    case 'Pending':
    case 'Initiated':
    case 'Awaiting Authorization':
      return {
        label: status,
        color: 'border-amber-300 bg-amber-50 text-amber-950',
        Icon: AlertTriangle,
      };
    case 'Failed':
    case 'Cancelled':
      return {
        label: status,
        color: 'border-red-300 bg-red-50 text-red-900',
        Icon: ShieldAlert,
      };
    default:
      return {
        label: 'Unknown (Unverified)',
        color: 'border-amber-300 bg-amber-50 text-amber-950',
        Icon: AlertTriangle,
      };
  }
}

export function ReceiptModal({
  transaction,
  onClose,
  language,
  speechSpeed,
  t,
}: ReceiptModalProps) {
  const [copied, setCopied] = useState(false);

  if (!transaction) return null;

  const formattedDate = new Date(transaction.createdAt).toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
  const st = statusDisplay(transaction.status);
  const StatusIcon = st.Icon;

  const buildPlainText = () =>
    [
      'PAYSAATHI DIGITAL RECEIPT',
      `*** ${t.payments.receiptDemoStamp} ***`,
      `Notice: ${t.payments.receiptNotOfficialProof}`,
      '----------------------------------------',
      `Reference ID: ${transaction.referenceId}`,
      `Recipient Name: ${transaction.recipientName}`,
      `Masked UPI ID: ${transaction.maskedUpiId}`,
      `Amount: ₹${transaction.amount.toLocaleString('en-IN')}`,
      `Date & Time: ${formattedDate}`,
      `Status: ${transaction.status}`,
      `Payment Method: ${transaction.method}`,
      `Bank Account: ${transaction.bankSummary}`,
      `Payment Note: ${transaction.note}`,
      `Provider Architecture: ${transaction.providerUsed}`,
      `PaySaathi Safety Verdict: ${transaction.verdict} (Risk Score ${transaction.riskScore}/100)`,
      `Safety Summary: ${transaction.safetySummary}`,
      ...(transaction.warningIndicators.length > 0
        ? ['Warning Indicators:', ...transaction.warningIndicators.map((w) => `- ${w}`)]
        : ['Warning Indicators: None']),
    ].join('\n');

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(buildPlainText());
      setCopied(true);
      setTimeout(() => setCopied(false), 2500);
    } catch {
      // Fallback ignored if clipboard blocked
    }
  };

  const handleDownload = () => {
    const blob = new Blob([buildPlainText()], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `PaySaathi-Receipt-${transaction.referenceId}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleShare = async () => {
    const text = buildPlainText();
    if (navigator.share) {
      try {
        await navigator.share({
          title: `PaySaathi Demo Receipt ${transaction.referenceId}`,
          text,
        });
        return;
      } catch {
        // User cancelled or share failed; fall back to copy
      }
    }
    await handleCopy();
  };

  const handleReadAloud = () => {
    const speech = `${t.payments.receiptDemoStamp}. Payment to ${transaction.recipientName} for rupees ${transaction.amount}. Status is ${transaction.status}. Reference ID ${transaction.referenceId}. Safety verdict ${transaction.verdict}. ${transaction.safetySummary}`;
    speakText(speech, language, speechSpeed);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/65 p-4 backdrop-blur-xs overflow-y-auto"
      role="dialog"
      aria-modal="true"
      aria-labelledby="receipt-modal-title"
    >
      <div className="w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-2xl hc-card my-auto max-h-[92vh] overflow-y-auto space-y-4">
        {/* Header */}
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-xs font-extrabold tracking-wide uppercase text-blue-900">
              {t.payments.receiptDemoStamp}
            </p>
            <h2
              id="receipt-modal-title"
              className="font-display text-xl sm:text-2xl font-extrabold text-slate-950 mt-0.5"
            >
              {t.payments.receiptsAction}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-600 hover:bg-slate-100"
            aria-label={t.activity.closeBtn}
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Prominent Demo Disclaimer Banner */}
        <div className="rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm font-bold text-blue-950">
          <p>{t.payments.receiptDemoStamp}</p>
          <p className="text-xs font-medium text-blue-900 mt-0.5">
            {t.payments.receiptNotOfficialProof}
          </p>
        </div>

        {/* Amount + Status Focal Block */}
        <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4 text-center space-y-2">
          <p className="text-sm font-semibold text-slate-600">
            {transaction.recipientName}
          </p>
          <p className="font-display text-3xl sm:text-4xl font-extrabold text-slate-950 tabular-nums">
            ₹{transaction.amount.toLocaleString('en-IN')}
          </p>
          <div className="flex justify-center pt-1">
            <span
              className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-sm font-bold ${st.color}`}
            >
              <StatusIcon className="h-4 w-4 shrink-0" />
              <span>{st.label}</span>
            </span>
          </div>
        </div>

        {/* Transaction Details */}
        <dl className="divide-y divide-slate-100 text-sm sm:text-base">
          <ReceiptRow label="PaySaathi Reference" value={transaction.referenceId} mono />
          <ReceiptRow label="Masked UPI ID" value={transaction.maskedUpiId} mono />
          <ReceiptRow label="Date & Time" value={formattedDate} />
          <ReceiptRow label="Payment Method" value={transaction.method} />
          <ReceiptRow label="Bank Account" value={transaction.bankSummary} />
          <ReceiptRow label="Payment Note" value={transaction.note || '—'} />
          <ReceiptRow label="Provider Mode" value={transaction.providerUsed} />
        </dl>

        {/* Pre-payment Safety Check Summary */}
        <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-2">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 font-bold text-slate-900">
              <ShieldCheck className="h-5 w-5 text-blue-800 shrink-0" />
              <span>PaySaathi Safety Summary</span>
            </div>
            <span
              className={`text-sm font-extrabold tabular-nums ${
                transaction.verdict === 'RED'
                  ? 'text-red-700'
                  : transaction.verdict === 'AMBER'
                  ? 'text-amber-700'
                  : 'text-emerald-700'
              }`}
            >
              {transaction.verdict} · {transaction.riskScore}/100
            </span>
          </div>
          <p className="text-sm text-slate-700 leading-relaxed">
            {transaction.safetySummary}
          </p>
          {transaction.warningIndicators.length > 0 && (
            <ul className="list-disc pl-5 text-xs sm:text-sm text-red-800 space-y-1 pt-1">
              {transaction.warningIndicators.map((w, idx) => (
                <li key={idx}>{w}</li>
              ))}
            </ul>
          )}
        </div>

        {/* Actions */}
        <div className="grid grid-cols-2 gap-2.5 pt-1">
          <button
            type="button"
            onClick={handleReadAloud}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-bold text-slate-900 hover:bg-slate-50"
          >
            <Volume2 className="h-4 w-4 shrink-0" />
            <span>{t.payGuard.readAloud}</span>
          </button>
          <button
            type="button"
            onClick={handleCopy}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-bold text-slate-900 hover:bg-slate-50"
          >
            {copied ? (
              <Check className="h-4 w-4 text-emerald-700 shrink-0" />
            ) : (
              <Copy className="h-4 w-4 shrink-0" />
            )}
            <span>{copied ? 'Copied!' : 'Copy Reference'}</span>
          </button>
          <button
            type="button"
            onClick={handleDownload}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-blue-200 bg-blue-50 px-3 py-2 text-sm font-bold text-blue-950 hover:bg-blue-100"
          >
            <Download className="h-4 w-4 shrink-0" />
            <span>Download (.txt)</span>
          </button>
          <button
            type="button"
            onClick={handleShare}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl bg-blue-800 px-3 py-2 text-sm font-bold text-white hover:bg-blue-900"
          >
            <Share2 className="h-4 w-4 shrink-0" />
            <span>Share Receipt</span>
          </button>
        </div>
      </div>
    </div>
  );
}

function ReceiptRow({
  label,
  value,
  mono = false,
}: {
  label: string;
  value: string;
  mono?: boolean;
}) {
  return (
    <div className="flex items-start justify-between gap-3 py-2.5">
      <dt className="text-slate-600 shrink-0">{label}</dt>
      <dd
        className={`text-right font-semibold text-slate-950 break-all ${
          mono ? 'font-mono-tabular' : ''
        }`}
      >
        {value}
      </dd>
    </div>
  );
}
