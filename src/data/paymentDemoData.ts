import {
  LinkedBankAccount,
  PaymentTransaction,
  SavedRecipient,
} from '../types/paysaathi';

export const INITIAL_BANK_ACCOUNTS: LinkedBankAccount[] = [
  {
    id: 'bank-1',
    bankName: 'State Bank of India',
    maskedAccountNumber: '•••• •••• 4821',
    accountType: 'Pension',
    upiHandle: 'ramesh.sharma@oksbi',
    status: 'Active (Demo)',
    isPreferred: true,
    linkedAt: '2026-11-10',
    isDemo: true,
  },
  {
    id: 'bank-2',
    bankName: 'Canara Bank',
    maskedAccountNumber: '•••• •••• 7734',
    accountType: 'Savings',
    upiHandle: 'ramesh.pension@okcanara',
    status: 'Active (Demo)',
    isPreferred: false,
    linkedAt: '2026-11-15',
    isDemo: true,
  },
];

export const INITIAL_SAVED_RECIPIENTS: SavedRecipient[] = [
  {
    id: 'rec-1',
    displayName: 'Mahesh Dairy',
    upiId: 'mahesh.dairy@okaxis',
    phoneNumber: '9845011122',
    description: 'Daily milk & curd delivery',
    createdAt: '2026-10-12',
  },
  {
    id: 'rec-2',
    displayName: 'City Medicos Pharmacy',
    upiId: 'city.medicos@ybl',
    phoneNumber: '9845022233',
    description: 'Monthly BP & diabetes medicines',
    createdAt: '2026-10-18',
  },
  {
    id: 'rec-3',
    displayName: 'Priya Sharma (Daughter)',
    upiId: 'priya.sharma@okhdfcbank',
    phoneNumber: '9845033344',
    description: 'Family emergency contact',
    createdAt: '2026-10-05',
  },
];

export const INITIAL_TRANSACTIONS: PaymentTransaction[] = [
  {
    id: 'tx-demo-1',
    referenceId: 'PS-DEMO-781420',
    recipientName: 'Mahesh Dairy',
    upiId: 'mahesh.dairy@okaxis',
    maskedUpiId: 'mah***@okaxis',
    amount: 1450,
    note: 'November milk bill',
    bankAccountId: 'bank-1',
    bankSummary: 'State Bank of India (•••• •••• 4821)',
    method: 'Saved Contact',
    status: 'Successful',
    verdict: 'GREEN',
    riskScore: 8,
    safetySummary: 'No major warning signs detected. Verified known dairy vendor.',
    warningIndicators: [],
    providerUsed: 'DemoPaymentService',
    createdAt: '2026-11-26T08:35:00Z',
    isDemo: true,
  },
  {
    id: 'tx-demo-2',
    referenceId: 'PS-DEMO-659103',
    recipientName: 'City Medicos Pharmacy',
    upiId: 'city.medicos@ybl',
    maskedUpiId: 'cit***@ybl',
    amount: 820,
    note: 'Medicine refill',
    bankAccountId: 'bank-1',
    bankSummary: 'State Bank of India (•••• •••• 4821)',
    method: 'QR Scan',
    status: 'Pending',
    verdict: 'GREEN',
    riskScore: 12,
    safetySummary: 'Standard merchant QR verified. Status awaiting confirmation.',
    warningIndicators: [],
    qrDerivedInfo: {
      merchantCode: '5912',
      transactionRef: 'MED-8841',
      amountFixed: true,
    },
    providerUsed: 'DemoPaymentService',
    createdAt: '2026-11-26T11:20:00Z',
    isDemo: true,
  },
  {
    id: 'tx-demo-3',
    referenceId: 'PS-DEMO-512009',
    recipientName: 'SBI Verification Desk',
    upiId: 'kyc.verify@okicici',
    maskedUpiId: 'kyc***@okicici',
    amount: 9500,
    note: 'Urgent KYC update',
    bankAccountId: 'bank-1',
    bankSummary: 'State Bank of India (•••• •••• 4821)',
    method: 'UPI ID',
    status: 'Cancelled',
    verdict: 'RED',
    riskScore: 99,
    safetySummary:
      'Strong scam warning triggered (fake bank impersonation + reported UPI + urgency). Payment safely cancelled by user.',
    warningIndicators: [
      'Previously reported UPI ID (Verified Warning)',
      'Authority impersonation & urgency',
    ],
    providerUsed: 'DemoPaymentService',
    createdAt: '2026-11-24T15:10:00Z',
    isDemo: true,
  },
];

export interface DemoQrSample {
  id: string;
  label: string;
  badge: string;
  payload: string;
}

export const DEMO_QR_SAMPLES: DemoQrSample[] = [
  {
    id: 'qr-dairy',
    label: 'Mahesh Dairy (Editable Amount)',
    badge: 'Normal Merchant QR',
    payload: 'upi://pay?pa=mahesh.dairy@okaxis&pn=Mahesh%20Dairy&cu=INR&tn=Monthly%20Milk%20Bill&mc=5411',
  },
  {
    id: 'qr-pharmacy',
    label: 'City Medicos (Fixed ₹820)',
    badge: 'Fixed Amount QR',
    payload: 'upi://pay?pa=city.medicos@ybl&pn=City%20Medicos%20Pharmacy&am=820&cu=INR&tn=Medicine%20Bill&mc=5912&tr=MED202611',
  },
  {
    id: 'qr-scam-kyc',
    label: 'Suspicious KYC / Prize QR',
    badge: 'RED Warning Test',
    payload: 'upi://pay?pa=kyc.verify@okicici&pn=Urgent%20KYC%20Prize%20Claim&am=9500&cu=INR&tn=Verify%20KYC%20Urgent',
  },
  {
    id: 'qr-phishing-url',
    label: 'Fake Website Link QR',
    badge: 'Invalid / Phishing',
    payload: 'https://bit.ly/fake-bank-kyc-update',
  },
];
