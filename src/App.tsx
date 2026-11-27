import { useEffect, useState } from 'react';
import { ActivityView } from './components/ActivityView';
import { BankAccountsView } from './components/BankAccountsView';
import { DashboardView } from './components/DashboardView';
import { EmergencyModal } from './components/EmergencyModal';
import { FraudReportView } from './components/FraudReportView';
import { Layout } from './components/Layout';
import { MessageExplainerView } from './components/MessageExplainerView';
import { PayGuardView } from './components/PayGuardView';
import { PaymentHistoryView } from './components/PaymentHistoryView';
import { ReceiptModal } from './components/ReceiptModal';
import { SaathiAssistant } from './components/SaathiAssistant';
import { SafetyKitView } from './components/SafetyKitView';
import { SavedRecipientsView } from './components/SavedRecipientsView';
import { ScanPayView } from './components/ScanPayView';
import { ScamGymView } from './components/ScamGymView';
import { SendMoneyView } from './components/SendMoneyView';
import { SettingsView } from './components/SettingsView';
import { TRANSLATIONS } from './i18n/translations';
import { storage } from './services/storage';
import {
  ActivityRecord,
  FraudReportItem,
  LanguageCode,
  LinkedBankAccount,
  NavTab,
  PaymentTransaction,
  ReputationRecord,
  SafetyKitEvidence,
  SavedRecipient,
  ScamGymHistoryItem,
  SendMoneyDraft,
  UserProfile,
  UserSettings,
} from './types/paysaathi';

