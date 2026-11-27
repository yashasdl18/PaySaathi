import { useState } from 'react';
import {
  ArrowLeft,
  Award,
  CheckCircle2,
  ChevronRight,
  GraduationCap,
  Mic,
  Play,
  RotateCcw,
  ShieldAlert,
  Volume2,
  Wallet,
} from 'lucide-react';
import { SCAM_GYM_SCENARIOS } from '../data/demoData';
import { localizeScenario } from '../data/scamGymI18n';
import { TranslationBundle } from '../i18n/translations';
import { speakText } from '../services/voiceService';
import {
  ActivityRecord,
  LanguageCode,
  ScamGymChoice,
  ScamGymHistoryItem,
  ScamGymScenario,
  SpeechSpeed,
} from '../types/paysaathi';

interface ScamGymViewProps {
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  completedIds: string[];
  history: ScamGymHistoryItem[];
  onUpdateProgress: (
    completedIds: string[],
    historyItem?: ScamGymHistoryItem,
    activity?: ActivityRecord
  ) => void;
  onAskSaathiWithContext: (question: string, summary: string) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

const SCAM_GYM_HERO_SRC = '/src/assets/images/scam_gym_hero_1795740800432.jpg';
const STARTING_VIRTUAL_WALLET = 50000;

export function ScamGymView({
  language,
  speechSpeed,
  completedIds,
  history,
  onUpdateProgress,
  onAskSaathiWithContext,
  onBackToDashboard,
  t,
}: ScamGymViewProps) {
  const [mode, setMode] = useState<'dashboard' | 'quiz' | 'summary'>('dashboard');
  const [activeIndex, setActiveIndex] = useState(0);
  const [selectedChoice, setSelectedChoice] = useState<ScamGymChoice | null>(null);
  const [sessionScore, setSessionScore] = useState(0);
  const [virtualWallet, setVirtualWallet] = useState(STARTING_VIRTUAL_WALLET);
  const [sessionCompletedIds, setSessionCompletedIds] = useState<string[]>(completedIds);
  const [sessionAnswers, setSessionAnswers] = useState<
    Array<{ scenario: ScamGymScenario; choice: ScamGymChoice }>
  >([]);

  const localizedScenarios = SCAM_GYM_SCENARIOS.map((sc) =>
    localizeScenario(sc, language)
  );
  const currentScenario = localizedScenarios[activeIndex];

  const startScenario = (index: number) => {
    setActiveIndex(index);
    setSelectedChoice(null);
    setMode('quiz');
  };

  const startFullPractice = () => {
    setSessionScore(0);
    setVirtualWallet(STARTING_VIRTUAL_WALLET);
    setSessionAnswers([]);
    setActiveIndex(0);
    setSelectedChoice(null);
    setMode('quiz');
  };

  const handleSelectChoice = (choice: ScamGymChoice) => {
    if (selectedChoice) return;
    setSelectedChoice(choice);
    setSessionScore((prev) => prev + choice.points);
    setVirtualWallet((prev) => Math.max(0, prev + choice.virtualMoneyDelta));
    setSessionAnswers((prev) => [...prev, { scenario: currentScenario, choice }]);

    const nextCompleted = Array.from(new Set([...sessionCompletedIds, currentScenario.id]));
    setSessionCompletedIds(nextCompleted);
    onUpdateProgress(nextCompleted);
  };

  const handleNextScenario = () => {
    if (activeIndex < localizedScenarios.length - 1) {
      setActiveIndex((prev) => prev + 1);
      setSelectedChoice(null);
    } else {
      finishSession();
    }
  };

  const finishSession = () => {
    const historyItem: ScamGymHistoryItem = {
      id: `sg-hist-${Date.now()}`,
      completedAt: new Date().toISOString(),
      score: sessionScore,
      maxScore: Math.max(100, sessionAnswers.length * 100),
      scenariosCompleted: sessionAnswers.length,
      virtualBalanceSaved: virtualWallet,
    };

    const activity: ActivityRecord = {
      id: `act-${Date.now()}`,
      type: 'Scam Gym',
      title: `Practised ${sessionAnswers.length} Scam Gym Scenario(s)`,
      summary: `Scored ${sessionScore} pts · Fake practice wallet: ₹${virtualWallet.toLocaleString('en-IN')}`,
      timestamp: historyItem.completedAt,
      status: sessionScore >= sessionAnswers.length * 70 ? 'Great Vigilance' : 'Keep Practising',
      verdict: sessionScore >= sessionAnswers.length * 70 ? 'GREEN' : 'AMBER',
      details: {
        ScenariosPractised: sessionAnswers.length,
        Score: `${sessionScore} points`,
        PracticeWalletBalance: `₹${virtualWallet.toLocaleString('en-IN')} (Fake money only)`,
      },
    };

    onUpdateProgress(sessionCompletedIds, historyItem, activity);
    setMode('summary');
  };

  const handleRestartAll = () => {
    setSessionScore(0);
    setVirtualWallet(STARTING_VIRTUAL_WALLET);
    setSessionCompletedIds([]);
    setSessionAnswers([]);
    setSelectedChoice(null);
    onUpdateProgress([]);
    setMode('dashboard');
  };

  const progressPercent = Math.round(
    (sessionCompletedIds.length / localizedScenarios.length) * 100
  );

  return (
    <div className="space-y-6">
      <div>
        <button
          type="button"
          onClick={mode === 'dashboard' ? onBackToDashboard : () => setMode('dashboard')}
          className="mb-2 inline-flex min-h-[44px] items-center gap-1.5 text-sm font-bold text-blue-800 hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>{mode === 'dashboard' ? t.common.back : t.scamGym.allScenariosBtn}</span>
        </button>
        <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950">
          {t.scamGym.title}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">{t.scamGym.subtitle}</p>
      </div>

      {/* Fake-Money Sandbox Notice */}
      <div className="rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm sm:text-base font-bold text-blue-950">
        {t.scamGym.sandboxNotice}
      </div>

      {mode === 'dashboard' && (
        <>
          <section className="grid grid-cols-1 gap-5 lg:grid-cols-3 lg:items-stretch">
            <div className="lg:col-span-2 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs flex flex-col justify-between hc-card">
              <div className="relative h-48 sm:h-56 w-full bg-slate-100 overflow-hidden">
                <img
                  src={SCAM_GYM_HERO_SRC}
                  alt="Older adult smiling calmly while checking a smartphone safely"
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-cover"
                  onError={(e) => {
                    e.currentTarget.style.display = 'none';
                  }}
                />
                <div className="absolute inset-0 bg-gradient-to-t from-slate-950/80 via-slate-950/30 to-transparent flex items-end p-5">
                  <div className="text-white">
                    <p className="text-xs font-semibold text-emerald-300">
                      10 Interactive Scenarios · Zero Risk
                    </p>
                    <h2 className="font-display text-xl sm:text-2xl font-bold">
                      {t.scamGym.subtitle}
                    </h2>
                  </div>
                </div>
              </div>

              <div className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <p className="text-sm font-semibold text-slate-600">
                    {t.scamGym.progressLabel}
                  </p>
                  <p className="font-display text-xl font-bold text-slate-950 tabular-nums">
                    {sessionCompletedIds.length} / {localizedScenarios.length} ({progressPercent}%)
                  </p>
                </div>
                <div className="flex flex-wrap gap-3">
                  <button
                    type="button"
                    onClick={startFullPractice}
                    className="flex min-h-[48px] items-center gap-2 rounded-xl bg-blue-800 px-5 py-2.5 text-base font-bold text-white hover:bg-blue-900"
                  >
                    <Play className="h-5 w-5" />
                    <span>{t.scamGym.startFromOne}</span>
                  </button>
                  <button
                    type="button"
                    onClick={handleRestartAll}
                    className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base font-semibold text-slate-800 hover:bg-slate-50"
                  >
                    <RotateCcw className="h-4 w-4" />
                    <span>{t.scamGym.restartBtn}</span>
                  </button>
                </div>
              </div>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 flex flex-col justify-between gap-4 hc-card">
              <div className="space-y-4">
                <div className="flex items-center gap-3">
                  <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-100 text-emerald-800">
                    <Wallet className="h-6 w-6" />
                  </div>
                  <div>
                    <p className="text-sm text-slate-600">{t.scamGym.walletLabel} (Fake ₹)</p>
                    <p className="font-display text-2xl font-extrabold text-slate-950 tabular-nums">
                      ₹{virtualWallet.toLocaleString('en-IN')}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-3 border-t border-slate-100 pt-4">
                  <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-100 text-blue-800">
                    <Award className="h-6 w-6" />
                  </div>
                  <div>
                    <p className="text-sm text-slate-600">{t.scamGym.scoreLabel}</p>
                    <p className="font-display text-2xl font-extrabold text-slate-950 tabular-nums">
                      {sessionScore} pts
                    </p>
                  </div>
                </div>
              </div>

              {history.length > 0 && (
                <div className="border-t border-slate-200 pt-3">
                  <p className="text-sm font-bold text-slate-800 mb-1.5">
                    {t.scamGym.recentRunsTitle}
                  </p>
                  <div className="space-y-1 text-sm text-slate-600">
                    {history.slice(0, 3).map((h) => (
                      <div key={h.id} className="flex justify-between tabular-nums">
                        <span>
                          {new Date(h.completedAt).toLocaleDateString('en-IN', {
                            day: 'numeric',
                            month: 'short',
                          })}
                        </span>
                        <span className="font-semibold text-slate-900">
                          {h.score}/{h.maxScore} pts
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </section>

          {/* 10 Scenarios Selection Grid */}
          <section className="space-y-3">
            <h2 className="font-display text-xl font-bold text-slate-950">
              {t.scamGym.chooseScenarioTitle}
            </h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {localizedScenarios.map((scenario, idx) => {
                const isDone = sessionCompletedIds.includes(scenario.id);
                return (
                  <button
                    key={scenario.id}
                    type="button"
                    onClick={() => startScenario(idx)}
                    className="flex min-h-[136px] flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 text-left hover:border-blue-500 hover:shadow-sm transition-all hc-card"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <span className="text-xs font-bold text-slate-600">
                        {String(scenario.number).padStart(2, '0')} · {scenario.channel}
                      </span>
                      {isDone && (
                        <CheckCircle2
                          className="h-5 w-5 text-emerald-700 shrink-0"
                          aria-label="Completed"
                        />
                      )}
                    </div>
                    <div className="mt-2">
                      <h3 className="font-display text-lg font-bold text-slate-950">
                        {scenario.title}
                      </h3>
                      <p className="mt-1 text-sm text-slate-600 hc-muted">
                        {scenario.category} · ₹{scenario.amountAtRisk.toLocaleString('en-IN')}
                      </p>
                    </div>
                    <div className="mt-3 flex items-center gap-1 text-sm font-bold text-blue-800">
                      <span>{t.scamGym.practiseBtn}</span>
                      <ChevronRight className="h-4 w-4" />
                    </div>
                  </button>
                );
              })}
            </div>
          </section>
        </>
      )}

      {mode === 'quiz' && currentScenario && (
        <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-7 space-y-6 shadow-xs hc-card">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
            <div>
              <p className="text-sm font-semibold text-slate-600">
                {currentScenario.number} {t.scamGym.scenarioOf} {localizedScenarios.length} ·{' '}
                {currentScenario.channel}
              </p>
              <h2 className="font-display text-2xl font-extrabold text-slate-950">
                {currentScenario.title}
              </h2>
            </div>

            <div className="flex items-center gap-4 text-sm font-bold tabular-nums">
              <span className="text-emerald-800">
                {t.scamGym.walletLabel}: ₹{virtualWallet.toLocaleString('en-IN')}
              </span>
              <span className="text-blue-900">
                {t.scamGym.scoreLabel}: {sessionScore} pts
              </span>
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2 text-sm text-slate-600">
              <span>
                {t.scamGym.fromLabel}:{' '}
                <strong className="text-slate-900">{currentScenario.fakeSender}</strong>
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    onAskSaathiWithContext(
                      `Help me think safely about this scenario: ${currentScenario.title}`,
                      currentScenario.story
                    )
                  }
                  className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border border-blue-300 bg-blue-50 px-3 py-1.5 text-sm font-bold text-blue-900 hover:bg-blue-100"
                >
                  <Mic className="h-4 w-4" />
                  <span>{t.saathi.name}</span>
                </button>
                <button
                  type="button"
                  onClick={() =>
                    speakText(
                      `${currentScenario.story} ${currentScenario.promptQuestion}`,
                      language,
                      speechSpeed
                    )
                  }
                  className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-bold text-slate-900 hover:bg-slate-100"
                >
                  <Volume2 className="h-4 w-4 text-blue-800" />
                  <span>{t.scamGym.listenBtn}</span>
                </button>
              </div>
            </div>
            <p className="text-lg leading-relaxed text-slate-900 font-medium">
              {currentScenario.story}
            </p>
          </div>

          <div className="space-y-3">
            <h3 className="font-display text-lg font-bold text-slate-950">
              {currentScenario.promptQuestion}
            </h3>
            <div className="space-y-3">
              {currentScenario.choices.map((choice) => {
                const isSelected = selectedChoice?.id === choice.id;
                let btnStyle =
                  'border-slate-300 bg-white text-slate-900 hover:border-blue-500 hover:bg-blue-50';

                if (selectedChoice) {
                  if (choice.isSafe) {
                    btnStyle = 'border-emerald-600 bg-emerald-50 text-emerald-950 font-bold';
                  } else if (isSelected && !choice.isSafe) {
                    btnStyle = 'border-red-600 bg-red-50 text-red-950 font-bold';
                  } else {
                    btnStyle = 'border-slate-200 bg-slate-50 text-slate-500';
                  }
                }

                return (
                  <button
                    key={choice.id}
                    type="button"
                    disabled={Boolean(selectedChoice)}
                    onClick={() => handleSelectChoice(choice)}
                    className={`flex min-h-[56px] w-full items-center justify-between gap-3 rounded-xl border p-4 text-left text-base leading-snug transition-colors ${btnStyle}`}
                  >
                    <span>{choice.label}</span>
                    {selectedChoice && choice.isSafe && (
                      <CheckCircle2 className="h-5 w-5 text-emerald-700 shrink-0" />
                    )}
                    {selectedChoice && isSelected && !choice.isSafe && (
                      <ShieldAlert className="h-5 w-5 text-red-700 shrink-0" />
                    )}
                  </button>
                );
              })}
            </div>
          </div>

          {selectedChoice && (
            <div
              className={`rounded-2xl border p-5 space-y-3 ${
                selectedChoice.isSafe
                  ? 'border-emerald-300 bg-emerald-50 text-emerald-950'
                  : 'border-red-300 bg-red-50 text-red-950'
              }`}
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h4 className="font-display text-lg font-bold">
                  {selectedChoice.isSafe
                    ? t.scamGym.safeChoiceTitle
                    : `${t.scamGym.unsafeChoiceTitle} (-₹${Math.abs(
                        selectedChoice.virtualMoneyDelta
                      ).toLocaleString('en-IN')})`}
                </h4>
                <button
                  type="button"
                  onClick={() =>
                    speakText(
                      `${selectedChoice.feedback} ${currentScenario.correctActionSummary}`,
                      language,
                      speechSpeed
                    )
                  }
                  className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg bg-white px-3 py-1.5 text-sm font-bold text-slate-900 border border-slate-300"
                >
                  <Volume2 className="h-4 w-4" />
                  <span>{t.scamGym.listenBtn}</span>
                </button>
              </div>
              <p className="text-base leading-relaxed">{selectedChoice.feedback}</p>
              <p className="text-sm font-bold">
                {t.scamGym.goldenRuleLabel}: {currentScenario.correctActionSummary}
              </p>

              <div className="pt-2 flex flex-wrap gap-3">
                <button
                  type="button"
                  onClick={handleNextScenario}
                  className="flex min-h-[48px] items-center gap-2 rounded-xl bg-blue-800 px-5 py-2.5 text-base font-bold text-white hover:bg-blue-900"
                >
                  <span>
                    {activeIndex < localizedScenarios.length - 1
                      ? t.scamGym.nextScenario
                      : t.scamGym.viewFinalResult}
                  </span>
                  <ChevronRight className="h-5 w-5" />
                </button>
                <button
                  type="button"
                  onClick={finishSession}
                  className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base font-semibold text-slate-900 hover:bg-slate-100"
                >
                  <span>{t.scamGym.finishSave}</span>
                </button>
              </div>
            </div>
          )}
        </section>
      )}

      {mode === 'summary' && (
        <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8 space-y-6 hc-card">
          <div className="text-center space-y-3">
            <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-800">
              <GraduationCap className="h-9 w-9" />
            </div>
            <h2 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950">
              {t.scamGym.practiceComplete}
            </h2>
            <p className="text-base text-slate-700 max-w-xl mx-auto">
              {sessionAnswers.length} scenario(s) ·{' '}
              <strong className="tabular-nums">{sessionScore} pts</strong> · Fake wallet:{' '}
              <strong className="tabular-nums">
                ₹{virtualWallet.toLocaleString('en-IN')}
              </strong>
            </p>
          </div>

          {sessionAnswers.length > 0 && (
            <div className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-slate-50 px-4">
              {sessionAnswers.map((ans, idx) => (
                <div
                  key={`${ans.scenario.id}-${idx}`}
                  className="flex items-center justify-between gap-3 py-3 text-sm sm:text-base"
                >
                  <span className="font-semibold text-slate-900">
                    {ans.scenario.number}. {ans.scenario.title}
                  </span>
                  <span
                    className={`font-bold ${
                      ans.choice.isSafe ? 'text-emerald-700' : 'text-red-700'
                    }`}
                  >
                    {ans.choice.isSafe ? 'Safe (+100)' : 'Unsafe (0)'}
                  </span>
                </div>
              ))}
            </div>
          )}

          <div className="flex flex-wrap justify-center gap-3">
            <button
              type="button"
              onClick={startFullPractice}
              className="flex min-h-[48px] items-center gap-2 rounded-xl bg-blue-800 px-6 py-3 text-base font-bold text-white hover:bg-blue-900"
            >
              <RotateCcw className="h-5 w-5" />
              <span>{t.scamGym.restartBtn}</span>
            </button>
            <button
              type="button"
              onClick={() => setMode('dashboard')}
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-6 py-3 text-base font-bold text-slate-900 hover:bg-slate-50"
            >
              <span>{t.scamGym.allScenariosBtn}</span>
            </button>
          </div>
        </section>
      )}
    </div>
  );
}
