import { useState } from 'react';
import {
  Activity,
  ArrowLeft,
  ChevronRight,
  Trash2,
  X,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { ActivityRecord, ActivityType } from '../types/paysaathi';
import { ConfirmModal } from './ui/ConfirmModal';

interface ActivityViewProps {
  activities: ActivityRecord[];
  selectedActivity: ActivityRecord | null;
  onSelectActivity: (activity: ActivityRecord | null) => void;
  onClearHistory: () => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

const FILTER_OPTIONS: Array<'All' | ActivityType> = [
  'All',
  'Payment Safety Check',
  'Demo Payment',
  'Message Analysis',
  'Scam Gym',
  'Fraud Report',
  'Safety Kit',
];

export function ActivityView({
  activities,
  selectedActivity,
  onSelectActivity,
  onClearHistory,
  onBackToDashboard,
  t,
}: ActivityViewProps) {
  const [filter, setFilter] = useState<'All' | ActivityType>('All');
  const [confirmOpen, setConfirmOpen] = useState(false);

  const filtered =
    filter === 'All'
      ? activities
      : activities.filter((item) => item.type === filter);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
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
            {t.dashboard.activityTitle}
          </h1>
          <p className="mt-1 text-base text-slate-700 hc-muted">
            {t.dashboard.activityDesc}
          </p>
        </div>

        {activities.length > 0 && (
          <button
            type="button"
            onClick={() => setConfirmOpen(true)}
            className="flex min-h-[46px] items-center gap-2 rounded-xl border border-red-300 bg-red-50 px-4 py-2 text-sm font-bold text-red-800 hover:bg-red-100"
          >
            <Trash2 className="h-4 w-4" />
            <span>{t.common.clearHistory}</span>
          </button>
        )}
      </div>

      <div className="flex flex-wrap gap-2">
        {FILTER_OPTIONS.map((opt) => (
          <button
            key={opt}
            type="button"
            onClick={() => setFilter(opt)}
            className={`min-h-[42px] rounded-xl border px-3.5 py-2 text-sm font-semibold transition-colors whitespace-nowrap ${
              filter === opt
                ? 'border-blue-800 bg-blue-800 text-white'
                : 'border-slate-300 bg-white text-slate-800 hover:bg-slate-50'
            }`}
          >
            {opt}
          </button>
        ))}
      </div>

      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-6 hc-card">
        {filtered.length === 0 ? (
          <div className="py-12 text-center space-y-2">
            <Activity className="mx-auto h-10 w-10 text-slate-400" />
            <p className="font-display text-lg font-bold text-slate-900">
              {t.activity.emptyTitle}
            </p>
            <p className="text-base text-slate-600">{t.activity.emptyDesc}</p>
          </div>
        ) : (
          <div className="divide-y divide-slate-100">
            {filtered.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectActivity(item)}
                className="flex w-full min-h-[68px] items-center justify-between gap-4 py-3.5 px-2 text-left hover:bg-slate-50 rounded-xl transition-colors"
              >
                <div className="min-w-0 flex-1 space-y-1">
                  <div className="flex flex-wrap items-center gap-2 text-xs font-semibold text-slate-600">
                    <span>{item.type}</span>
                    <span aria-hidden="true">·</span>
                    <span className="tabular-nums">
                      {new Date(item.timestamp).toLocaleString('en-IN', {
                        day: 'numeric',
                        month: 'short',
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span>{item.status}</span>
                    {item.verdict && (
                      <>
                        <span aria-hidden="true">·</span>
                        <span
                          className={`font-bold ${
                            item.verdict === 'RED'
                              ? 'text-red-700'
                              : item.verdict === 'AMBER'
                              ? 'text-amber-700'
                              : 'text-emerald-700'
                          }`}
                        >
                          {item.verdict}
                        </span>
                      </>
                    )}
                  </div>
                  <p className="font-display text-base font-bold text-slate-950">
                    {item.title}
                  </p>
                  <p className="text-sm text-slate-600 truncate hc-muted">
                    {item.summary}
                  </p>
                </div>
                <ChevronRight className="h-5 w-5 shrink-0 text-slate-400" />
              </button>
            ))}
          </div>
        )}
      </section>

      {selectedActivity && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs"
          role="dialog"
          aria-modal="true"
          aria-labelledby="act-detail-title"
        >
          <div className="w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-xl hc-card">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-xs font-bold text-slate-600">
                  {selectedActivity.type} · {selectedActivity.status}
                </p>
                <h2
                  id="act-detail-title"
                  className="font-display text-xl font-bold text-slate-950 mt-0.5"
                >
                  {selectedActivity.title}
                </h2>
              </div>
              <button
                type="button"
                onClick={() => onSelectActivity(null)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-600 hover:bg-slate-100"
                aria-label={t.activity.closeBtn}
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <p className="mt-3 text-base text-slate-800 leading-relaxed">
              {selectedActivity.summary}
            </p>

            <dl className="mt-4 divide-y divide-slate-100 rounded-xl border border-slate-200 bg-slate-50 px-4 py-2 text-sm">
              {Object.entries(selectedActivity.details).map(([key, val]) => (
                <div key={key} className="py-2.5">
                  <dt className="font-bold text-slate-700">{key}</dt>
                  <dd className="mt-0.5 text-slate-900">
                    {Array.isArray(val) ? val.join(' · ') : String(val)}
                  </dd>
                </div>
              ))}
            </dl>

            <button
              type="button"
              onClick={() => onSelectActivity(null)}
              className="mt-5 min-h-[48px] w-full rounded-xl bg-blue-800 py-2.5 text-base font-bold text-white hover:bg-blue-900"
            >
              {t.activity.closeBtn}
            </button>
          </div>
        </div>
      )}

      <ConfirmModal
        open={confirmOpen}
        title={t.activity.clearTitle}
        message={t.activity.clearMessage}
        confirmLabel={t.common.confirm}
        cancelLabel={t.common.cancel}
        onConfirm={() => {
          onClearHistory();
          setConfirmOpen(false);
        }}
        onCancel={() => setConfirmOpen(false)}
      />
    </div>
  );
}
