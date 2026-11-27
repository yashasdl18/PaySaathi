import {
  LanguageCode,
  MessageAnalysisResult,
  MessageClassification,
  MlFeatureContribution,
  PayGuardInput,
  PayGuardResult,
  ReputationRecord,
  RiskVerdict,
} from '../types/paysaathi';
import { maskSensitiveData } from './masking';

const SCAM_REASON_KEYWORDS = [
  'kyc',
  'verify',
  'verification',
  'refund',
  'prize',
  'lottery',
  'block',
  'unblock',
  'suspend',
  'customs',
  'parcel',
  'arrest',
  'digital arrest',
  'fine',
  'penalty',
  'electricity',
  'disconnect',
  'tax',
  'gift',
  'urgent',
  'cashback',
  'claim',
];

export function getSafetyDisclaimer(language: LanguageCode = 'en'): string {
  if (language === 'hi') {
    return 'PaySaathi एक सुरक्षा सहायक है और यह गारंटी नहीं दे सकता कि कोई भुगतान या संदेश 100% सुरक्षित है। हमेशा बैंक या परिवार के ज्ञात नंबर से स्वयं पुष्टि करें।';
  }
  if (language === 'kn') {
    return 'PaySaathi ಸುರಕ್ಷತಾ ಸಹಾಯಕ ಮಾತ್ರವಾಗಿದ್ದು, ಯಾವುದೇ ಪಾವತಿ ಅಥವಾ ಸಂದೇಶ 100% ಸುರಕ್ಷಿತ ಎಂದು ಖಾತರಿ ನೀಡಲು ಸಾಧ್ಯವಿಲ್ಲ. ದಯವಿಟ್ಟು ಸ್ವತಂತ್ರವಾಗಿ ಪರಿಶೀಲಿಸಿ.';
  }
  return 'PaySaathi is a safety assistant and cannot guarantee that any payment or message is 100% safe. Always verify independently using official bank or family numbers.';
}

export const SAFETY_DISCLAIMER = getSafetyDisclaimer('en');

