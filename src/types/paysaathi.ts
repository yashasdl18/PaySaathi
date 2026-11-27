export type LanguageCode = 'en' | 'hi' | 'kn';

export type NavTab =
  | 'dashboard'
  | 'pay-guard'
  | 'message-explainer'
  | 'scam-gym'
  | 'safety-kit'
  | 'fraud-report'
  | 'activity'
  | 'settings'
  | 'scan-pay'
  | 'send-money'
  | 'bank-accounts'
  | 'payment-history'
  | 'saved-recipients';

export type RiskVerdict = 'GREEN' | 'AMBER' | 'RED';

export type AuthorityType =
  | 'none'
  | 'bank'
  | 'police'
  | 'government'
  | 'electricity'
  | 'other';

export interface PayGuardInput {
  recipientName: string;
  recipientIdentifier: string; // UPI ID or phone number
  amount: number;
  reason: string;
  isNewRecipient: boolean;
  isOnPhoneCall: boolean;
  isCallerPressuring: boolean;
  isUrgent: boolean;
  isSecrecyRequested: boolean;
  callerClaimedAuthority: AuthorityType;
  askedForOtpOrPin: boolean;
  isCollectRequest: boolean;
}

export interface ReputationRecord {
  id: string;
  identifier: string;
  type: 'upi' | 'phone' | 'website' | 'message';
  reportCount: number;
  status: 'Submitted' | 'Under Review' | 'Reviewed' | 'Verified Warning';
  category: string;
  summary: string;
  lastReportedAt: string;
}

export interface MlFeatureContribution {
  feature: string;
  weight: number;
  active: boolean;
  impact: number;
}

export interface PayGuardResult {
  verdict: RiskVerdict;
  riskScore: number; // 0-100 informational score
  mlSimulatedScore: number; // 0-100 simulated ML score
  mlModelLabel: string;
  mlFeatureContributions: MlFeatureContribution[];
  ruleTriggers: string[];
  reputationMatch: ReputationRecord | null;
  explanation: string;
  recommendedActions: string[];
  disclaimer: string;
  input: PayGuardInput;
  checkedAt: string;
  source: 'hybrid-server' | 'local-rule-engine';
}

export type MessageClassification =
  | 'Bank Alert'
  | 'OTP Message'
  | 'Promotional Message'
  | 'Genuine-looking Notification'
  | 'Suspicious Message'
  | 'Potential Scam';

export interface MaskingSummary {
  maskedText: string;
  maskedCount: number;
  categories: string[];
}

export interface MessageAnalysisResult {
  classification: MessageClassification;
  riskLevel: RiskVerdict;
  riskScore: number;
  reasons: string[];
  highlightedPhrases: string[];
  recommendedAction: string;
  simpleExplanation: string;
  maskedPreview: MaskingSummary;
  aiEnhanced: boolean;
  analyzedAt: string;
}

export interface ScamGymChoice {
  id: string;
  label: string;
  isSafe: boolean;
  points: number;
  virtualMoneyDelta: number; // 0 if safe, negative if lost in sandbox
  feedback: string;
}

export interface ScamGymScenario {
  id: string;
  number: number;
  title: string;
  category: string;
  channel: 'Phone Call' | 'SMS / WhatsApp' | 'UPI App' | 'QR Code';
  fakeSender: string;
  amountAtRisk: number;
  story: string;
  promptQuestion: string;
  choices: ScamGymChoice[];
  correctActionSummary: string;
}

export interface ScamGymHistoryItem {
  id: string;
  completedAt: string;
  score: number;
  maxScore: number;
  scenariosCompleted: number;
  virtualBalanceSaved: number;
}

export interface SafetyKitEvidence {
  incidentDescription: string;
  suspectedCallerNumber: string;
  suspectedUpiId: string;
  transactionId: string;
  amount: string;
  dateTime: string;
  notes: string;
  checklist: {
    stoppedContact: boolean;
    securedPinOtp: boolean;
    savedScreenshots: boolean;
    notedTransactionId: boolean;
    calledBank: boolean;
    called1930: boolean;
    visitedPortal: boolean;
  };
}

