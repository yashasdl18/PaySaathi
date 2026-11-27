import { AlertTriangle, ShieldAlert, ShieldCheck } from 'lucide-react';
import { RiskVerdict } from '../../types/paysaathi';

interface RiskVerdictBannerProps {
  verdict: RiskVerdict;
  headline: string;
  explanation: string;
  riskScore?: number;
  scoreLabel?: string;
}

export function RiskVerdictBanner({
  verdict,
  headline,
  explanation,
  riskScore,
  scoreLabel,
}: RiskVerdictBannerProps) {
  const styles = {
    GREEN: {
      container: 'bg-emerald-50 border-emerald-300 text-emerald-950',
      iconBox: 'bg-emerald-700 text-white',
      Icon: ShieldCheck,
    },
    AMBER: {
      container: 'bg-amber-50 border-amber-300 text-amber-950',
      iconBox: 'bg-amber-700 text-white',
      Icon: AlertTriangle,
    },
    RED: {
      container: 'bg-red-50 border-red-300 text-red-950',
      iconBox: 'bg-red-700 text-white',
      Icon: ShieldAlert,
    },
  }[verdict];

  const Icon = styles.Icon;

  return (
    <div
      role="status"
      aria-live="polite"
      className={`rounded-2xl border p-5 sm:p-6 ${styles.container} hc-card`}
    >
      <div className="flex items-start gap-4">
        <div
          className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl ${styles.iconBox}`}
          aria-hidden="true"
        >
          <Icon className="h-7 w-7" />
        </div>
        <div className="min-w-0 flex-1 space-y-2">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <h3 className="font-display text-lg sm:text-xl font-bold leading-snug">
              {headline}
            </h3>
            {typeof riskScore === 'number' && (
              <span className="text-sm font-semibold tabular-nums opacity-85">
                {scoreLabel || 'Risk Score'}: {riskScore}/100
              </span>
            )}
          </div>
          <p className="text-base leading-relaxed font-medium">{explanation}</p>
        </div>
      </div>
    </div>
  );
}