export function evaluatePayGuard(
  input: PayGuardInput,
  reputationDb: ReputationRecord[],
  language: LanguageCode = 'en',
  source: 'hybrid-server' | 'local-rule-engine' = 'local-rule-engine'
): PayGuardResult {
  const normalizedId = input.recipientIdentifier.trim().toLowerCase();
  const normalizedReason = input.reason.trim().toLowerCase();

  // 1. Reputation database lookup
  const reputationMatch =
    reputationDb.find((r) => r.identifier.trim().toLowerCase() === normalizedId) ?? null;

  // 2. Rule-based fraud indicators (independent of ML)
  const ruleTriggers: string[] = [];
  let ruleSeverityPoints = 0;

  if (input.askedForOtpOrPin) {
    ruleTriggers.push(
      language === 'hi'
        ? 'OTP या UPI PIN मांगा गया है। पैसे लेने के लिए कभी OTP या PIN की जरूरत नहीं होती।'
        : language === 'kn'
        ? 'OTP ಅಥವಾ UPI PIN ಕೇಳಲಾಗಿದೆ. ಹಣ ಪಡೆಯಲು OTP ಅಥವಾ PIN ಅಗತ್ಯವಿರುವುದಿಲ್ಲ.'
        : 'OTP or UPI PIN was requested. Genuine receivers never ask for OTP or PIN.'
    );
    ruleSeverityPoints += 50;
  }

  if (input.callerClaimedAuthority !== 'none') {
    const authorityNames: Record<string, Record<LanguageCode, string>> = {
      bank: { en: 'bank official', hi: 'बैंक अधिकारी', kn: 'ಬ್ಯಾಂಕ್ ಅಧಿಕಾರಿ' },
      police: { en: 'police officer', hi: 'पुलिस अधिकारी', kn: 'ಪೊಲೀಸ್ ಅಧಿಕಾರಿ' },
      government: { en: 'government official', hi: 'सरकारी अधिकारी', kn: 'ಸರ್ಕಾರಿ ಅಧಿಕಾರಿ' },
      electricity: { en: 'electricity board staff', hi: 'बिजली विभाग कर्मी', kn: 'ವಿದ್ಯುತ್ ಇಲಾಖೆ ಸಿಬ್ಬಂದಿ' },
      other: { en: 'official authority', hi: 'अधिकारी', kn: 'ಅಧಿಕಾರಿ' },
    };
    const authLabel =
      authorityNames[input.callerClaimedAuthority]?.[language] ||
      authorityNames.other[language];

    ruleTriggers.push(
      language === 'hi'
        ? `कॉलर खुद को ${authLabel} बता रहा है। ठग डर पैदा करने के लिए अधिकारी बनते हैं।`
        : language === 'kn'
        ? `ಕರೆ ಮಾಡಿದವರು ${authLabel} ಎಂದು ಹೇಳುತ್ತಿದ್ದಾರೆ. ಭಯ ಹುಟ್ಟಿಸಲು ವಂಚಕರು ಹೀಗೆ ನಟಿಸುತ್ತಾರೆ.`
        : `Caller claims to be a ${authLabel}. Scammers impersonate officials to create fear.`
    );
    ruleSeverityPoints += 35;
  }

  if (input.isSecrecyRequested) {
    ruleTriggers.push(
      language === 'hi'
        ? 'कॉलर ने परिवार या बैंक से भुगतान गुप्त रखने को कहा है।'
        : language === 'kn'
        ? 'ಕುಟುಂಬ ಅಥವಾ ಬ್ಯಾಂಕಿನಿಂದ ಈ ಪಾವತಿಯನ್ನು ರಹಸ್ಯವಾಗಿಡಲು ಕೇಳಲಾಗಿದೆ.'
        : 'Caller asked you to keep this payment secret from family or bank staff.'
    );
    ruleSeverityPoints += 30;
  }

  if (input.isOnPhoneCall && input.isCallerPressuring) {
    ruleTriggers.push(
      language === 'hi'
        ? 'आप लाइव फोन कॉल पर हैं और कॉलर आप पर दबाव डाल रहा है।'
        : language === 'kn'
        ? 'ನೀವು ಫೋನ್ ಕರೆಯಲ್ಲಿದ್ದೀರಿ ಮತ್ತು ಕರೆ ಮಾಡಿದವರು ಒತ್ತಡ ಹಾಕುತ್ತಿದ್ದಾರೆ.'
        : 'You are on a live phone call while being pressured to pay.'
    );
    ruleSeverityPoints += 25;
  } else if (input.isOnPhoneCall) {
    ruleTriggers.push(
      language === 'hi'
        ? 'भुगतान करते समय आप फोन कॉल पर बात कर रहे हैं।'
        : language === 'kn'
        ? 'ಪಾವತಿ ಮಾಡುವಾಗ ನೀವು ಫೋನ್ ಕರೆಯಲ್ಲಿ ಮಾತನಾಡುತ್ತಿದ್ದೀರಿ.'
        : 'You are currently on a phone call while making this payment.'
    );
    ruleSeverityPoints += 12;
  }

  if (input.isUrgent) {
    ruleTriggers.push(
      language === 'hi'
        ? 'तुरंत भुगतान करने की जल्दबाज़ी या समय-सीमा का दबाव है।'
        : language === 'kn'
        ? 'ತಕ್ಷಣ ಪಾವತಿಸಲು ಅವಸರ ಅಥವಾ ಗಡುವಿನ ಒತ್ತಡ ಹಾಕಲಾಗಿದೆ.'
        : 'Urgency or immediate deadline was used to rush your decision.'
    );
    ruleSeverityPoints += 20;
  }

  if (input.isCollectRequest) {
    ruleTriggers.push(
      language === 'hi'
        ? 'यह UPI कलेक्ट रिक्वेस्ट है। इसे स्वीकार करने पर आपके खाते से पैसे कटते हैं, आते नहीं हैं।'
        : language === 'kn'
        ? 'ಇದು UPI ಕಲೆಕ್ಟ್ ವಿನಂತಿಯಾಗಿದೆ. ಇದನ್ನು ಒಪ್ಪಿಕೊಂಡರೆ ನಿಮ್ಮ ಖಾತೆಯಿಂದ ಹಣ ಕಡಿತವಾಗುತ್ತದೆ.'
        : 'This is a UPI Collect Request. Accepting a collect request DEDUCTS money from your account—it never sends money to you.'
    );
    ruleSeverityPoints += 25;
  }

  if (input.isNewRecipient) {
    ruleTriggers.push(
      language === 'hi'
        ? 'यह एक नया प्राप्तकर्ता है जिसे आपने पहले भुगतान नहीं किया।'
        : language === 'kn'
        ? 'ಇದು ನೀವು ಹಿಂದೆ ಪಾವತಿಸದ ಹೊಸ ಸ್ವೀಕರಿಸುವವರು.'
        : 'This is a new recipient you have not paid safely before.'
    );
    ruleSeverityPoints += 14;
  }

  if (input.amount >= 20000) {
    ruleTriggers.push(
      language === 'hi'
        ? `बड़ी भुगतान राशि (₹${input.amount.toLocaleString('en-IN')})।`
        : language === 'kn'
        ? `ದೊಡ್ಡ ಮೊತ್ತದ ಪಾವತಿ (₹${input.amount.toLocaleString('en-IN')}).`
        : `Large payment amount (₹${input.amount.toLocaleString('en-IN')}).`
    );
    ruleSeverityPoints += 18;
  } else if (input.amount >= 5000) {
    ruleTriggers.push(
      language === 'hi'
        ? `मध्यम-से-अधिक भुगतान राशि (₹${input.amount.toLocaleString('en-IN')})।`
        : language === 'kn'
        ? `ಹೆಚ್ಚಿನ ಪಾವತಿ ಮೊತ್ತ (₹${input.amount.toLocaleString('en-IN')}).`
        : `Moderate-to-high amount (₹${input.amount.toLocaleString('en-IN')}).`
    );
    ruleSeverityPoints += 10;
  }

  const matchedKeywords = SCAM_REASON_KEYWORDS.filter((kw) => normalizedReason.includes(kw));
  if (matchedKeywords.length > 0) {
    ruleTriggers.push(
      language === 'hi'
        ? `भुगतान के कारण में संदिग्ध शब्द मिले (${matchedKeywords.slice(0, 3).join(', ')})।`
        : language === 'kn'
        ? `ಪಾವತಿ ಕಾರಣದಲ್ಲಿ ಅನುಮಾನಾಸ್ಪದ ಪದಗಳು ಕಂಡುಬಂದಿವೆ (${matchedKeywords.slice(0, 3).join(', ')}).`
        : `Payment reason contains high-risk scam terms (${matchedKeywords.slice(0, 3).join(', ')}).`
    );
    ruleSeverityPoints += 20;
  }

  if (reputationMatch) {
    if (reputationMatch.status === 'Verified Warning' || reputationMatch.reportCount >= 3) {
      ruleTriggers.push(
        language === 'hi'
          ? `समीक्षित समुदाय की ${reputationMatch.reportCount} रिपोर्टों ने "${reputationMatch.identifier}" पर चेतावनी दी है।`
          : language === 'kn'
          ? `${reputationMatch.reportCount} ಪರಿಶೀಲಿತ ವರದಿಗಳು "${reputationMatch.identifier}" ವಿರುದ್ಧ ಎಚ್ಚರಿಕೆ ನೀಡಿವೆ.`
          : `Multiple reviewed community reports (${reputationMatch.reportCount}) flag "${reputationMatch.identifier}" for ${reputationMatch.category}.`
      );
      ruleSeverityPoints += 45;
    } else {
      ruleTriggers.push(
        language === 'hi'
          ? `इस आईडी पर ${reputationMatch.reportCount} असत्यापित रिपोर्ट ("${reputationMatch.status}") है। स्वयं पुष्टि करें।`
          : language === 'kn'
          ? `ಈ ಐಡಿ ಮೇಲೆ ${reputationMatch.reportCount} ದೃಢೀಕರಿಸದ ವರದಿ ("${reputationMatch.status}") ಇದೆ.`
          : `Identifier has ${reputationMatch.reportCount} unverified report(s) currently "${reputationMatch.status}". Verify independently.`
      );
      ruleSeverityPoints += 18;
    }
  }

  // 3. Simulated ML Risk Model (Logistic Regression-style weighted sum, scikit-learn ready)
  const mlFeatures: MlFeatureContribution[] = [
    { feature: 'OTP / PIN Requested', weight: 32, active: input.askedForOtpOrPin, impact: 0 },
    {
      feature: 'Authority Impersonation',
      weight: 22,
      active: input.callerClaimedAuthority !== 'none',
      impact: 0,
    },
    { feature: 'Secrecy Pressure', weight: 18, active: input.isSecrecyRequested, impact: 0 },
    {
      feature: 'Call Pressure + Urgency',
      weight: 16,
      active: input.isCallerPressuring || input.isUrgent,
      impact: 0,
    },
    { feature: 'UPI Collect Request', weight: 14, active: input.isCollectRequest, impact: 0 },
    { feature: 'Reputation Warning', weight: 24, active: Boolean(reputationMatch), impact: 0 },
    { feature: 'New Recipient', weight: 8, active: input.isNewRecipient, impact: 0 },
    { feature: 'Amount >= ₹5,000', weight: 9, active: input.amount >= 5000, impact: 0 },
    { feature: 'Suspicious Reason Keywords', weight: 12, active: matchedKeywords.length > 0, impact: 0 },
  ].map((f) => ({
    ...f,
    impact: f.active ? f.weight : 0,
  }));

  const rawMlSum = mlFeatures.reduce((sum, item) => sum + item.impact, 4);
  const mlSimulatedScore = Math.min(99, Math.max(5, rawMlSum));

  const riskScore = Math.min(99, Math.max(ruleSeverityPoints, mlSimulatedScore));

  // 4. Verdict resolution (Rule-based safety checks cannot be downgraded by ML)
  let verdict: RiskVerdict = 'GREEN';
  const hasCriticalRule =
    input.askedForOtpOrPin ||
    (input.callerClaimedAuthority !== 'none' && (input.isUrgent || input.isCallerPressuring)) ||
    input.isSecrecyRequested ||
    (reputationMatch !== null && reputationMatch.status === 'Verified Warning') ||
    (input.isCollectRequest && input.isCallerPressuring);

  if (hasCriticalRule || riskScore >= 60) {
    verdict = 'RED';
  } else if (ruleTriggers.length > 0 || riskScore >= 25) {
    verdict = 'AMBER';
  } else {
    verdict = 'GREEN';
  }

  const explanation = buildPayGuardExplanation(verdict, input, reputationMatch, language);
  const recommendedActions = buildRecommendedActions(verdict, input, language);

  return {
    verdict,
    riskScore,
    mlSimulatedScore,
    mlModelLabel: 'Simulated Risk Model (Demo Logistic Scoring · scikit-learn ready)',
    mlFeatureContributions: mlFeatures,
    ruleTriggers,
    reputationMatch,
    explanation,
    recommendedActions,
    disclaimer: getSafetyDisclaimer(language),
    input,
    checkedAt: new Date().toISOString(),
    source,
  };
}

