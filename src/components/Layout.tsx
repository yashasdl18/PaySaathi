import { useState } from 'react';
import {
  Activity,
  Building2,
  Flag,
  GraduationCap,
  History,
  Home,
  LifeBuoy,
  Menu,
  MessageSquareWarning,
  PhoneCall,
  QrCode,
  Send,
  Settings,
  ShieldCheck,
  Users,
  X,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { LanguageCode, NavTab } from '../types/paysaathi';

interface LayoutProps {
  activeTab: NavTab;
  onNavigate: (tab: NavTab) => void;
  onOpenEmergency: () => void;
  language: LanguageCode;
  onChangeLanguage: (lang: LanguageCode) => void;
  t: TranslationBundle;
  children: React.ReactNode;
}

export function Layout({
  activeTab,
  onNavigate,
  onOpenEmergency,
  language,
  onChangeLanguage,
  t,
  children,
}: LayoutProps) {
  const [moreOpen, setMoreOpen] = useState(false);

  const primaryDesktopLinks: Array<{ id: NavTab; label: string }> = [
    { id: 'dashboard', label: t.nav.home },
    { id: 'pay-guard', label: t.nav.payGuard },
    { id: 'message-explainer', label: t.nav.messages },
    { id: 'scam-gym', label: t.nav.scamGym },
    { id: 'safety-kit', label: t.nav.safetyKit },
  ];

  const mobileTabs: Array<{
    id: NavTab | 'more';
    label: string;
    icon: React.ComponentType<{ className?: string }>;
  }> = [
    { id: 'dashboard', label: t.nav.home, icon: Home },
    { id: 'pay-guard', label: t.nav.payGuard, icon: ShieldCheck },
    { id: 'message-explainer', label: t.nav.messages, icon: MessageSquareWarning },
    { id: 'scam-gym', label: t.nav.scamGym, icon: GraduationCap },
    { id: 'more', label: t.nav.menu, icon: Menu },
  ];

  const secondaryItems: Array<{
    id: NavTab;
    label: string;
    icon: React.ComponentType<{ className?: string }>;
  }> = [
    { id: 'scan-pay', label: t.nav.scanPay, icon: QrCode },
    { id: 'send-money', label: t.nav.sendMoney, icon: Send },
    { id: 'saved-recipients', label: t.nav.savedRecipients, icon: Users },
    { id: 'bank-accounts', label: t.nav.bankAccounts, icon: Building2 },
    { id: 'payment-history', label: t.nav.paymentHistory, icon: History },
    { id: 'safety-kit', label: t.nav.safetyKit, icon: LifeBuoy },
    { id: 'fraud-report', label: t.nav.report, icon: Flag },
    { id: 'activity', label: t.nav.activity, icon: Activity },
    { id: 'settings', label: t.nav.settings, icon: Settings },
  ];

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex flex-col">
      {/* Desktop & Mobile Top Bar (follows 3-zone Top Bar Contract on desktop; compact 48px on mobile) */}
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-12 lg:h-16 max-w-6xl items-center justify-between gap-4 lg:gap-8 px-4 sm:px-6">
          {/* Zone 1: Single text element Brand wordmark */}
          <button
            type="button"
            onClick={() => onNavigate('dashboard')}
            className="font-display text-xl lg:text-2xl font-extrabold tracking-tight text-blue-900 whitespace-nowrap shrink-0 min-h-[44px] flex items-center"
          >
            PaySaathi
          </button>

          {/* Zone 2: 5 concise single-line desktop nav links */}
          <nav
            aria-label="Primary navigation"
            className="hidden lg:flex items-center gap-6 text-base font-medium text-slate-700"
          >
            {primaryDesktopLinks.map((link) => {
              const isActive = activeTab === link.id;
              return (
                <button
                  key={link.id}
                  type="button"
                  onClick={() => onNavigate(link.id)}
                  className={`min-h-[44px] px-1 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                    isActive
                      ? 'border-blue-800 text-blue-900 font-bold'
                      : 'border-transparent hover:text-slate-950 hover:border-slate-300'
                  }`}
                >
                  {link.label}
                </button>
              );
            })}
          </nav>

          {/* Zone 3: 1 primary action (Emergency 1930 Help) */}
          <div className="flex items-center shrink-0">
            <button
              type="button"
              onClick={onOpenEmergency}
              className="flex min-h-[40px] lg:min-h-[44px] items-center gap-2 rounded-xl bg-red-700 px-3.5 py-2 text-sm lg:text-base font-bold text-white hover:bg-red-800 transition-colors whitespace-nowrap shrink-0"
            >
              <PhoneCall className="h-4 w-4 shrink-0" />
              <span>{t.nav.emergency}</span>
            </button>
          </div>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="mx-auto w-full max-w-6xl flex-1 px-4 sm:px-6 py-5 sm:py-7 pb-24 lg:pb-10">
        {children}
      </main>

      {/* Subtle Desktop Footer */}
      <footer className="hidden lg:block border-t border-slate-200 bg-white py-5">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-6 px-6 text-sm text-slate-600">
          <p>{t.common.disclaimer}</p>
          <div className="flex flex-wrap items-center gap-4 shrink-0">
            <button
              type="button"
              onClick={() => onNavigate('scan-pay')}
              className="font-medium hover:text-slate-900 underline-offset-4 hover:underline whitespace-nowrap"
            >
              {t.nav.scanPay}
            </button>
            <button
              type="button"
              onClick={() => onNavigate('send-money')}
              className="font-medium hover:text-slate-900 underline-offset-4 hover:underline whitespace-nowrap"
            >
              {t.nav.sendMoney}
            </button>
            <button
              type="button"
              onClick={() => onNavigate('payment-history')}
              className="font-medium hover:text-slate-900 underline-offset-4 hover:underline whitespace-nowrap"
            >
              {t.nav.paymentHistory}
            </button>
            <button
              type="button"
              onClick={() => onNavigate('fraud-report')}
              className="font-medium hover:text-slate-900 underline-offset-4 hover:underline whitespace-nowrap"
            >
              {t.nav.report}
            </button>
            <button
              type="button"
              onClick={() => onNavigate('activity')}
              className="font-medium hover:text-slate-900 underline-offset-4 hover:underline whitespace-nowrap"
            >
              {t.nav.activity}
            </button>
            <button
              type="button"
              onClick={() => onNavigate('settings')}
              className="font-medium hover:text-slate-900 underline-offset-4 hover:underline whitespace-nowrap"
            >
              {t.nav.settings}
            </button>
          </div>
        </div>
      </footer>

      {/* Mobile Fixed Bottom Navigation Bar (< lg) — 60px high, keeps total sticky < 15% */}
      <nav
        aria-label="Mobile bottom navigation"
        className="fixed bottom-0 left-0 right-0 z-40 border-t border-slate-200 bg-white/95 backdrop-blur-md lg:hidden pb-safe"
      >
        <div className="grid h-[60px] grid-cols-5 items-center">
          {mobileTabs.map((tab) => {
            const Icon = tab.icon;
            const isActive =
              tab.id === 'more'
                ? moreOpen ||
                  [
                    'safety-kit',
                    'fraud-report',
                    'activity',
                    'settings',
                    'scan-pay',
                    'send-money',
                    'bank-accounts',
                    'payment-history',
                    'saved-recipients',
                  ].includes(activeTab)
                : activeTab === tab.id;

            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  if (tab.id === 'more') {
                    setMoreOpen((prev) => !prev);
                  } else {
                    setMoreOpen(false);
                    onNavigate(tab.id);
                  }
                }}
                className={`flex h-full flex-col items-center justify-center gap-0.5 px-1 transition-colors ${
                  isActive ? 'text-blue-800 font-bold' : 'text-slate-600 font-medium'
                }`}
              >
                <Icon className="h-5 w-5 shrink-0" />
                <span className="text-[11px] leading-tight truncate max-w-full">
                  {tab.label}
                </span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Mobile More Bottom Sheet */}
      {moreOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end bg-slate-950/50 backdrop-blur-xs lg:hidden"
          role="dialog"
          aria-modal="true"
          aria-label="More PaySaathi tools"
        >
          <div className="w-full rounded-t-3xl bg-white p-5 pb-8 shadow-2xl hc-card">
            <div className="mx-auto mb-4 h-1.5 w-12 rounded-full bg-slate-300" />
            <div className="flex items-center justify-between mb-4">
              <h2 className="font-display text-lg font-bold text-slate-900">
                {t.nav.toolsTitle}
              </h2>
              <button
                type="button"
                onClick={() => setMoreOpen(false)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-600 hover:bg-slate-100"
                aria-label="Close menu"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3">
              {secondaryItems.map((item) => {
                const Icon = item.icon;
                const active = activeTab === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      setMoreOpen(false);
                      onNavigate(item.id);
                    }}
                    className={`flex min-h-[56px] items-center gap-3 rounded-2xl border p-3.5 text-left transition-colors ${
                      active
                        ? 'border-blue-700 bg-blue-50 text-blue-950 font-bold'
                        : 'border-slate-200 bg-slate-50 text-slate-900 font-semibold'
                    }`}
                  >
                    <Icon className="h-5 w-5 shrink-0 text-blue-800" />
                    <span className="text-sm">{item.label}</span>
                  </button>
                );
              })}
            </div>

            <div className="mt-5 border-t border-slate-200 pt-4">
              <p className="text-sm font-semibold text-slate-700 mb-2">
                {t.dashboard.languageLabel}
              </p>
              <div className="grid grid-cols-3 gap-2">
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
                    className={`min-h-[44px] rounded-xl border text-sm font-semibold ${
                      language === lang.code
                        ? 'border-blue-800 bg-blue-800 text-white'
                        : 'border-slate-300 bg-white text-slate-800'
                    }`}
                  >
                    {lang.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
