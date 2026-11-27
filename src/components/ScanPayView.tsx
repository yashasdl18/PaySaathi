import { useEffect, useRef, useState } from 'react';
import jsQR from 'jsqr';
import QRCode from 'qrcode';
import {
  AlertTriangle,
  ArrowLeft,
  Camera,
  CheckCircle2,
  Flashlight,
  ImageUp,
  Keyboard,
  Mic,
  QrCode,
  RotateCcw,
  ShieldAlert,
  ShieldCheck,
  XCircle,
} from 'lucide-react';
import { DEMO_QR_SAMPLES } from '../data/paymentDemoData';
import { TranslationBundle } from '../i18n/translations';
import { parseUpiQrPayload } from '../services/upiQrParser';
import { speakText } from '../services/voiceService';
import {
  LanguageCode,
  ParsedUpiQr,
  ReputationRecord,
  SendMoneyDraft,
  SpeechSpeed,
} from '../types/paysaathi';

interface ScanPayViewProps {
  language: LanguageCode;
  speechSpeed: SpeechSpeed;
  reputationDb: ReputationRecord[];
  onProceedToSendMoney: (draft: SendMoneyDraft) => void;
  onAskSaathiWithContext: (question: string, summary: string) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

export function ScanPayView({
  language,
  speechSpeed,
  reputationDb,
  onProceedToSendMoney,
  onAskSaathiWithContext,
  onBackToDashboard,
  t,
}: ScanPayViewProps) {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const rafRef = useRef<number | null>(null);

  const [cameraActive, setCameraActive] = useState(false);
  const [cameraError, setCameraError] = useState('');
  const [torchOn, setTorchOn] = useState(false);
  const [torchMessage, setTorchMessage] = useState('');

  const [manualInput, setManualInput] = useState('');
  const [parsedQr, setParsedQr] = useState<ParsedUpiQr | null>(null);
  const [sampleQrImages, setSampleQrImages] = useState<Record<string, string>>({});

  // Generate scannable QR data URLs for the sample gallery
  useEffect(() => {
    let cancelled = false;
    Promise.all(
      DEMO_QR_SAMPLES.map(async (sample) => {
        try {
          const dataUrl = await QRCode.toDataURL(sample.payload, {
            width: 160,
            margin: 2,
          });
          return [sample.id, dataUrl] as const;
        } catch {
          return [sample.id, ''] as const;
        }
      })
    ).then((entries) => {
      if (!cancelled) {
        setSampleQrImages(Object.fromEntries(entries));
      }
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const stopCamera = () => {
    if (rafRef.current !== null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
    setCameraActive(false);
    setTorchOn(false);
    setTorchMessage('');
  };

  useEffect(() => {
    return () => {
      stopCamera();
    };
  }, []);

  const handleDecodedPayload = (raw: string) => {
    stopCamera();
    const parsed = parseUpiQrPayload(raw);
    setParsedQr(parsed);
    if (!parsed.isValidUpi || parsed.suspiciousIndicators.length > 0) {
      speakText(
        `Warning. Check this QR code carefully. ${parsed.validationIssues[0] || parsed.suspiciousIndicators[0] || ''}`,
        language,
        speechSpeed
      );
    } else {
      speakText(
        `QR decoded for ${parsed.payeeName}. Please review details and run PaySaathi safety check before paying.`,
        language,
        speechSpeed
      );
    }
  };

  const scanFrame = () => {
    const video = videoRef.current;
    const canvas = canvasRef.current;
    if (!video || !canvas || !streamRef.current) return;

    if (video.readyState === video.HAVE_ENOUGH_DATA) {
      canvas.height = video.videoHeight || 360;
      canvas.width = video.videoWidth || 360;
      const ctx = canvas.getContext('2d');
      if (ctx) {
        ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
        const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
        const code = jsQR(imageData.data, imageData.width, imageData.height, {
          inversionAttempts: 'dontInvert',
        });
        if (code && code.data) {
          handleDecodedPayload(code.data);
          return;
        }
      }
    }
    rafRef.current = requestAnimationFrame(scanFrame);
  };

  const startCamera = async () => {
    setCameraError('');
    setTorchMessage('');
    setParsedQr(null);

    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      setCameraError(
        'Live camera preview is not supported in this browser. Please upload a QR image, tap a sample QR code, or use manual entry below.'
      );
      return;
    }

    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: 'environment' },
        audio: false,
      });
      streamRef.current = stream;
      setCameraActive(true);

      setTimeout(() => {
        if (videoRef.current && streamRef.current) {
          videoRef.current.srcObject = streamRef.current;
          videoRef.current
            .play()
            .then(() => {
              rafRef.current = requestAnimationFrame(scanFrame);
            })
            .catch(() => {
              setCameraError('Could not start camera video preview.');
            });
        }
      }, 100);
    } catch {
      setCameraError(
        'Camera permission was denied or no camera was detected. You can still upload a QR screenshot, tap a sample QR code, or enter details manually.'
      );
      setCameraActive(false);
    }
  };

  const toggleTorch = async () => {
    setTorchMessage('');
    if (!streamRef.current) return;
    const track = streamRef.current.getVideoTracks()[0];
    if (!track) return;

    try {
      const next = !torchOn;
      await track.applyConstraints({
        advanced: [{ torch: next } as MediaTrackConstraintSet],
      });
      setTorchOn(next);
    } catch {
      setTorchMessage('Flashlight is not supported on this device or browser.');
    }
  };

  const handleImageUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setCameraError('');
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const canvas = document.createElement('canvas');
        canvas.width = img.width;
        canvas.height = img.height;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;
        ctx.drawImage(img, 0, 0);
        const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
        const decoded = jsQR(imageData.data, imageData.width, imageData.height);
        if (decoded?.data) {
          handleDecodedPayload(decoded.data);
        } else {
          setCameraError(
            'No readable QR code was found inside that image. Try a clearer photo or tap a sample QR below.'
          );
        }
      };
      if (typeof reader.result === 'string') {
        img.src = reader.result;
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  const handleManualDecode = (e: React.FormEvent) => {
    e.preventDefault();
    const raw = manualInput.trim();
    if (!raw) return;
    // Allow pasting either full upi://pay?... or plain UPI ID
    if (raw.includes('@') && !raw.toLowerCase().startsWith('upi://') && !raw.startsWith('http')) {
      handleDecodedPayload(`upi://pay?pa=${encodeURIComponent(raw)}&cu=INR`);
    } else {
      handleDecodedPayload(raw);
    }
  };

  const reputationMatch = parsedQr?.payeeAddress
    ? reputationDb.find(
        (r) =>
          r.identifier.trim().toLowerCase() ===
          parsedQr.payeeAddress.trim().toLowerCase()
      ) ?? null
    : null;

  const handleContinueToPayment = () => {
    if (!parsedQr || !parsedQr.isValidUpi) return;
    onProceedToSendMoney({
      method: 'QR Scan',
      recipientName: parsedQr.payeeName,
      upiId: parsedQr.payeeAddress,
      amount: parsedQr.amount,
      amountFixed: parsedQr.amountFixed,
      note: parsedQr.note || '',
      qrParsed: parsedQr,
    });
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div>
        <button
          type="button"
          onClick={() => {
            stopCamera();
            onBackToDashboard();
          }}
          className="mb-2 inline-flex min-h-[44px] items-center gap-1.5 text-sm font-bold text-blue-800 hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>{t.common.back}</span>
        </button>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950">
              {t.nav.scanPay}
            </h1>
            <p className="mt-1 text-base text-slate-700 hc-muted">
              Scan or decode any UPI QR code safely. PaySaathi inspects the QR and never pays automatically.
            </p>
          </div>
          <button
            type="button"
            onClick={() =>
              onAskSaathiWithContext(
                'How do I scan this QR code?',
                parsedQr
                  ? `User scanned QR for ${parsedQr.payeeName} (${parsedQr.payeeAddress}). Valid: ${parsedQr.isValidUpi}.`
                  : 'User is on the Scan & Pay QR scanner screen.'
              )
            }
            className="flex min-h-[46px] items-center gap-2 rounded-xl border border-blue-200 bg-blue-50 px-4 py-2 text-sm font-bold text-blue-950 hover:bg-blue-100"
          >
            <Mic className="h-4 w-4" />
            <span>{t.dashboard.askSaathiBtn}</span>
          </button>
        </div>
      </div>

      {/* Golden QR Rule Banner */}
      <div className="rounded-2xl border border-amber-300 bg-amber-50 p-4 text-sm sm:text-base font-semibold text-amber-950 flex items-start gap-3 hc-card">
        <AlertTriangle className="h-5 w-5 shrink-0 mt-0.5 text-amber-700" />
        <div>
          <p>{t.payments.safetyAdvice[0]}</p>
          <p className="text-sm font-normal text-amber-900 mt-0.5">
            {t.payments.safetyAdvice[1]}
          </p>
        </div>
      </div>

      {/* Camera Scanner + Controls */}
      {!parsedQr ? (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
            <div className="flex items-center gap-2.5">
              <Camera className="h-5 w-5 text-blue-800" />
              <h2 className="font-display text-xl font-bold text-slate-950">
                Camera QR Scanner
              </h2>
            </div>

            {cameraError && (
              <div
                role="alert"
                className="rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm font-semibold text-amber-950"
              >
                {cameraError}
              </div>
            )}

            {torchMessage && (
              <p className="text-xs font-semibold text-slate-700 bg-slate-100 rounded-lg px-3 py-2">
                {torchMessage}
              </p>
            )}

            <div className="relative aspect-square max-h-[340px] w-full overflow-hidden rounded-2xl border border-slate-300 bg-slate-950 flex items-center justify-center">
              {cameraActive ? (
                <>
                  <video
                    ref={videoRef}
                    playsInline
                    muted
                    className="h-full w-full object-cover"
                  />
                  <div
                    aria-hidden="true"
                    className="pointer-events-none absolute inset-10 rounded-2xl border-2 border-emerald-400"
                  />
                </>
              ) : (
                <div className="p-6 text-center text-slate-300 space-y-3">
                  <QrCode className="h-14 w-14 mx-auto text-blue-300" />
                  <p className="text-base font-semibold text-white">
                    Ready to Scan UPI QR
                  </p>
                  <p className="text-sm text-slate-300">
                    Tap &ldquo;Allow Camera &amp; Scan&rdquo; below, upload a QR image, or select a sample QR code.
                  </p>
                </div>
              )}
              <canvas ref={canvasRef} className="hidden" />
            </div>

            <div className="flex flex-wrap gap-3">
              {!cameraActive ? (
                <button
                  type="button"
                  onClick={startCamera}
                  className="flex min-h-[50px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
                >
                  <Camera className="h-5 w-5" />
                  <span>Allow Camera &amp; Scan</span>
                </button>
              ) : (
                <>
                  <button
                    type="button"
                    onClick={toggleTorch}
                    className={`flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl border px-4 py-2 text-sm font-bold ${
                      torchOn
                        ? 'border-amber-500 bg-amber-100 text-amber-950'
                        : 'border-slate-300 bg-white text-slate-800'
                    }`}
                  >
                    <Flashlight className="h-4 w-4" />
                    <span>{torchOn ? 'Flashlight On' : 'Flashlight'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={stopCamera}
                    className="flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl border border-red-300 bg-red-50 px-4 py-2 text-sm font-bold text-red-900"
                  >
                    <XCircle className="h-4 w-4" />
                    <span>Cancel Scanning</span>
                  </button>
                </>
              )}

              <label className="flex min-h-[50px] cursor-pointer items-center justify-center gap-2 rounded-xl border border-slate-300 bg-slate-50 px-4 py-2 text-sm font-bold text-slate-900 hover:bg-slate-100">
                <ImageUp className="h-5 w-5" />
                <span>Upload QR Image</span>
                <input
                  type="file"
                  accept="image/*"
                  onChange={handleImageUpload}
                  className="sr-only"
                />
              </label>
            </div>

            {/* Manual Entry Fallback */}
            <form onSubmit={handleManualDecode} className="pt-2 border-t border-slate-200 space-y-2.5">
              <label
                htmlFor="manual-qr-input"
                className="flex items-center gap-2 text-sm font-bold text-slate-900"
              >
                <Keyboard className="h-4 w-4 text-blue-800" />
                <span>Manual Fallback (Paste QR string or UPI ID)</span>
              </label>
              <div className="flex flex-col sm:flex-row gap-2">
                <input
                  id="manual-qr-input"
                  type="text"
                  value={manualInput}
                  onChange={(e) => setManualInput(e.target.value)}
                  placeholder="upi://pay?pa=merchant@okaxis&pn=... or shop@okaxis"
                  className="min-h-[48px] flex-1 rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-mono-tabular"
                />
                <button
                  type="submit"
                  className="min-h-[48px] rounded-xl bg-slate-900 px-5 py-2 text-sm font-bold text-white hover:bg-slate-800 whitespace-nowrap"
                >
                  Inspect Code
                </button>
              </div>
            </form>
          </section>

          {/* Demo Sample Scannable QR Gallery */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 hc-card">
            <div>
              <h2 className="font-display text-xl font-bold text-slate-950">
                Demo QR Codes to Test
              </h2>
              <p className="text-sm text-slate-600 mt-0.5 hc-muted">
                Tap any card to simulate scanning it, or scan it from another screen with your camera.
              </p>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
              {DEMO_QR_SAMPLES.map((sample) => {
                const isWarning = sample.id.includes('scam') || sample.id.includes('phishing');
                return (
                  <button
                    key={sample.id}
                    type="button"
                    onClick={() => handleDecodedPayload(sample.payload)}
                    className={`flex flex-col items-center rounded-2xl border p-4 text-center transition-all hover:shadow-sm ${
                      isWarning
                        ? 'border-red-200 bg-red-50/50 hover:border-red-400'
                        : 'border-slate-200 bg-slate-50 hover:border-blue-400'
                    }`}
                  >
                    {sampleQrImages[sample.id] ? (
                      <img
                        src={sampleQrImages[sample.id]}
                        alt={`QR code for ${sample.label}`}
                        className="h-28 w-28 rounded-xl border border-slate-200 bg-white p-1"
                      />
                    ) : (
                      <div className="h-28 w-28 rounded-xl border border-slate-200 bg-white flex items-center justify-center">
                        <QrCode className="h-10 w-10 text-slate-400" />
                      </div>
                    )}
                    <p className="mt-3 text-sm font-bold text-slate-950">
                      {sample.label}
                    </p>
                    <p
                      className={`mt-0.5 text-xs font-semibold ${
                        isWarning ? 'text-red-700' : 'text-blue-800'
                      }`}
                    >
                      {sample.badge}
                    </p>
                  </button>
                );
              })}
            </div>
          </section>
        </div>
      ) : (
        /* Decoded QR Inspection Result (NEVER auto-initiates payment) */
        <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-5 shadow-xs hc-card">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div
                className={`flex h-12 w-12 items-center justify-center rounded-xl ${
                  !parsedQr.isValidUpi || parsedQr.suspiciousIndicators.length > 0 || reputationMatch
                    ? 'bg-red-100 text-red-800'
                    : 'bg-emerald-100 text-emerald-800'
                }`}
              >
                {!parsedQr.isValidUpi || parsedQr.suspiciousIndicators.length > 0 || reputationMatch ? (
                  <ShieldAlert className="h-6 w-6" />
                ) : (
                  <ShieldCheck className="h-6 w-6" />
                )}
              </div>
              <div>
                <h2 className="font-display text-xl font-extrabold text-slate-950">
                  {parsedQr.isValidUpi
                    ? 'Decoded UPI QR Details'
                    : 'Invalid or Unsupported QR Code'}
                </h2>
                <p className="text-sm text-slate-600">
                  Review carefully. No payment has started yet.
                </p>
              </div>
            </div>

            <button
              type="button"
              onClick={() => {
                setParsedQr(null);
                setManualInput('');
              }}
              className="flex min-h-[44px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-bold text-slate-800 hover:bg-slate-50"
            >
              <RotateCcw className="h-4 w-4" />
              <span>Scan Again</span>
            </button>
          </div>

          {/* Validation Errors */}
          {parsedQr.validationIssues.length > 0 && (
            <div className="rounded-xl border border-red-300 bg-red-50 p-4 space-y-1.5 text-red-950">
              <p className="font-bold text-base">Why this QR cannot be trusted:</p>
              <ul className="list-disc pl-5 text-sm sm:text-base space-y-1">
                {parsedQr.validationIssues.map((issue, idx) => (
                  <li key={idx}>{issue}</li>
                ))}
              </ul>
            </div>
          )}

          {/* Suspicious QR or Reputation Match Warning */}
          {(parsedQr.suspiciousIndicators.length > 0 || reputationMatch) && (
            <div className="rounded-xl border border-red-300 bg-red-50 p-4 space-y-1.5 text-red-950">
              <p className="font-bold text-base">Suspicious Warning Indicators Found:</p>
              <ul className="list-disc pl-5 text-sm sm:text-base space-y-1">
                {parsedQr.suspiciousIndicators.map((ind, idx) => (
                  <li key={idx}>{ind}</li>
                ))}
                {reputationMatch && (
                  <li>
                    PaySaathi Reputation Match: &ldquo;{reputationMatch.identifier}&rdquo; has{' '}
                    {reputationMatch.reportCount} report(s) ({reputationMatch.status}) —{' '}
                    {reputationMatch.category}.
                  </li>
                )}
              </ul>
            </div>
          )}

          {/* Extracted Fields */}
          {parsedQr.isValidUpi && (
            <dl className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-slate-50 px-4 text-sm sm:text-base">
              <QrField label="Payee Name (pn)" value={parsedQr.payeeName} />
              <QrField label="Payee UPI ID (pa)" value={parsedQr.payeeAddress} mono />
              <QrField
                label="Amount (am)"
                value={
                  typeof parsedQr.amount === 'number'
                    ? `₹${parsedQr.amount.toLocaleString('en-IN')} (${
                        parsedQr.amountFixed
                          ? 'Fixed by QR — cannot be edited'
                          : 'Editable'
                      })`
                    : 'Not specified (You will enter amount manually)'
                }
              />
              <QrField label="Currency (cu)" value={parsedQr.currency} />
              <QrField label="Transaction Note (tn)" value={parsedQr.note || 'None'} />
              <QrField
                label="Merchant Code (mc)"
                value={parsedQr.merchantCode || 'Not encoded'}
                mono
              />
              <QrField
                label="Payment Reference (tr)"
                value={parsedQr.transactionRef || 'None'}
                mono
              />
            </dl>
          )}

          {/* Action Buttons */}
          <div className="flex flex-col sm:flex-row gap-3 pt-1">
            {parsedQr.isValidUpi ? (
              <button
                type="button"
                onClick={handleContinueToPayment}
                className="flex min-h-[52px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
              >
                <CheckCircle2 className="h-5 w-5" />
                <span>Review &amp; Run Pay Guard Safety Check</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() =>
                  onProceedToSendMoney({
                    method: 'UPI ID',
                    recipientName: '',
                    upiId: '',
                    note: '',
                  })
                }
                className="flex min-h-[52px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
              >
                <Keyboard className="h-5 w-5" />
                <span>Enter UPI ID Manually Instead</span>
              </button>
            )}

            <button
              type="button"
              onClick={() => {
                setParsedQr(null);
                setManualInput('');
              }}
              className="flex min-h-[52px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-bold text-slate-900 hover:bg-slate-50"
            >
              <span>Cancel</span>
            </button>
          </div>
        </section>
      )}
    </div>
  );
}

function QrField({
  label,
  value,
  mono = false,
}: {
  label: string;
  value: string;
  mono?: boolean;
}) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-1 py-3">
      <dt className="text-slate-600 font-medium">{label}</dt>
      <dd
        className={`font-bold text-slate-950 break-all ${
          mono ? 'font-mono-tabular' : ''
        }`}
      >
        {value}
      </dd>
    </div>
  );
}
