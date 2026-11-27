import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  EyeOff,
  FileImage,
  Mic,
  SearchCheck,
  Trash2,
  Volume2,
  X,
} from 'lucide-react';
import { MESSAGE_EXPLAINER_SAMPLES } from '../data/demoData';
import { TranslationBundle } from '../i18n/translations';
import { analyzeMessageRuleBased } from '../services/fraudEngine';
import { speakText } from '../services/voiceService';
import {
  ActivityRecord,
  LanguageCode,
  MessageAnalysisResult,
  SpeechSpeed,
} from '../types/paysaathi';
import { RiskVerdictBanner } from './ui/RiskVerdictBanner';

interface MessageExplainerViewProps {
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  onSaveActivity: (activity: ActivityRecord) => void;
  onAskSaathiWithContext: (question: string, summary: string) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

type ExtendedMessageResult = MessageAnalysisResult & { notice?: string };

export function MessageExplainerView({
  language,
  speechSpeed,
  onSaveActivity,
  onAskSaathiWithContext,
  onBackToDashboard,
  t,
}: MessageExplainerViewProps) {
  const [messageText, setMessageText] = useState('');
  const [uploadedFileName, setUploadedFileName] = useState<string | null>(null);
  const [uploadedPreviewUrl, setUploadedPreviewUrl] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState<ExtendedMessageResult | null>(null);
  const [savedNotice, setSavedNotice] = useState(false);

  useEffect(() => {
    return () => {
      if (uploadedPreviewUrl) {
        URL.revokeObjectURL(uploadedPreviewUrl);
      }
    };
  }, [uploadedPreviewUrl]);

  const handleAnalyze = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    setError('');
    setSavedNotice(false);

    if (!messageText.trim()) {
      setError('Please paste a message, select a sample, or upload a demo screenshot first.');
      return;
    }

    setLoading(true);
    try {
      const response = await fetch('/api/messages/analyze', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          message: messageText,
          language,
        }),
      });
      if (!response.ok) {
        throw new Error('Analysis request failed');
      }
      const data = (await response.json()) as ExtendedMessageResult;
      setResult(data);
    } catch {
      const fallback = analyzeMessageRuleBased(messageText, language);
      setResult({
        ...fallback,
        notice: 'Offline rule-based analysis applied.',
      });
    } finally {
      setLoading(false);
    }
  };

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (uploadedPreviewUrl) {
      URL.revokeObjectURL(uploadedPreviewUrl);
    }
    const previewUrl = URL.createObjectURL(file);
    setUploadedFileName(file.name);
    setUploadedPreviewUrl(previewUrl);
    setMessageText(MESSAGE_EXPLAINER_SAMPLES[4].text);
    setResult(null);
    setSavedNotice(false);
  };

  const clearScreenshot = () => {
    if (uploadedPreviewUrl) {
      URL.revokeObjectURL(uploadedPreviewUrl);
    }
    setUploadedFileName(null);
    setUploadedPreviewUrl(null);
  };

  const handleSave = () => {
    if (!result) return;
    onSaveActivity({
      id: `act-${Date.now()}`,
      type: 'Message Analysis',
      title: `Checked Message (${result.classification})`,
      summary: `${result.riskLevel} — ${result.simpleExplanation}`,
      timestamp: result.analyzedAt,
      status: result.riskLevel === 'RED' ? 'Warning Shown' : 'Reviewed',
      verdict: result.riskLevel,
      details: {
        Classification: result.classification,
        RiskLevel: `${result.riskLevel} (${result.riskScore}/100)`,
        MaskedText: result.maskedPreview.maskedText,
        Signals: result.reasons,
      },
    });
    setSavedNotice(true);
  };

  const renderHighlightedMessage = (text: string, phrases: string[]) => {
    if (!phrases.length) return <span>{text}</span>;
    const escaped = phrases
      .filter((p) => p.trim().length > 1)
      .map((p) => p.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'));
    if (!escaped.length) return <span>{text}</span>;

    const regex = new RegExp(`(${escaped.join('|')})`, 'gi');
    const parts = text.split(regex);
    return parts.map((part, idx) => {
      const isMatch = phrases.some((p) => p.toLowerCase() === part.toLowerCase());
      return isMatch ? (
        <mark
          key={idx}
          className="rounded bg-amber-200 px-1 py-0.5 font-bold text-slate-950 underline decoration-red-600 decoration-2"
        >
          {part}
        </mark>
      ) : (
        <span key={idx}>{part}</span>
      );
    });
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
          {t.messageExplainer.title}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">
          {t.messageExplainer.subtitle}
        </p>
      </div>

      {/* 8 Sample Preset Messages */}
      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 hc-card">
        <p className="text-sm font-bold text-slate-800 mb-3">
          {t.messageExplainer.samplesLabel}
        </p>
        <div className="flex flex-wrap gap-2">
          {MESSAGE_EXPLAINER_SAMPLES.map((sample) => (
            <button
              key={sample.id}
              type="button"
              onClick={() => {
                setMessageText(sample.text);
                setResult(null);
                setError('');
                setSavedNotice(false);
              }}
              className="min-h-[44px] rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm font-semibold text-slate-900 hover:bg-blue-50 hover:border-blue-400 transition-colors"
            >
              {sample.title}
            </button>
          ))}
        </div>
      </section>

      {/* Input Form */}
      <form
        onSubmit={handleAnalyze}
        className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 shadow-xs hc-card"
      >
        {error && (
          <div
            role="alert"
            className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-base font-semibold text-red-900"
          >
            {error}
          </div>
        )}

        <div>
          <label
            htmlFor="msg-input"
            className="block text-base font-bold text-slate-900 mb-2"
          >
            {t.messageExplainer.pasteLabel}
          </label>
          <textarea
            id="msg-input"
            rows={4}
            value={messageText}
            onChange={(e) => setMessageText(e.target.value)}
            placeholder={t.messageExplainer.placeholder}
            className="w-full rounded-xl border border-slate-300 bg-white p-4 text-base text-slate-950 leading-relaxed"
          />
        </div>

        {/* Demo Screenshot Upload with real local preview */}
        <div className="rounded-xl border border-blue-200 bg-blue-50 p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <label className="inline-flex min-h-[44px] cursor-pointer items-center gap-2 rounded-xl border border-blue-300 bg-white px-4 py-2 text-sm font-bold text-blue-900 hover:bg-blue-100">
              <FileImage className="h-5 w-5" />
              <span>{t.messageExplainer.uploadScreenshot}</span>
              <input
                type="file"
                accept="image/*"
                onChange={handleFileUpload}
                className="sr-only"
              />
            </label>
            {uploadedFileName && (
              <button
                type="button"
                onClick={clearScreenshot}
                className="inline-flex min-h-[40px] items-center gap-1 rounded-lg border border-blue-300 bg-white px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-slate-100"
              >
                <X className="h-4 w-4" />
                <span>{t.messageExplainer.removeScreenshot}</span>
              </button>
            )}
          </div>

          {uploadedPreviewUrl && uploadedFileName && (
            <div className="flex flex-col sm:flex-row items-start sm:items-center gap-4 rounded-xl border border-blue-200 bg-white p-3">
              <img
                src={uploadedPreviewUrl}
                alt={t.messageExplainer.screenshotPreviewLabel}
                className="h-24 w-24 rounded-lg object-cover border border-slate-200 shrink-0"
              />
              <div className="space-y-1 text-sm">
                <p className="font-bold text-slate-900">
                  {t.messageExplainer.screenshotPreviewLabel}
                </p>
                <p className="text-slate-600">{uploadedFileName}</p>
                <p className="text-xs font-semibold text-blue-900">
                  Demo OCR loaded sample text above—you can edit it before clicking Explain.
                </p>
              </div>
            </div>
          )}

          <p className="text-sm text-blue-900 leading-relaxed">
            {t.messageExplainer.demoOcrNotice}
          </p>
        </div>

        <div className="flex flex-col sm:flex-row gap-3">
          <button
            type="submit"
            disabled={loading}
            className="flex min-h-[52px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-6 py-3 text-lg font-bold text-white hover:bg-blue-900 disabled:opacity-60"
          >
            <SearchCheck className="h-5 w-5" />
            <span>{loading ? t.common.loading : t.messageExplainer.analyzeBtn}</span>
          </button>
          <button
            type="button"
            onClick={() => {
              setMessageText('');
              clearScreenshot();
              setResult(null);
              setError('');
            }}
            className="flex min-h-[52px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-semibold text-slate-800 hover:bg-slate-50"
          >
            <Trash2 className="h-5 w-5" />
            <span>{t.messageExplainer.clearBtn}</span>
          </button>
        </div>
      </form>

      {/* Analysis Result */}
      {result && (
        <div className="space-y-5">
          <RiskVerdictBanner
            verdict={result.riskLevel}
            headline={`${t.messageExplainer.classificationLabel}: ${result.classification}`}
            explanation={result.simpleExplanation}
            riskScore={result.riskScore}
            scoreLabel={t.payGuard.riskScoreLabel}
          />

          {result.notice && (
            <p className="text-sm text-slate-600 px-1">{result.notice}</p>
          )}

          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              onClick={() =>
                speakText(
                  `${result.classification}. ${result.simpleExplanation} ${result.recommendedAction}`,
                  language,
                  speechSpeed
                )
              }
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-base font-bold text-slate-900 hover:bg-slate-50"
            >
              <Volume2 className="h-5 w-5 text-blue-800" />
              <span>{t.payGuard.readAloud}</span>
            </button>

            <button
              type="button"
              onClick={() =>
                onAskSaathiWithContext(
                  'Explain this message in simple words and tell me what to do.',
                  `Message classification: ${result.classification}, Risk: ${result.riskLevel}. ${result.simpleExplanation}`
                )
              }
              className="flex min-h-[48px] items-center gap-2 rounded-xl bg-blue-800 px-5 py-2.5 text-base font-bold text-white hover:bg-blue-900"
            >
              <Mic className="h-5 w-5" />
              <span>{t.payGuard.askSaathiResult}</span>
            </button>

            <button
              type="button"
              onClick={handleSave}
              disabled={savedNotice}
              className="flex min-h-[48px] items-center gap-2 rounded-xl border border-emerald-700 bg-emerald-50 px-5 py-2.5 text-base font-bold text-emerald-900 hover:bg-emerald-100 disabled:opacity-70"
            >
              <CheckCircle2 className="h-5 w-5" />
              <span>{savedNotice ? t.common.saved : t.messageExplainer.saveActivity}</span>
            </button>
          </div>

          <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
              <h2 className="font-display text-lg font-bold text-slate-950">
                {t.messageExplainer.highlightedPhrasesLabel}
              </h2>
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-base leading-relaxed text-slate-900">
                {renderHighlightedMessage(
                  result.maskedPreview.maskedText,
                  result.highlightedPhrases
                )}
              </div>

              <div>
                <h3 className="font-display text-base font-bold text-slate-950 mb-2">
                  {t.messageExplainer.reasonsLabel}
                </h3>
                <ul className="list-disc pl-5 space-y-1.5 text-base text-slate-800">
                  {result.reasons.map((r, i) => (
                    <li key={i}>{r}</li>
                  ))}
                </ul>
              </div>
            </div>

            <div className="space-y-5">
              <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 hc-card">
                <h2 className="font-display text-lg font-bold text-slate-950 mb-2">
                  {t.messageExplainer.recommendedActionLabel}
                </h2>
                <p className="text-base font-medium leading-relaxed text-slate-800">
                  {result.recommendedAction}
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-2 hc-card">
                <div className="flex items-center gap-2 text-slate-900">
                  <EyeOff className="h-5 w-5 text-blue-800" />
                  <h2 className="font-display text-lg font-bold">
                    {t.messageExplainer.maskedPrivacyLabel}
                  </h2>
                </div>
                <p className="text-sm text-slate-600 hc-muted">
                  {t.messageExplainer.rawNeverStoredNote} {t.messageExplainer.maskedCountNote}:{' '}
                  <strong className="text-slate-900 tabular-nums">
                    {result.maskedPreview.maskedCount}
                  </strong>{' '}
                  {result.maskedPreview.categories.length > 0 &&
                    `(${result.maskedPreview.categories.join(', ')})`}
                </p>
                <p className="text-xs text-slate-500">
                  {t.messageExplainer.engineLabel}:{' '}
                  {result.aiEnhanced
                    ? 'Rule-Based + Gemini AI Explanation'
                    : 'Rule-Based Analyzer (Demo Mode)'}
                </p>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
