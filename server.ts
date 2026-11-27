import express from 'express';
import dotenv from 'dotenv';
import path from 'path';
import { fileURLToPath } from 'url';
import { createServer as createViteServer } from 'vite';
import { GoogleGenAI, Type } from '@google/genai';
import {
  analyzeMessageRuleBased,
  evaluatePayGuard,
} from './src/services/fraudEngine.ts';
import { maskSensitiveData } from './src/services/masking.ts';
import { INITIAL_REPUTATION_DB } from './src/data/demoData.ts';
import type {
  FraudReportItem,
  LanguageCode,
  PayGuardInput,
  ReputationRecord,
} from './src/types/paysaathi.ts';

dotenv.config();

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT || 3000);

function getGeminiClient(): GoogleGenAI | null {
  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey || apiKey === 'MY_GEMINI_API_KEY') {
    return null;
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: {
      headers: {
        'User-Agent': 'aistudio-build',
      },
    },
  });
}

// In-memory demonstration reputation store (mirrors client localStorage for prototype)
const serverReputationDb: ReputationRecord[] = [...INITIAL_REPUTATION_DB];
const serverReports: FraudReportItem[] = [];

function languageLabel(lang: LanguageCode): string {
  if (lang === 'hi') return 'Hindi (simple, warm, respectful)';
  if (lang === 'kn') return 'Kannada (simple, warm, respectful)';
  return 'English (simple, warm, senior-friendly)';
}