function buildPayGuardExplanation(
  verdict: RiskVerdict,
  input: PayGuardInput,
  reputationMatch: ReputationRecord | null,
  language: LanguageCode
): string {
  if (verdict === 'RED') {
    if (language === 'hi') {
      if (input.askedForOtpOrPin) {
        return 'रुकें! किसी ने आपसे OTP या UPI PIN मांगा है। पैसे प्राप्त करने के लिए कभी भी OTP या PIN की आवश्यकता नहीं होती है। यह भुगतान न करें।';
      }
      if (input.callerClaimedAuthority !== 'none') {
        return 'रुकें! कोई व्यक्ति बैंक, पुलिस या सरकारी अधिकारी बनकर आपसे तुरंत पैसे भेजने के लिए कह रहा है। असली अधिकारी सत्यापन के लिए पैसे नहीं मांगते। यह भुगतान न करें।';
      }
      return 'रुकें! इस भुगतान में धोखाधड़ी के गंभीर संकेत मिले हैं। अभी पैसे न भेजें और अपने परिवार या बैंक के आधिकारिक नंबर पर बात करें।';
    }
    if (language === 'kn') {
      if (input.askedForOtpOrPin) {
        return 'ನಿಲ್ಲಿಸಿ! ಯಾರೋ ನಿಮ್ಮಿಂದ OTP ಅಥವಾ UPI PIN ಕೇಳುತ್ತಿದ್ದಾರೆ. ಹಣ ಪಡೆಯಲು OTP ಅಥವಾ PIN ಅಗತ್ಯವಿರುವುದಿಲ್ಲ. ದಯವಿಟ್ಟು ಈ ಪಾವತಿ ಮಾಡಬೇಡಿ.';
      }
      if (input.callerClaimedAuthority !== 'none') {
        return 'ನಿಲ್ಲಿಸಿ! ಬ್ಯಾಂಕ್, ಪೊಲೀಸ್ ಅಥವಾ ಸರ್ಕಾರಿ ಅಧಿಕಾರಿ ಎಂದು ಹೇಳಿಕೊಂಡು ತಕ್ಷಣ ಹಣ ಕಳುಹಿಸಲು ಕೇಳುತ್ತಿದ್ದಾರೆ. ಅಧಿಕಾರಿಗಳು ಖಾತೆ ಪರಿಶೀಲನೆಗೆ ಹಣ ಕೇಳುವುದಿಲ್ಲ. ಪಾವತಿಸಬೇಡಿ.';
      }
      return 'ನಿಲ್ಲಿಸಿ! ಈ ಪಾವತಿಯಲ್ಲಿ ವಂಚನೆಯ ಬಲವಾದ ಲಕ್ಷಣಗಳು ಕಂಡುಬಂದಿವೆ. ತಕ್ಷಣ ನಿಲ್ಲಿಸಿ ಮತ್ತು ಕುಟುಂಬ ಅಥವಾ ಬ್ಯಾಂಕ್ ಅಧಿಕೃತ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ ಪರಿಶೀಲಿಸಿ.';
    }

    if (input.askedForOtpOrPin) {
      return 'STOP! Someone asked for your OTP or UPI PIN. You NEVER need an OTP or PIN to receive money or verify an account. Do not share it and do not make this payment.';
    }
    if (input.callerClaimedAuthority !== 'none') {
      return 'STOP! Someone claiming to be a bank, police, or government official is asking you to transfer money urgently. Real officials do not ask you to send money to verify or protect your account. Do not make this payment. Contact your bank using its official number.';
    }
    if (reputationMatch?.status === 'Verified Warning') {
      return 'STOP! This UPI ID or phone number has multiple reviewed fraud warnings. Do not transfer money and disconnect the call immediately.';
    }
    return 'STOP! Multiple strong scam warning signs were detected (pressure, secrecy, or suspicious payment pattern). Do not pay now—hang up and verify with a trusted family member.';
  }

  if (verdict === 'AMBER') {
    if (language === 'hi') {
      return 'सावधान रहें: कुछ चेतावनी संकेत मिले हैं (जैसे नया प्राप्तकर्ता या बड़ी राशि)। पैसे भेजने से पहले दूसरे फोन नंबर से व्यक्ति की पहचान की पुष्टि करें।';
    }
    if (language === 'kn') {
      return 'ಎಚ್ಚರಿಕೆ: ಕೆಲವು ಎಚ್ಚರಿಕೆಯ ಚಿಹ್ನೆಗಳು ಕಂಡುಬಂದಿವೆ (ಹೊಸ ವ್ಯಕ್ತಿ ಅಥವಾ ದೊಡ್ಡ ಮೊತ್ತ). ಹಣ ಕಳುಹಿಸುವ ಮೊದಲು ದಯವಿಟ್ಟು ಸ್ವತಂತ್ರವಾಗಿ ಪರಿಶೀಲಿಸಿ.';
    }
    return 'Caution: Some warning signs were detected (such as a new payee, live phone call, or higher amount). Pause and verify the recipient independently before sending money.';
  }

  if (language === 'hi') {
    return 'कोई बड़ा चेतावनी संकेत नहीं मिला। हालांकि, यह भुगतान सुरक्षित होने की गारंटी नहीं देता है। कृपया पैसे भेजने से पहले प्राप्तकर्ता का नाम और विवरण स्वयं जांच लें।';
  }
  if (language === 'kn') {
    return 'ಪ್ರಮುಖ ಎಚ್ಚರಿಕೆಯ ಚಿಹ್ನೆಗಳು ಕಂಡುಬಂದಿಲ್ಲ. ಆದಾಗ್ಯೂ, ಇದು ಪಾವತಿ ಸುರಕ್ಷಿತವಾಗಿದೆ ಎಂದು ಖಾತರಿ ನೀಡುವುದಿಲ್ಲ. ದಯವಿಟ್ಟು ಸ್ವತಂತ್ರವಾಗಿ ಪರಿಶೀಲಿಸಿ.';
  }
  return 'No major warning signs were detected. However, this does not guarantee that the payment is safe. Please verify the recipient independently.';
}

