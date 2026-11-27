import { useEffect, useRef, useState } from 'react';
import {
  Mic,
  MicOff,
  RotateCcw,
  Send,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import {
  isSpeechRecognitionSupported,
  speakText,
  startVoiceRecognition,
  stopSpeaking,
} from '../services/voiceService';
import {
  LanguageCode,
  NavTab,
  SaathiMessage,
  SpeechSpeed,
} from '../types/paysaathi';

interface SaathiAssistantProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  activeTab: NavTab;
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  voiceEnabled: boolean;
  simpleMode: boolean;
  onToggleSimpleMode: (val: boolean) => void;
  initialPrompt?: string;
  screenContextSummary?: string;
  onClearInitialPrompt: () => void;
  t: TranslationBundle;
}

const SAATHI_AVATAR_SRC = '/src/assets/images/saathi_assistant_avatar_1795740799569.jpg';

export function SaathiAssistant({
  open,
  onOpenChange,
  activeTab,
  language,
  speechSpeed,
  voiceEnabled,
  simpleMode,
  onToggleSimpleMode,
  initialPrompt,
  screenContextSummary,
  onClearInitialPrompt,
  t,
}: SaathiAssistantProps) {
  const [messages, setMessages] = useState<SaathiMessage[]>([
    {
      id: 'saathi-welcome',
      sender: 'saathi',
      text: t.saathi.greeting,
      timestamp: new Date().toISOString(),
    },
  ]);
  const [inputText, setInputText] = useState('');
  const [loading, setLoading] = useState(false);
  const [listening, setListening] = useState(false);
  const [voiceNotice, setVoiceNotice] = useState('');
  const [lastSpokenText, setLastSpokenText] = useState(t.saathi.greeting);
  const stopRecRef = useRef<(() => void) | null>(null);
  const scrollEndRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    setMessages((prev) => {
      if (prev.length === 1 && prev[0].id === 'saathi-welcome') {
        return [{ ...prev[0], text: t.saathi.greeting }];
      }
      return prev;
    });
  }, [t.saathi.greeting]);

  useEffect(() => {
    if (open && initialPrompt) {
      handleSend(initialPrompt);
      onClearInitialPrompt();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, initialPrompt]);

  useEffect(() => {
    scrollEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, open]);

  const handleSend = async (customText?: string) => {
    const query = (customText ?? inputText).trim();
    if (!query || loading) return;

    if (!customText) setInputText('');
    setVoiceNotice('');

    const userMsg: SaathiMessage = {
      id: `u-${Date.now()}`,
      sender: 'user',
      text: query,
      timestamp: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, userMsg]);
    setLoading(true);

    try {
      const response = await fetch('/api/saathi/ask', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          question: query,
          language,
          screen: activeTab,
          screenSummary: screenContextSummary || '',
          simpleMode,
        }),
      });
      const data = (await response.json()) as {
        reply?: string;
        modeNote?: string;
      };
      const replyText =
        data.reply ||
        'Please stop and verify with your bank or family using a trusted number. Never share OTP or PIN.';

      const saathiMsg: SaathiMessage = {
        id: `s-${Date.now()}`,
        sender: 'saathi',
        text: replyText,
        timestamp: new Date().toISOString(),
        modeNote: data.modeNote,
      };
      setMessages((prev) => [...prev, saathiMsg]);
      setLastSpokenText(replyText);

      if (voiceEnabled) {
        speakText(replyText, language, speechSpeed);
      }
    } catch {
      const fallbackText =
        'I am here to help. Please pause, never share your OTP or UPI PIN, and call 1930 if you suspect fraud.';
      setMessages((prev) => [
        ...prev,
        {
          id: `s-${Date.now()}`,
          sender: 'saathi',
          text: fallbackText,
          timestamp: new Date().toISOString(),
          modeNote: 'Offline safety guidance mode',
        },
      ]);
      setLastSpokenText(fallbackText);
      if (voiceEnabled) {
        speakText(fallbackText, language, speechSpeed);
      }
    } finally {
      setLoading(false);
    }
  };

  const toggleVoiceInput = () => {
    if (listening) {
      stopRecRef.current?.();
      setListening(false);
      return;
    }

    setVoiceNotice('');
    if (!isSpeechRecognitionSupported()) {
      setVoiceNotice(
        'Browser speech recognition is unavailable on this browser. Native Android SpeechRecognizer integrates here; meanwhile, type or tap a quick prompt below.'
      );
      return;
    }

    setListening(true);
    stopRecRef.current = startVoiceRecognition(
      language,
      (transcript) => {
        setListening(false);
        handleSend(transcript);
      },
      (errReason) => {
        setListening(false);
        setVoiceNotice(errReason);
      },
      () => setListening(false)
    );
  };

  const quickPrompts =
    t.saathi.quickPrompts[activeTab] || t.saathi.quickPrompts.dashboard;

  return (
    <>
      {!open && (
        <button
          type="button"
          onClick={() => onOpenChange(true)}
          aria-label={t.dashboard.askSaathiBtn}
          className="fixed bottom-20 right-4 lg:bottom-6 lg:right-6 z-40 flex min-h-[56px] items-center gap-2.5 rounded-full bg-blue-800 px-5 py-3 text-base font-bold text-white shadow-lg hover:bg-blue-900 transition-transform active:scale-95"
        >
          <Mic className="h-6 w-6 shrink-0" />
          <span>{t.saathi.name}</span>
        </button>
      )}

      {open && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-end bg-slate-950/50 backdrop-blur-xs"
          role="dialog"
          aria-modal="true"
          aria-label="Saathi Voice and Chat Assistant"
        >
          <div className="flex h-[88vh] sm:h-[640px] w-full sm:max-w-md sm:mr-6 flex-col rounded-t-3xl sm:rounded-2xl border border-slate-200 bg-white shadow-2xl hc-card overflow-hidden">
            <div className="flex items-center justify-between gap-3 border-b border-slate-200 bg-blue-900 px-5 py-4 text-white">
              <div className="flex items-center gap-3 min-w-0">
                <div className="h-11 w-11 shrink-0 overflow-hidden rounded-xl bg-white/15 border border-white/25">
                  <img
                    src={SAATHI_AVATAR_SRC}
                    alt="Saathi"
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover"
                    onError={(e) => {
                      e.currentTarget.style.display = 'none';
                    }}
                  />
                </div>
                <div className="min-w-0">
                  <h2 className="font-display text-lg font-bold truncate">
                    {t.saathi.name}
                  </h2>
                  <p className="text-xs text-blue-100 truncate">
                    {t.saathi.subtitleRule}
                  </p>
                </div>
              </div>

              <button
                type="button"
                onClick={() => {
                  stopSpeaking();
                  onOpenChange(false);
                }}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-white hover:bg-white/15"
                aria-label="Close Saathi"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 bg-slate-50 px-4 py-2.5">
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => speakText(lastSpokenText, language, speechSpeed)}
                  className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-slate-100"
                >
                  <RotateCcw className="h-3.5 w-3.5 text-blue-800" />
                  <span>{t.saathi.repeatBtn}</span>
                </button>
                <button
                  type="button"
                  onClick={stopSpeaking}
                  className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-slate-100"
                >
                  <VolumeX className="h-3.5 w-3.5 text-slate-600" />
                  <span>{t.saathi.stopSpeaking}</span>
                </button>
              </div>

              <button
                type="button"
                onClick={() => onToggleSimpleMode(!simpleMode)}
                aria-pressed={simpleMode}
                className={`min-h-[40px] rounded-lg px-3 py-1.5 text-xs font-bold border ${
                  simpleMode
                    ? 'border-blue-800 bg-blue-800 text-white'
                    : 'border-slate-300 bg-white text-slate-800'
                }`}
              >
                {t.saathi.simpleToggle}
              </button>
            </div>

            <div className="flex-1 overflow-y-auto p-4 space-y-3 bg-white">
              {messages.map((msg) => (
                <div
                  key={msg.id}
                  className={`flex flex-col ${
                    msg.sender === 'user' ? 'items-end' : 'items-start'
                  }`}
                >
                  <div
                    className={`max-w-[88%] rounded-2xl px-4 py-3 text-base leading-relaxed ${
                      msg.sender === 'user'
                        ? 'bg-blue-800 text-white'
                        : 'border border-slate-200 bg-slate-50 text-slate-950'
                    }`}
                  >
                    <p>{msg.text}</p>
                    {msg.sender === 'saathi' && (
                      <div className="mt-2 flex items-center justify-between gap-2 border-t border-slate-200/70 pt-2">
                        <button
                          type="button"
                          onClick={() => speakText(msg.text, language, speechSpeed)}
                          className="inline-flex min-h-[36px] items-center gap-1 text-xs font-bold text-blue-800 hover:underline"
                        >
                          <Volume2 className="h-4 w-4" />
                          <span>{t.saathi.listenBtn}</span>
                        </button>
                        {msg.modeNote && (
                          <span className="text-[11px] text-slate-500 truncate">
                            {msg.modeNote}
                          </span>
                        )}
                      </div>
                    )}
                  </div>
                </div>
              ))}

              {loading && (
                <div className="text-sm font-medium text-slate-600 px-2">
                  {t.saathi.thinking}
                </div>
              )}
              <div ref={scrollEndRef} />
            </div>

            <div className="border-t border-slate-200 bg-slate-50 px-4 py-2.5">
              <p className="text-xs font-semibold text-slate-600 mb-2">
                {t.saathi.speakHint}
              </p>
              <div className="flex gap-2 overflow-x-auto pb-1">
                {quickPrompts.map((prompt) => (
                  <button
                    key={prompt}
                    type="button"
                    onClick={() => handleSend(prompt)}
                    className="min-h-[40px] shrink-0 rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-blue-50 whitespace-nowrap"
                  >
                    {prompt}
                  </button>
                ))}
              </div>
              {voiceNotice && (
                <p className="mt-2 text-xs font-medium text-amber-800">{voiceNotice}</p>
              )}
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleSend();
              }}
              className="flex items-center gap-2 border-t border-slate-200 bg-white p-3"
            >
              <button
                type="button"
                onClick={toggleVoiceInput}
                aria-label={listening ? 'Stop listening' : 'Speak to Saathi'}
                className={`flex min-h-[48px] min-w-[48px] shrink-0 items-center justify-center rounded-xl border transition-colors ${
                  listening
                    ? 'border-red-600 bg-red-600 text-white'
                    : 'border-slate-300 bg-slate-50 text-slate-800 hover:bg-slate-100'
                }`}
              >
                {listening ? <MicOff className="h-5 w-5" /> : <Mic className="h-5 w-5" />}
              </button>

              <input
                type="text"
                value={inputText}
                onChange={(e) => setInputText(e.target.value)}
                placeholder={t.saathi.inputPlaceholder}
                className="min-h-[48px] flex-1 rounded-xl border border-slate-300 px-3.5 py-2 text-base text-slate-950"
              />

              <button
                type="submit"
                disabled={loading || !inputText.trim()}
                className="flex min-h-[48px] items-center justify-center gap-1.5 rounded-xl bg-blue-800 px-4 py-2 text-base font-bold text-white hover:bg-blue-900 disabled:opacity-50 shrink-0"
              >
                <Send className="h-4 w-4" />
                <span>{t.saathi.send}</span>
              </button>
            </form>
          </div>
        </div>
      )}
    </>
  );
}
