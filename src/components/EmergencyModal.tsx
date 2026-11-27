import { ExternalLink, PhoneCall, ShieldAlert, X } from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';

interface EmergencyModalProps {
  open: boolean;
  onClose: () => void;
  onOpenSafetyKit: () => void;
  t: TranslationBundle;
}

export function EmergencyModal({
  open,
  onClose,
  onOpenSafetyKit,
  t,
}: EmergencyModalProps) {
  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-950/60 p-0 sm:p-4 backdrop-blur-xs"
      role="dialog"
      aria-modal="true"
      aria-labelledby="emergency-modal-title"
    >
      <div className="w-full max-w-lg rounded-t-3xl sm:rounded-2xl border border-slate-200 bg-white p-6 shadow-xl hc-card max-h-[90vh] overflow-y-auto">
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-red-700 text-white">
              <ShieldAlert className="h-6 w-6" />
            </div>
            <div>
              <h2 id="emergency-modal-title" className="font-display text-xl font-bold text-slate-900">
                {t.emergency.title}
              </h2>
              <p className="text-sm text-slate-600">{t.emergency.subtitle}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-600 hover:bg-slate-100"
            aria-label={t.emergency.close}
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mt-5 space-y-4">
          <div className="rounded-2xl border border-red-200 bg-red-50 p-4">
            <p className="text-sm font-semibold text-red-900">
              {t.emergency.helplineLabel}
            </p>
            <p className="mt-1 font-display text-3xl font-extrabold text-red-700 tabular-nums">
              1930
            </p>
            <div className="mt-3 flex flex-col gap-3 sm:flex-row">
              <a
                href="tel:1930"
                className="flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl bg-red-700 px-4 py-3 text-base font-bold text-white hover:bg-red-800 whitespace-nowrap"
              >
                <PhoneCall className="h-5 w-5" />
                <span>{t.emergency.callNow}</span>
              </a>
              <a
                href="https://cybercrime.gov.in"
                target="_blank"
                rel="noopener noreferrer"
                className="flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-3 text-base font-semibold text-slate-900 hover:bg-slate-50 whitespace-nowrap"
              >
                <ExternalLink className="h-5 w-5" />
                <span>{t.emergency.openPortal}</span>
              </a>
            </div>
          </div>

          <div className="rounded-2xl border border-blue-200 bg-blue-50 p-4">
            <h3 className="font-display text-base font-bold text-blue-950">
              {t.emergency.bankGuidanceTitle}
            </h3>
            <p className="mt-1 text-base leading-relaxed text-blue-900">
              {t.emergency.bankGuidance}
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <p className="text-sm font-semibold text-slate-900">
              {t.emergency.safetyKitPrompt}
            </p>
            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenSafetyKit();
              }}
              className="mt-3 flex min-h-[48px] w-full items-center justify-center rounded-xl bg-blue-800 px-4 py-3 text-base font-semibold text-white hover:bg-blue-900"
            >
              {t.dashboard.safetyKitTitle}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