function buildRecommendedActions(
  verdict: RiskVerdict,
  input: PayGuardInput,
  language: LanguageCode
): string[] {
  if (verdict === 'RED') {
    if (language === 'hi') {
      return [
        'तुरंत फोन कॉल काट दें और कोई भुगतान न करें।',
        'OTP, UPI PIN या पासवर्ड किसी के साथ साझा न करें।',
        'अपने बैंक के आधिकारिक नंबर (कार्ड के पीछे दिए गए) पर कॉल करके पुष्टि करें।',
        'यदि आपने पैसे खो दिए हैं, तो तुरंत 1930 पर कॉल करें।',
      ];
    }
    if (language === 'kn') {
      return [
        'ತಕ್ಷಣ ಫೋನ್ ಕರೆಯನ್ನು ಕಡಿತಗೊಳಿಸಿ ಮತ್ತು ಹಣ ಕಳುಹಿಸಬೇಡಿ.',
        'OTP, UPI PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಹಂಚಿಕೊಳ್ಳಬೇಡಿ.',
        'ಬ್ಯಾಂಕಿನ ಅಧಿಕೃತ ಸಂಖ್ಯೆಗೆ (ಕಾರ್ಡ್ ಹಿಂಭಾಗದಲ್ಲಿರುವ) ಕರೆ ಮಾಡಿ ಪರಿಶೀಲಿಸಿ.',
        'ಹಣ ಕಳೆದುಕೊಂಡಿದ್ದರೆ ತಕ್ಷಣ 1930 ಸಹಾಯವಾಣಿಗೆ ಕರೆ ಮಾಡಿ.',
      ];
    }
    return [
      'Hang up the phone call immediately and do NOT tap Pay.',
      'Never share your OTP, UPI PIN, or password with anyone.',
      'Call your bank on the official number printed on your debit card or passbook.',
      'Talk to a trusted family member before taking any action.',
    ];
  }

  if (verdict === 'AMBER') {
    if (language === 'hi') {
      return [
        'प्राप्तकर्ता को उसके पुराने, ज्ञात फोन नंबर पर कॉल करके पुष्टि करें।',
        'UPI ऐप में दिखाई देने वाला पूरा नाम जांचें।',
        'यदि कोई आपको जल्दी करने को कहे, तो रुक जाएं।',
      ];
    }
    if (language === 'kn') {
      return [
        'ಹಣ ಪಡೆಯುವವರನ್ನು ಅವರ ಪರಿಚಿತ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ ಖಚಿತಪಡಿಸಿಕೊಳ್ಳಿ.',
        'UPI ಆ್ಯಪ್‌ನಲ್ಲಿ ತೋರಿಸುವ ಹೆಸರನ್ನು ಸರಿಯಾಗಿ ಪರಿಶೀಲಿಸಿ.',
        'ಯಾರಾದರೂ ಅವಸರ ಮಾಡಿದರೆ ತಕ್ಷಣ ನಿಲ್ಲಿಸಿ.',
      ];
    }
    return [
      'Call the recipient back using a known, saved phone number to confirm.',
      'Check the verified banking name displayed inside your UPI app before entering your PIN.',
      input.isCollectRequest
        ? 'Remember: You only enter your UPI PIN to SEND money, never to receive money.'
        : 'Take your time—genuine businesses and relatives will wait while you verify.',
    ];
  }

  if (language === 'hi') {
    return [
      'UPI ऐप में प्राप्तकर्ता का नाम और राशि दोबारा जांचें।',
      'बिना जल्दी किए आराम से सत्यापित करें।',
    ];
  }
  if (language === 'kn') {
    return [
      'UPI ಆ್ಯಪ್‌ನಲ್ಲಿ ಹೆಸರು ಮತ್ತು ಮೊತ್ತವನ್ನು ಮತ್ತೊಮ್ಮೆ ಪರಿಶೀಲಿಸಿ.',
      'ಅವಸರ ಮಾಡದೆ ನಿಧಾನವಾಗಿ ಖಚಿತಪಡಿಸಿಕೊಳ್ಳಿ.',
    ];
  }
  return [
    'Confirm the recipient name shown in your UPI app matches who you intend to pay.',
    'Double-check the amount before proceeding.',
  ];
}