export default function App() {
  const [activeTab, setActiveTab] = useState<NavTab>('dashboard');
  const [profile, setProfile] = useState<UserProfile>(() => storage.getProfile());
  const [settings, setSettings] = useState<UserSettings>(() => storage.getSettings());
  const [activities, setActivities] = useState<ActivityRecord[]>(() =>
    storage.getActivities()
  );
  const [reports, setReports] = useState<FraudReportItem[]>(() =>
    storage.getReports()
  );
  const [reputationDb, setReputationDb] = useState<ReputationRecord[]>(() =>
    storage.getReputationDb()
  );
  const [evidence, setEvidence] = useState<SafetyKitEvidence>(() =>
    storage.getEvidence()
  );
  const [gymCompletedIds, setGymCompletedIds] = useState<string[]>(() =>
    storage.getGymCompletedIds()
  );
  const [gymHistory, setGymHistory] = useState<ScamGymHistoryItem[]>(() =>
    storage.getGymHistory()
  );
  const [bankAccounts, setBankAccounts] = useState<LinkedBankAccount[]>(() =>
    storage.getBankAccounts()
  );
  const [savedRecipients, setSavedRecipients] = useState<SavedRecipient[]>(() =>
    storage.getSavedRecipients()
  );
  const [transactions, setTransactions] = useState<PaymentTransaction[]>(() =>
    storage.getTransactions()
  );

  const [sendMoneyDraft, setSendMoneyDraft] = useState<SendMoneyDraft | null>(
    null
  );
  const [receiptTx, setReceiptTx] = useState<PaymentTransaction | null>(null);
  const [fraudPrefill, setFraudPrefill] = useState<{
    identifier: string;
    amount?: number;
  } | null>(null);

  const [selectedActivity, setSelectedActivity] = useState<ActivityRecord | null>(
    null
  );
  const [emergencyOpen, setEmergencyOpen] = useState(false);
  const [saathiOpen, setSaathiOpen] = useState(false);
  const [saathiPrompt, setSaathiPrompt] = useState<string | undefined>(undefined);
  const [saathiContextSummary, setSaathiContextSummary] = useState('');

  const t = TRANSLATIONS[settings.language] || TRANSLATIONS.en;

  // Apply root accessibility preferences (text size & high contrast)
  useEffect(() => {
    const root = document.documentElement;
    root.classList.remove('text-scale-normal', 'text-scale-large', 'text-scale-xlarge');
    root.classList.add(`text-scale-${settings.textScale}`);
    if (settings.highContrast) {
      root.classList.add('high-contrast');
    } else {
      root.classList.remove('high-contrast');
    }
  }, [settings.textScale, settings.highContrast]);

  // Hydrate demonstration reputation DB from server if available
  useEffect(() => {
    fetch('/api/reputation')
      .then((res) => (res.ok ? res.json() : null))
      .then((data: { records?: ReputationRecord[] } | null) => {
        if (data?.records && data.records.length > 0) {
          setReputationDb((prev) => {
            const existingIds = new Set(prev.map((p) => p.identifier.toLowerCase()));
            const merged = [...prev];
            for (const rec of data.records!) {
              if (!existingIds.has(rec.identifier.toLowerCase())) {
                merged.push(rec);
              }
            }
            return merged;
          });
        }
      })
      .catch(() => {
        // Offline / local fallback already loaded from localStorage
      });
  }, []);

  const handleChangeLanguage = (lang: LanguageCode) => {
    const nextSettings = { ...settings, language: lang };
    setSettings(nextSettings);
    storage.saveSettings(nextSettings);

    const nextProfile = { ...profile, preferredLanguage: lang };
    setProfile(nextProfile);
    storage.saveProfile(nextProfile);
  };

  const handleUpdateSettings = (nextSettings: UserSettings) => {
    setSettings(nextSettings);
    storage.saveSettings(nextSettings);
    if (nextSettings.language !== profile.preferredLanguage) {
      const nextProfile = { ...profile, preferredLanguage: nextSettings.language };
      setProfile(nextProfile);
      storage.saveProfile(nextProfile);
    }
  };

  const handleSaveProfile = (nextProfile: UserProfile) => {
    setProfile(nextProfile);
    storage.saveProfile(nextProfile);
  };

  const handleAddActivity = (record: ActivityRecord) => {
    const next = [record, ...activities];
    setActivities(next);
    storage.saveActivities(next);
  };

  const handleClearActivities = () => {
    setActivities([]);
    storage.saveActivities([]);
    setSelectedActivity(null);
  };

  const handleUpdateGym = (
    nextIds: string[],
    historyItem?: ScamGymHistoryItem,
    activity?: ActivityRecord
  ) => {
    setGymCompletedIds(nextIds);
    storage.saveGymCompletedIds(nextIds);

    if (historyItem) {
      const nextHistory = [historyItem, ...gymHistory];
      setGymHistory(nextHistory);
      storage.saveGymHistory(nextHistory);
    }
    if (activity) {
      handleAddActivity(activity);
    }
  };

  const handleSaveEvidence = (
    nextEvidence: SafetyKitEvidence,
    activity?: ActivityRecord
  ) => {
    setEvidence(nextEvidence);
    storage.saveEvidence(nextEvidence);
    if (activity) {
      handleAddActivity(activity);
    }
  };

  const handleAddReport = (
    report: FraudReportItem,
    updatedReputation: ReputationRecord[],
    activity: ActivityRecord
  ) => {
    const nextReports = [report, ...reports];
    setReports(nextReports);
    storage.saveReports(nextReports);

    setReputationDb(updatedReputation);
    storage.saveReputationDb(updatedReputation);

    handleAddActivity(activity);
  };

  const handleSaveBankAccounts = (next: LinkedBankAccount[]) => {
    setBankAccounts(next);
    storage.saveBankAccounts(next);
  };

  const handleSaveRecipients = (next: SavedRecipient[]) => {
    setSavedRecipients(next);
    storage.saveSavedRecipients(next);
  };

  const handleCompleteTransaction = (
    tx: PaymentTransaction,
    activity: ActivityRecord
  ) => {
    const nextTx = [tx, ...transactions];
    setTransactions(nextTx);
    storage.saveTransactions(nextTx);
    handleAddActivity(activity);
  };

  const handleUpdateTransaction = (updatedTx: PaymentTransaction) => {
    const nextTx = transactions.map((tItem) =>
      tItem.id === updatedTx.id ? updatedTx : tItem
    );
    setTransactions(nextTx);
    storage.saveTransactions(nextTx);
  };

  const handleStartSendMoney = (draft?: SendMoneyDraft) => {
    setSendMoneyDraft(draft || null);
    handleNavigate('send-money');
  };

  const handleReportSuspiciousPayment = (identifier: string, amount?: number) => {
    setFraudPrefill({ identifier, amount });
    handleNavigate('fraud-report');
  };

  const handleAskSaathiWithContext = (question: string, summary: string) => {
    setSaathiContextSummary(summary);
    setSaathiPrompt(question);
    setSaathiOpen(true);
  };

  const handleNavigate = (tab: NavTab) => {
    setActiveTab(tab);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <Layout
      activeTab={activeTab}
      onNavigate={handleNavigate}
      onOpenEmergency={() => setEmergencyOpen(true)}
      language={settings.language}
      onChangeLanguage={handleChangeLanguage}
      t={t}
    >
      {activeTab === 'dashboard' && (
        <DashboardView
          profile={profile}
          language={settings.language}
          onChangeLanguage={handleChangeLanguage}
          onNavigate={handleNavigate}
          onStartSendMoney={handleStartSendMoney}
          onOpenSaathi={(prompt) => {
            setSaathiContextSummary('User is on the PaySaathi Home Dashboard.');
            setSaathiPrompt(prompt);
            setSaathiOpen(true);
          }}
          onOpenEmergency={() => setEmergencyOpen(true)}
          recentActivities={activities}
          onSelectActivity={(act) => {
            setSelectedActivity(act);
            setActiveTab('activity');
          }}
          bankAccounts={bankAccounts}
          transactions={transactions}
          onOpenReceipt={(tx) => setReceiptTx(tx)}
          t={t}
        />
      )}

      {activeTab === 'scan-pay' && (
        <ScanPayView
          language={settings.language}
          speechSpeed={settings.speechSpeed}
          reputationDb={reputationDb}
          onProceedToSendMoney={handleStartSendMoney}
          onAskSaathiWithContext={handleAskSaathiWithContext}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'send-money' && (
        <SendMoneyView
          language={settings.language}
          speechSpeed={settings.speechSpeed}
          bankAccounts={bankAccounts}
          savedRecipients={savedRecipients}
          reputationDb={reputationDb}
          draft={sendMoneyDraft}
          onClearDraft={() => setSendMoneyDraft(null)}
          onCompleteTransaction={handleCompleteTransaction}
          onUpdateTransaction={handleUpdateTransaction}
          onOpenReceipt={(tx) => setReceiptTx(tx)}
          onAskSaathiWithContext={handleAskSaathiWithContext}
          onNavigate={handleNavigate}
          onReportSuspicious={handleReportSuspiciousPayment}
          t={t}
        />
      )}

      {activeTab === 'bank-accounts' && (
        <BankAccountsView
          bankAccounts={bankAccounts}
          onSaveAccounts={handleSaveBankAccounts}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'payment-history' && (
        <PaymentHistoryView
          transactions={transactions}
          onUpdateTransaction={handleUpdateTransaction}
          onOpenReceipt={(tx) => setReceiptTx(tx)}
          onReportSuspicious={handleReportSuspiciousPayment}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'saved-recipients' && (
        <SavedRecipientsView
          recipients={savedRecipients}
          onSaveRecipients={handleSaveRecipients}
          onPayRecipient={handleStartSendMoney}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'pay-guard' && (
        <PayGuardView
          language={settings.language}
          speechSpeed={settings.speechSpeed}
          reputationDb={reputationDb}
          onSaveActivity={handleAddActivity}
          onAskSaathiWithContext={handleAskSaathiWithContext}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'message-explainer' && (
        <MessageExplainerView
          language={settings.language}
          speechSpeed={settings.speechSpeed}
          onSaveActivity={handleAddActivity}
          onAskSaathiWithContext={handleAskSaathiWithContext}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'scam-gym' && (
        <ScamGymView
          language={settings.language}
          speechSpeed={settings.speechSpeed}
          completedIds={gymCompletedIds}
          history={gymHistory}
          onUpdateProgress={handleUpdateGym}
          onAskSaathiWithContext={handleAskSaathiWithContext}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'safety-kit' && (
        <SafetyKitView
          language={settings.language}
          speechSpeed={settings.speechSpeed}
          evidence={evidence}
          onSaveEvidence={handleSaveEvidence}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'fraud-report' && (
        <FraudReportView
          reports={reports}
          reputationDb={reputationDb}
          prefill={fraudPrefill}
          onClearPrefill={() => setFraudPrefill(null)}
          onAddReport={handleAddReport}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'activity' && (
        <ActivityView
          activities={activities}
          selectedActivity={selectedActivity}
          onSelectActivity={setSelectedActivity}
          onClearHistory={handleClearActivities}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      {activeTab === 'settings' && (
        <SettingsView
          profile={profile}
          settings={settings}
          reputationDb={reputationDb}
          onSaveProfile={handleSaveProfile}
          onUpdateSettings={handleUpdateSettings}
          onBackToDashboard={() => handleNavigate('dashboard')}
          t={t}
        />
      )}

      <ReceiptModal
        transaction={receiptTx}
        onClose={() => setReceiptTx(null)}
        language={settings.language}
        speechSpeed={settings.speechSpeed}
        t={t}
      />

      <EmergencyModal
        open={emergencyOpen}
        onClose={() => setEmergencyOpen(false)}
        onOpenSafetyKit={() => handleNavigate('safety-kit')}
        t={t}
      />

      <SaathiAssistant
        open={saathiOpen}
        onOpenChange={setSaathiOpen}
        activeTab={activeTab}
        language={settings.language}
        speechSpeed={settings.speechSpeed}
        voiceEnabled={settings.voiceAssistance}
        simpleMode={settings.saathiSimpleMode}
        onToggleSimpleMode={(val) =>
          handleUpdateSettings({ ...settings, saathiSimpleMode: val })
        }
        initialPrompt={saathiPrompt}
        screenContextSummary={saathiContextSummary}
        onClearInitialPrompt={() => setSaathiPrompt(undefined)}
        t={t}
      />
    </Layout>
  );
}
