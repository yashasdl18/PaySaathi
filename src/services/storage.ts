import {
  INITIAL_ACTIVITIES,
  INITIAL_FRAUD_REPORTS,
  INITIAL_REPUTATION_DB,
} from '../data/demoData';
import {
  INITIAL_BANK_ACCOUNTS,
  INITIAL_SAVED_RECIPIENTS,
  INITIAL_TRANSACTIONS,
} from '../data/paymentDemoData';
import {
  ActivityRecord,
  FraudReportItem,
  LinkedBankAccount,
  PaymentTransaction,
  ReputationRecord,
  SafetyKitEvidence,
  SavedRecipient,
  ScamGymHistoryItem,
  UserProfile,
  UserSettings,
} from '../types/paysaathi';

const KEYS = {
  PROFILE: 'paysaathi_profile_v1',
  SETTINGS: 'paysaathi_settings_v1',
  ACTIVITIES: 'paysaathi_activities_v1',
  REPORTS: 'paysaathi_reports_v1',
  REPUTATION: 'paysaathi_reputation_v1',
  EVIDENCE: 'paysaathi_safety_evidence_v1',
  GYM_HISTORY: 'paysaathi_scam_gym_history_v1',
  GYM_PROGRESS: 'paysaathi_scam_gym_progress_v1',
  BANK_ACCOUNTS: 'paysaathi_bank_accounts_v1',
  SAVED_RECIPIENTS: 'paysaathi_saved_recipients_v1',
  TRANSACTIONS: 'paysaathi_transactions_v1',
};

export const DEFAULT_PROFILE: UserProfile = {
  name: 'Ramesh Sharma',
  preferredLanguage: 'en',
  emergencyContactName: 'Priya Sharma (Daughter)',
  emergencyContactPhone: '',
};

export const DEFAULT_SETTINGS: UserSettings = {
  language: 'en',
  textScale: 'large',
  voiceAssistance: true,
  speechSpeed: 'normal',
  highContrast: false,
  scamAlertReminders: true,
  saathiSimpleMode: true,
};

export const DEFAULT_EVIDENCE: SafetyKitEvidence = {
  incidentDescription: '',
  suspectedCallerNumber: '',
  suspectedUpiId: '',
  transactionId: '',
  amount: '',
  dateTime: '',
  notes: '',
  checklist: {
    stoppedContact: false,
    securedPinOtp: false,
    savedScreenshots: false,
    notedTransactionId: false,
    calledBank: false,
    called1930: false,
    visitedPortal: false,
  },
};

function safeRead<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function safeWrite<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // ignore storage quota errors
  }
}

export const storage = {
  getProfile: (): UserProfile => safeRead(KEYS.PROFILE, DEFAULT_PROFILE),
  saveProfile: (p: UserProfile) => safeWrite(KEYS.PROFILE, p),

  getSettings: (): UserSettings => safeRead(KEYS.SETTINGS, DEFAULT_SETTINGS),
  saveSettings: (s: UserSettings) => safeWrite(KEYS.SETTINGS, s),

  getActivities: (): ActivityRecord[] => safeRead(KEYS.ACTIVITIES, INITIAL_ACTIVITIES),
  saveActivities: (a: ActivityRecord[]) => safeWrite(KEYS.ACTIVITIES, a),

  getReports: (): FraudReportItem[] => safeRead(KEYS.REPORTS, INITIAL_FRAUD_REPORTS),
  saveReports: (r: FraudReportItem[]) => safeWrite(KEYS.REPORTS, r),

  getReputationDb: (): ReputationRecord[] => safeRead(KEYS.REPUTATION, INITIAL_REPUTATION_DB),
  saveReputationDb: (db: ReputationRecord[]) => safeWrite(KEYS.REPUTATION, db),

  getEvidence: (): SafetyKitEvidence => safeRead(KEYS.EVIDENCE, DEFAULT_EVIDENCE),
  saveEvidence: (ev: SafetyKitEvidence) => safeWrite(KEYS.EVIDENCE, ev),

  getGymHistory: (): ScamGymHistoryItem[] => safeRead(KEYS.GYM_HISTORY, []),
  saveGymHistory: (h: ScamGymHistoryItem[]) => safeWrite(KEYS.GYM_HISTORY, h),

  getGymCompletedIds: (): string[] => safeRead(KEYS.GYM_PROGRESS, []),
  saveGymCompletedIds: (ids: string[]) => safeWrite(KEYS.GYM_PROGRESS, ids),

  getBankAccounts: (): LinkedBankAccount[] =>
    safeRead(KEYS.BANK_ACCOUNTS, INITIAL_BANK_ACCOUNTS),
  saveBankAccounts: (accounts: LinkedBankAccount[]) =>
    safeWrite(KEYS.BANK_ACCOUNTS, accounts),

  getSavedRecipients: (): SavedRecipient[] =>
    safeRead(KEYS.SAVED_RECIPIENTS, INITIAL_SAVED_RECIPIENTS),
  saveSavedRecipients: (recipients: SavedRecipient[]) =>
    safeWrite(KEYS.SAVED_RECIPIENTS, recipients),

  getTransactions: (): PaymentTransaction[] =>
    safeRead(KEYS.TRANSACTIONS, INITIAL_TRANSACTIONS),
  saveTransactions: (txs: PaymentTransaction[]) =>
    safeWrite(KEYS.TRANSACTIONS, txs),
};