export function analyzeMessageRuleBased(
  rawMessage: string,
  language: LanguageCode = 'en'
): MessageAnalysisResult {
  const maskedPreview = maskSensitiveData(rawMessage);
  const text = rawMessage.trim();
  const lower = text.toLowerCase();

  const reasons: string[] = [];
  const highlightedPhrases: string[] = [];
  let riskScore = 10;

  const urlRegex =
    /(https?:\/\/[^\s]+|bit\.ly\/[^\s]+|tinyurl\.com\/[^\s]+|[a-z0-9-]+\.(?:xyz|top|tk|click|link|info)\b[^\s]*)/gi;
  const urls = text.match(urlRegex) || [];
  if (urls.length > 0) {
    const suspiciousUrls = urls.filter(
      (u) =>
        /bit\.ly|tinyurl|\.xyz|\.top|\.tk|\.click|kyc|update|verify|reward|claim|pay/i.test(u) ||
        !/^(https:\/\/)?(www\.)?(sbi\.co\.in|hdfcbank\.com|icicibank\.com|cybercrime\.gov\.in)/i.test(
          u
        )
    );
    if (suspiciousUrls.length > 0) {
      reasons.push(
        language === 'hi'
          ? `संदिग्ध या छोटा किया गया लिंक मिला (${suspiciousUrls[0]})।`
          : language === 'kn'
          ? `ಅನುಮಾನಾಸ್ಪದ ಅಥವಾ ಸಂಕ್ಷಿಪ್ತ ಲಿಂಕ್ ಕಂಡುಬಂದಿದೆ (${suspiciousUrls[0]}).`
          : `Contains suspicious or shortened link (${suspiciousUrls[0]}).`
      );
      highlightedPhrases.push(...suspiciousUrls);
      riskScore += 30;
    }
  }

  const scamChecks: Array<{
    pattern: RegExp;
    labels: Record<LanguageCode, string>;
    score: number;
  }> = [
    {
      pattern:
        /\b(kyc|pan\s*card|aadhaar)\s*(expire|suspend|block|update|pending|mandatory)\b|\bupdate\s*your\s*kyc\b/gi,
      labels: {
        en: 'Fake KYC / document update threat',
        hi: 'नकली KYC या दस्तावेज़ अपडेट की धमकी',
        kn: 'ನಕಲಿ KYC ಅಥವಾ ದಾಖಲೆ ಅಪ್‌ಡೇಟ್ ಬೆದರಿಕೆ',
      },
      score: 30,
    },
    {
      pattern:
        /\b(account|sim|card|electricity|power|connection)\s*(will\s*be\s*)?(blocked|suspended|deactivated|disconnected|closed)\b/gi,
      labels: {
        en: 'Account or utility disconnection threat',
        hi: 'खाता बंद करने या बिजली काटने की धमकी',
        kn: 'ಖಾತೆ ಅಥವಾ ವಿದ್ಯುತ್ ಸಂಪರ್ಕ ಕಡಿತದ ಬೆದರಿಕೆ',
      },
      score: 30,
    },
    {
      pattern:
        /\b(won|winner|lottery|prize|jackpot|lucky\s*draw|reward\s*of\s*(?:rs\.?|₹))\b/gi,
      labels: {
        en: 'Unrealistic lottery, prize, or reward claim',
        hi: 'अवास्तविक लॉटरी, इनाम या पुरस्कार का दावा',
        kn: 'ಅವಾಸ್ತವಿಕ ಲಾಟರಿ ಅಥವಾ ಬಹುಮಾನದ ಆಮಿಷ',
      },
      score: 35,
    },
    {
      pattern:
        /\b(urgent|immediately|within\s*\d+\s*(?:hours?|hrs?|minutes?|mins?)|today\s*only|tonight)\b/gi,
      labels: {
        en: 'High urgency or countdown deadline',
        hi: 'अत्यधिक जल्दबाज़ी या तुरंत समय-सीमा का दबाव',
        kn: 'ತೀವ್ರ ಅವಸರ ಅಥವಾ ಗಡುವಿನ ಒತ್ತಡ',
      },
      score: 18,
    },
    {
      pattern:
        /\b(call\s*(?:on|at)|helpline|customer\s*care)\s*[:\-]?\s*(?:\+91[\s-]?)?[6-9]\d{9}\b/gi,
      labels: {
        en: 'Asks to call an unverified 10-digit mobile number as customer care',
        hi: 'कस्टमर केयर बताकर किसी अनजान 10-अंकों के मोबाइल नंबर पर कॉल करने को कहा गया',
        kn: 'ಕಸ್ಟಮರ್ ಕೇರ್ ಹೆಸರಿನಲ್ಲಿ ಅಪರಿಚಿತ 10-ಅಂಕಿಯ ಮೊಬೈಲ್ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಲು ಕೇಳಿದೆ',
      },
      score: 25,
    },
    {
      pattern: /\b(share|send|verify|confirm)\s*(?:your\s*)?(otp|pin|cvv|password)\b/gi,
      labels: {
        en: 'Requests sensitive OTP, PIN, or password',
        hi: 'संवेदनशील OTP, PIN या पासवर्ड की मांग',
        kn: 'ಗೌಪ್ಯ OTP, PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಕೇಳಿದೆ',
      },
      score: 40,
    },
    {
      pattern: /\b(pay\s*now|processing\s*fee|registration\s*fee|unlock\s*prize|click\s*here)\b/gi,
      labels: {
        en: 'Asks to click an external link or pay a fee',
        hi: 'बाहरी लिंक पर क्लिक करने या शुल्क देने को कहा गया',
        kn: 'ಹೊರಗಿನ ಲಿಂಕ್ ಒತ್ತಲು ಅಥವಾ ಶುಲ್ಕ ಪಾವತಿಸಲು ಕೇಳಿದೆ',
      },
      score: 22,
    },
  ];

  for (const check of scamChecks) {
    const matches = text.match(check.pattern);
    if (matches && matches.length > 0) {
      reasons.push(check.labels[language]);
      highlightedPhrases.push(...matches.slice(0, 2));
      riskScore += check.score;
    }
  }

  const isOtpNotice =
    /\botp\b/i.test(lower) &&
    /(do not share|never share|valid for|is your|one time password)/i.test(lower) &&
    urls.length === 0;

  const isPromo =
    /(sale|discount|offer|%\s*off|unsubscribe|shop now|festival)/i.test(lower) &&
    !/blocked|suspended|disconnected|lottery|kyc/i.test(lower);

  const isBankAlert =
    /(debited|credited|a\/c|acct|upi\s*ref|available\s*bal|avl\s*bal)/i.test(lower) &&
    urls.length === 0 &&
    !/(blocked|kyc|call\s*[6-9]\d{9})/i.test(lower);

  let classification: MessageClassification = 'Genuine-looking Notification';
  let riskLevel: RiskVerdict = 'GREEN';

  if (riskScore >= 55) {
    classification = 'Potential Scam';
    riskLevel = 'RED';
  } else if (riskScore >= 28) {
    classification = 'Suspicious Message';
    riskLevel = 'AMBER';
  } else if (isOtpNotice) {
    classification = 'OTP Message';
    riskLevel = 'GREEN';
    reasons.push(
      language === 'hi'
        ? 'सामान्य OTP सूचना जिसमें कोड साझा न करने की चेतावनी दी गई है।'
        : language === 'kn'
        ? 'ಕೋಡ್ ಹಂಚಿಕೊಳ್ಳಬೇಡಿ ಎಂದು ಎಚ್ಚರಿಸುವ ಸಾಮಾನ್ಯ OTP ಸಂದೇಶ.'
        : 'Standard OTP alert reminding you not to share the code.'
    );
  } else if (isBankAlert) {
    classification = 'Bank Alert';
    riskLevel = 'GREEN';
    reasons.push(
      language === 'hi'
        ? 'बिना संदिग्ध लिंक के सामान्य बैंक लेन-देन सूचना जैसा दिखता है।'
        : language === 'kn'
        ? 'ಅನುಮಾನಾಸ್ಪದ ಲಿಂಕ್ ಇಲ್ಲದ ಸಾಮಾನ್ಯ ಬ್ಯಾಂಕ್ ವಹಿವಾಟು ಸೂಚನೆಯಂತೆ ಕಾಣುತ್ತದೆ.'
        : 'Looks like a standard transaction alert without suspicious links or pressure.'
    );
  } else if (isPromo) {
    classification = 'Promotional Message';
    riskLevel = 'GREEN';
    reasons.push(
      language === 'hi'
        ? 'प्रचार या विज्ञापन संदेश। उपयोगी न हो तो अनदेखा करें।'
        : language === 'kn'
        ? 'ಜಾಹೀರಾತು ಅಥವಾ ಪ್ರಚಾರದ ಸಂದೇಶ. ಅಗತ್ಯವಿಲ್ಲದಿದ್ದರೆ ನಿರ್ಲಕ್ಷಿಸಿ.'
        : 'Marketing or promotional message. Ignore if not relevant.'
    );
  } else {
    classification = 'Genuine-looking Notification';
    riskLevel = 'GREEN';
    reasons.push(
      language === 'hi'
        ? 'कोई स्पष्ट ठगी के शब्द या संदिग्ध लिंक नहीं मिले।'
        : language === 'kn'
        ? 'ಯಾವುದೇ ಸ್ಪಷ್ಟ ವಂಚನೆ ಪದಗಳು ಅಥವಾ ಲಿಂಕ್‌ಗಳು ಕಂಡುಬಂದಿಲ್ಲ.'
        : 'No obvious scam phrases or suspicious links detected.'
    );
  }

  const finalScore = Math.min(99, Math.max(8, riskScore));

  let simpleExplanation = '';
  let recommendedAction = '';

  if (riskLevel === 'RED') {
    if (language === 'hi') {
      simpleExplanation =
        'यह संदेश संभावित धोखाधड़ी (स्कैम) लगता है। इसमें आपको डराने, लालच देने या संदिग्ध लिंक पर क्लिक करने के लिए कहा गया है।';
      recommendedAction = 'इस लिंक पर क्लिक न करें और न ही दिए गए नंबर पर कॉल करें। इसे डिलीट करें।';
    } else if (language === 'kn') {
      simpleExplanation =
        'ಈ ಸಂದೇಶವು ವಂಚನೆಯಂತೆ ಕಾಣುತ್ತಿದೆ. ಭಯ ಹುಟ್ಟಿಸಲು, ಬಹುಮಾನದ ಆಸೆ ತೋರಿಸಲು ಅಥವಾ ಅನುಮಾನಾಸ್ಪದ ಲಿಂಕ್ ಒತ್ತಲು ಕೇಳುತ್ತಿದೆ.';
      recommendedAction = 'ಈ ಲಿಂಕ್ ಮೇಲೆ ಕ್ಲಿಕ್ ಮಾಡಬೇಡಿ ಮತ್ತು ಈ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಬೇಡಿ. ಸಂದೇಶವನ್ನು ಅಳಿಸಿ.';
    } else {
      simpleExplanation =
        'This message shows strong signs of a scam. It uses urgency, threats, fake rewards, or a suspicious link to trick you into paying or sharing personal details.';
      recommendedAction =
        'Do NOT click any link, do NOT call the mobile number inside the message, and delete it.';
    }
  } else if (riskLevel === 'AMBER') {
    if (language === 'hi') {
      simpleExplanation =
        'यह संदेश संदिग्ध लगता है। इसमें कोई लिंक या अज्ञात मोबाइल नंबर हो सकता है। बिना पुष्टि किए भरोसा न करें।';
      recommendedAction = 'असली बैंक ऐप या आधिकारिक वेबसाइट से सीधे जांच करें।';
    } else if (language === 'kn') {
      simpleExplanation =
        'ಈ ಸಂದೇಶದಲ್ಲಿ ಕೆಲವು ಅನುಮಾನಾಸ್ಪದ ಅಂಶಗಳಿವೆ. ದೃಢೀಕರಿಸದೆ ನಂಬಬೇಡಿ.';
      recommendedAction = 'ನಿಮ್ಮ ಬ್ಯಾಂಕಿನ ಅಧಿಕೃತ ಆ್ಯಪ್ ಅಥವಾ ವೆಬ್‌ಸೈಟ್ ಮೂಲಕ ಪರಿಶೀಲಿಸಿ.';
    } else {
      simpleExplanation =
        'This message contains unusual elements such as an unverified link or urgent request. Treat it with caution until confirmed independently.';
      recommendedAction =
        'Open your official bank or service app directly rather than using any link or phone number in this message.';
    }
  } else {
    if (language === 'hi') {
      simpleExplanation =
        'यह एक सामान्य सूचना या OTP संदेश जैसा दिखता है। फिर भी अपना OTP या PIN कभी किसी को न बताएं।';
      recommendedAction = 'यदि आपने यह लेन-देन नहीं किया है, तो अपने बैंक की आधिकारिक हेल्पलाइन से जांच करें।';
    } else if (language === 'kn') {
      simpleExplanation =
        'ಇದು ಸಾಮಾನ್ಯ ಬ್ಯಾಂಕ್ ಅಥವಾ OTP ಸಂದೇಶದಂತೆ ಕಾಣುತ್ತದೆ. ಆದರೂ ನಿಮ್ಮ OTP ಅಥವಾ PIN ಅನ್ನು ಯಾರಿಗೂ ಹೇಳಬೇಡಿ.';
      recommendedAction = 'ನೀವು ಈ ವಹಿವಾಟು ಮಾಡದಿದ್ದರೆ, ಬ್ಯಾಂಕಿನ ಅಧಿಕೃತ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ ಪರಿಶೀಲಿಸಿ.';
    } else {
      simpleExplanation = isOtpNotice
        ? 'This is a standard OTP message. Remember: never read this code aloud to anyone on a call.'
        : 'No major scam signs were found in this message. However, always stay alert and never share OTPs or PINs.';
      recommendedAction =
        'No action needed unless you did not initiate this transaction—in that case, call your bank directly.';
    }
  }

  return {
    classification,
    riskLevel,
    riskScore: finalScore,
    reasons: reasons.length > 0 ? reasons : ['No suspicious indicators found.'],
    highlightedPhrases: Array.from(new Set(highlightedPhrases)),
    recommendedAction,
    simpleExplanation,
    maskedPreview,
    aiEnhanced: false,
    analyzedAt: new Date().toISOString(),
  };
}
