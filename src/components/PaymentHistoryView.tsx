import { useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Check,
  CheckCircle2,
  Copy,
  Flag,
  Receipt,
  RefreshCw,
  Search,
  ShieldAlert,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { PaymentService } from '../services/paymentService';
import { PaymentStatus, PaymentTransaction } from '../types/paysaathi';

interface PaymentHistoryViewProps {
  transactions: PaymentTransaction[];
  onUpdateTransaction: (tx: PaymentTransaction) => void;
  onOpenReceipt: (tx: PaymentTransaction) => void;
  onReportSuspicious: (identifier: string, amount?: number) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

const STATUS_FILTERS: Array<'All' | PaymentStatus> = [
  'All',
  'Successful',
  'Pending',
  'Unknown',
  'Awaiting Authorization',
  'Cancelled',
  'Failed',
];

export function PaymentHistoryView({
  transactions,
  onUpdateTransaction,
  onOpenReceipt,
  onReportSuspicious,
  onBackToDashboard,
  t,
}: PaymentHistoryViewProps) {
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<'All' | PaymentStatus>('All');
  const [checkingId, setCheckingId] = useState<string | null>(null);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const filtered = transactions.filter((tx) => {
    const matchesStatus = statusFilter === 'All' || tx.status === statusFilter;
    const q = search.trim().toLowerCase();
    const matchesQuery =
      !q ||
      tx.recipientName.toLowerCase().includes(q) ||
      tx.upiId.toLowerCase().includes(q) ||
      tx.referenceId.toLowerCase().includes(q) ||
      tx.note.toLowerCase().includes(q);
    return matchesStatus && matchesQuery;
  });

  const handleCheckStatus = async (tx: PaymentTransaction) => {
    setCheckingId(tx.id);
    try {
      const updated = await PaymentService.demo.checkStatus(tx);
      onUpdateTransaction(updated);
    } finally {
      setCheckingId(null);
    }
  };

  const handleCopyRef = async (tx: PaymentTransaction) => {
    try {
      await navigator.clipboard.writeText(tx.referenceId);
      setCopiedId(tx.id);
      setTimeout(() => setCopiedId(null), 2000);
    } catch {
      // ignore if clipboard unavailable
    }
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
          {t.nav.paymentHistory} &amp; {t.nav.receipts}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">
          Review demo payment statuses, verify pending transactions, inspect safety checks, and open receipts.
        </p>
      </div>

      {/* Search + Status Filters */}
      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 space-y-3 hc-card">
        <div className="relative">
          <Search className="h-5 w-5 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by recipient name, UPI ID, or reference number..."
            className="min-h-[48px] w-full rounded-xl border border-slate-300 pl-10 pr-4 py-2 text-base"
          />
        </div>

        <div className="flex flex-wrap gap-2">
          {STATUS_FILTERS.map((st) => (
            <button
              key={st}
              type="button"
              onClick={() => setStatusFilter(st)}
              className={`min-h-[42px] rounded-xl border px-3.5 py-1.5 text-sm font-bold whitespace-nowrap ${
                statusFilter === st
                  ? 'border-blue-800 bg-blue-800 text-white'
                  : 'border-slate-300 bg-slate-50 text-slate-800'
              }`}
            >
              {st}
            </button>
          ))}
        </div>
      </section>

      {/* Transaction Cards */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-base text-slate-600 hc-card">
          No matching demo transactions found.
        </div>
      ) : (
        <div className="space-y-3">
          {filtered.map((tx) => {
            const isSuccess = tx.status === 'Successful';
            const isPendingOrUnknown =
              tx.status === 'Pending' ||
              tx.status === 'Unknown' ||
              tx.status === 'Awaiting Authorization' ||
              tx.status === 'Initiated';

            return (
              <div
                key={tx.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 space-y-3 hc-card"
              >
                <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2 text-xs font-bold text-slate-600">
                      <span>{tx.method}</span>
                      <span aria-hidden="true">·</span>
                      <span className="font-mono-tabular">{tx.referenceId}</span>
                      <span aria-hidden="true">·</span>
                      <span
                        className={
                          tx.verdict === 'RED'
                            ? 'text-red-700'
                            : tx.verdict === 'AMBER'
                            ? 'text-amber-700'
                            : 'text-emerald-700'
                        }
                      >
                        Safety: {tx.verdict}
                      </span>
                    </div>
                    <h2 className="font-display text-xl font-bold text-slate-950">
                      {tx.recipientName}
                    </h2>
                    <p className="text-sm font-mono-tabular text-slate-600">
                      {tx.maskedUpiId} · {tx.bankSummary}
                    </p>
                    {tx.note && (
                      <p className="text-sm text-slate-700">Note: {tx.note}</p>
                    )}
                  </div>

                  <div className="sm:text-right space-y-1 shrink-0">
                    <p className="font-display text-2xl font-extrabold text-slate-950 tabular-nums">
                      ₹{tx.amount.toLocaleString('en-IN')}
                    </p>
                    <p
                      className={`inline-flex items-center gap-1.5 text-sm font-bold ${
                        isSuccess
                          ? 'text-emerald-700'
                          : isPendingOrUnknown
                          ? 'text-amber-800'
                          : 'text-red-700'
                      }`}
                    >
                      {isSuccess ? (
                        <CheckCircle2 className="h-4 w-4" />
                      ) : isPendingOrUnknown ? (
                        <AlertTriangle className="h-4 w-4" />
                      ) : (
                        <ShieldAlert className="h-4 w-4" />
                      )}
                      <span>{tx.status}</span>
                    </p>
                    <p className="text-xs text-slate-500 tabular-nums">
                      {new Date(tx.createdAt).toLocaleString('en-IN', {
                        dateStyle: 'medium',
                        timeStyle: 'short',
                      })}
                    </p>
                  </div>
                </div>

                {tx.status === 'Unknown' && (
                  <p className="rounded-xl border border-amber-300 bg-amber-50 px-3.5 py-2 text-xs sm:text-sm font-semibold text-amber-950">
                    {t.payments.unverifiedReturnMsg}
                  </p>
                )}

                <div className="flex flex-wrap gap-2 pt-2 border-t border-slate-100">
                  <button
                    type="button"
                    onClick={() => onOpenReceipt(tx)}
                    className="flex min-h-[44px] items-center gap-1.5 rounded-xl bg-blue-800 px-4 py-2 text-sm font-bold text-white hover:bg-blue-900"
                  >
                    <Receipt className="h-4 w-4" />
                    <span>{t.payments.viewReceiptBtn}</span>
                  </button>

                  {(tx.status === 'Pending' || tx.status === 'Unknown') && (
                    <button
                      type="button"
                      onClick={() => handleCheckStatus(tx)}
                      disabled={checkingId === tx.id}
                      className="flex min-h-[44px] items-center gap-1.5 rounded-xl bg-amber-700 px-4 py-2 text-sm font-bold text-white hover:bg-amber-800"
                    >
                      <RefreshCw
                        className={`h-4 w-4 ${checkingId === tx.id ? 'animate-spin' : ''}`}
                      />
                      <span>{t.payments.checkStatusBtn}</span>
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => handleCopyRef(tx)}
                    className="flex min-h-[44px] items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm font-bold text-slate-800 hover:bg-slate-50"
                  >
                    {copiedId === tx.id ? (
                      <Check className="h-4 w-4 text-emerald-700" />
                    ) : (
                      <Copy className="h-4 w-4" />
                    )}
                    <span>{copiedId === tx.id ? 'Copied Ref' : 'Copy Ref'}</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => onReportSuspicious(tx.upiId, tx.amount)}
                    className="flex min-h-[44px] items-center gap-1.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2 text-sm font-bold text-red-900 hover:bg-red-100"
                  >
                    <Flag className="h-4 w-4" />
                    <span>Report Suspicious</span>
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
