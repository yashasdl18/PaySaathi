import {
  Activity,
  AlertTriangle,
  AtSign,
  Building2,
  ChevronRight,
  ExternalLink,
  Flag,
  GraduationCap,
  History,
  LifeBuoy,
  MessageSquareWarning,
  Mic,
  PhoneCall,
  QrCode,
  Receipt,
  Send,
  Settings,
  ShieldAlert,
  ShieldCheck,
  UserCircle2,
  Users,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import {
  ActivityRecord,
  LanguageCode,
  LinkedBankAccount,
  NavTab,
  PaymentTransaction,
  SendMoneyDraft,
  UserProfile,
} from '../types/paysaathi';

interface DashboardViewProps {
  profile: UserProfile;
  language: LanguageCode;
  onChangeLanguage: (lang: LanguageCode) => void;
  onNavigate: (tab: NavTab) => void;
  onStartSendMoney: (draft?: SendMoneyDraft) => void;
  onOpenSaathi: (prompt?: string) => void;
  onOpenEmergency: () => void;
  recentActivities: ActivityRecord[];
  onSelectActivity: (activity: ActivityRecord) => void;
  bankAccounts: LinkedBankAccount[];
  transactions: PaymentTransaction[];
  onOpenReceipt: (tx: PaymentTransaction) => void;
  t: TranslationBundle;
}

const SAATHI_AVATAR_SRC = '/src/assets/images/saathi_assistant_avatar_1795740799569.jpg';

export function DashboardView({
  profile,
  language,
  onChangeLanguage,
  onNavigate,
  onStartSendMoney,
  onOpenSaathi,
  onOpenEmergency,
  recentActivities,
  onSelectActivity,
  bankAccounts,
  transactions,
  onOpenReceipt,
  t,
}: DashboardViewProps) {
  const firstName = profile.name.trim() || 'Friend';
  const preferredAccount =
    bankAccounts.find((b) => b.isPreferred) || bankAccounts[0] || null;
  const latestTx = transactions[0] || null;
  const pendingTx =
    transactions.find((tx) => tx.status === 'Pending' || tx.status === 'Unknown') ||
    null;

  return (
    <div className="space-y-6">
      {/* Top Welcome + Profile + Language Strip */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-xs hc-card">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex items-start gap-4">
            <button
              type="button"
              onClick={() => onNavigate('settings')}
              className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-blue-50 text-blue-900 border border-blue-200 hover:bg-blue-100 transition-colors"
              aria-label={t.dashboard.settingsTitle}
            >
              <UserCircle2 className="h-8 w-8" />
            </button>
            <div className="space-y-1">
              <div className="flex flex-wrap items-center gap-2 text-sm text-slate-600 hc-muted">
                <span>{t.tagline}</span>
                <span aria-hidden="true">·</span>
                <span>
                  {t.dashboard.languageLabel}: {t.languageName}
                </span>
              </div>
              <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950 text-balance">
                {t.dashboard.welcomePrefix}, {firstName}
              </h1>
              <p className="text-base text-slate-700 leading-relaxed hc-muted">
                {t.dashboard.subtitle}
              </p>
            </div>
          </div>

          {/* Language Selector + Saathi Voice CTA */}
          <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3 shrink-0">
            <div
              role="group"
              aria-label={t.dashboard.languageLabel}
              className="inline-flex rounded-xl border border-slate-200 bg-slate-100 p-1"
            >
              {(
                [
                  { code: 'en', label: 'English' },
                  { code: 'hi', label: 'हिन्दी' },
                  { code: 'kn', label: 'ಕನ್ನಡ' },
                ] as const
              ).map((lang) => (
                <button
                  key={lang.code}
                  type="button"
                  onClick={() => onChangeLanguage(lang.code)}
                  className={`min-h-[42px] rounded-lg px-3.5 py-2 text-sm font-semibold transition-colors whitespace-nowrap shrink-0 ${
                    language === lang.code
                      ? 'bg-white text-blue-900 shadow-xs'
                      : 'text-slate-700 hover:text-slate-950'
                  }`}
                >
                  {lang.label}
                </button>
              ))}
            </div>

            <button
              type="button"
              onClick={() => onOpenSaathi()}
              className="flex min-h-[48px] items-center justify-center gap-2.5 rounded-xl bg-blue-800 px-5 py-2.5 text-base font-bold text-white hover:bg-blue-900 transition-colors whitespace-nowrap shrink-0"
            >
              <Mic className="h-5 w-5 shrink-0" />
              <span>{t.dashboard.askSaathiBtn}</span>
            </button>
          </div>
        </div>
      </section>

      {/* Primary Focal Anchor: Check Payment Safety (Pay Guard) + Saathi Companion */}
      <section className="grid grid-cols-1 gap-5 lg:grid-cols-3 lg:items-stretch">
        <div className="lg:col-span-2 rounded-2xl border border-blue-200 bg-blue-900 text-white p-6 sm:p-7 shadow-sm flex flex-col justify-between">
          <div className="space-y-3">
            <div className="flex items-center gap-3">
              <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-white/15">
                <ShieldCheck className="h-7 w-7 text-emerald-300" />
              </div>
              <span className="text-sm font-semibold text-blue-100">
                {t.nav.payGuard} · UPI & Call Pressure Check
              </span>
            </div>
            <h2 className="font-display text-2xl sm:text-3xl font-extrabold leading-tight text-balance">
              {t.dashboard.payGuardTitle}
            </h2>
            <p className="text-base sm:text-lg text-blue-100 leading-relaxed max-w-2xl">
              {t.dashboard.payGuardDesc}
            </p>
          </div>

          <div className="mt-6 flex flex-wrap items-center gap-3">
            <button
              type="button"
              onClick={() => onNavigate('pay-guard')}
              className="flex min-h-[52px] items-center justify-center gap-2 rounded-xl bg-white px-6 py-3 text-base sm:text-lg font-extrabold text-blue-950 hover:bg-blue-50 transition-colors whitespace-nowrap"
            >
              <ShieldCheck className="h-5 w-5 text-emerald-700 shrink-0" />
              <span>{t.dashboard.payGuardCta}</span>
              <ChevronRight className="h-5 w-5 shrink-0" />
            </button>
          </div>
        </div>

        {/* Saathi Interactive Companion Card */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-xs flex flex-col justify-between hc-card">
          <div className="flex items-center gap-4">
            <div className="h-16 w-16 shrink-0 overflow-hidden rounded-2xl border border-slate-200 bg-slate-100 flex items-center justify-center">
              <img
                src={SAATHI_AVATAR_SRC}
                alt="Saathi friendly digital safety assistant"
                referrerPolicy="no-referrer"
                className="h-full w-full object-cover"
                onError={(e) => {
                  e.currentTarget.style.display = 'none';
                }}
              />
            </div>
            <div>
              <h2 className="font-display text-xl font-bold text-slate-950">
                {t.saathi.name}
              </h2>
              <p className="text-sm text-slate-600 hc-muted">{t.saathi.role}</p>
            </div>
          </div>

          <p className="mt-4 text-base text-slate-700 leading-relaxed hc-muted">
            {t.saathi.greeting}
          </p>

          <button
            type="button"
            onClick={() => onOpenSaathi()}
            className="mt-5 flex min-h-[48px] w-full items-center justify-center gap-2 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-base font-bold text-blue-900 hover:bg-blue-100 transition-colors"
          >
            <Mic className="h-5 w-5 shrink-0" />
            <span>{t.dashboard.askSaathiBtn}</span>
          </button>
        </div>
      </section>

      {/* Prominent Advanced UPI Payments Section (Guided Demo Mode) */}
      <section
        aria-label={t.payments.sectionTitle}
        className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-5 shadow-xs hc-card"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs font-extrabold uppercase tracking-wide text-blue-800">
              {t.payments.demoModeTag}
            </p>
            <h2 className="font-display text-2xl font-extrabold text-slate-950 mt-0.5">
              {t.payments.sectionTitle}
            </h2>
            <p className="text-sm sm:text-base text-slate-600 hc-muted">
              {t.payments.sectionSubtitle}
            </p>
          </div>
          <button
            type="button"
            onClick={() => onNavigate('bank-accounts')}
            className="min-h-[44px] rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm font-bold text-slate-900 hover:bg-slate-100 whitespace-nowrap"
          >
            {t.nav.bankAccounts}
          </button>
        </div>

        {/* Payment Summary Card (Never exposes full account numbers) */}
        <div className="rounded-2xl border border-blue-200 bg-blue-50/70 p-4 sm:p-5 space-y-4 hc-card">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div>
              <p className="text-xs font-bold uppercase tracking-wide text-blue-900">
                {t.payments.linkedStatusLabel}
              </p>
              {preferredAccount ? (
                <>
                  <p className="mt-1 text-base font-extrabold text-slate-950">
                    {preferredAccount.bankName}
                  </p>
                  <p className="font-mono-tabular text-sm font-semibold text-slate-700">
                    {preferredAccount.maskedAccountNumber} · {preferredAccount.status}
                  </p>
                </>
              ) : (
                <p className="mt-1 text-sm font-semibold text-slate-700">
                  No demo account linked
                </p>
              )}
            </div>

            <div>
              <p className="text-xs font-bold uppercase tracking-wide text-blue-900">
                {t.payments.preferredMethodLabel}
              </p>
              <p className="mt-1 text-base font-extrabold text-slate-950">
                {preferredAccount
                  ? `UPI (${preferredAccount.upiHandle})`
                  : 'PaySaathi Guided UPI'}
              </p>
              <p className="text-sm text-slate-700">
                Pay Guard runs before authorization
              </p>
            </div>

            <div>
              <p className="text-xs font-bold uppercase tracking-wide text-blue-900">
                {t.payments.recentTxLabel}
              </p>
              {latestTx ? (
                <>
                  <p className="mt-1 text-base font-extrabold text-slate-950 truncate">
                    {latestTx.recipientName} · ₹{latestTx.amount.toLocaleString('en-IN')}
                  </p>
                  <p className="text-sm font-semibold text-slate-700">
                    {latestTx.status} · {latestTx.verdict}
                  </p>
                </>
              ) : (
                <p className="mt-1 text-sm text-slate-700">No demo payments yet</p>
              )}
            </div>
          </div>

          {pendingTx && (
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-xl border border-amber-300 bg-amber-50 px-4 py-3 text-amber-950">
              <div className="flex items-start gap-2.5">
                <AlertTriangle className="h-5 w-5 text-amber-700 shrink-0 mt-0.5" />
                <div className="text-sm">
                  <p className="font-bold">{t.payments.pendingAlertTitle}</p>
                  <p>
                    {pendingTx.recipientName} · ₹{pendingTx.amount.toLocaleString('en-IN')} ({pendingTx.status})
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => onNavigate('payment-history')}
                className="min-h-[42px] rounded-xl bg-amber-700 px-4 py-2 text-sm font-bold text-white hover:bg-amber-800 whitespace-nowrap shrink-0"
              >
                {t.payments.checkStatusBtn}
              </button>
            </div>
          )}
        </div>

        {/* 7 Senior-Friendly Payment Action Buttons */}
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3">
          <PaymentActionTile
            icon={QrCode}
            color="bg-blue-800 text-white"
            label={t.nav.scanPay}
            onClick={() => onNavigate('scan-pay')}
          />
          <PaymentActionTile
            icon={Send}
            color="bg-emerald-700 text-white"
            label={t.nav.sendMoney}
            onClick={() =>
              onStartSendMoney({
                method: 'UPI ID',
                recipientName: '',
                upiId: '',
              })
            }
          />
          <PaymentActionTile
            icon={AtSign}
            color="bg-blue-100 text-blue-900"
            label={t.payments.enterUpiAction}
            onClick={() =>
              onStartSendMoney({
                method: 'UPI ID',
                recipientName: '',
                upiId: '',
              })
            }
          />
          <PaymentActionTile
            icon={Users}
            color="bg-emerald-100 text-emerald-900"
            label={t.payments.payContactAction}
            onClick={() => onNavigate('saved-recipients')}
          />
          <PaymentActionTile
            icon={Building2}
            color="bg-slate-200 text-slate-900"
            label={t.nav.bankAccounts}
            onClick={() => onNavigate('bank-accounts')}
          />
          <PaymentActionTile
            icon={History}
            color="bg-amber-100 text-amber-900"
            label={t.nav.paymentHistory}
            onClick={() => onNavigate('payment-history')}
          />
          <PaymentActionTile
            icon={Receipt}
            color="bg-slate-200 text-slate-900"
            label={t.payments.receiptsAction}
            onClick={() => {
              if (latestTx) {
                onOpenReceipt(latestTx);
              } else {
                onNavigate('payment-history');
              }
            }}
          />
        </div>
      </section>

      {/* Core Safety Modules Grid */}
      <section aria-label="Safety modules">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <DashboardModuleCard
            icon={MessageSquareWarning}
            iconBg="bg-amber-100 text-amber-800"
            title={t.dashboard.messageTitle}
            description={t.dashboard.messageDesc}
            onClick={() => onNavigate('message-explainer')}
          />
          <DashboardModuleCard
            icon={GraduationCap}
            iconBg="bg-emerald-100 text-emerald-800"
            title={t.dashboard.scamGymTitle}
            description={t.dashboard.scamGymDesc}
            onClick={() => onNavigate('scam-gym')}
          />
          <DashboardModuleCard
            icon={LifeBuoy}
            iconBg="bg-red-100 text-red-800"
            title={t.dashboard.safetyKitTitle}
            description={t.dashboard.safetyKitDesc}
            onClick={() => onNavigate('safety-kit')}
          />
          <DashboardModuleCard
            icon={Flag}
            iconBg="bg-blue-100 text-blue-800"
            title={t.dashboard.reportTitle}
            description={t.dashboard.reportDesc}
            onClick={() => onNavigate('fraud-report')}
          />
          <DashboardModuleCard
            icon={Activity}
            iconBg="bg-slate-200 text-slate-800"
            title={t.dashboard.activityTitle}
            description={t.dashboard.activityDesc}
            onClick={() => onNavigate('activity')}
          />
          <DashboardModuleCard
            icon={Settings}
            iconBg="bg-slate-200 text-slate-800"
            title={t.dashboard.settingsTitle}
            description={t.dashboard.settingsDesc}
            onClick={() => onNavigate('settings')}
          />
        </div>
      </section>

      {/* Emergency Help & Recent Activity Two-Column Split */}
      <section className="grid grid-cols-1 gap-5 lg:grid-cols-2 lg:items-stretch">
        {/* Emergency Help Card */}
        <div className="rounded-2xl border border-red-200 bg-red-50 p-6 flex flex-col justify-between hc-card">
          <div>
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-red-700 text-white">
                <ShieldAlert className="h-6 w-6" />
              </div>
              <h2 className="font-display text-xl font-bold text-red-950">
                {t.dashboard.emergencyTitle}
              </h2>
            </div>
            <p className="mt-3 text-base text-red-900 leading-relaxed">
              {t.dashboard.emergencyDesc}
            </p>
          </div>

          <div className="mt-5 flex flex-col sm:flex-row gap-3">
            <a
              href="tel:1930"
              className="flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl bg-red-700 px-4 py-3 text-base font-bold text-white hover:bg-red-800 transition-colors whitespace-nowrap"
            >
              <PhoneCall className="h-5 w-5 shrink-0" />
              <span>{t.dashboard.call1930}</span>
            </a>
            <a
              href="https://cybercrime.gov.in"
              target="_blank"
              rel="noopener noreferrer"
              className="flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl border border-red-300 bg-white px-4 py-3 text-base font-bold text-red-900 hover:bg-red-100 transition-colors whitespace-nowrap"
            >
              <ExternalLink className="h-5 w-5 shrink-0" />
              <span>{t.dashboard.visitPortal}</span>
            </a>
          </div>
          <button
            type="button"
            onClick={onOpenEmergency}
            className="mt-3 min-h-[44px] text-left text-sm font-bold text-red-900 underline underline-offset-4 hover:text-red-950"
          >
            {t.dashboard.emergencyMoreLink}
          </button>
        </div>

        {/* Recent Activity Preview */}
        <div className="rounded-2xl border border-slate-200 bg-white p-6 flex flex-col justify-between hc-card">
          <div>
            <div className="flex items-center justify-between gap-4 mb-4">
              <h2 className="font-display text-xl font-bold text-slate-950">
                {t.dashboard.recentHeading}
              </h2>
              <button
                type="button"
                onClick={() => onNavigate('activity')}
                className="min-h-[44px] px-2 text-sm font-bold text-blue-800 hover:underline whitespace-nowrap shrink-0"
              >
                {t.dashboard.viewAll}
              </button>
            </div>

            {recentActivities.length === 0 ? (
              <p className="py-6 text-base text-slate-600">
                {t.dashboard.emptyRecent}
              </p>
            ) : (
              <div className="divide-y divide-slate-100">
                {recentActivities.slice(0, 3).map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => onSelectActivity(item)}
                    className="flex w-full min-h-[60px] items-center justify-between gap-3 py-3 text-left hover:bg-slate-50 rounded-xl px-2 transition-colors"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 text-xs font-medium text-slate-600 hc-muted">
                        <span>{item.type}</span>
                        <span aria-hidden="true">·</span>
                        <span className="tabular-nums">
                          {new Date(item.timestamp).toLocaleDateString('en-IN', {
                            day: 'numeric',
                            month: 'short',
                          })}
                        </span>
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
                      <p className="mt-0.5 text-base font-bold text-slate-900 truncate">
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
          </div>
        </div>
      </section>

      {/* Safety Promise Strip */}
      <section className="rounded-2xl border border-blue-200 bg-blue-50 px-5 py-4 text-sm sm:text-base font-medium text-blue-950 hc-card">
        {t.dashboard.safetyRuleBanner}
      </section>
    </div>
  );
}

interface DashboardModuleCardProps {
  icon: React.ComponentType<{ className?: string }>;
  iconBg: string;
  title: string;
  description: string;
  onClick: () => void;
}

function DashboardModuleCard({
  icon: Icon,
  iconBg,
  title,
  description,
  onClick,
}: DashboardModuleCardProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="group flex min-h-[132px] w-full flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 text-left shadow-xs hover:border-blue-400 hover:shadow-sm transition-all hc-card"
    >
      <div className="flex items-start justify-between gap-3">
        <div
          className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl ${iconBg}`}
        >
          <Icon className="h-6 w-6" />
        </div>
        <ChevronRight className="h-5 w-5 text-slate-400 group-hover:text-blue-800 transition-colors" />
      </div>
      <div className="mt-4 space-y-1">
        <h3 className="font-display text-lg font-bold text-slate-950">{title}</h3>
        <p className="text-sm sm:text-base text-slate-600 leading-snug hc-muted">
          {description}
        </p>
      </div>
    </button>
  );
}

function PaymentActionTile({
  icon: Icon,
  color,
  label,
  onClick,
}: {
  icon: React.ComponentType<{ className?: string }>;
  color: string;
  label: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex min-h-[104px] flex-col items-center justify-center gap-2.5 rounded-2xl border border-slate-200 bg-slate-50 p-3 text-center hover:border-blue-400 hover:bg-blue-50/40 transition-colors hc-card"
    >
      <div
        className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${color}`}
      >
        <Icon className="h-5 w-5" />
      </div>
      <span className="text-xs sm:text-sm font-bold text-slate-950 leading-tight">
        {label}
      </span>
    </button>
  );
}