function buildRuleBasedSaathiReply(
  question: string,
  screen: string,
  language: LanguageCode,
  screenSummary?: string
): string {
  const q = question.toLowerCase();

  if (/\b(otp|pin|password|cvv)\b/i.test(q)) {
    if (language === 'hi') {
      return 'कभी भी किसी को OTP, UPI PIN या पासवर्ड न बताएं। पैसे प्राप्त करने के लिए कभी OTP या PIN की जरूरत नहीं होती है।';
    }
    if (language === 'kn') {
      return 'ಯಾರಿಗೂ ನಿಮ್ಮ OTP, UPI PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಹೇಳಬೇಡಿ. ಹಣ ಪಡೆಯಲು OTP ಅಥವಾ PIN ಅಗತ್ಯವಿರುವುದಿಲ್ಲ.';
    }
    return 'Never share your OTP, UPI PIN, or password with anyone. You never need to enter a PIN or OTP to receive money.';
  }

  if (/\b(red|danger|scam|why|warning|stop)\b/i.test(q) && screen === 'pay-guard') {
    if (language === 'hi') {
      return 'यह लाल चेतावनी दिखाता है क्योंकि कॉल पर दबाव, जल्दबाज़ी, OTP मांगना या नकली अधिकारी बनने जैसे संकेत मिले हैं। अभी पैसे न भेजें और बैंक के आधिकारिक नंबर पर कॉल करें।';
    }
    if (language === 'kn') {
      return 'ಇಲ್ಲಿ ಒತ್ತಡ, ಅವಸರ, OTP ಕೇಳುವುದು ಅಥವಾ ನಕಲಿ ಅಧಿಕಾರಿಯ ಲಕ್ಷಣಗಳು ಕಂಡುಬಂದಿರುವುದರಿಂದ ಕೆಂಪು ಎಚ್ಚರಿಕೆ ತೋರಿಸಲಾಗಿದೆ. ದಯವಿಟ್ಟು ಹಣ ಕಳುಹಿಸಬೇಡಿ ಮತ್ತು ಬ್ಯಾಂಕಿನ ಅಧಿಕೃತ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ.';
    }
    return 'This check shows a RED warning because pressure, urgency, authority claims, or OTP/PIN requests were detected. Please stop and call your bank or family using a trusted number.';
  }

  if (/\b(1930|lost|stolen|fraud|help|police|emergency)\b/i.test(q)) {
    if (language === 'hi') {
      return 'यदि पैसे चले गए हैं, तो तुरंत फोन काट दें, अपने बैंक को कॉल करें और राष्ट्रीय साइबर हेल्पलाइन 1930 पर कॉल करें। आप cybercrime.gov.in पर भी रिपोर्ट कर सकते हैं।';
    }
    if (language === 'kn') {
      return 'ಹಣ ಕಳೆದುಕೊಂಡಿದ್ದರೆ ತಕ್ಷಣ ಕರೆ ನಿಲ್ಲಿಸಿ, ನಿಮ್ಮ ಬ್ಯಾಂಕಿಗೆ ಕರೆ ಮಾಡಿ ಮತ್ತು ರಾಷ್ಟ್ರೀಯ ಸೈಬರ್ ಸಹಾಯವಾಣಿ 1930 ಗೆ ಕರೆ ಮಾಡಿ. cybercrime.gov.in ನಲ್ಲೂ ದೂರು ನೀಡಬಹುದು.';
    }
    return 'If money was lost, hang up immediately, call your bank’s official number, and dial 1930 right away. You can also report at cybercrime.gov.in.';
  }

  if (/\b(receive|receiving|get money|collect|पैसे लेने|पैसे प्राप्त|ಹಣ ಪಡೆಯಲು)\b/i.test(q)) {
    if (language === 'hi') {
      return 'पैसे प्राप्त करने के लिए कभी भी QR कोड स्कैन न करें और न ही UPI PIN डालें। PIN केवल पैसे भेजते समय डाला जाता है, पैसे लेते समय नहीं।';
    }
    if (language === 'kn') {
      return 'ಹಣ ಪಡೆಯಲು ಎಂದಿಗೂ QR ಕೋಡ್ ಸ್ಕ್ಯಾನ್ ಮಾಡಬೇಡಿ ಮತ್ತು UPI PIN ನಮೂದಿಸಬೇಡಿ. PIN ಕೇವಲ ಹಣ ಕಳುಹಿಸುವಾಗ ಮಾತ್ರ ಬೇಕಾಗುತ್ತದೆ.';
    }
    return 'Never scan a QR code or enter your UPI PIN to receive money. You only enter a PIN when sending money, never when receiving it.';
  }

  if (/\b(qr|scan|scanner|स्कैन|क्यूआर|ಸ್ಕ್ಯಾನ್)\b/i.test(q)) {
    if (language === 'hi') {
      return 'QR स्कैन करने के बाद पहले प्राप्तकर्ता का नाम, UPI आईडी और राशि ध्यान से देखें। PaySaathi भुगतान से पहले सुरक्षा जांच भी करता है।';
    }
    if (language === 'kn') {
      return 'QR ಸ್ಕ್ಯಾನ್ ಮಾಡಿದ ನಂತರ ಮೊದಲು ಸ್ವೀಕರಿಸುವವರ ಹೆಸರು, UPI ಐಡಿ ಮತ್ತು ಮೊತ್ತವನ್ನು ಎಚ್ಚರಿಕೆಯಿಂದ ಪರಿಶೀಲಿಸಿ. PaySaathi ಪಾವತಿಗೆ ಮುನ್ನ ಸುರಕ್ಷತಾ ತಪಾಸಣೆ ನಡೆಸುತ್ತದೆ.';
    }
    return 'After scanning a QR code, always check the decoded recipient name, UPI ID, and amount carefully. PaySaathi runs a safety check before you authorize any payment.';
  }

  if (/\b(screen|use|navigate|how|button|tab|payment safe|कैसे|उपयोग|स्क्रीन|ಹೇಗೆ|ಪರದೆ)\b/i.test(q)) {
    const navGuides: Record<string, Record<LanguageCode, string>> = {
      dashboard: {
        en: 'Tap "Scan & Pay" or "Send Money" for guided demo payments with safety checks, "Start Safety Check" for Pay Guard, or "1930 Help" in any emergency.',
        hi: 'सुरक्षा जांच के साथ डेमो भुगतान के लिए "स्कैन और पे" या "पैसे भेजें" दबाएं, संदिग्ध SMS के लिए "संदेश समझें" चुनें, और आपातकाल में "1930 मदद" दबाएं।',
        kn: 'ಸುರಕ್ಷತಾ ತಪಾಸಣೆಯೊಂದಿಗೆ ಡೆಮೊ ಪಾವತಿಗಾಗಿ "ಸ್ಕ್ಯಾನ್ ಮತ್ತು ಪೇ" ಅಥವಾ "ಹಣ ಕಳುಹಿಸಿ" ಒತ್ತಿ, ಅನುಮಾನಾಸ್ಪದ SMS ಗಾಗಿ "ಸಂದೇಶ ವಿವರಣೆಗಾರ", ಮತ್ತು ತುರ್ತು ಸಮಯದಲ್ಲಿ "1930 ಸಹಾಯ" ಒತ್ತಿ.',
      },
      'scan-pay': {
        en: 'Point your camera at a UPI QR code, upload a QR image, or tap a sample QR below. PaySaathi decodes and verifies the QR details before payment.',
        hi: 'UPI QR कोड पर कैमरा रखें, QR फ़ोटो अपलोड करें, या नीचे दिया नमूना QR चुनें। PaySaathi भुगतान से पहले QR की जानकारी जांचता है।',
        kn: 'UPI QR ಕೋಡ್‌ನತ್ತ ಕ್ಯಾಮರಾ ಹಿಡಿಯಿರಿ, QR ಚಿತ್ರ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ, ಅಥವಾ ಕೆಳಗಿನ ಮಾದರಿ QR ಆಯ್ಕೆಮಾಡಿ. PaySaathi ಪಾವತಿಗೆ ಮುನ್ನ QR ವಿವರಗಳನ್ನು ಪರಿಶೀಲಿಸುತ್ತದೆ.',
      },
      'send-money': {
        en: 'Choose recipient, amount, and linked demo bank account, then complete the mandatory Pay Guard safety check and Payment Review before confirming.',
        hi: 'प्राप्तकर्ता, राशि और लिंक किया डेमो बैंक खाता चुनें, फिर पुष्टि करने से पहले अनिवार्य Pay Guard सुरक्षा जांच और भुगतान समीक्षा पूरी करें।',
        kn: 'ಸ್ವೀಕರಿಸುವವರು, ಮೊತ್ತ ಮತ್ತು ಲಿಂಕ್ ಮಾಡಿದ ಡೆಮೊ ಬ್ಯಾಂಕ್ ಖಾತೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ, ನಂತರ ದೃಢೀಕರಿಸುವ ಮೊದಲು ಕಡ್ಡಾಯ Pay Guard ಸುರಕ್ಷತಾ ತಪಾಸಣೆ ಪೂರ್ಣಗೊಳಿಸಿ.',
      },
      'bank-accounts': {
        en: 'This page shows demo linked bank accounts with masked numbers. Real UPI PINs, OTPs, and bank passwords are never asked for or stored.',
        hi: 'यह पेज छिपे हुए खाता नंबरों के साथ डेमो लिंक किए गए बैंक खाते दिखाता है। असली UPI PIN, OTP या पासवर्ड कभी नहीं मांगा जाता।',
        kn: 'ಈ ಪುಟವು ಮರೆಮಾಡಿದ ಸಂಖ್ಯೆಗಳೊಂದಿಗೆ ಡೆಮೊ ಬ್ಯಾಂಕ್ ಖಾತೆಗಳನ್ನು ತೋರಿಸುತ್ತದೆ. ನಿಜವಾದ UPI PIN, OTP ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಅನ್ನು ಎಂದಿಗೂ ಕೇಳಲಾಗುವುದಿಲ್ಲ.',
      },
      'payment-history': {
        en: 'Search or filter past demo transactions, tap Check Status on pending payments, view receipts, or report any suspicious transaction.',
        hi: 'पिछले डेमो लेन-देन खोजें, लंबित भुगतान की स्थिति जांचें, रसीद देखें, या किसी संदिग्ध लेन-देन की रिपोर्ट करें।',
        kn: 'ಹಿಂದಿನ ಡೆಮೊ ವಹಿವಾಟುಗಳನ್ನು ಹುಡುಕಿ, ಬಾಕಿ ಪಾವತಿಗಳ ಸ್ಥಿತಿ ಪರಿಶೀಲಿಸಿ, ರಸೀದಿ ನೋಡಿ, ಅಥವಾ ಅನುಮಾನಾಸ್ಪದ ವಹಿವಾಟನ್ನು ವರದಿ ಮಾಡಿ.',
      },
      'saved-recipients': {
        en: 'Manage trusted family members or shops here. PaySaathi still runs a safety check before paying any saved contact.',
        hi: 'यहाँ विश्वसनीय परिवार या दुकान के संपर्क सहेजें। सहेजे गए संपर्क को भुगतान करने से पहले भी PaySaathi सुरक्षा जांच करता है।',
        kn: 'ಇಲ್ಲಿ ನಂಬಿಕಸ್ತ ಕುಟುಂಬ ಅಥವಾ ಅಂಗಡಿ ಸಂಪರ್ಕಗಳನ್ನು ಉಳಿಸಿ. ಉಳಿಸಿದ ಸಂಪರ್ಕಕ್ಕೆ ಪಾವತಿಸುವ ಮೊದಲು ಸಹ PaySaathi ಸುರಕ್ಷತಾ ತಪಾಸಣೆ ನಡೆಸುತ್ತದೆ.',
      },
      'pay-guard': {
        en: 'Fill the recipient UPI ID or phone, amount, and tap Yes or No on the simple questions, then tap "Check Payment Safety".',
        hi: 'UPI आईडी या फोन नंबर और राशि लिखें, आसान सवालों के हाँ/नहीं चुनें, फिर "भुगतान सुरक्षा जांचें" दबाएं।',
        kn: 'UPI ಐಡಿ ಅಥವಾ ಫೋನ್ ಸಂಖ್ಯೆ ಮತ್ತು ಮೊತ್ತ ನಮೂದಿಸಿ, ಸರಳ ಪ್ರಶ್ನೆಗಳಿಗೆ ಹೌದು/ಇಲ್ಲ ಒತ್ತಿ, ನಂತರ "ಪಾವತಿ ಸುರಕ್ಷತೆ ಪರಿಶೀಲಿಸಿ" ಒತ್ತಿ.',
      },
      'message-explainer': {
        en: 'Paste any SMS or WhatsApp message, or tap a sample message above, then press "Explain This Message". Sensitive OTPs are masked automatically.',
        hi: 'कोई भी SMS या WhatsApp संदेश पेस्ट करें या ऊपर नमूना चुनें, फिर "संदेश की जांच करें" दबाएं। OTP अपने-आप छिपा दिया जाता है।',
        kn: 'ಯಾವುದೇ SMS ಅಥವಾ WhatsApp ಸಂದೇಶವನ್ನು ಪೇಸ್ಟ್ ಮಾಡಿ ಅಥವಾ ಮೇಲಿನ ಮಾದರಿ ಆರಿಸಿ, ನಂತರ "ಸಂದೇಶವನ್ನು ಪರಿಶೀಲಿಸಿ" ಒತ್ತಿ.',
      },
      'scam-gym': {
        en: 'Choose any of the 10 scenarios and pick what you would do. It uses only fake practice money so you can learn safely.',
        hi: '10 में से कोई भी अभ्यास चुनें और सही विकल्प पर टैप करें। इसमें केवल नकली पैसों से सुरक्षित अभ्यास होता है।',
        kn: '10 ಸನ್ನಿವೇಶಗಳಲ್ಲಿ ಯಾವುದಾದರೂ ಒಂದನ್ನು ಆರಿಸಿ ಉತ್ತರಿಸಿ. ಇಲ್ಲಿ ಕೇವಲ ನಕಲಿ ಹಣದಿಂದ ಸುರಕ್ಷಿತವಾಗಿ ಅಭ್ಯಾಸ ಮಾಡಬಹುದು.',
      },
      'safety-kit': {
        en: 'Follow the 7 emergency steps from top to bottom, call 1930 if money was lost, and note down your transaction ID in the checklist below.',
        hi: 'ऊपर से नीचे 7 आपातकालीन कदम पढ़ें, पैसे कटने पर 1930 पर कॉल करें, और नीचे सबूत सूची में विवरण लिखें।',
        kn: 'ಮೇಲಿನಿಂದ ಕೆಳಗೆ 7 ತುರ್ತು ಹಂತಗಳನ್ನು ಅನುಸರಿಸಿ, ಹಣ ಕಳೆದುಕೊಂಡರೆ 1930 ಗೆ ಕರೆ ಮಾಡಿ ಮತ್ತು ಕೆಳಗಿನ ಪಟ್ಟಿಯಲ್ಲಿ ವಿವರ ಬರೆಯಿರಿ.',
      },
      'fraud-report': {
        en: 'Fill in the suspicious UPI ID or phone number and description to save a demo report. Single reports stay Under Review to stay fair.',
        hi: 'संदिग्ध UPI आईडी या फोन नंबर और विवरण भरकर डेमो रिपोर्ट दर्ज करें। एक रिपोर्ट को निष्पक्षता के लिए समीक्षाधीन रखा जाता है।',
        kn: 'ಅನುಮಾನಾಸ್ಪದ UPI ಐಡಿ ಅಥವಾ ಫೋನ್ ಸಂಖ್ಯೆ ಮತ್ತು ವಿವರ ನಮೂದಿಸಿ ಡೆಮೊ ವರದಿ ಸಲ್ಲಿಸಿ.',
      },
      activity: {
        en: 'Tap any saved check to view its full details, or filter by Pay Guard, Messages, Demo Payment, or Scam Gym at the top.',
        hi: 'पूरा विवरण देखने के लिए किसी भी गतिविधि पर टैप करें, या ऊपर फ़िल्टर बटन से चुनें।',
        kn: 'ಪೂರ್ಣ ವಿವರ ನೋಡಲು ಯಾವುದೇ ಚಟುವಟಿಕೆಯನ್ನು ಒತ್ತಿ, ಅಥವಾ ಮೇಲಿನ ಫಿಲ್ಟರ್ ಬಳಸಿ.',
      },
      settings: {
        en: 'You can change your language to English, Hindi, or Kannada, make text Extra Large, or turn on High-Contrast mode here.',
        hi: 'यहाँ आप भाषा बदल सकते हैं, अक्षरों को बड़ा कर सकते हैं, और उच्च कंट्रास्ट मोड चालू कर सकते हैं।',
        kn: 'ಇಲ್ಲಿ ನೀವು ಭಾಷೆಯನ್ನು ಬದಲಾಯಿಸಬಹುದು, ಅಕ್ಷರಗಳನ್ನು ದೊಡ್ಡದಾಗಿ ಮಾಡಬಹುದು ಮತ್ತು ಹೈ-ಕಾಂಟ್ರಾಸ್ಟ್ ಮೋಡ್ ಆನ್ ಮಾಡಬಹುದು.',
      },
    };
    const guide = navGuides[screen]?.[language] || navGuides.dashboard[language];
    return guide;
  }

  if (screenSummary && screenSummary.trim()) {
    return `${screenSummary} Remember: take your time, verify independently, and never share your OTP or UPI PIN.`;
  }

  if (language === 'hi') {
    return 'मैं आपकी सुरक्षा में मदद के लिए हूँ। पैसे भेजने से पहले "भुगतान जांच" का उपयोग करें और किसी के दबाव में आकर कभी जल्दबाज़ी न करें।';
  }
  if (language === 'kn') {
    return 'ನಿಮ್ಮ ಸುರಕ್ಷತೆಗಾಗಿ ನಾನು ಇಲ್ಲಿದ್ದೇನೆ. ಹಣ ಕಳುಹಿಸುವ ಮೊದಲು "ಪಾವತಿ ತಪಾಸಣೆ" ಬಳಸಿ ಮತ್ತು ಯಾರ ಒತ್ತಡಕ್ಕೂ ಮಣಿಯಬೇಡಿ.';
  }
  return 'I am here to help you stay safe. Use Pay Guard before sending money, Message Explainer for strange texts, and call 1930 if you ever face fraud.';
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '1mb' }));

  // Health & AI availability endpoint (never exposes secrets)
  app.get('/api/health', (_req, res) => {
    const geminiConfigured = getGeminiClient() !== null;
    res.json({
      status: 'ok',
      service: 'PaySaathi API',
      geminiConfigured,
      architecture: 'React + Express Prototype (Ready for FastAPI + PostgreSQL + scikit-learn)',
    });
  });

  // Future-ready ML + Rule-based Pay Guard endpoint
  app.post('/api/ml/predict-risk', async (req, res) => {
    try {
      const { input, language = 'en', extraReputation = [] } = req.body as {
        input: PayGuardInput;
        language?: LanguageCode;
        extraReputation?: ReputationRecord[];
      };

      if (!input || typeof input.amount !== 'number' || Number.isNaN(input.amount)) {
        return res.status(400).json({ error: 'Valid payment input and amount are required.' });
      }

      const mergedDb = [...serverReputationDb, ...(Array.isArray(extraReputation) ? extraReputation : [])];
      const result = evaluatePayGuard(input, mergedDb, language, 'hybrid-server');

      const ai = getGeminiClient();
      if (ai && result.verdict !== 'GREEN') {
        try {
          const aiRes = await ai.models.generateContent({
            model: 'gemini-4-hydrogen',
            contents: `Explain in 2 short calm sentences in ${languageLabel(language)} why a senior citizen should be careful about this payment check. Never guarantee safety and never ask for OTP/PIN.\nVerdict: ${result.verdict}\nAmount: Rs.${input.amount}\nSignals: ${result.ruleTriggers.join('; ')}`,
          });
          const aiText = aiRes.text?.trim();
          if (aiText) {
            return res.json({
              ...result,
              explanation: aiText,
            });
          }
        } catch {
          // Keep deterministic rule-based explanation if AI fails
        }
      }

      return res.json(result);
    } catch (error) {
      console.error('PayGuard prediction error:', error);
      return res.status(500).json({ error: 'Could not evaluate payment safety.' });
    }
  });

  // Message Explainer endpoint (masks sensitive credentials BEFORE calling Gemini)
  app.post('/api/messages/analyze', async (req, res) => {
    try {
      const { message, language = 'en' } = req.body as {
        message: string;
        language?: LanguageCode;
      };

      if (!message || typeof message !== 'string' || !message.trim()) {
        return res.status(400).json({ error: 'Please provide a message to analyze.' });
      }

      const ruleResult = analyzeMessageRuleBased(message, language);
      const maskedText = ruleResult.maskedPreview.maskedText;
      const ai = getGeminiClient();

      if (!ai) {
        return res.json({
          ...ruleResult,
          aiEnhanced: false,
          notice: 'Demo fallback active: GEMINI_API_KEY is not configured in Secrets.',
        });
      }

      try {
        const prompt = `You are PaySaathi, a calm digital payment safety assistant for older adults in India.
Analyze this MASKED SMS/WhatsApp message (sensitive OTPs/phones/accounts are already masked) and respond in ${languageLabel(language)}.
Keep sentences very short, respectful, and easy for a senior citizen to understand.
Never ask for OTP, PIN, or passwords.

Masked message:
"""
${maskedText}
"""

Rule-based findings so far:
Classification: ${ruleResult.classification}
Risk level: ${ruleResult.riskLevel}
Reasons: ${ruleResult.reasons.join('; ')}`;

        const aiResponse = await ai.models.generateContent({
          model: 'gemini-4-hydrogen',
          contents: prompt,
          config: {
            responseMimeType: 'application/json',
            responseSchema: {
              type: Type.OBJECT,
              properties: {
                simpleExplanation: {
                  type: Type.STRING,
                  description: '2-3 short calm sentences explaining what this message means to a senior citizen.',
                },
                recommendedAction: {
                  type: Type.STRING,
                  description: '1 clear safe action sentence.',
                },
              },
              required: ['simpleExplanation', 'recommendedAction'],
            },
          },
        });

        const parsed = JSON.parse((aiResponse.text ?? '{}').trim()) as {
          simpleExplanation?: string;
          recommendedAction?: string;
        };

        return res.json({
          ...ruleResult,
          simpleExplanation: parsed.simpleExplanation || ruleResult.simpleExplanation,
          recommendedAction: parsed.recommendedAction || ruleResult.recommendedAction,
          aiEnhanced: true,
        });
      } catch (aiError) {
        console.error('Gemini message analysis error:', aiError);
        return res.json({
          ...ruleResult,
          aiEnhanced: false,
          notice: 'Live AI unavailable right now; showing verified rule-based safety analysis.',
        });
      }
    } catch (error) {
      console.error('Message analysis error:', error);
      return res.status(500).json({ error: 'Failed to analyze message.' });
    }
  });

  // Saathi screen-aware assistant endpoint
  app.post('/api/saathi/ask', async (req, res) => {
    try {
      const {
        question,
        language = 'en',
        screen = 'dashboard',
        screenSummary = '',
        simpleMode = true,
      } = req.body as {
        question: string;
        language?: LanguageCode;
        screen?: string;
        screenSummary?: string;
        simpleMode?: boolean;
      };

      if (!question || !question.trim()) {
        return res.status(400).json({ error: 'Please type or speak a question for Saathi.' });
      }

      const maskedQuestion = maskSensitiveData(question).maskedText;
      const maskedSummary = maskSensitiveData(screenSummary).maskedText;
      const ai = getGeminiClient();

      if (!ai) {
        return res.json({
          reply: buildRuleBasedSaathiReply(maskedQuestion, screen, language, maskedSummary),
          aiEnhanced: false,
          modeNote: 'Demo Assistant Mode (connect GEMINI_API_KEY in Secrets for live AI replies)',
        });
      }

      try {
        const systemInstruction = `You are Saathi, a friendly, calm, respectful digital payment safety assistant for senior citizens in India inside the PaySaathi app.
Rules you MUST always follow:
1. Respond in ${languageLabel(language)}.
2. Use ${simpleMode ? 'very short, simple sentences (max 3 short sentences)' : 'clear, concise sentences (max 4 sentences)'}.
3. NEVER ask the user for OTP, UPI PIN, ATM PIN, CVV, or banking passwords.
4. NEVER pretend to transfer money or override the user's own decision.
5. Never guarantee any transaction is 100% safe.
6. If the user mentions fraud or lost money, remind them to hang up, call their bank's official number, and dial cybercrime helpline 1930 or visit cybercrime.gov.in.`;

        const aiResponse = await ai.models.generateContent({
          model: 'gemini-4-hydrogen',
          contents: `Current Screen: ${screen}\nScreen Context: ${maskedSummary || 'General navigation'}\nUser Question: ${maskedQuestion}`,
          config: {
            systemInstruction,
          },
        });

        const text = aiResponse.text?.trim();
        if (!text) {
          throw new Error('Empty Gemini response');
        }

        return res.json({
          reply: text,
          aiEnhanced: true,
        });
      } catch (aiError) {
        console.error('Gemini Saathi error:', aiError);
        return res.json({
          reply: buildRuleBasedSaathiReply(maskedQuestion, screen, language, maskedSummary),
          aiEnhanced: false,
          modeNote: 'Demo fallback reply (live AI service returned an error)',
        });
      }
    } catch (error) {
      console.error('Saathi endpoint error:', error);
      return res.status(500).json({ error: 'Saathi could not respond right now.' });
    }
  });

  // Reputation DB & Demo Fraud Reporting endpoints
  app.get('/api/reputation', (_req, res) => {
    res.json({
      records: serverReputationDb,
      reports: serverReports,
    });
  });

  app.post('/api/reputation/report', (req, res) => {
    try {
      const { reportType, identifier, description, incidentDate, amount, evidenceFileName } =
        req.body as Partial<FraudReportItem>;

      if (!reportType || !identifier?.trim() || !description?.trim() || !incidentDate) {
        return res.status(400).json({ error: 'All required report fields must be filled.' });
      }

      const newReport: FraudReportItem = {
        id: `fr-${Date.now()}`,
        reportType,
        identifier: identifier.trim(),
        description: maskSensitiveData(description.trim()).maskedText,
        incidentDate,
        amount: amount?.trim() || undefined,
        evidenceFileName: evidenceFileName || undefined,
        status: 'Under Review',
        createdAt: new Date().toISOString(),
        isLocalDemo: true,
      };
      serverReports.unshift(newReport);

      const normalized = identifier.trim().toLowerCase();
      const existing = serverReputationDb.find(
        (r) => r.identifier.trim().toLowerCase() === normalized
      );

      if (existing) {
        existing.reportCount += 1;
        existing.lastReportedAt = incidentDate;
        if (existing.reportCount >= 3) {
          existing.status = 'Verified Warning';
          newReport.status = 'Warning (Multiple Reports)';
        }
      } else {
        serverReputationDb.unshift({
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
          summary: 'Single unverified report submitted in demo prototype—awaiting multi-report review.',
          lastReportedAt: incidentDate,
        });
      }

      return res.status(201).json({
        report: newReport,
        reputationDb: serverReputationDb,
      });
    } catch (error) {
      console.error('Report submission error:', error);
      return res.status(500).json({ error: 'Could not save demo report.' });
    }
  });

  // Modular Demo Payment API endpoints (NEVER moves real money or accepts PIN/OTP)
  const demoPaymentStatuses = new Map<string, string>([
    ['PS-DEMO-781420', 'Successful'],
    ['PS-DEMO-659103', 'Pending'],
    ['PS-DEMO-512009', 'Cancelled'],
  ]);

  app.post('/api/payments/demo-handoff', (req, res) => {
    try {
      const {
        recipientName,
        upiId,
        amount,
        simulatedOutcome = 'Successful',
        safetyChecked,
      } = req.body as {
        recipientName?: string;
        upiId?: string;
        amount?: number;
        simulatedOutcome?: string;
        safetyChecked?: boolean;
      };

      if (!safetyChecked) {
        return res.status(400).json({
          error: 'PaySaathi safety check must run before payment demo handoff.',
        });
      }
      if (!upiId?.trim() || typeof amount !== 'number' || Number.isNaN(amount) || amount <= 0) {
        return res.status(400).json({ error: 'Valid UPI ID and positive amount required.' });
      }

      const allowed = new Set(['Successful', 'Pending', 'Failed', 'Cancelled', 'Unknown']);
      const status = allowed.has(simulatedOutcome) ? simulatedOutcome : 'Successful';
      const referenceId = `PS-DEMO-${Math.floor(100000 + Math.random() * 900000)}`;
      demoPaymentStatuses.set(referenceId, status);

      return res.status(201).json({
        referenceId,
        status,
        recipientName: recipientName?.trim() || 'Demo Recipient',
        isDemo: true,
        notice: 'DEMO – NO REAL MONEY TRANSFERRED. Browser preview does not execute real UPI payments.',
      });
    } catch (error) {
      console.error('Demo payment handoff error:', error);
      return res.status(500).json({ error: 'Demo payment handoff failed.' });
    }
  });

  app.get('/api/payments/status/:referenceId', (req, res) => {
    const refId = req.params.referenceId?.trim() || '';
    if (!refId) {
      return res.status(400).json({ error: 'Reference ID is required.' });
    }
    const existing = demoPaymentStatuses.get(refId);
    // Simulate a pending demo transaction settling after status check, without creating duplicate payments
    const nextStatus = !existing || existing === 'Pending' ? 'Successful' : existing;
    demoPaymentStatuses.set(refId, nextStatus);
    return res.json({
      referenceId: refId,
      status: nextStatus,
      checkedAt: new Date().toISOString(),
      isDemo: true,
      note: 'Demo status verification completed (no real bank rails queried).',
    });
  });

  app.get('/api/payments/architecture', (_req, res) => {
    res.json({
      mode: 'DEMO_PROTOTYPE',
      providers: [
        {
          id: 'DemoPaymentService',
          activeInBrowser: true,
          description: 'Safe local & API demo simulator for project demonstration.',
        },
        {
          id: 'UpiIntentService',
          activeInBrowser: false,
          description: 'Native Android upi://pay deep-link integration boundary.',
        },
        {
          id: 'AuthorizedProviderService',
          activeInBrowser: false,
          description: 'Licensed NPCI/PSP/Payment Aggregator server integration boundary.',
        },
      ],
      securityGuarantees: [
        'Never collects or stores UPI PIN, ATM PIN, OTP, or banking passwords.',
        'Never exposes full bank account numbers.',
        'Mandatory Pay Guard check before any payment initiation.',
        'External UPI app return never automatically marks a transaction Successful.',
      ],
    });
  });

  if (process.env.NODE_ENV !== 'production') {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`PaySaathi server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
