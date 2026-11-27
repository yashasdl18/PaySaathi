import { ParsedUpiQr } from '../types/paysaathi';

const SUSPICIOUS_QR_TERMS = [
  'kyc',
  'lottery',
  'prize',
  'winner',
  'claim',
  'refund',
  'cashback',
  'customs',
  'arrest',
  'urgent',
  'verify',
  'block',
  'unblock',
  'reward',
];

const UPI_ID_REGEX = /^[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z]{2,64}$/;

export function isValidUpiId(upiId: string): boolean {
  return UPI_ID_REGEX.test(upiId.trim());
}

export function maskUpiId(upiId: string): string {
  const trimmed = upiId.trim();
  const [userPart, domain] = trimmed.split('@');
  if (!userPart || !domain) return trimmed;
  if (userPart.length <= 3) return `${userPart[0] || '*'}***@${domain}`;
  return `${userPart.slice(0, 3)}***@${domain}`;
}

export function parseUpiQrPayload(rawPayload: string): ParsedUpiQr {
  const raw = rawPayload.trim();
  const validationIssues: string[] = [];
  const suspiciousIndicators: string[] = [];

  if (!raw) {
    return {
      rawPayload: raw,
      isValidUpi: false,
      validationIssues: ['QR code payload is empty.'],
      suspiciousIndicators: [],
      payeeAddress: '',
      payeeName: '',
      amountFixed: false,
      currency: 'INR',
    };
  }

  // Reject web URLs disguised as payment QRs
  if (/^https?:\/\//i.test(raw)) {
    return {
      rawPayload: raw,
      isValidUpi: false,
      validationIssues: [
        'This QR code contains a website link instead of a standard UPI payment code (upi://pay).',
      ],
      suspiciousIndicators: [
        'Phishing risk: Website QR codes can open fake banking or KYC pages. Do not open unknown links.',
      ],
      payeeAddress: '',
      payeeName: 'External Website QR',
      amountFixed: false,
      currency: 'INR',
    };
  }

  if (!raw.toLowerCase().startsWith('upi://pay')) {
    return {
      rawPayload: raw,
      isValidUpi: false,
      validationIssues: [
        'Unsupported QR format. A standard UPI QR code must start with "upi://pay".',
      ],
      suspiciousIndicators: [],
      payeeAddress: '',
      payeeName: '',
      amountFixed: false,
      currency: 'INR',
    };
  }

  let params: URLSearchParams;
  try {
    const queryIndex = raw.indexOf('?');
    params = new URLSearchParams(queryIndex >= 0 ? raw.slice(queryIndex + 1) : '');
  } catch {
    return {
      rawPayload: raw,
      isValidUpi: false,
      validationIssues: ['Could not read parameters from this UPI QR code.'],
      suspiciousIndicators: [],
      payeeAddress: '',
      payeeName: '',
      amountFixed: false,
      currency: 'INR',
    };
  }

  const pa = (params.get('pa') || '').trim();
  const pn = (params.get('pn') || '').trim();
  const mc = (params.get('mc') || '').trim() || undefined;
  const amStr = (params.get('am') || '').trim();
  const cu = (params.get('cu') || 'INR').trim().toUpperCase();
  const tn = (params.get('tn') || '').trim() || undefined;
  const tr = (params.get('tr') || '').trim() || undefined;

  if (!pa) {
    validationIssues.push('Missing payee UPI ID (pa) in QR code.');
  } else if (!isValidUpiId(pa)) {
    validationIssues.push(`Payee UPI ID "${pa}" does not match standard UPI format.`);
  }

  if (!pn) {
    suspiciousIndicators.push('QR code does not display a payee name (pn). Verify carefully.');
  }

  let parsedAmount: number | undefined;
  let amountFixed = false;
  if (amStr) {
    const num = Number(amStr);
    if (Number.isNaN(num) || num <= 0) {
      validationIssues.push(`Invalid encoded amount "${amStr}" in QR code.`);
    } else {
      parsedAmount = num;
      amountFixed = true;
      if (num >= 10000) {
        suspiciousIndicators.push(
          `QR code pre-fills a large amount (₹${num.toLocaleString('en-IN')}). Verify before authorizing.`
        );
      }
    }
  }

  if (cu && cu !== 'INR') {
    validationIssues.push(`Unsupported currency "${cu}". Only INR is supported.`);
  }

  const combinedText = `${pa} ${pn} ${tn || ''}`.toLowerCase();
  const matchedKeywords = SUSPICIOUS_QR_TERMS.filter((kw) =>
    combinedText.includes(kw)
  );
  if (matchedKeywords.length > 0) {
    suspiciousIndicators.push(
      `QR text contains high-risk scam keywords (${matchedKeywords.join(', ')}). Never scan a QR code to receive money or claim prizes.`
    );
  }

  return {
    rawPayload: raw,
    isValidUpi: validationIssues.length === 0,
    validationIssues,
    suspiciousIndicators,
    payeeAddress: pa,
    payeeName: pn || pa || 'Unknown Recipient',
    merchantCode: mc,
    amount: parsedAmount,
    amountFixed,
    currency: cu || 'INR',
    note: tn,
    transactionRef: tr,
  };
}
