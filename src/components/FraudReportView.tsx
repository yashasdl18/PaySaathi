import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Database,
  FileUp,
  Flag,
  Info,
  Search,
  ShieldAlert,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { maskSensitiveData } from '../services/masking';
import {
  ActivityRecord,
  FraudReportItem,
  ReportType,
  ReputationRecord,
} from '../types/paysaathi';

interface FraudReportViewProps {
  reports: FraudReportItem[];
  reputationDb: ReputationRecord[];
  prefill?: { identifier: string; amount?: number } | null;
  onClearPrefill?: () => void;
  onAddReport: (
    report: FraudReportItem,
    updatedReputation: ReputationRecord[],
    activity: ActivityRecord
  ) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

const REPORT_TYPES: ReportType[] = [
  'Suspicious UPI ID',
  'Suspicious Phone Number',
  'Suspicious Message',
  'Fraudulent Payment Request',
  'Fake Caller',
  'Scam Website',
];

export function FraudReportView({
  reports,
  reputationDb,
  prefill,
  onClearPrefill,
  onAddReport,
  onBackToDashboard,
  t,
}: FraudReportViewProps) {
  const [reportType, setReportType] = useState<ReportType>('Suspicious UPI ID');
  const [identifier, setIdentifier] = useState(prefill?.identifier || '');
  const [description, setDescription] = useState('');
  const [incidentDate, setIncidentDate] = useState(
    new Date().toISOString().slice(0, 10)
  );
  const [amount, setAmount] = useState(prefill?.amount ? String(prefill.amount) : '');
  const [evidenceFileName, setEvidenceFileName] = useState('');
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!prefill) return;
    setIdentifier(prefill.identifier || '');
    if (prefill.amount) setAmount(String(prefill.amount));
    setReportType('Fraudulent Payment Request');
    onClearPrefill?.();
  }, [prefill, onClearPrefill]);

  const [dbSearch, setDbSearch] = useState('');
  const [dbStatusFilter, setDbStatusFilter] = useState<'All' | 'Verified Warning' | 'Under Review'>('All');

  const filteredDb = reputationDb.filter((rec) => {
    const matchesSearch =
      !dbSearch.trim() ||
      rec.identifier.toLowerCase().includes(dbSearch.trim().toLowerCase()) ||
      rec.category.toLowerCase().includes(dbSearch.trim().toLowerCase());
    const matchesStatus =
      dbStatusFilter === 'All' || rec.status === dbStatusFilter;
    return matchesSearch && matchesStatus;
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccessMsg('');

    if (!identifier.trim()) {
      setError('Please enter the suspicious UPI ID, phone number, or link.');
      return;
    }
    if (description.trim().length < 8) {
      setError('Please provide a short description (at least 8 characters).');
      return;
    }
    if (!incidentDate) {
      setError('Please select the incident date.');
      return;
    }

    setLoading(true);
    try {
      const response = await fetch('/api/reputation/report', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          reportType,
          identifier: identifier.trim(),
          description: description.trim(),
          incidentDate,
          amount: amount.trim(),
          evidenceFileName: evidenceFileName || undefined,
        }),
      });

      let newReport: FraudReportItem;
      let updatedDb: ReputationRecord[];

      if (response.ok) {
        const data = (await response.json()) as {
          report: FraudReportItem;
          reputationDb: ReputationRecord[];
        };
        newReport = data.report;
        updatedDb = data.reputationDb;
      } else {
        throw new Error('Fallback to local demo store');
      }

      finalizeLocalSave(newReport, updatedDb);
    } catch {
      const maskedDesc = maskSensitiveData(description.trim()).maskedText;
      const newReport: FraudReportItem = {
        id: `fr-${Date.now()}`,
        reportType,
        identifier: identifier.trim(),
        description: maskedDesc,
        incidentDate,
        amount: amount.trim() || undefined,
        evidenceFileName: evidenceFileName || undefined,
        status: 'Under Review',
        createdAt: new Date().toISOString(),
        isLocalDemo: true,
      };

      const normalized = identifier.trim().toLowerCase();
      const updatedDb = [...reputationDb];
      const existingIdx = updatedDb.findIndex(
        (r) => r.identifier.trim().toLowerCase() === normalized
      );

      if (existingIdx >= 0) {
        const updated = {
          ...updatedDb[existingIdx],
          reportCount: updatedDb[existingIdx].reportCount + 1,
          lastReportedAt: incidentDate,
        };
        if (updated.reportCount >= 3) {
          updated.status = 'Verified Warning';
          newReport.status = 'Warning (Multiple Reports)';
        }
        updatedDb[existingIdx] = updated;
      } else {
        updatedDb.unshift({
          id: `rep-${Date.now()}`,
          identifier: identifier.trim(),
          type:
            reportType === 'Suspicious Phone Number' || reportType === 'Fake Caller'
              ? 'phone'
              : reportType === 'Scam Website'
              ? 'website'
              : 'upi',
          reportCount: 1,
          status: 'Under Review',
          category: reportType,
          summary:
            'Single unverified report submitted in local demo—awaiting multi-report review.',
          lastReportedAt: incidentDate,
        });
      }

      finalizeLocalSave(newReport, updatedDb);
    } finally {
      setLoading(false);
    }
  };

  const finalizeLocalSave = (
    newReport: FraudReportItem,
    updatedDb: ReputationRecord[]
  ) => {
    const activity: ActivityRecord = {
      id: `act-${Date.now()}`,
      type: 'Fraud Report',
      title: `Reported ${newReport.identifier} (Demo)`,
      summary: `${newReport.reportType} · Status: ${newReport.status}`,
      timestamp: newReport.createdAt,
      status: newReport.status,
      verdict: newReport.status.includes('Warning') ? 'RED' : 'AMBER',
      details: {
        Type: newReport.reportType,
        Identifier: newReport.identifier,
        Status: newReport.status,
        Note: 'Saved in local demo reputation store.',
      },
    };
    onAddReport(newReport, updatedDb, activity);
    setIdentifier('');
    setDescription('');
    setAmount('');
    setEvidenceFileName('');
    setSuccessMsg(
      'Demo report saved with status "Under Review". Single reports never mark an account guilty without multi-report review.'
    );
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
          {t.fraudReport.title}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">{t.fraudReport.subtitle}</p>
      </div>

      <div className="rounded-2xl border border-blue-200 bg-blue-50 p-4 text-sm sm:text-base font-medium text-blue-950 flex items-start gap-3">
        <Info className="h-5 w-5 shrink-0 mt-0.5 text-blue-800" />
        <p>{t.fraudReport.demoNotice}</p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Report Form */}
        <form
          onSubmit={handleSubmit}
          className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 shadow-xs hc-card"
        >
          <div className="flex items-center gap-2.5">
            <Flag className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-xl font-bold text-slate-950">
              {t.fraudReport.formTitle}
            </h2>
          </div>

          {error && (
            <div
              role="alert"
              className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-base font-semibold text-red-900"
            >
              {error}
            </div>
          )}

          {successMsg && (
            <div
              role="status"
              className="rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-base font-semibold text-emerald-950 flex items-start gap-2"
            >
              <CheckCircle2 className="h-5 w-5 shrink-0 mt-0.5 text-emerald-700" />
              <span>{successMsg}</span>
            </div>
          )}

          <div>
            <label htmlFor="fr-type" className="block text-sm font-bold text-slate-900 mb-1">
              {t.fraudReport.reportTypeLabel} *
            </label>
            <select
              id="fr-type"
              value={reportType}
              onChange={(e) => setReportType(e.target.value as ReportType)}
              className="min-h-[48px] w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-base"
            >
              {REPORT_TYPES.map((rt) => (
                <option key={rt} value={rt}>
                  {rt}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="fr-id" className="block text-sm font-bold text-slate-900 mb-1">
              {t.fraudReport.identifierLabel} *
            </label>
            <input
              id="fr-id"
              type="text"
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              placeholder="e.g., fake.desk@okicici or 98XXXXXXXX"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label htmlFor="fr-date" className="block text-sm font-bold text-slate-900 mb-1">
                {t.fraudReport.dateLabel} *
              </label>
              <input
                id="fr-date"
                type="date"
                value={incidentDate}
                onChange={(e) => setIncidentDate(e.target.value)}
                className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
              />
            </div>
            <div>
              <label htmlFor="fr-amt" className="block text-sm font-bold text-slate-900 mb-1">
                {t.fraudReport.amountLabel}
              </label>
              <input
                id="fr-amt"
                type="number"
                min="0"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                placeholder="e.g., 2500"
                className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base tabular-nums"
              />
            </div>
          </div>

          <div>
            <label htmlFor="fr-desc" className="block text-sm font-bold text-slate-900 mb-1">
              {t.fraudReport.descriptionLabel} *
            </label>
            <textarea
              id="fr-desc"
              rows={3}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Describe what the caller or message asked (sensitive OTPs/phone digits are masked)..."
              className="w-full rounded-xl border border-slate-300 p-3.5 text-base"
            />
          </div>

          <div>
            <label className="inline-flex min-h-[44px] cursor-pointer items-center gap-2 rounded-xl border border-slate-300 bg-slate-50 px-4 py-2 text-sm font-bold text-slate-800 hover:bg-slate-100">
              <FileUp className="h-4 w-4" />
              <span>{t.fraudReport.attachLabel}</span>
              <input
                type="file"
                accept="image/*"
                onChange={(e) =>
                  setEvidenceFileName(e.target.files?.[0]?.name || '')
                }
                className="sr-only"
              />
            </label>
            {evidenceFileName && (
              <p className="mt-1 text-xs font-medium text-slate-600">
                Attached: {evidenceFileName}
              </p>
            )}
          </div>

          <button
            type="submit"
            disabled={loading}
            className="flex min-h-[50px] w-full items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900 disabled:opacity-60"
          >
            <Flag className="h-5 w-5" />
            <span>{loading ? t.common.loading : t.fraudReport.submitBtn}</span>
          </button>
        </form>

        {/* Reputation DB Search + Review Workflow */}
        <div className="space-y-5">
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
            <div className="flex items-center gap-2.5">
              <Database className="h-5 w-5 text-blue-800" />
              <h2 className="font-display text-xl font-bold text-slate-950">
                {t.fraudReport.reputationHeading}
              </h2>
            </div>

            <p className="text-sm text-slate-700 bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5">
              {t.fraudReport.reviewWorkflowNote}
            </p>

            {/* Search & Status Filter */}
            <div className="flex flex-col sm:flex-row gap-2.5">
              <div className="relative flex-1">
                <Search className="h-4 w-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={dbSearch}
                  onChange={(e) => setDbSearch(e.target.value)}
                  placeholder={t.fraudReport.searchPlaceholder}
                  className="min-h-[44px] w-full rounded-xl border border-slate-300 pl-9 pr-3 py-2 text-sm"
                />
              </div>
              <div className="flex gap-1.5">
                {(['All', 'Verified Warning', 'Under Review'] as const).map((st) => (
                  <button
                    key={st}
                    type="button"
                    onClick={() => setDbStatusFilter(st)}
                    className={`min-h-[44px] rounded-xl border px-3 py-1.5 text-xs font-bold whitespace-nowrap ${
                      dbStatusFilter === st
                        ? 'border-blue-800 bg-blue-800 text-white'
                        : 'border-slate-300 bg-white text-slate-700'
                    }`}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>

            <div className="divide-y divide-slate-100">
              {filteredDb.length === 0 ? (
                <p className="py-4 text-sm text-slate-600">
                  No matching entries found in demonstration database.
                </p>
              ) : (
                filteredDb.map((rec) => {
                  const isWarning = rec.status === 'Verified Warning';
                  return (
                    <div key={rec.id} className="py-3.5 space-y-1">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <span className="font-mono-tabular text-base font-bold text-slate-950">
                          {rec.identifier}
                        </span>
                        <span
                          className={`inline-flex items-center gap-1 text-xs font-bold ${
                            isWarning ? 'text-red-700' : 'text-amber-700'
                          }`}
                        >
                          {isWarning && <ShieldAlert className="h-3.5 w-3.5" />}
                          <span>
                            {rec.status} · {rec.reportCount} report(s)
                          </span>
                        </span>
                      </div>
                      <p className="text-sm text-slate-700">{rec.summary}</p>
                    </div>
                  );
                })
              )}
            </div>
          </section>

          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-3 hc-card">
            <h2 className="font-display text-lg font-bold text-slate-950">
              {t.fraudReport.yourReportsTitle}
            </h2>
            {reports.length === 0 ? (
              <p className="text-sm text-slate-600">{t.fraudReport.emptyReports}</p>
            ) : (
              <div className="divide-y divide-slate-100">
                {reports.slice(0, 5).map((r) => (
                  <div key={r.id} className="py-3 space-y-0.5">
                    <div className="flex items-center justify-between gap-2 text-xs text-slate-600">
                      <span>
                        {r.reportType} · {r.incidentDate}
                      </span>
                      <span className="font-bold text-slate-900">{r.status}</span>
                    </div>
                    <p className="font-mono-tabular text-sm font-bold text-slate-900">
                      {r.identifier}
                    </p>
                    <p className="text-sm text-slate-700">{r.description}</p>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  );
}