export type ReportType =
  | 'Suspicious UPI ID'
  | 'Suspicious Phone Number'
  | 'Suspicious Message'
  | 'Fraudulent Payment Request'
  | 'Fake Caller'
  | 'Scam Website';

export interface FraudReportItem {
  id: string;
  reportType: ReportType;
  identifier: string;
  description: string;
  incidentDate: string;
  amount?: string;
  evidenceFileName?: string;
  status: 'Submitted' | 'Under Review' | 'Reviewed' | 'Warning (Multiple Reports)';
  createdAt: string;
  isLocalDemo: boolean;
}

export type ActivityType =
  | 'Payment Safety Check'
  | 'Message Analysis'
  | 'Scam Gym'
  | 'Fraud Report'
  | 'Safety Kit'
  | 'Demo Payment';

export interface ActivityRecord {
  id: string;
  type: ActivityType;
  title: string;
  summary: string;
  timestamp: string;
  status: string;
  verdict?: RiskVerdict;
  details: Record<string, string | number | string[]>;
}

export type TextScale = 'normal' | 'large' | 'xlarge';
export type SpeechSpeed = 'slow' | 'normal' | 'fast';

export interface UserProfile {
  name: string;
  preferredLanguage: LanguageCode;
  emergencyContactName: string;
  emergencyContactPhone: string;
}

export interface UserSettings {
  language: LanguageCode;
  textScale: TextScale;
  voiceAssistance: boolean;
  speechSpeed: SpeechSpeed;
  highContrast: boolean;
  scamAlertReminders: boolean;
  saathiSimpleMode: boolean;
}

export interface SaathiMessage {
  id: string;
  sender: 'user' | 'saathi';
  text: string;
  timestamp: string;
  modeNote?: string;
}

// --- Advanced UPI Payment Integration Types ---

export interface LinkedBankAccount {
  id: string;
  bankName: string;
  maskedAccountNumber: string; // Always masked, e.g. "•••• •••• 4821"
  accountType: 'Savings' | 'Pension' | 'Current';
  upiHandle: string;
  status: 'Active (Demo)' | 'Verification Pending (Demo)';
  isPreferred: boolean;
  linkedAt: string;
  isDemo: boolean;
}

export interface SavedRecipient {
  id: string;
  displayName: string;
  upiId: string;
  phoneNumber?: string;
  description?: string;
  createdAt: string;
}

export interface ParsedUpiQr {
  rawPayload: string;
  isValidUpi: boolean;
  validationIssues: string[];
  suspiciousIndicators: string[];
  payeeAddress: string;
  payeeName: string;
  merchantCode?: string;
  amount?: number;
  amountFixed: boolean;
  currency: string;
  note?: string;
  transactionRef?: string;
}

export type PaymentStatus =
  | 'Initiated'
  | 'Awaiting Authorization'
  | 'Pending'
  | 'Successful'
  | 'Failed'
  | 'Cancelled'
  | 'Unknown';

export type PaymentMethodType =
  | 'QR Scan'
  | 'UPI ID'
  | 'Phone Number'
  | 'Saved Contact';

export type PaymentProviderKind =
  | 'DemoPaymentService'
  | 'UpiIntentService'
  | 'AuthorizedProviderService';

export interface PaymentTransaction {
  id: string;
  referenceId: string;
  recipientName: string;
  upiId: string;
  maskedUpiId: string;
  amount: number;
  note: string;
  bankAccountId: string;
  bankSummary: string;
  method: PaymentMethodType;
  status: PaymentStatus;
  verdict: RiskVerdict;
  riskScore: number;
  safetySummary: string;
  warningIndicators: string[];
  qrDerivedInfo?: {
    merchantCode?: string;
    transactionRef?: string;
    amountFixed?: boolean;
  };
  providerUsed: PaymentProviderKind;
  createdAt: string;
  isDemo: boolean;
}

export interface SendMoneyDraft {
  method: PaymentMethodType;
  recipientName: string;
  upiId: string;
  phoneNumber?: string;
  amount?: number;
  amountFixed?: boolean;
  note?: string;
  qrParsed?: ParsedUpiQr;
}
