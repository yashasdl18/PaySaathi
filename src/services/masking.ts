import { MaskingSummary } from '../types/paysaathi';

/**
 * Masks sensitive personal and banking details (OTPs, phone numbers,
 * bank account/card numbers, PIN mentions, Aadhaar numbers) before sending
 * message text to any external AI service or saving summaries.
 */
export function maskSensitiveData(rawText: string): MaskingSummary {
  if (!rawText) {
    return { maskedText: '', maskedCount: 0, categories: [] };
  }

  let masked = rawText;
  let maskedCount = 0;
  const categories = new Set<string>();

  // 1. Mask 4-8 digit OTP or PIN values explicitly preceded by OTP/PIN/code keywords
  masked = masked.replace(
    /\b(otp|pin|mpin|upi\s*pin|cvv|passcode|code)\s*(?:is|:|-|=)?\s*(\d{4,8})\b/gi,
    (_match, label) => {
      maskedCount += 1;
      categories.add('OTP / PIN');
      return `${label} [MASKED]`;
    }
  );

  // 2. Mask 12-19 digit card/account/Aadhaar numbers (with optional spaces or hyphens)
  masked = masked.replace(/\b(?:\d[ -]?){12,19}\b/g, (match) => {
    const digitsOnly = match.replace(/\D/g, '');
    if (digitsOnly.length >= 12) {
      maskedCount += 1;
      categories.add('Account / Card Number');
      return '[ACCOUNT-OR-CARD-MASKED]';
    }
    return match;
  });

  // 3. Mask Indian phone numbers (+91 / 0 / 10-digit starting 6-9)
  masked = masked.replace(/(?:\+91[\s-]?)?\b[6-9]\d{9}\b/g, () => {
    maskedCount += 1;
    categories.add('Phone Number');
    return '[PHONE-MASKED]';
  });

  // 4. Mask masked/partial account patterns like XX1234 or A/c 123456
  masked = masked.replace(
    /\b(a\/c|acct|account)\s*(?:no\.?|number|#)?\s*[:\-]?\s*[xX*]*\d{4,12}\b/gi,
    (_match, label) => {
      maskedCount += 1;
      categories.add('Account Reference');
      return `${label} [MASKED]`;
    }
  );

  return {
    maskedText: masked,
    maskedCount,
    categories: Array.from(categories),
  };
}
