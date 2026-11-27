import { useState } from 'react';
import {
  ArrowLeft,
  Building2,
  CheckCircle2,
  Info,
  Lock,
  Plus,
  Star,
  Trash2,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { isValidUpiId } from '../services/upiQrParser';
import { LinkedBankAccount } from '../types/paysaathi';
import { ConfirmModal } from './ui/ConfirmModal';

interface BankAccountsViewProps {
  bankAccounts: LinkedBankAccount[];
  onSaveAccounts: (accounts: LinkedBankAccount[]) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

const DEMO_BANKS = [
  'State Bank of India',
  'Canara Bank',
  'Bank of Baroda',
  'Punjab National Bank',
  'HDFC Bank',
  'ICICI Bank',
  'Union Bank of India',
];

export function BankAccountsView({
  bankAccounts,
  onSaveAccounts,
  onBackToDashboard,
  t,
}: BankAccountsViewProps) {
  const [bankName, setBankName] = useState(DEMO_BANKS[0]);
  const [last4, setLast4] = useState('');
  const [accountType, setAccountType] = useState<'Savings' | 'Pension' | 'Current'>(
    'Savings'
  );
  const [upiHandle, setUpiHandle] = useState('');
  const [error, setError] = useState('');
  const [unlinkTarget, setUnlinkTarget] = useState<LinkedBankAccount | null>(null);

  const handleAddAccount = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    const cleanDigits = last4.replace(/\D/g, '');
    if (cleanDigits.length !== 4) {
      setError('Please enter only the last 4 digits of your account for masked demo display.');
      return;
    }
    if (!upiHandle.trim() || !isValidUpiId(upiHandle.trim())) {
      setError('Please enter a valid demo UPI ID (e.g., name.pension@oksbi).');
      return;
    }

    const newAccount: LinkedBankAccount = {
      id: `bank-${Date.now()}`,
      bankName,
      maskedAccountNumber: `•••• •••• ${cleanDigits}`,
      accountType,
      upiHandle: upiHandle.trim(),
      status: 'Active (Demo)',
      isPreferred: bankAccounts.length === 0,
      linkedAt: new Date().toISOString().slice(0, 10),
      isDemo: true,
    };

    onSaveAccounts([...bankAccounts, newAccount]);
    setLast4('');
    setUpiHandle('');
  };

  const handleSetPreferred = (id: string) => {
    const updated = bankAccounts.map((acc) => ({
      ...acc,
      isPreferred: acc.id === id,
    }));
    onSaveAccounts(updated);
  };

  const handleConfirmUnlink = () => {
    if (!unlinkTarget) return;
    const remaining = bankAccounts.filter((acc) => acc.id !== unlinkTarget.id);
    if (remaining.length > 0 && !remaining.some((r) => r.isPreferred)) {
      remaining[0] = { ...remaining[0], isPreferred: true };
    }
    onSaveAccounts(remaining);
    setUnlinkTarget(null);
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
        <p className="text-xs font-extrabold uppercase tracking-wide text-blue-800">
          {t.payments.demoModeTag}
        </p>
        <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950 mt-0.5">
          {t.nav.bankAccounts}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">
          Manage your masked demo bank accounts. Full account numbers, UPI PINs, and OTPs are never stored or requested.
        </p>
      </div>

      {/* Security Promise Banner */}
      <div className="rounded-2xl border border-blue-200 bg-blue-50 p-4 text-sm sm:text-base font-semibold text-blue-950 flex items-start gap-3 hc-card">
        <Lock className="h-5 w-5 shrink-0 mt-0.5 text-blue-800" />
        <p>{t.payments.noPinPromise}</p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Linked Accounts List */}
        <section className="space-y-4">
          <h2 className="font-display text-xl font-bold text-slate-950">
            Linked Demo Accounts ({bankAccounts.length})
          </h2>

          {bankAccounts.length === 0 ? (
            <div className="rounded-2xl border border-slate-200 bg-white p-6 text-base text-slate-600 hc-card">
              No demo accounts linked. Add a masked demo account on the right to practise guided payments.
            </div>
          ) : (
            <div className="space-y-3">
              {bankAccounts.map((acc) => (
                <div
                  key={acc.id}
                  className={`rounded-2xl border p-5 space-y-3 hc-card ${
                    acc.isPreferred
                      ? 'border-blue-400 bg-blue-50/40'
                      : 'border-slate-200 bg-white'
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-start gap-3">
                      <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-blue-100 text-blue-900">
                        <Building2 className="h-6 w-6" />
                      </div>
                      <div>
                        <h3 className="font-display text-lg font-bold text-slate-950">
                          {acc.bankName}
                        </h3>
                        <p className="font-mono-tabular text-base font-bold text-slate-800">
                          {acc.maskedAccountNumber} · {acc.accountType}
                        </p>
                        <p className="font-mono-tabular text-sm text-slate-600 mt-0.5">
                          UPI Handle: {acc.upiHandle}
                        </p>
                      </div>
                    </div>

                    <span className="inline-flex items-center gap-1 text-xs font-bold text-emerald-800 shrink-0">
                      <CheckCircle2 className="h-4 w-4" />
                      <span>{acc.status}</span>
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-100">
                    {acc.isPreferred ? (
                      <span className="inline-flex items-center gap-1.5 text-sm font-bold text-blue-900">
                        <Star className="h-4 w-4 fill-blue-800 text-blue-800" />
                        <span>Preferred Payment Account</span>
                      </span>
                    ) : (
                      <button
                        type="button"
                        onClick={() => handleSetPreferred(acc.id)}
                        className="min-h-[42px] rounded-xl border border-blue-200 bg-blue-50 px-3.5 py-1.5 text-sm font-bold text-blue-900 hover:bg-blue-100"
                      >
                        Set as Preferred
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => setUnlinkTarget(acc)}
                      disabled={bankAccounts.length <= 1}
                      title={
                        bankAccounts.length <= 1
                          ? 'Keep at least one demo account for Send Money'
                          : 'Unlink demo account'
                      }
                      className="inline-flex min-h-[42px] items-center gap-1.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-1.5 text-sm font-bold text-red-900 hover:bg-red-100 disabled:opacity-45"
                    >
                      <Trash2 className="h-4 w-4" />
                      <span>Unlink</span>
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Add Demo Account Form + Real Architecture Note */}
        <div className="space-y-5">
          <form
            onSubmit={handleAddAccount}
            className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card"
          >
            <div className="flex items-center gap-2">
              <Plus className="h-5 w-5 text-blue-800" />
              <h2 className="font-display text-xl font-bold text-slate-950">
                Link Demo Bank Account
              </h2>
            </div>

            {error && (
              <div
                role="alert"
                className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-semibold text-red-900"
              >
                {error}
              </div>
            )}

            <div>
              <label htmlFor="ba-bank" className="block text-sm font-bold text-slate-900 mb-1">
                Bank Name
              </label>
              <select
                id="ba-bank"
                value={bankName}
                onChange={(e) => setBankName(e.target.value)}
                className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-base"
              >
                {DEMO_BANKS.map((b) => (
                  <option key={b} value={b}>
                    {b}
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label htmlFor="ba-last4" className="block text-sm font-bold text-slate-900 mb-1">
                  Last 4 Account Digits Only *
                </label>
                <input
                  id="ba-last4"
                  type="text"
                  maxLength={4}
                  value={last4}
                  onChange={(e) => setLast4(e.target.value.replace(/\D/g, '').slice(0, 4))}
                  placeholder="e.g., 4821"
                  className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base font-mono-tabular"
                />
              </div>
              <div>
                <label htmlFor="ba-type" className="block text-sm font-bold text-slate-900 mb-1">
                  Account Type
                </label>
                <select
                  id="ba-type"
                  value={accountType}
                  onChange={(e) =>
                    setAccountType(e.target.value as 'Savings' | 'Pension' | 'Current')
                  }
                  className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-base"
                >
                  <option value="Savings">Savings</option>
                  <option value="Pension">Pension</option>
                  <option value="Current">Current</option>
                </select>
              </div>
            </div>

            <div>
              <label htmlFor="ba-upi" className="block text-sm font-bold text-slate-900 mb-1">
                Demo UPI Handle *
              </label>
              <input
                id="ba-upi"
                type="text"
                value={upiHandle}
                onChange={(e) => setUpiHandle(e.target.value)}
                placeholder="e.g., ramesh.pension@oksbi"
                className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base font-mono-tabular"
              />
            </div>

            <button
              type="submit"
              className="flex min-h-[50px] w-full items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
            >
              <Plus className="h-5 w-5" />
              <span>Add Masked Demo Account</span>
            </button>
          </form>

          {/* Licensed Provider Integration Architecture Card */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-2.5 hc-card">
            <div className="flex items-center gap-2">
              <Info className="h-5 w-5 text-blue-800 shrink-0" />
              <h2 className="font-display text-lg font-bold text-slate-950">
                Real Bank Linking Architecture
              </h2>
            </div>
            <p className="text-sm text-slate-700 leading-relaxed">
              In production, bank discovery and SIM-bound UPI registration require an RBI/NPCI-licensed Payment Service Provider (PSP) or Payment Aggregator SDK inside a native Android Kotlin app (via <code className="font-mono-tabular">UpiIntentService</code> or <code className="font-mono-tabular">AuthorizedProviderService</code>). This browser prototype runs safely in <strong>Demo Mode</strong> so no live bank credentials ever enter the web browser.
            </p>
          </section>
        </div>
      </div>

      <ConfirmModal
        open={Boolean(unlinkTarget)}
        title="Unlink Demo Bank Account?"
        message={
          unlinkTarget
            ? `Remove ${unlinkTarget.bankName} (${unlinkTarget.maskedAccountNumber}) from your PaySaathi demo profile?`
            : ''
        }
        confirmLabel="Unlink Account"
        cancelLabel={t.common.cancel}
        onConfirm={handleConfirmUnlink}
        onCancel={() => setUnlinkTarget(null)}
      />
    </div>
  );
}
