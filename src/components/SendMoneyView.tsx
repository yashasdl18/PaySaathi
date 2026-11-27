import { useEffect, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  ExternalLink,
  Flag,
  LifeBuoy,
  Lock,
  Mic,
  PhoneCall,
  QrCode,
  Receipt,
  RefreshCw,
  Send,
  ShieldAlert,
  ShieldCheck,
  Volume2,
  XCircle,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { evaluatePayGuard } from '../services/fraudEngine';
import { PaymentService } from '../services/paymentService';
import { isValidUpiId, maskUpiId } from '../services/upiQrParser';
import { speakText } from '../services/voiceService';
import {
  ActivityRecord,
  AuthorityType,
  LanguageCode,
  LinkedBankAccount,
  NavTab,
  PayGuardInput,
  PayGuardResult,
  PaymentMethodType,
  PaymentProviderKind,
  PaymentTransaction,
  ReputationRecord,
  RiskVerdict,
  SavedRecipient,
  SendMoneyDraft,
  SpeechSpeed,
} from '../types/paysaathi';
import { RiskVerdictBanner } from './ui/RiskVerdictBanner';

interface SendMoneyViewProps {
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  bankAccounts: LinkedBankAccount[];
  savedRecipients: SavedRecipient[];
  reputationDb: ReputationRecord[];
  draft: SendMoneyDraft | null;
  onClearDraft: () => void;
  onCompleteTransaction: (tx: PaymentTransaction, activity: ActivityRecord) => void;
  onUpdateTransaction: (tx: PaymentTransaction) => void;
  onOpenReceipt: (tx: PaymentTransaction) => void;
  onAskSaathiWithContext: (question: string, summary: string) => void;
  onNavigate: (tab: NavTab) => void;
  onReportSuspicious: (identifier: string, amount?: number) => void;
  t: TranslationBundle;
}

type FlowStep = 'details' | 'review-safety' | 'result';

export function SendMoneyView({
  language,
  speechSpeed,
  bankAccounts,
  savedRecipients,
  reputationDb,
  draft,
  onClearDraft,
  onCompleteTransaction,
  onUpdateTransaction,
  onOpenReceipt,
  onAskSaathiWithContext,
  onNavigate,
  onReportSuspicious,
  t,
}: SendMoneyViewProps) {
  const preferredAccount =
    bankAccounts.find((b) => b.isPreferred) || bankAccounts[0] || null;

  const [step, setStep] = useState<FlowStep>('details');
  const [method, setMethod] = useState<PaymentMethodType>(
    draft?.method || 'UPI ID'
  );
  const [recipientName, setRecipientName] = useState(draft?.recipientName || '');
  const [upiId, setUpiId] = useState(draft?.upiId || '');
  const [phoneNumber, setPhoneNumber] = useState(draft?.phoneNumber || '');
  const [amountText, setAmountText] = useState(
    draft?.amount ? String(draft.amount) : ''
  );
  const [amountFixed, setAmountFixed] = useState(Boolean(draft?.amountFixed));
  const [note, setNote] = useState(draft?.note || '');
  const [selectedBankId, setSelectedBankId] = useState(
    preferredAccount?.id || ''
  );

  // Contextual Pay Guard pressure / call questions
  const [isNewRecipient, setIsNewRecipient] = useState(true);
  const [isOnPhoneCall, setIsOnPhoneCall] = useState(false);
  const [isCallerPressuring, setIsCallerPressuring] = useState(false);
  const [isUrgent, setIsUrgent] = useState(false);
  const [isSecrecyRequested, setIsSecrecyRequested] = useState(false);
  const [callerClaimedAuthority, setCallerClaimedAuthority] =
    useState<AuthorityType>('none');
  const [askedForOtpOrPin, setAskedForOtpOrPin] = useState(false);
  const [isCollectRequest, setIsCollectRequest] = useState(false);

  const [formError, setFormError] = useState('');
  const [checkingSafety, setCheckingSafety] = useState(false);
  const [safetyResult, setSafetyResult] = useState<PayGuardResult | null>(null);
  const [qrWarnings, setQrWarnings] = useState<string[]>(
    draft?.qrParsed?.suspiciousIndicators || []
  );

  // Payment Review + Explicit RED Secondary Confirmation
  const [recipientConfirmed, setRecipientConfirmed] = useState(false);
  const [redSecondaryConfirmed, setRedSecondaryConfirmed] = useState(false);
  const [selectedProvider, setSelectedProvider] =
    useState<PaymentProviderKind>('DemoPaymentService');
  const [simulatedOutcome, setSimulatedOutcome] = useState<
    'Successful' | 'Pending' | 'Failed' | 'Unknown'
  >('Successful');

  const [processingPayment, setProcessingPayment] = useState(false);
  const [finalTx, setFinalTx] = useState<PaymentTransaction | null>(null);
  const [statusChecking, setStatusChecking] = useState(false);

  // Sync incoming draft when navigating from Scan & Pay or Contacts
  useEffect(() => {
    if (!draft) return;
    setMethod(draft.method);
    setRecipientName(draft.recipientName || '');
    setUpiId(draft.upiId || '');
    setPhoneNumber(draft.phoneNumber || '');
    setAmountText(draft.amount ? String(draft.amount) : '');
    setAmountFixed(Boolean(draft.amountFixed));
    setNote(draft.note || '');
    setQrWarnings(draft.qrParsed?.suspiciousIndicators || []);
    setStep('details');
    setSafetyResult(null);
    setFinalTx(null);
    setRecipientConfirmed(false);
    setRedSecondaryConfirmed(false);

    // Check if recipient matches a saved trusted contact
    const isKnown = savedRecipients.some(
      (s) => s.upiId.toLowerCase() === (draft.upiId || '').toLowerCase()
    );
    setIsNewRecipient(!isKnown);
  }, [draft, savedRecipients]);

  const activeBank =
    bankAccounts.find((b) => b.id === selectedBankId) || preferredAccount;

  const resolvedUpiId =
    method === 'Phone Number'
      ? phoneNumber.replace(/\D/g, '').length === 10
        ? `${phoneNumber.replace(/\D/g, '')}@upi`
        : ''
      : upiId.trim();

  const handleSelectSavedRecipient = (rec: SavedRecipient) => {
    setMethod('Saved Contact');
    setRecipientName(rec.displayName);
    setUpiId(rec.upiId);
    setPhoneNumber(rec.phoneNumber || '');
    setIsNewRecipient(false);
    setFormError('');
  };

  const handleRunSafetyAndReview = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');

    if (!activeBank) {
      setFormError('Please link at least one demo bank account first.');
      return;
    }

    if (method === 'Phone Number') {
      const digits = phoneNumber.replace(/\D/g, '');
      if (digits.length !== 10) {
        setFormError('Please enter a valid 10-digit Indian mobile number.');
        return;
      }
    } else {
      if (!resolvedUpiId || !isValidUpiId(resolvedUpiId)) {
        setFormError(
          'Please enter a valid UPI ID (for example: mahesh.dairy@okaxis).'
        );
        return;
      }
    }

    const parsedAmt = Number(amountText);
    if (!amountText || Number.isNaN(parsedAmt) || parsedAmt <= 0) {
      setFormError('Please enter a valid payment amount greater than ₹0.');
      return;
    }

    const pgInput: PayGuardInput = {
      recipientName:
        recipientName.trim() ||
        (method === 'Phone Number' ? `Mobile ${phoneNumber.trim()}` : resolvedUpiId),
      recipientIdentifier: resolvedUpiId,
      amount: parsedAmt,
      reason: note.trim() || 'UPI Payment',
      isNewRecipient,
      isOnPhoneCall,
      isCallerPressuring,
      isUrgent,
      isSecrecyRequested,
      callerClaimedAuthority,
      askedForOtpOrPin,
      isCollectRequest,
    };

    setCheckingSafety(true);
    setRecipientConfirmed(false);
    setRedSecondaryConfirmed(false);

    try {
      const response = await fetch('/api/ml/predict-risk', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          input: pgInput,
          language,
          extraReputation: reputationDb,
        }),
      });
      if (!response.ok) throw new Error('Fallback to local');
      const data = (await response.json()) as PayGuardResult;
      setSafetyResult(applyQrWarnings(data, qrWarnings));
    } catch {
      const local = evaluatePayGuard(
        pgInput,
        reputationDb,
        language,
        'local-rule-engine'
      );
      setSafetyResult(applyQrWarnings(local, qrWarnings));
    } finally {
      setCheckingSafety(false);
      setStep('review-safety');
    }
  };

  function applyQrWarnings(res: PayGuardResult, warnings: string[]): PayGuardResult {
    if (warnings.length === 0) return res;
    const mergedTriggers = [...warnings, ...res.ruleTriggers];
    const elevatedScore = Math.min(99, Math.max(res.riskScore, 85));
    return {
      ...res,
      verdict: 'RED',
      riskScore: elevatedScore,
      ruleTriggers: mergedTriggers,
    };
  }

  const getRequiredVerdictSentence = (verdict: RiskVerdict) => {
    if (verdict === 'RED') return t.payments.verdictRed;
    if (verdict === 'AMBER') return t.payments.verdictAmber;
    return t.payments.verdictGreen;
  };

  const handleConfirmPaymentHandoff = async () => {
    if (!safetyResult || !activeBank) return;
    if (!recipientConfirmed) return;
    if (safetyResult.verdict === 'RED' && !redSecondaryConfirmed) return;

    setProcessingPayment(true);
    try {
      const adapter =
        selectedProvider === 'UpiIntentService'
          ? PaymentService.upiIntent
          : selectedProvider === 'AuthorizedProviderService'
          ? PaymentService.authorizedProvider
          : PaymentService.demo;

      const tx = await adapter.initiatePayment({
        recipientName: safetyResult.input.recipientName,
        upiId: safetyResult.input.recipientIdentifier,
        amount: safetyResult.input.amount,
        note: safetyResult.input.reason,
        bankAccount: activeBank,
        method,
        verdict: safetyResult.verdict,
        riskScore: safetyResult.riskScore,
        safetySummary: `${getRequiredVerdictSentence(safetyResult.verdict)} (${safetyResult.explanation})`,
        warningIndicators: safetyResult.ruleTriggers,
        qrDerivedInfo: draft?.qrParsed
          ? {
              merchantCode: draft.qrParsed.merchantCode,
              transactionRef: draft.qrParsed.transactionRef,
              amountFixed: draft.qrParsed.amountFixed,
            }
          : undefined,
        simulatedOutcome,
      });

      const activity: ActivityRecord = {
        id: `act-${Date.now()}`,
        type: 'Demo Payment',
        title: `${tx.status}: ${tx.recipientName} (₹${tx.amount.toLocaleString('en-IN')})`,
        summary: `${tx.method} · ${tx.verdict} · Ref ${tx.referenceId}`,
        timestamp: tx.createdAt,
        status: tx.status,
        verdict: tx.verdict,
        details: {
          Reference: tx.referenceId,
          Recipient: `${tx.recipientName} (${tx.maskedUpiId})`,
          Amount: `₹${tx.amount.toLocaleString('en-IN')}`,
          Bank: tx.bankSummary,
          Provider: tx.providerUsed,
          Notice: t.payments.receiptDemoStamp,
        },
      };

      onCompleteTransaction(tx, activity);
      setFinalTx(tx);
      setStep('result');
      onClearDraft();

      speakText(
        `Demo payment status is ${tx.status} for rupees ${tx.amount} to ${tx.recipientName}. Remember, no real money was transferred.`,
        language,
        speechSpeed
      );
    } finally {
      setProcessingPayment(false);
    }
  };

  const handleCancelSafely = () => {
    if (safetyResult && activeBank) {
      const cancelledTx: PaymentTransaction = {
        id: `tx-${Date.now()}`,
        referenceId: `PS-DEMO-${Math.floor(100000 + Math.random() * 900000)}`,
        recipientName: safetyResult.input.recipientName,
        upiId: safetyResult.input.recipientIdentifier,
        maskedUpiId: maskUpiId(safetyResult.input.recipientIdentifier),
        amount: safetyResult.input.amount,
        note: safetyResult.input.reason,
        bankAccountId: activeBank.id,
        bankSummary: `${activeBank.bankName} (${activeBank.maskedAccountNumber})`,
        method,
        status: 'Cancelled',
        verdict: safetyResult.verdict,
        riskScore: safetyResult.riskScore,
        safetySummary:
          'Payment safely cancelled during PaySaathi pre-payment review.',
        warningIndicators: safetyResult.ruleTriggers,
        providerUsed: selectedProvider,
        createdAt: new Date().toISOString(),
        isDemo: true,
      };
      const activity: ActivityRecord = {
        id: `act-${Date.now()}`,
        type: 'Demo Payment',
        title: `Cancelled: ${cancelledTx.recipientName} (₹${cancelledTx.amount.toLocaleString('en-IN')})`,
        summary: `Safely cancelled · ${cancelledTx.verdict}`,
        timestamp: cancelledTx.createdAt,
        status: 'Cancelled',
        verdict: cancelledTx.verdict,
        details: {
          Reference: cancelledTx.referenceId,
          Reason: 'Cancelled by user after safety review',
        },
      };
      onCompleteTransaction(cancelledTx, activity);
      setFinalTx(cancelledTx);
      setStep('result');
      onClearDraft();
    } else {
      onClearDraft();
      onNavigate('dashboard');
    }
  };

  const handleCheckPendingStatus = async () => {
    if (!finalTx) return;
    setStatusChecking(true);
    try {
      const updated = await PaymentService.demo.checkStatus(finalTx);
      setFinalTx(updated);
      onUpdateTransaction(updated);
    } finally {
      setStatusChecking(false);
    }
  };

  const intentPreviewUri =
    safetyResult && activeBank
      ? PaymentService.upiIntent.buildUpiIntentUri({
          recipientName: safetyResult.input.recipientName,
          upiId: safetyResult.input.recipientIdentifier,
          amount: safetyResult.input.amount,
          note: safetyResult.input.reason,
          bankAccount: activeBank,
          method,
          verdict: safetyResult.verdict,
          riskScore: safetyResult.riskScore,
          safetySummary: '',
          warningIndicators: [],
        })
      : '';

  return (
    <div className="space-y-6">
      {/* Header */}
      <div>
        <button
          type="button"
          onClick={() => {
            onClearDraft();
            onNavigate('dashboard');
          }}
          className="mb-2 inline-flex min-h-[44px] items-center gap-1.5 text-sm font-bold text-blue-800 hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>{t.common.back}</span>
        </button>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs font-extrabold uppercase tracking-wide text-blue-800">
              {t.payments.demoModeTag}
            </p>
            <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950 mt-0.5">
              {t.nav.sendMoney}
            </h1>
            <p className="mt-1 text-base text-slate-700 hc-muted">
              Step-by-step payment with mandatory Pay Guard fraud detection before every handoff.
            </p>
          </div>
          <button
            type="button"
            onClick={() =>
              onAskSaathiWithContext(
                'Is this payment safe?',
                safetyResult
                  ? `Payment to ${safetyResult.input.recipientName} for Rs.${safetyResult.input.amount} got ${safetyResult.verdict} verdict.`
                  : 'User is entering payment details on Send Money.'
              )
            }
            className="flex min-h-[46px] items-center gap-2 rounded-xl border border-blue-200 bg-blue-50 px-4 py-2 text-sm font-bold text-blue-950 hover:bg-blue-100"
          >
            <Mic className="h-4 w-4" />
            <span>{t.dashboard.askSaathiBtn}</span>
          </button>
        </div>
      </div>

      {/* Stepper Indicator (plain numbered text tabs, no decorative pills) */}
      <div className="grid grid-cols-3 gap-2 rounded-2xl border border-slate-200 bg-white p-2 text-center text-xs sm:text-sm font-bold hc-card">
        <div
          className={`rounded-xl py-2.5 px-2 ${
            step === 'details'
              ? 'bg-blue-800 text-white'
              : 'text-slate-600'
          }`}
        >
          1. Enter Details
        </div>
        <div
          className={`rounded-xl py-2.5 px-2 ${
            step === 'review-safety'
              ? 'bg-blue-800 text-white'
              : 'text-slate-600'
          }`}
        >
          2. Safety &amp; Review
        </div>
        <div
          className={`rounded-xl py-2.5 px-2 ${
            step === 'result'
              ? 'bg-blue-800 text-white'
              : 'text-slate-600'
          }`}
        >
          3. Demo Status
        </div>
      </div>

      {/* No PIN Promise Banner */}
      <div className="rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm font-semibold text-blue-950 flex items-center gap-2.5 hc-card">
        <Lock className="h-4 w-4 shrink-0 text-blue-800" />
        <span>{t.payments.noPinPromise}</span>
      </div>

      {/* STEP 1: PAYMENT DETAILS FORM */}
      {step === 'details' && (
        <form onSubmit={handleRunSafetyAndReview} className="space-y-6">
          {/* Payment Method Selector */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
            <h2 className="font-display text-xl font-bold text-slate-950">
              Choose How to Pay
            </h2>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
              {(
                ['UPI ID', 'Phone Number', 'Saved Contact', 'QR Scan'] as const
              ).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => {
                    if (m === 'QR Scan' && !draft?.qrParsed) {
                      onNavigate('scan-pay');
                    } else {
                      setMethod(m);
                      setFormError('');
                    }
                  }}
                  className={`min-h-[48px] rounded-xl border px-3 py-2 text-sm font-bold transition-colors ${
                    method === m
                      ? 'border-blue-800 bg-blue-800 text-white'
                      : 'border-slate-300 bg-slate-50 text-slate-900 hover:bg-slate-100'
                  }`}
                >
                  {m}
                </button>
              ))}
            </div>

            {method === 'Saved Contact' && (
              <div className="space-y-2 pt-2">
                <p className="text-sm font-bold text-slate-800">
                  Tap a Saved Recipient (Safety check still runs before payment):
                </p>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                  {savedRecipients.map((rec) => (
                    <button
                      key={rec.id}
                      type="button"
                      onClick={() => handleSelectSavedRecipient(rec)}
                      className={`rounded-xl border p-3 text-left transition-colors ${
                        upiId.toLowerCase() === rec.upiId.toLowerCase()
                          ? 'border-blue-800 bg-blue-50'
                          : 'border-slate-200 bg-white hover:bg-slate-50'
                      }`}
                    >
                      <p className="text-sm font-bold text-slate-950 truncate">
                        {rec.displayName}
                      </p>
                      <p className="text-xs font-mono-tabular text-slate-600 truncate">
                        {rec.upiId}
                      </p>
                    </button>
                  ))}
                </div>
              </div>
            )}

            {draft?.qrParsed && (
              <div className="rounded-xl border border-blue-200 bg-blue-50 p-3.5 text-sm text-blue-950 flex items-center justify-between gap-3">
                <div className="flex items-center gap-2">
                  <QrCode className="h-5 w-5 text-blue-800 shrink-0" />
                  <span>
                    Loaded from scanned QR: <strong>{draft.qrParsed.payeeName}</strong>
                  </span>
                </div>
                <button
                  type="button"
                  onClick={() => onNavigate('scan-pay')}
                  className="text-xs font-bold underline shrink-0"
                >
                  Rescan QR
                </button>
              </div>
            )}
          </section>

          {/* Recipient, Amount & Bank Account */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
            {formError && (
              <div
                role="alert"
                className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-base font-semibold text-red-900"
              >
                {formError}
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label
                  htmlFor="sm-name"
                  className="block text-sm font-bold text-slate-900 mb-1"
                >
                  Recipient Name
                </label>
                <input
                  id="sm-name"
                  type="text"
                  value={recipientName}
                  onChange={(e) => setRecipientName(e.target.value)}
                  placeholder="e.g., Mahesh Dairy"
                  className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
                />
              </div>

              {method === 'Phone Number' ? (
                <div>
                  <label
                    htmlFor="sm-phone"
                    className="block text-sm font-bold text-slate-900 mb-1"
                  >
                    10-Digit Mobile Number *
                  </label>
                  <input
                    id="sm-phone"
                    type="tel"
                    value={phoneNumber}
                    onChange={(e) => setPhoneNumber(e.target.value)}
                    placeholder="e.g., 9845011122"
                    className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base tabular-nums"
                  />
                </div>
              ) : (
                <div>
                  <label
                    htmlFor="sm-upi"
                    className="block text-sm font-bold text-slate-900 mb-1"
                  >
                    Recipient UPI ID *
                  </label>
                  <input
                    id="sm-upi"
                    type="text"
                    value={upiId}
                    onChange={(e) => setUpiId(e.target.value)}
                    placeholder="e.g., mahesh.dairy@okaxis"
                    className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base font-mono-tabular"
                  />
                </div>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label
                  htmlFor="sm-amount"
                  className="block text-sm font-bold text-slate-900 mb-1"
                >
                  Amount (₹) *
                </label>
                <input
                  id="sm-amount"
                  type="number"
                  min="1"
                  step="any"
                  value={amountText}
                  readOnly={amountFixed}
                  onChange={(e) => setAmountText(e.target.value)}
                  placeholder="e.g., 500"
                  className={`min-h-[48px] w-full rounded-xl border px-3.5 py-2 text-xl font-extrabold tabular-nums ${
                    amountFixed
                      ? 'border-amber-300 bg-amber-50 text-slate-900'
                      : 'border-slate-300 bg-white text-slate-950'
                  }`}
                />
                {amountFixed && (
                  <p className="mt-1 text-xs font-semibold text-amber-900">
                    Fixed by scanned QR code — editing is disabled so you pay only the exact encoded bill.
                  </p>
                )}
              </div>

              <div>
                <label
                  htmlFor="sm-note"
                  className="block text-sm font-bold text-slate-900 mb-1"
                >
                  Payment Note (Optional)
                </label>
                <input
                  id="sm-note"
                  type="text"
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="e.g., Monthly groceries"
                  className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
                />
              </div>
            </div>

            {/* Linked Demo Bank Account Selector */}
            <div>
              <label
                htmlFor="sm-bank"
                className="block text-sm font-bold text-slate-900 mb-1"
              >
                Select Linked Bank Account (Demo)
              </label>
              <select
                id="sm-bank"
                value={activeBank?.id || ''}
                onChange={(e) => setSelectedBankId(e.target.value)}
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-base font-semibold"
              >
                {bankAccounts.map((acc) => (
                  <option key={acc.id} value={acc.id}>
                    {acc.bankName} · {acc.maskedAccountNumber} ({acc.accountType}) — {acc.upiHandle}
                  </option>
                ))}
              </select>
            </div>
          </section>

          {/* Quick Pressure Context Check (Feeds Mandatory Pay Guard) */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-3 hc-card">
            <div className="flex items-center gap-2">
              <ShieldCheck className="h-5 w-5 text-blue-800" />
              <h2 className="font-display text-lg font-bold text-slate-950">
                Quick Safety Context Before Review
              </h2>
            </div>
            <p className="text-sm text-slate-600">
              Help Pay Guard protect you by checking any situation that applies right now:
            </p>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <ContextCheckbox
                label="This is a new recipient I have never paid"
                checked={isNewRecipient}
                onChange={setIsNewRecipient}
              />
              <ContextCheckbox
                label="I am currently on a live phone call"
                checked={isOnPhoneCall}
                onChange={setIsOnPhoneCall}
              />
              <ContextCheckbox
                label="Caller is pressuring or rushing me urgently"
                checked={isCallerPressuring || isUrgent}
                onChange={(val) => {
                  setIsCallerPressuring(val);
                  setIsUrgent(val);
                }}
              />
              <ContextCheckbox
                label="Caller asked me to keep this secret from family"
                checked={isSecrecyRequested}
                onChange={setIsSecrecyRequested}
              />
              <ContextCheckbox
                label="Anyone asked for my OTP, UPI PIN, or password"
                checked={askedForOtpOrPin}
                onChange={setAskedForOtpOrPin}
              />
              <ContextCheckbox
                label="Someone sent a UPI Collect Request or QR to receive money"
                checked={isCollectRequest}
                onChange={setIsCollectRequest}
              />
            </div>

            <div className="pt-1">
              <label
                htmlFor="sm-auth"
                className="block text-sm font-bold text-slate-900 mb-1"
              >
                Does caller claim to be from Bank, Police, Government, or Electricity Board?
              </label>
              <select
                id="sm-auth"
                value={callerClaimedAuthority}
                onChange={(e) =>
                  setCallerClaimedAuthority(e.target.value as AuthorityType)
                }
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-base"
              >
                <option value="none">{t.payGuard.authorityOptions.none}</option>
                <option value="bank">{t.payGuard.authorityOptions.bank}</option>
                <option value="electricity">{t.payGuard.authorityOptions.electricity}</option>
                <option value="police">{t.payGuard.authorityOptions.police}</option>
                <option value="government">{t.payGuard.authorityOptions.government}</option>
                <option value="other">{t.payGuard.authorityOptions.other}</option>
              </select>
            </div>
          </section>

          <button
            type="submit"
            disabled={checkingSafety}
            className="flex min-h-[54px] w-full items-center justify-center gap-2 rounded-xl bg-blue-800 px-6 py-3 text-lg font-extrabold text-white hover:bg-blue-900 disabled:opacity-60"
          >
            <ShieldCheck className="h-6 w-6" />
            <span>
              {checkingSafety
                ? t.common.loading
                : 'Continue to Safety Check & Payment Review'}
            </span>
          </button>
        </form>
      )}

      {/* STEP 2: MANDATORY SAFETY CHECK + PAYMENT REVIEW */}
      {step === 'review-safety' && safetyResult && activeBank && (
        <div className="space-y-5">
          {/* Mandatory Pre-Payment Verdict */}
          <RiskVerdictBanner
            verdict={safetyResult.verdict}
            headline={`${safetyResult.verdict} — PaySaathi Pre-Payment Safety Check`}
            explanation={getRequiredVerdictSentence(safetyResult.verdict)}
            riskScore={safetyResult.riskScore}
            scoreLabel={t.payGuard.riskScoreLabel}
          />

          {/* Detailed Fraud Triggers + Safety Disclaimer */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-3 hc-card">
            <h2 className="font-display text-lg font-bold text-slate-950">
              Why Pay Guard Gave This Rating
            </h2>
            <p className="text-base text-slate-800 leading-relaxed">
              {safetyResult.explanation}
            </p>
            {safetyResult.ruleTriggers.length > 0 && (
              <ul className="list-disc pl-5 text-sm sm:text-base text-slate-800 space-y-1">
                {safetyResult.ruleTriggers.map((trig, idx) => (
                  <li key={idx}>{trig}</li>
                ))}
              </ul>
            )}
            <p className="text-xs sm:text-sm text-slate-600 pt-1">
              {t.common.disclaimer}
            </p>
          </section>

          {/* RED Emergency Payment Protection Panel (NEVER auto-calls or auto-reports) */}
          {safetyResult.verdict === 'RED' && (
            <section className="rounded-2xl border border-red-300 bg-red-50 p-5 sm:p-6 space-y-4 hc-card">
              <div className="flex items-start gap-3">
                <ShieldAlert className="h-6 w-6 text-red-700 shrink-0 mt-0.5" />
                <div>
                  <h2 className="font-display text-xl font-extrabold text-red-950">
                    Emergency Payment Protection
                  </h2>
                  <p className="text-sm sm:text-base text-red-900 mt-1">
                    Strong scam indicators were detected. You are strongly advised to stop right here. PaySaathi never dials or submits reports automatically—choose a safe action below:
                  </p>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                <button
                  type="button"
                  onClick={handleCancelSafely}
                  className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl bg-red-700 px-4 py-2 text-sm font-bold text-white hover:bg-red-800"
                >
                  <XCircle className="h-4 w-4 shrink-0" />
                  <span>Cancel Payment Safely</span>
                </button>
                <button
                  type="button"
                  onClick={() => onNavigate('dashboard')}
                  className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-red-300 bg-white px-4 py-2 text-sm font-bold text-red-950 hover:bg-red-100"
                >
                  <span>Return to Dashboard</span>
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onAskSaathiWithContext(
                      'Why is this payment red?',
                      `Payment of Rs.${safetyResult.input.amount} to ${safetyResult.input.recipientIdentifier} triggered RED verdict: ${safetyResult.ruleTriggers.join('; ')}`
                    )
                  }
                  className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-red-300 bg-white px-4 py-2 text-sm font-bold text-red-950 hover:bg-red-100"
                >
                  <Mic className="h-4 w-4 shrink-0" />
                  <span>Ask Saathi</span>
                </button>
                <a
                  href="tel:1930"
                  className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-red-300 bg-white px-4 py-2 text-sm font-bold text-red-950 hover:bg-red-100"
                >
                  <PhoneCall className="h-4 w-4 shrink-0" />
                  <span>Call Bank / Helpline 1930</span>
                </a>
                <button
                  type="button"
                  onClick={() => onNavigate('safety-kit')}
                  className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-red-300 bg-white px-4 py-2 text-sm font-bold text-red-950 hover:bg-red-100"
                >
                  <LifeBuoy className="h-4 w-4 shrink-0" />
                  <span>Open Safety Kit</span>
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onReportSuspicious(
                      safetyResult.input.recipientIdentifier,
                      safetyResult.input.amount
                    )
                  }
                  className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-red-300 bg-white px-4 py-2 text-sm font-bold text-red-950 hover:bg-red-100"
                >
                  <Flag className="h-4 w-4 shrink-0" />
                  <span>Report Suspicious Recipient</span>
                </button>
              </div>
            </section>
          )}

          {/* Payment Details & Review Card */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="font-display text-xl font-bold text-slate-950">
                Payment Details &amp; Review
              </h2>
              <button
                type="button"
                onClick={() =>
                  speakText(
                    `Reviewing payment of rupees ${safetyResult.input.amount} to ${safetyResult.input.recipientName}, UPI ID ${safetyResult.input.recipientIdentifier}. Safety status is ${safetyResult.verdict}.`,
                    language,
                    speechSpeed
                  )
                }
                className="flex min-h-[40px] items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-1.5 text-sm font-bold text-slate-800 hover:bg-slate-50"
              >
                <Volume2 className="h-4 w-4" />
                <span>{t.payGuard.readAloud}</span>
              </button>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4 text-center">
              <p className="text-sm font-semibold text-slate-600">
                Paying to {safetyResult.input.recipientName}
              </p>
              <p className="font-display text-4xl font-extrabold text-slate-950 tabular-nums mt-1">
                ₹{safetyResult.input.amount.toLocaleString('en-IN')}
              </p>
              <p className="text-xs font-semibold text-slate-600 mt-1">
                {amountFixed
                  ? 'Fixed amount from QR code (editing locked)'
                  : 'Editable in Step 1'}
              </p>
            </div>

            <dl className="divide-y divide-slate-100 text-sm sm:text-base">
              <ReviewRow label="Recipient Name" value={safetyResult.input.recipientName} />
              <ReviewRow
                label="Recipient UPI ID"
                value={safetyResult.input.recipientIdentifier}
                mono
              />
              <ReviewRow label="Payment Note" value={safetyResult.input.reason} />
              <ReviewRow
                label="Selected Bank Account"
                value={`${activeBank.bankName} (${activeBank.maskedAccountNumber})`}
              />
              <ReviewRow label="Payment Method" value={method} />
              {draft?.qrParsed && (
                <ReviewRow
                  label="QR Info"
                  value={`MC: ${draft.qrParsed.merchantCode || '—'} · Ref: ${
                    draft.qrParsed.transactionRef || '—'
                  }`}
                  mono
                />
              )}
            </dl>

            {/* Payment Safety Advice */}
            <div className="rounded-xl border border-blue-200 bg-blue-50 p-4 space-y-1.5">
              <p className="text-sm font-bold text-blue-950">
                {t.payments.safetyAdviceHeading}
              </p>
              <ul className="list-disc pl-5 text-xs sm:text-sm text-blue-900 space-y-1">
                {t.payments.safetyAdvice.map((tip, i) => (
                  <li key={i}>{tip}</li>
                ))}
              </ul>
            </div>

            {/* Modular Payment Provider Selector (Demo Transparency) */}
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-3">
              <p className="text-sm font-bold text-slate-900">
                Modular Payment Provider Interface (Demo Architecture)
              </p>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                {(
                  [
                    { id: 'DemoPaymentService', label: 'DemoPaymentService (Simulated)' },
                    { id: 'UpiIntentService', label: 'UpiIntentService (Android Intent)' },
                    {
                      id: 'AuthorizedProviderService',
                      label: 'AuthorizedProviderService (PSP)',
                    },
                  ] as Array<{ id: PaymentProviderKind; label: string }>
                ).map((prov) => (
                  <button
                    key={prov.id}
                    type="button"
                    onClick={() => setSelectedProvider(prov.id)}
                    className={`min-h-[44px] rounded-xl border px-3 py-2 text-xs font-bold text-left ${
                      selectedProvider === prov.id
                        ? 'border-blue-800 bg-blue-800 text-white'
                        : 'border-slate-300 bg-white text-slate-800'
                    }`}
                  >
                    {prov.label}
                  </button>
                ))}
              </div>

              {selectedProvider === 'DemoPaymentService' && (
                <div className="flex flex-wrap items-center gap-2 pt-1">
                  <span className="text-xs font-semibold text-slate-700">
                    Simulate Outcome:
                  </span>
                  {(['Successful', 'Pending', 'Failed', 'Unknown'] as const).map(
                    (out) => (
                      <button
                        key={out}
                        type="button"
                        onClick={() => setSimulatedOutcome(out)}
                        className={`rounded-lg border px-2.5 py-1 text-xs font-bold ${
                          simulatedOutcome === out
                            ? 'border-slate-900 bg-slate-900 text-white'
                            : 'border-slate-300 bg-white text-slate-700'
                        }`}
                      >
                        {out}
                      </button>
                    )
                  )}
                </div>
              )}

              {selectedProvider === 'UpiIntentService' && (
                <div className="text-xs text-slate-700 space-y-1">
                  <p>
                    Generates an Android <code className="font-mono-tabular">upi://pay</code>{' '}
                    intent URI. Returning from an external UPI app sets status to{' '}
                    <strong>Unknown</strong> until confirmed by a verified PSP.
                  </p>
                  <p className="font-mono-tabular break-all bg-white border border-slate-200 rounded-lg p-2">
                    {intentPreviewUri}
                  </p>
                </div>
              )}

              {selectedProvider === 'AuthorizedProviderService' && (
                <p className="text-xs text-slate-700">
                  Server-side licensed NPCI/PSP interface boundary. Marks status as{' '}
                  <strong>Awaiting Authorization</strong> because live merchant credentials are not stored in this prototype.
                </p>
              )}
            </div>

            {/* Mandatory Confirmations */}
            <div className="space-y-2.5 pt-1">
              <label className="flex min-h-[48px] cursor-pointer items-center gap-3 rounded-xl border border-slate-300 bg-white px-4 py-3">
                <input
                  type="checkbox"
                  checked={recipientConfirmed}
                  onChange={(e) => setRecipientConfirmed(e.target.checked)}
                  className="h-5 w-5 rounded border-slate-400 text-blue-800"
                />
                <span className="text-sm sm:text-base font-bold text-slate-900">
                  I have verified the recipient name, UPI ID, and amount above.
                </span>
              </label>

              {safetyResult.verdict === 'RED' && (
                <label className="flex min-h-[52px] cursor-pointer items-center gap-3 rounded-xl border border-red-400 bg-red-50 px-4 py-3">
                  <input
                    type="checkbox"
                    checked={redSecondaryConfirmed}
                    onChange={(e) => setRedSecondaryConfirmed(e.target.checked)}
                    className="h-5 w-5 rounded border-red-500 text-red-700"
                  />
                  <span className="text-sm sm:text-base font-bold text-red-950">
                    Secondary Confirmation Required (RED Warning): I understand PaySaathi strongly warns against this payment and take responsibility for continuing this demo handoff.
                  </span>
                </label>
              )}
            </div>

            {/* Review Action Buttons */}
            <div className="flex flex-col sm:flex-row gap-3 pt-2">
              <button
                type="button"
                onClick={handleConfirmPaymentHandoff}
                disabled={
                  processingPayment ||
                  !recipientConfirmed ||
                  (safetyResult.verdict === 'RED' && !redSecondaryConfirmed)
                }
                className="flex min-h-[52px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-extrabold text-white hover:bg-blue-900 disabled:opacity-50"
              >
                <Send className="h-5 w-5" />
                <span>
                  {processingPayment
                    ? t.common.loading
                    : 'Confirm & Proceed (Demo Handoff)'}
                </span>
              </button>

              <button
                type="button"
                onClick={() => setStep('details')}
                className="flex min-h-[52px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-bold text-slate-900 hover:bg-slate-50"
              >
                <span>Edit Details</span>
              </button>

              <button
                type="button"
                onClick={handleCancelSafely}
                className="flex min-h-[52px] items-center justify-center gap-2 rounded-xl border border-red-300 bg-red-50 px-5 py-3 text-base font-bold text-red-900 hover:bg-red-100"
              >
                <span>Cancel Payment</span>
              </button>
            </div>
          </section>
        </div>
      )}

      {/* STEP 3: TRANSACTION RESULT & STATUS HANDLING */}
      {step === 'result' && finalTx && (
        <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-7 space-y-5 shadow-xs hc-card">
          <div className="rounded-xl border border-blue-200 bg-blue-50 px-4 py-2.5 text-center text-sm font-extrabold text-blue-950">
            {t.payments.receiptDemoStamp}
          </div>

          <div className="text-center space-y-2 py-2">
            <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100">
              {finalTx.status === 'Successful' ? (
                <CheckCircle2 className="h-9 w-9 text-emerald-700" />
              ) : finalTx.status === 'Pending' ||
                finalTx.status === 'Unknown' ||
                finalTx.status === 'Awaiting Authorization' ? (
                <AlertTriangle className="h-9 w-9 text-amber-700" />
              ) : (
                <XCircle className="h-9 w-9 text-red-700" />
              )}
            </div>
            <h2 className="font-display text-2xl font-extrabold text-slate-950">
              Status: {finalTx.status}
            </h2>
            <p className="font-display text-3xl font-extrabold text-slate-950 tabular-nums">
              ₹{finalTx.amount.toLocaleString('en-IN')}
            </p>
            <p className="text-base text-slate-700">
              {finalTx.recipientName} ·{' '}
              <span className="font-mono-tabular">{finalTx.maskedUpiId}</span>
            </p>
            <p className="text-sm font-mono-tabular text-slate-600">
              Reference: {finalTx.referenceId}
            </p>
          </div>

          {finalTx.status === 'Unknown' && (
            <div className="rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm sm:text-base font-semibold text-amber-950">
              {t.payments.unverifiedReturnMsg}
            </div>
          )}

          {(finalTx.status === 'Pending' || finalTx.status === 'Unknown') && (
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <p className="text-sm text-slate-700">
                Verify status safely without creating a duplicate payment:
              </p>
              <button
                type="button"
                onClick={handleCheckPendingStatus}
                disabled={statusChecking}
                className="flex min-h-[44px] items-center justify-center gap-2 rounded-xl bg-amber-700 px-4 py-2 text-sm font-bold text-white hover:bg-amber-800 whitespace-nowrap"
              >
                <RefreshCw className={`h-4 w-4 ${statusChecking ? 'animate-spin' : ''}`} />
                <span>{t.payments.checkStatusBtn}</span>
              </button>
            </div>
          )}

          <div className="flex flex-wrap gap-3 pt-2">
            <button
              type="button"
              onClick={() => onOpenReceipt(finalTx)}
              className="flex min-h-[50px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
            >
              <Receipt className="h-5 w-5" />
              <span>{t.payments.viewReceiptBtn}</span>
            </button>
            <button
              type="button"
              onClick={() => onNavigate('payment-history')}
              className="flex min-h-[50px] flex-1 items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-bold text-slate-900 hover:bg-slate-50"
            >
              <ExternalLink className="h-5 w-5" />
              <span>{t.nav.paymentHistory}</span>
            </button>
            <button
              type="button"
              onClick={() => onNavigate('dashboard')}
              className="flex min-h-[50px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-slate-50 px-5 py-3 text-base font-bold text-slate-900 hover:bg-slate-100"
            >
              <span>{t.payGuard.backToHome}</span>
            </button>
          </div>
        </section>
      )}
    </div>
  );
}

function ContextCheckbox({
  label,
  checked,
  onChange,
}: {
  label: string;
  checked: boolean;
  onChange: (val: boolean) => void;
}) {
  return (
    <label
      className={`flex min-h-[50px] cursor-pointer items-center gap-3 rounded-xl border px-3.5 py-2.5 text-sm font-semibold transition-colors ${
        checked
          ? 'border-amber-400 bg-amber-50 text-amber-950'
          : 'border-slate-200 bg-slate-50 text-slate-800'
      }`}
    >
      <input
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="h-5 w-5 rounded border-slate-400 text-blue-800 shrink-0"
      />
      <span>{label}</span>
    </label>
  );
}

function ReviewRow({
  label,
  value,
  mono = false,
}: {
  label: string;
  value: string;
  mono?: boolean;
}) {
  return (
    <div className="flex items-start justify-between gap-4 py-2.5">
      <dt className="text-slate-600 shrink-0">{label}</dt>
      <dd
        className={`text-right font-bold text-slate-950 break-all ${
          mono ? 'font-mono-tabular' : ''
        }`}
      >
        {value}
      </dd>
    </div>
  );
}
