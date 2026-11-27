import { LanguageCode, NavTab } from '../types/paysaathi';

export interface TranslationBundle {
  appName: string;
  tagline: string;
  languageName: string;
  nav: {
    home: string;
    payGuard: string;
    messages: string;
    scamGym: string;
    safetyKit: string;
    report: string;
    activity: string;
    settings: string;
    emergency: string;
    menu: string;
    toolsTitle: string;
    scanPay: string;
    sendMoney: string;
    bankAccounts: string;
    paymentHistory: string;
    savedRecipients: string;
    receipts: string;
  };
  payments: {
    sectionTitle: string;
    sectionSubtitle: string;
    demoModeTag: string;
    summaryCardTitle: string;
    linkedStatusLabel: string;
    preferredMethodLabel: string;
    recentTxLabel: string;
    pendingAlertTitle: string;
    enterUpiAction: string;
    payContactAction: string;
    receiptsAction: string;
    safetyAdviceHeading: string;
    safetyAdvice: [string, string, string, string];
    verdictGreen: string;
    verdictAmber: string;
    verdictRed: string;
    unverifiedReturnMsg: string;
    receiptDemoStamp: string;
    receiptNotOfficialProof: string;
    noPinPromise: string;
    checkStatusBtn: string;
    viewReceiptBtn: string;
  };
  dashboard: {
    welcomePrefix: string;
    subtitle: string;
    languageLabel: string;
    askSaathiBtn: string;
    payGuardTitle: string;
    payGuardDesc: string;
    payGuardCta: string;
    messageTitle: string;
    messageDesc: string;
    scamGymTitle: string;
    scamGymDesc: string;
    safetyKitTitle: string;
    safetyKitDesc: string;
    reportTitle: string;
    reportDesc: string;
    activityTitle: string;
    activityDesc: string;
    settingsTitle: string;
    settingsDesc: string;
    emergencyTitle: string;
    emergencyDesc: string;
    emergencyMoreLink: string;
    call1930: string;
    visitPortal: string;
    recentHeading: string;
    viewAll: string;
    emptyRecent: string;
    safetyRuleBanner: string;
  };
  payGuard: {
    title: string;
    subtitle: string;
    presetsLabel: string;
    recipientName: string;
    recipientIdentifier: string;
    amount: string;
    reason: string;
    questionsHeading: string;
    qNewRecipient: string;
    qOnCall: string;
    qPressuring: string;
    qUrgent: string;
    qSecrecy: string;
    qAuthority: string;
    qOtpPin: string;
    qCollectRequest: string;
    authorityOptions: {
      none: string;
      bank: string;
      electricity: string;
      police: string;
      government: string;
      other: string;
    };
    yes: string;
    no: string;
    checkNow: string;
    resetForm: string;
    verdictGreen: string;
    verdictAmber: string;
    verdictRed: string;
    riskScoreLabel: string;
    mlScoreLabel: string;
    detectedSigns: string;
    noSignsText: string;
    recommendedActions: string;
    paymentDetailsTitle: string;
    recipientLabel: string;
    upiPhoneLabel: string;
    amountLabel: string;
    reasonLabel: string;
    hybridTitle: string;
    reputationLabel: string;
    noReputationMatch: string;
    pipelineToggle: string;
    askSaathiResult: string;
    saveToActivity: string;
    editAnother: string;
    backToHome: string;
    readAloud: string;
    liveRepMatch: string;
  };
  messageExplainer: {
    title: string;
    subtitle: string;
    pasteLabel: string;
    placeholder: string;
    samplesLabel: string;
    uploadScreenshot: string;
    removeScreenshot: string;
    screenshotPreviewLabel: string;
    demoOcrNotice: string;
    analyzeBtn: string;
    clearBtn: string;
    classificationLabel: string;
    maskedPrivacyLabel: string;
    maskedCountNote: string;
    rawNeverStoredNote: string;
    highlightedPhrasesLabel: string;
    reasonsLabel: string;
    recommendedActionLabel: string;
    saveActivity: string;
    engineLabel: string;
  };
  scamGym: {
    title: string;
    subtitle: string;
    sandboxNotice: string;
    walletLabel: string;
    scoreLabel: string;
    progressLabel: string;
    restartBtn: string;
    startFromOne: string;
    recentRunsTitle: string;
    chooseScenarioTitle: string;
    practiseBtn: string;
    scenarioOf: string;
    fromLabel: string;
    listenBtn: string;
    safeChoiceTitle: string;
    unsafeChoiceTitle: string;
    goldenRuleLabel: string;
    nextScenario: string;
    viewFinalResult: string;
    finishSave: string;
    practiceComplete: string;
    allScenariosBtn: string;
    askSaathiHint: string;
    incompleteTranslationNote: string;
  };
  safetyKit: {
    title: string;
    subtitle: string;
    disclaimer: string;
    stepsHeading: string;
    steps: string[];
    evidenceHeading: string;
    checklistLabels: {
      stoppedContact: string;
      securedPinOtp: string;
      savedScreenshots: string;
      notedTransactionId: string;
      calledBank: string;
      called1930: string;
      visitedPortal: string;
    };
    fields: {
      callerNumber: string;
      upiId: string;
      transactionId: string;
      amount: string;
      dateTime: string;
      description: string;
      notes: string;
    };
    saveEvidence: string;
    savedLocally: string;
    copySummary: string;
    copied: string;
    downloadNotes: string;
  };
  fraudReport: {
    title: string;
    subtitle: string;
    demoNotice: string;
    formTitle: string;
    reportTypeLabel: string;
    identifierLabel: string;
    dateLabel: string;
    amountLabel: string;
    descriptionLabel: string;
    attachLabel: string;
    submitBtn: string;
    reputationHeading: string;
    reviewWorkflowNote: string;
    searchPlaceholder: string;
    yourReportsTitle: string;
    emptyReports: string;
  };
  activity: {
    emptyTitle: string;
    emptyDesc: string;
    clearTitle: string;
    clearMessage: string;
    closeBtn: string;
  };
  settings: {
    profileTitle: string;
    nameLabel: string;
    familyNameLabel: string;
    familyPhoneLabel: string;
    saveProfileBtn: string;
    profileSaved: string;
    accessibilityTitle: string;
    preferredLanguage: string;
    textSize: string;
    speechSpeed: string;
    highContrastToggle: string;
    voiceAutoReadToggle: string;
    notificationsHeading: string;
    scamRemindersToggle: string;
    saathiSimpleToggle: string;
    privacyTitle: string;
    aboutTitle: string;
    testSuiteTitle: string;
    runTestsBtn: string;
  };
  emergency: {
    title: string;
    subtitle: string;
    helplineLabel: string;
    helplineNumber: string;
    portalUrl: string;
    callNow: string;
    openPortal: string;
    bankGuidanceTitle: string;
    bankGuidance: string;
    safetyKitPrompt: string;
    close: string;
  };
  saathi: {
    name: string;
    role: string;
    subtitleRule: string;
    greeting: string;
    inputPlaceholder: string;
    send: string;
    speakHint: string;
    repeatBtn: string;
    simpleToggle: string;
    stopSpeaking: string;
    listenBtn: string;
    thinking: string;
    quickPrompts: Record<NavTab, string[]>;
  };
  common: {
    disclaimer: string;
    loading: string;
    saved: string;
    back: string;
    confirm: string;
    cancel: string;
    clearHistory: string;
  };
}

export const TRANSLATIONS: Record<LanguageCode, TranslationBundle> = {
  en: {
    appName: 'PaySaathi',
    tagline: 'Voice-Guided Payment Safety Companion',
    languageName: 'English',
    nav: {
      home: 'Home',
      payGuard: 'Pay Guard',
      messages: 'Messages',
      scamGym: 'Scam Gym',
      safetyKit: 'Safety Kit',
      report: 'Report',
      activity: 'Activity',
      settings: 'Settings',
      emergency: '1930 Help',
      menu: 'Menu',
      toolsTitle: 'PaySaathi Tools',
      scanPay: 'Scan & Pay',
      sendMoney: 'Send Money',
      bankAccounts: 'My Bank Accounts',
      paymentHistory: 'Payment History',
      savedRecipients: 'Pay a Contact',
      receipts: 'Transaction Receipts',
    },
    payments: {
      sectionTitle: 'Payments (Guided Demo)',
      sectionSubtitle: 'Every payment runs PaySaathi fraud detection before authorization.',
      demoModeTag: 'DEMO MODE · No real money moves in browser preview',
      summaryCardTitle: 'Payment Account Summary',
      linkedStatusLabel: 'Linked Account',
      preferredMethodLabel: 'Preferred Method',
      recentTxLabel: 'Latest Transaction',
      pendingAlertTitle: 'Pending payment awaiting confirmation',
      enterUpiAction: 'Enter UPI ID',
      payContactAction: 'Pay a Contact',
      receiptsAction: 'Transaction Receipts',
      safetyAdviceHeading: 'Before You Pay — Remember',
      safetyAdvice: [
        'Never scan a QR code to receive money.',
        'Never enter your UPI PIN to accept money.',
        'Always verify the recipient name and amount before approving any payment.',
        'Stop if someone on the phone is rushing you or asking for OTP.',
      ],
      verdictGreen: 'No major warning signs detected. Please verify the recipient before authorizing.',
      verdictAmber: 'Caution. Some warning signs were detected. Verify the recipient carefully before continuing.',
      verdictRed: 'Strong scam warning. We recommend stopping this payment and independently verifying the recipient.',
      unverifiedReturnMsg: 'Payment status could not be verified. Please check your bank or UPI application before trying again.',
      receiptDemoStamp: 'DEMO – NO REAL MONEY TRANSFERRED',
      receiptNotOfficialProof: 'Simulated Demo Receipt — Not Official Bank Proof',
      noPinPromise: 'PaySaathi NEVER asks for, reads, stores, or simulates your UPI PIN, OTP, or bank password.',
      checkStatusBtn: 'Check Status',
      viewReceiptBtn: 'View Receipt',
    },
    dashboard: {
      welcomePrefix: 'Namaste',
      subtitle: 'Check before you pay. PaySaathi never asks for your OTP or PIN.',
      languageLabel: 'Language',
      askSaathiBtn: 'Talk to Saathi',
      payGuardTitle: 'Check Payment Safety',
      payGuardDesc: 'Verify a UPI payment or phone call pressure before paying.',
      payGuardCta: 'Start Safety Check',
      messageTitle: 'Message Explainer',
      messageDesc: 'Paste suspicious SMS or WhatsApp messages to check for scams.',
      scamGymTitle: 'Scam Gym',
      scamGymDesc: 'Practise spotting 10 common scams safely with fake money.',
      safetyKitTitle: 'Safety Kit',
      safetyKitDesc: '7 urgent steps & evidence checklist if fraud happened.',
      reportTitle: 'Fraud Reporting',
      reportDesc: 'Report suspicious UPI IDs or numbers & view warnings.',
      activityTitle: 'Recent Activity',
      activityDesc: 'Review your past safety checks and practice scores.',
      settingsTitle: 'Profile & Settings',
      settingsDesc: 'Text size, high contrast, voice speed, and language.',
      emergencyTitle: 'Emergency Cybercrime Help',
      emergencyDesc: 'If money was lost or someone stole your OTP, act immediately:',
      emergencyMoreLink: 'View emergency bank & evidence guidance →',
      call1930: 'Call Helpline 1930',
      visitPortal: 'Visit cybercrime.gov.in',
      recentHeading: 'Recent Activity',
      viewAll: 'View All',
      emptyRecent:
        'No recent safety checks yet. Try Pay Guard or Message Explainer to see your history here.',
      safetyRuleBanner:
        'Safety Promise: PaySaathi never connects to your bank, never moves real money, and never asks for your UPI PIN or OTP.',
    },
    payGuard: {
      title: 'Pay Guard & Pressure Detector',
      subtitle: 'Answer these simple questions before making a payment.',
      presetsLabel: 'Quick Test Scenarios (Demo)',
      recipientName: 'Recipient Name',
      recipientIdentifier: 'UPI ID or Phone Number',
      amount: 'Payment Amount (₹)',
      reason: 'Reason for Payment',
      questionsHeading: 'Safety Check Questions',
      qNewRecipient: 'Is this a new recipient you have never paid before?',
      qOnCall: 'Are you currently on a live phone call?',
      qPressuring: 'Is the caller pressuring or rushing you?',
      qUrgent: 'Were you told you must pay urgently right now?',
      qSecrecy: 'Were you asked to keep this payment secret from family?',
      qAuthority: 'Does the caller claim to be from a Bank, Police, Govt, or Electricity Board?',
      qOtpPin: 'Did anyone ask for your OTP, UPI PIN, or password?',
      qCollectRequest: 'Is this a UPI Collect Request asking you to tap Pay?',
      authorityOptions: {
        none: 'No — Personal / Shop / Known',
        bank: 'Yes — Bank Official',
        electricity: 'Yes — Electricity / Gas Board',
        police: 'Yes — Police / Cyber Cell',
        government: 'Yes — Government / Tax / Pension',
        other: 'Yes — Other Authority',
      },
      yes: 'Yes',
      no: 'No',
      checkNow: 'Check Payment Safety',
      resetForm: 'Clear Form',
      verdictGreen: 'GREEN — No Major Warning Signs Detected',
      verdictAmber: 'AMBER — Caution: Verify Independently Before Paying',
      verdictRed: 'RED — Strong Warning Signs: Stop and Verify',
      riskScoreLabel: 'Informational Risk Score',
      mlScoreLabel: 'Simulated ML Score',
      detectedSigns: 'Detected Warning Signs',
      noSignsText: 'No major rule-based warning signs were triggered.',
      recommendedActions: 'What You Should Do Now',
      paymentDetailsTitle: 'Payment Details Checked',
      recipientLabel: 'Recipient',
      upiPhoneLabel: 'UPI / Phone',
      amountLabel: 'Amount',
      reasonLabel: 'Reason',
      hybridTitle: 'Explainable Fraud & ML Breakdown',
      reputationLabel: 'Reputation DB',
      noReputationMatch: 'No prior community reports found',
      pipelineToggle: 'View 5-Layer Detection Architecture & API Payload',
      askSaathiResult: 'Ask Saathi to Explain',
      saveToActivity: 'Save to Recent Activity',
      editAnother: 'Edit / Check Another',
      backToHome: 'Return to Dashboard',
      readAloud: 'Listen Aloud',
      liveRepMatch: 'Reputation Database Match Found',
    },
    messageExplainer: {
      title: 'Message Explainer',
      subtitle: 'Check whether an SMS or WhatsApp message is genuine or a scam.',
      pasteLabel: 'Paste or Type the Message',
      placeholder: 'Paste the SMS or WhatsApp message here...',
      samplesLabel: 'Try a Sample Message',
      uploadScreenshot: 'Upload Screenshot (Demo OCR)',
      removeScreenshot: 'Remove Screenshot',
      screenshotPreviewLabel: 'Uploaded Screenshot (Demo OCR Preview)',
      demoOcrNotice:
        'Demo Mode: Browser screenshot upload previews your image and lets you load sample extracted text for demonstration. Sensitive OTPs and phone numbers are automatically masked before AI analysis.',
      analyzeBtn: 'Explain This Message',
      clearBtn: 'Clear',
      classificationLabel: 'Classification',
      maskedPrivacyLabel: 'Privacy Masking Applied',
      maskedCountNote: 'Sensitive items masked before AI analysis',
      rawNeverStoredNote: 'Raw SMS messages are never permanently stored.',
      highlightedPhrasesLabel: 'Suspicious Phrases Found',
      reasonsLabel: 'Why This Rating Was Given',
      recommendedActionLabel: 'Recommended Action',
      saveActivity: 'Save Check to Activity',
      engineLabel: 'Analysis Engine',
    },
    scamGym: {
      title: 'Scam Gym — Safe Practice',
      subtitle: 'Train your scam spotting skills with 10 real-life situations.',
      sandboxNotice: 'Fake-Money Practice Sandbox Only — Zero Real Money Used',
      walletLabel: 'Practice Wallet',
      scoreLabel: 'Safety Score',
      progressLabel: 'Scenarios Completed',
      restartBtn: 'Restart Practice',
      startFromOne: 'Start Practice From Scenario 1',
      recentRunsTitle: 'Recent Practice Runs',
      chooseScenarioTitle: 'Choose Any Scenario to Practise',
      practiseBtn: 'Practise Scenario',
      scenarioOf: 'of',
      fromLabel: 'From',
      listenBtn: 'Listen',
      safeChoiceTitle: 'Safe Choice! (+100 points)',
      unsafeChoiceTitle: 'Unsafe Choice',
      goldenRuleLabel: 'Golden Rule',
      nextScenario: 'Next Scenario',
      viewFinalResult: 'View Final Result',
      finishSave: 'Finish & Save Score',
      practiceComplete: 'Practice Complete!',
      allScenariosBtn: 'All 10 Scenarios',
      askSaathiHint: 'Ask Saathi About This Situation',
      incompleteTranslationNote: '',
    },
    safetyKit: {
      title: 'Safety Kit (After-Fraud Help)',
      subtitle: 'Calm step-by-step actions if you suspect or experienced fraud.',
      disclaimer:
        'Important: This tool helps you prepare notes and follow official steps. Saving details here does NOT officially file a police or bank complaint.',
      stepsHeading: '7 Emergency Steps',
      steps: [
        'STEP 1 – Stop interacting with the suspected scammer. Hang up and block their number.',
        'STEP 2 – Do not share OTP, PIN, password, or additional financial details.',
        'STEP 3 – Contact your bank immediately through its official helpline or branch.',
        'STEP 4 – Contact the National Cybercrime Helpline 1930 as soon as possible if financial fraud has occurred.',
        'STEP 5 – Visit the official cybercrime reporting website: https://cybercrime.gov.in',
        'STEP 6 – Preserve evidence such as screenshots, transaction IDs, phone numbers, messages, and timestamps.',
        'STEP 7 – Follow your bank’s instructions to freeze or secure your account and cards.',
      ],
      evidenceHeading: 'Personal Evidence Recorder & Checklist',
      checklistLabels: {
        stoppedContact: 'Stopped talking to the caller and blocked number',
        securedPinOtp: 'Did NOT share any more OTP, PIN, or passwords',
        savedScreenshots: 'Took screenshots of SMS, WhatsApp, and payment screen',
        notedTransactionId: 'Wrote down Transaction ID / UTR number and time',
        calledBank: 'Called official bank helpline to secure/freeze account',
        called1930: 'Called National Cybercrime Helpline 1930',
        visitedPortal: 'Visited cybercrime.gov.in to file official complaint',
      },
      fields: {
        callerNumber: 'Suspected Caller Number',
        upiId: 'Suspected UPI ID',
        transactionId: 'Transaction ID / UTR Number',
        amount: 'Amount (₹)',
        dateTime: 'Date & Time',
        description: 'Incident Description',
        notes: 'Additional Notes',
      },
      saveEvidence: 'Save Notes Locally',
      savedLocally: 'Saved Locally',
      copySummary: 'Copy Incident Summary',
      copied: 'Summary Copied!',
      downloadNotes: 'Download Notes (.txt)',
    },
    fraudReport: {
      title: 'Fraud Reporting & Warnings',
      subtitle: 'Submit suspicious UPI IDs, numbers, or messages to help track patterns.',
      demoNotice:
        'Prototype Notice: Reports submitted here are saved locally in this demonstration database and do NOT submit an official police report. Single unverified reports are marked "Under Review" so no person is falsely accused.',
      formTitle: 'Submit a Suspicious Entry',
      reportTypeLabel: 'Report Type',
      identifierLabel: 'Suspected UPI ID / Phone / Website',
      dateLabel: 'Incident Date',
      amountLabel: 'Amount (Optional, ₹)',
      descriptionLabel: 'Description',
      attachLabel: 'Attach Evidence Screenshot (Optional Demo)',
      submitBtn: 'Submit Demo Report',
      reputationHeading: 'Demonstration Reputation Database',
      reviewWorkflowNote:
        'Review workflow: Submitted → Under Review → Reviewed → Warning issued only after 3+ verified community reports.',
      searchPlaceholder: 'Search UPI ID or phone number...',
      yourReportsTitle: 'Your Submitted Demo Reports',
      emptyReports: 'No reports submitted yet.',
    },
    activity: {
      emptyTitle: 'No activities recorded here yet',
      emptyDesc:
        'Run a Pay Guard check, analyze a message, or practise in Scam Gym to build your log.',
      clearTitle: 'Clear Activity History?',
      clearMessage:
        'This will remove all saved safety checks and practice logs from this device. This cannot be undone.',
      closeBtn: 'Close',
    },
    settings: {
      profileTitle: 'Your Profile',
      nameLabel: 'Your Name',
      familyNameLabel: 'Trusted Family Member (Optional)',
      familyPhoneLabel: 'Family Phone Number (Optional, saved on this device only)',
      saveProfileBtn: 'Save Profile',
      profileSaved: 'Profile Saved',
      accessibilityTitle: 'Language & Accessibility',
      preferredLanguage: 'Preferred Language',
      textSize: 'Text Size',
      speechSpeed: 'Voice Speech Speed',
      highContrastToggle: 'High-Contrast Mode (Darker borders & pure white cards)',
      voiceAutoReadToggle: 'Voice Assistance Auto-Read for Saathi',
      notificationsHeading: 'Notification & Reminder Preferences',
      scamRemindersToggle: 'Weekly Scam Awareness Reminders',
      saathiSimpleToggle: 'Saathi Very Simple Language Mode',
      privacyTitle: 'Privacy & Security Guarantees',
      aboutTitle: 'About PaySaathi & Architecture',
      testSuiteTitle: 'Interactive Verification & Test Scenarios',
      runTestsBtn: 'Run Self-Check Scenarios',
    },
    emergency: {
      title: 'Emergency Cybercrime Help',
      subtitle: 'Act quickly if you lost money or shared an OTP/PIN.',
      helplineLabel: 'National Cybercrime Helpline (India)',
      helplineNumber: '1930',
      portalUrl: 'https://cybercrime.gov.in',
      callNow: 'Call 1930 Now',
      openPortal: 'Open cybercrime.gov.in',
      bankGuidanceTitle: 'Also Call Your Bank Immediately',
      bankGuidance:
        'Use only the official customer care number printed on the back of your ATM/debit card or passbook—never search Google for a bank helpline.',
      safetyKitPrompt: 'Need the full 7-step checklist & evidence notes?',
      close: 'Close',
    },
    saathi: {
      name: 'Saathi',
      role: 'Your Digital Safety Friend',
      subtitleRule: 'Screen-aware · Never asks OTP/PIN',
      greeting:
        'Namaste! I am Saathi. Ask me about any payment, suspicious message, or button on this screen. I will never ask for your OTP or PIN.',
      inputPlaceholder: 'Ask Saathi in simple words...',
      send: 'Ask',
      speakHint: 'Tap microphone to speak or choose a quick question below.',
      repeatBtn: 'Repeat Voice',
      simpleToggle: 'Very Simple Words',
      stopSpeaking: 'Stop Voice',
      listenBtn: 'Listen',
      thinking: 'Saathi is thinking...',
      quickPrompts: {
        dashboard: [
          'How do I use this screen?',
          'How do I check a payment safely?',
          'What should I do if someone asks for my OTP?',
          'What is helpline 1930?',
        ],
        'pay-guard': [
          'Why is this payment red?',
          'Is it safe to pay while on a phone call?',
          'What is a UPI collect request?',
        ],
        'message-explainer': [
          'How can I spot a fake bank SMS?',
          'Are KYC update links in SMS real?',
          'What if an SMS threatens power cut?',
        ],
        'scam-gym': [
          'How does Scam Gym work?',
          'Why do scammers ask for QR scan?',
        ],
        'safety-kit': [
          'What should I do first if money was lost?',
          'How do I call cybercrime helpline 1930?',
        ],
        'fraud-report': [
          'Does reporting here file a police complaint?',
          'Why does a single report stay Under Review?',
        ],
        activity: [
          'How is my safety history stored?',
          'Does PaySaathi store my raw SMS?',
        ],
        settings: [
          'How do I make text bigger?',
          'How do I switch language to Kannada or Hindi?',
        ],
        'scan-pay': [
          'How do I scan this QR code?',
          'How do I receive money?',
          'Is this payment safe?',
        ],
        'send-money': [
          'Is this payment safe?',
          'How do I receive money?',
          'Why is Pay Guard checking this payment?',
        ],
        'bank-accounts': [
          'Does PaySaathi store my bank password or UPI PIN?',
          'How do I use this screen?',
        ],
        'payment-history': [
          'Why does a payment say Pending or Unknown?',
          'Are these demo receipts official bank proof?',
        ],
        'saved-recipients': [
          'How do I add a trusted family member?',
          'Is a saved contact still checked for safety?',
        ],
      },
    },
    common: {
      disclaimer:
        'PaySaathi provides safety guidance only and cannot guarantee any transaction is risk-free.',
      loading: 'Checking safely...',
      saved: 'Saved to Recent Activity',
      back: 'Back',
      confirm: 'Confirm',
      cancel: 'Cancel',
      clearHistory: 'Clear History',
    },
  },

  hi: {
    appName: 'PaySaathi',
    tagline: 'आवाज़-निर्देशित सुरक्षित भुगतान सहायक',
    languageName: 'हिन्दी',
    nav: {
      home: 'होम',
      payGuard: 'भुगतान जांच',
      messages: 'संदेश जांच',
      scamGym: 'स्कैम अभ्यास',
      safetyKit: 'सुरक्षा किट',
      report: 'रिपोर्ट',
      activity: 'गतिविधि',
      settings: 'सेटिंग्स',
      emergency: '1930 मदद',
      menu: 'मेनू',
      toolsTitle: 'PaySaathi उपकरण',
      scanPay: 'स्कैन और पे',
      sendMoney: 'पैसे भेजें',
      bankAccounts: 'मेरे बैंक खाते',
      paymentHistory: 'भुगतान इतिहास',
      savedRecipients: 'संपर्क को भुगतान',
      receipts: 'लेन-देन रसीदें',
    },
    payments: {
      sectionTitle: 'भुगतान (सुरक्षित डेमो)',
      sectionSubtitle: 'हर भुगतान से पहले PaySaathi धोखाधड़ी जांच करता है।',
      demoModeTag: 'डेमो मोड · ब्राउज़र में असली पैसे नहीं कटते',
      summaryCardTitle: 'भुगतान खाता सारांश',
      linkedStatusLabel: 'लिंक किया खाता',
      preferredMethodLabel: 'पसंदीदा तरीका',
      recentTxLabel: 'ताज़ा लेन-देन',
      pendingAlertTitle: 'लंबित भुगतान पुष्टि की प्रतीक्षा में है',
      enterUpiAction: 'UPI आईडी लिखें',
      payContactAction: 'संपर्क को भुगतान',
      receiptsAction: 'लेन-देन रसीदें',
      safetyAdviceHeading: 'पैसे भेजने से पहले याद रखें',
      safetyAdvice: [
        'पैसे लेने के लिए कभी भी QR कोड स्कैन न करें।',
        'पैसे स्वीकार करने के लिए कभी भी अपना UPI PIN न डालें।',
        'किसी भी भुगतान को मंज़ूरी देने से पहले प्राप्तकर्ता का नाम और राशि ज़रूर जांचें।',
        'यदि फोन पर कोई व्यक्ति जल्दबाज़ी कर रहा है या OTP मांग रहा है तो तुरंत रुकें।',
      ],
      verdictGreen: 'कोई बड़ा चेतावनी संकेत नहीं मिला। कृपया मंज़ूरी से पहले प्राप्तकर्ता की जांच करें।',
      verdictAmber: 'सावधान। कुछ चेतावनी संकेत मिले हैं। आगे बढ़ने से पहले प्राप्तकर्ता को ध्यान से जांचें।',
      verdictRed: 'गंभीर ठगी चेतावनी। हम इस भुगतान को रोकने और प्राप्तकर्ता की स्वतंत्र जांच करने की सलाह देते हैं।',
      unverifiedReturnMsg: 'भुगतान की स्थिति सत्यापित नहीं हो सकी। दोबारा प्रयास करने से पहले कृपया अपना बैंक या UPI ऐप जांचें।',
      receiptDemoStamp: 'DEMO – NO REAL MONEY TRANSFERRED (असली पैसे नहीं भेजे गए)',
      receiptNotOfficialProof: 'सिम्युलेटेड डेमो रसीद — आधिकारिक बैंक प्रमाण नहीं',
      noPinPromise: 'PaySaathi कभी आपका UPI PIN, OTP या बैंक पासवर्ड नहीं मांगता, न पढ़ता है और न सहेजता है।',
      checkStatusBtn: 'स्थिति जांचें',
      viewReceiptBtn: 'रसीद देखें',
    },
    dashboard: {
      welcomePrefix: 'नमस्ते',
      subtitle: 'पैसे भेजने से पहले जांचें। PaySaathi कभी OTP या PIN नहीं मांगता।',
      languageLabel: 'भाषा',
      askSaathiBtn: 'साथी से बात करें',
      payGuardTitle: 'भुगतान सुरक्षा जांचें',
      payGuardDesc: 'पैसे भेजने से पहले UPI आईडी या कॉल के दबाव की जांच करें।',
      payGuardCta: 'जांच शुरू करें',
      messageTitle: 'संदेश समझें',
      messageDesc: 'संदिग्ध SMS या WhatsApp संदेश पेस्ट करके धोखाधड़ी जांचें।',
      scamGymTitle: 'स्कैम जिम (अभ्यास)',
      scamGymDesc: 'नकली पैसों से 10 आम ठगी के तरीकों को पहचानने का अभ्यास करें।',
      safetyKitTitle: 'सुरक्षा किट',
      safetyKitDesc: 'यदि धोखाधड़ी हो गई हो तो 7 जरूरी कदम और सबूत सूची।',
      reportTitle: 'धोखाधड़ी रिपोर्ट',
      reportDesc: 'संदिग्ध UPI आईडी या नंबर की रिपोर्ट करें और चेतावनी देखें।',
      activityTitle: 'हाल की गतिविधि',
      activityDesc: 'अपनी पिछली जांच और अभ्यास स्कोर देखें।',
      settingsTitle: 'प्रोफ़ाइल और सेटिंग्स',
      settingsDesc: 'बड़े अक्षर, उच्च कंट्रास्ट, आवाज़ की गति और भाषा बदलें।',
      emergencyTitle: 'आपातकालीन साइबर क्राइम मदद',
      emergencyDesc: 'यदि पैसे कट गए हैं या OTP साझा हो गया है, तो तुरंत कदम उठाएं:',
      emergencyMoreLink: 'बैंक और सबूत मार्गदर्शन देखें →',
      call1930: 'हेल्पलाइन 1930 पर कॉल करें',
      visitPortal: 'cybercrime.gov.in खोलें',
      recentHeading: 'हाल की गतिविधि',
      viewAll: 'सभी देखें',
      emptyRecent:
        'अभी कोई गतिविधि नहीं है। जांच शुरू करने के लिए भुगतान जांच या संदेश जांच खोलें।',
      safetyRuleBanner:
        'सुरक्षा वचन: PaySaathi कभी आपके बैंक से नहीं जुड़ता, असली पैसे नहीं भेजता, और कभी OTP या UPI PIN नहीं मांगता।',
    },
    payGuard: {
      title: 'पे गार्ड और दबाव जांच',
      subtitle: 'भुगतान करने से पहले इन आसान सवालों के जवाब दें।',
      presetsLabel: 'त्वरित डेमो परीक्षण',
      recipientName: 'प्राप्तकर्ता का नाम',
      recipientIdentifier: 'UPI आईडी या फोन नंबर',
      amount: 'राशि (₹)',
      reason: 'भुगतान का कारण',
      questionsHeading: 'सुरक्षा जांच प्रश्न',
      qNewRecipient: 'क्या यह कोई नया व्यक्ति है जिसे आपने पहले कभी पैसे नहीं भेजे?',
      qOnCall: 'क्या आप अभी किसी फोन कॉल पर बात कर रहे हैं?',
      qPressuring: 'क्या कॉल करने वाला आप पर दबाव डाल रहा है?',
      qUrgent: 'क्या आपसे तुरंत अभी पैसे भेजने को कहा गया है?',
      qSecrecy: 'क्या आपसे इस भुगतान को परिवार से गुप्त रखने को कहा गया?',
      qAuthority: 'क्या कॉलर खुद को बैंक, पुलिस, सरकार या बिजली विभाग का बता रहा है?',
      qOtpPin: 'क्या किसी ने आपसे OTP, UPI PIN या पासवर्ड मांगा है?',
      qCollectRequest: 'क्या यह UPI कलेक्ट रिक्वेस्ट है जिसमें Pay दबाने को कहा गया है?',
      authorityOptions: {
        none: 'नहीं — परिचित / दुकान / व्यक्तिगत',
        bank: 'हाँ — बैंक अधिकारी',
        electricity: 'हाँ — बिजली / गैस विभाग',
        police: 'हाँ — पुलिस / साइबर सेल',
        government: 'हाँ — सरकारी / टैक्स / पेंशन अधिकारी',
        other: 'हाँ — अन्य अधिकारी',
      },
      yes: 'हाँ',
      no: 'नहीं',
      checkNow: 'भुगतान सुरक्षा जांचें',
      resetForm: 'फ़ॉर्म साफ़ करें',
      verdictGreen: 'हरा — कोई बड़ा चेतावनी संकेत नहीं मिला',
      verdictAmber: 'पीला — सावधान: भेजने से पहले स्वयं पुष्टि करें',
      verdictRed: 'लाल — गंभीर चेतावनी: रुकें और जांच करें',
      riskScoreLabel: 'सूचनात्मक जोखिम स्कोर',
      mlScoreLabel: 'सिम्युलेटेड ML स्कोर',
      detectedSigns: 'मिले हुए चेतावनी संकेत',
      noSignsText: 'कोई बड़ा नियम-आधारित चेतावनी संकेत नहीं मिला।',
      recommendedActions: 'अब आपको क्या करना चाहिए',
      paymentDetailsTitle: 'जांचे गए भुगतान का विवरण',
      recipientLabel: 'प्राप्तकर्ता',
      upiPhoneLabel: 'UPI / फोन',
      amountLabel: 'राशि',
      reasonLabel: 'कारण',
      hybridTitle: 'व्याख्यात्मक धोखाधड़ी और ML विश्लेषण',
      reputationLabel: 'प्रतिष्ठा डेटाबेस',
      noReputationMatch: 'इस आईडी पर पहले से कोई रिपोर्ट नहीं मिली',
      pipelineToggle: '5-स्तरीय जांच संरचना और API डेटा देखें',
      askSaathiResult: 'साथी से सरल भाषा में समझें',
      saveToActivity: 'हाल की गतिविधि में सहेजें',
      editAnother: 'दूसरा भुगतान जांचें',
      backToHome: 'डैशबोर्ड पर लौटें',
      readAloud: 'आवाज़ में सुनें',
      liveRepMatch: 'प्रतिष्ठा डेटाबेस में चेतावनी रिकॉर्ड मिला',
    },
    messageExplainer: {
      title: 'संदेश व्याख्याकार',
      subtitle: 'जांचें कि कोई SMS या WhatsApp संदेश असली है या धोखाधड़ी।',
      pasteLabel: 'संदेश यहाँ लिखें या पेस्ट करें',
      placeholder: 'संदिग्ध SMS या WhatsApp संदेश यहाँ पेस्ट करें...',
      samplesLabel: 'नमूना संदेश आज़माएं',
      uploadScreenshot: 'स्क्रीनशॉट अपलोड करें (डेमो OCR)',
      removeScreenshot: 'स्क्रीनशॉट हटाएं',
      screenshotPreviewLabel: 'अपलोड किया गया स्क्रीनशॉट (डेमो OCR पूर्वावलोकन)',
      demoOcrNotice:
        'डेमो मोड: स्क्रीनशॉट अपलोड करने पर फ़ोटो का पूर्वावलोकन दिखता है और डेमो OCR टेक्स्ट लोड होता है। AI को भेजने से पहले OTP और फोन नंबर अपने-आप छिपा दिए जाते हैं।',
      analyzeBtn: 'संदेश की जांच करें',
      clearBtn: 'साफ़ करें',
      classificationLabel: 'संदेश का प्रकार',
      maskedPrivacyLabel: 'गोपनीयता सुरक्षा लागू',
      maskedCountNote: 'AI विश्लेषण से पहले छिपाए गए संवेदनशील अंश',
      rawNeverStoredNote: 'असली SMS संदेश स्थायी रूप से सहेजे नहीं जाते हैं।',
      highlightedPhrasesLabel: 'संदिग्ध शब्द मिले',
      reasonsLabel: 'यह चेतावनी क्यों दी गई',
      recommendedActionLabel: 'सुझाया गया कदम',
      saveActivity: 'गतिविधि में सहेजें',
      engineLabel: 'विश्लेषण प्रणाली',
    },
    scamGym: {
      title: 'स्कैम जिम — सुरक्षित अभ्यास',
      subtitle: '10 असली जैसी स्थितियों में ठगी पहचानने का अभ्यास करें।',
      sandboxNotice: 'केवल नकली पैसों का अभ्यास — असली पैसे नहीं लगते',
      walletLabel: 'अभ्यास वॉलेट',
      scoreLabel: 'सुरक्षा स्कोर',
      progressLabel: 'पूरे हुए अभ्यास',
      restartBtn: 'फिर से शुरू करें',
      startFromOne: 'अभ्यास 1 से शुरू करें',
      recentRunsTitle: 'पिछले अभ्यास परिणाम',
      chooseScenarioTitle: 'अभ्यास के लिए कोई स्थिति चुनें',
      practiseBtn: 'अभ्यास करें',
      scenarioOf: 'में से',
      fromLabel: 'स्रोत',
      listenBtn: 'सुनें',
      safeChoiceTitle: 'सुरक्षित चुनाव! (+100 अंक)',
      unsafeChoiceTitle: 'असुरक्षित चुनाव',
      goldenRuleLabel: 'मुख्य नियम',
      nextScenario: 'अगला अभ्यास',
      viewFinalResult: 'अंतिम परिणाम देखें',
      finishSave: 'समाप्त करें और स्कोर सहेजें',
      practiceComplete: 'अभ्यास पूरा हुआ!',
      allScenariosBtn: 'सभी 10 अभ्यास',
      askSaathiHint: 'इस स्थिति के बारे में साथी से पूछें',
      incompleteTranslationNote: '',
    },
    safetyKit: {
      title: 'सुरक्षा किट (धोखाधड़ी के बाद मदद)',
      subtitle: 'यदि धोखाधड़ी की आशंका हो तो शांत रहकर ये कदम उठाएं।',
      disclaimer:
        'महत्वपूर्ण: यह केवल मार्गदर्शन उपकरण है। यहाँ जानकारी लिखने से पुलिस या बैंक में आधिकारिक शिकायत दर्ज नहीं होती।',
      stepsHeading: '7 आपातकालीन कदम',
      steps: [
        'कदम 1 – संदिग्ध ठग से बात करना तुरंत बंद करें और नंबर ब्लॉक करें।',
        'कदम 2 – OTP, PIN, पासवर्ड या कोई अन्य बैंक जानकारी साझा न करें।',
        'कदम 3 – अपने बैंक के आधिकारिक हेल्पलाइन नंबर या शाखा से तुरंत संपर्क करें।',
        'कदम 4 – यदि पैसे गए हैं, तो तुरंत राष्ट्रीय साइबर क्राइम हेल्पलाइन 1930 पर कॉल करें।',
        'कदम 5 – आधिकारिक वेबसाइट https://cybercrime.gov.in पर जाएं।',
        'कदम 6 – स्क्रीनशॉट, ट्रांज़ैक्शन आईडी, फोन नंबर, संदेश और समय संभाल कर रखें।',
        'कदम 7 – खाता और कार्ड सुरक्षित करने के लिए बैंक के निर्देशों का पालन करें।',
      ],
      evidenceHeading: 'सबूत और घटना नोट्स सूची',
      checklistLabels: {
        stoppedContact: 'कॉल करने वाले से बात बंद की और नंबर ब्लॉक किया',
        securedPinOtp: 'कोई और OTP, PIN या पासवर्ड साझा नहीं किया',
        savedScreenshots: 'SMS, WhatsApp और भुगतान स्क्रीन के स्क्रीनशॉट सहेजे',
        notedTransactionId: 'ट्रांज़ैक्शन आईडी / UTR नंबर और समय लिखा',
        calledBank: 'खाता सुरक्षित करने के लिए बैंक के आधिकारिक नंबर पर कॉल किया',
        called1930: 'राष्ट्रीय साइबर क्राइम हेल्पलाइन 1930 पर कॉल किया',
        visitedPortal: 'आधिकारिक शिकायत के लिए cybercrime.gov.in देखा',
      },
      fields: {
        callerNumber: 'संदिग्ध कॉलर का नंबर',
        upiId: 'संदिग्ध UPI आईडी',
        transactionId: 'ट्रांज़ैक्शन आईडी / UTR नंबर',
        amount: 'राशि (₹)',
        dateTime: 'तारीख और समय',
        description: 'घटना का विवरण',
        notes: 'अतिरिक्त नोट्स',
      },
      saveEvidence: 'नोट्स स्थानीय रूप से सहेजें',
      savedLocally: 'स्थानीय रूप से सहेजा गया',
      copySummary: 'सारांश कॉपी करें',
      copied: 'सारांश कॉपी हो गया!',
      downloadNotes: 'नोट्स डाउनलोड करें (.txt)',
    },
    fraudReport: {
      title: 'धोखाधड़ी रिपोर्ट और चेतावनी',
      subtitle: 'संदिग्ध UPI आईडी, नंबर या संदेश की जानकारी दर्ज करें।',
      demoNotice:
        'प्रोटोटाइप सूचना: यहाँ दर्ज रिपोर्ट केवल इस डेमो डेटाबेस में सहेजी जाती हैं, आधिकारिक पुलिस रिपोर्ट नहीं। एक रिपोर्ट पर किसी को दोषी नहीं माना जाता।',
      formTitle: 'संदिग्ध जानकारी दर्ज करें',
      reportTypeLabel: 'रिपोर्ट का प्रकार',
      identifierLabel: 'संदिग्ध UPI आईडी / फोन / वेबसाइट',
      dateLabel: 'घटना की तारीख',
      amountLabel: 'राशि (वैकल्पिक, ₹)',
      descriptionLabel: 'विवरण',
      attachLabel: 'सबूत स्क्रीनशॉट जोड़ें (वैकल्पिक डेमो)',
      submitBtn: 'डेमो रिपोर्ट दर्ज करें',
      reputationHeading: 'डेमो प्रतिष्ठा डेटाबेस',
      reviewWorkflowNote:
        'समीक्षा प्रक्रिया: दर्ज → समीक्षाधीन → समीक्षित → 3+ सत्यापित रिपोर्ट के बाद ही चेतावनी।',
      searchPlaceholder: 'UPI आईडी या फोन नंबर खोजें...',
      yourReportsTitle: 'आपकी दर्ज डेमो रिपोर्ट्स',
      emptyReports: 'अभी तक कोई रिपोर्ट दर्ज नहीं की गई है।',
    },
    activity: {
      emptyTitle: 'अभी कोई गतिविधि दर्ज नहीं है',
      emptyDesc:
        'अपना लॉग बनाने के लिए भुगतान जांच, संदेश जांच या स्कैम जिम का उपयोग करें।',
      clearTitle: 'क्या सारा इतिहास हटाएं?',
      clearMessage:
        'इससे इस डिवाइस से आपकी सभी सहेजी गई सुरक्षा जांच और अभ्यास रिकॉर्ड हट जाएंगे।',
      closeBtn: 'बंद करें',
    },
    settings: {
      profileTitle: 'आपकी प्रोफ़ाइल',
      nameLabel: 'आपका नाम',
      familyNameLabel: 'विश्वसनीय परिवार सदस्य (वैकल्पिक)',
      familyPhoneLabel: 'परिवार का फोन नंबर (केवल इसी डिवाइस पर सहेजा जाएगा)',
      saveProfileBtn: 'प्रोफ़ाइल सहेजें',
      profileSaved: 'प्रोफ़ाइल सहेजी गई',
      accessibilityTitle: 'भाषा और सुगम्यता',
      preferredLanguage: 'पसंदीदा भाषा',
      textSize: 'अक्षरों का आकार',
      speechSpeed: 'आवाज़ की गति',
      highContrastToggle: 'उच्च कंट्रास्ट मोड (गहरे बॉर्डर और साफ सफेद कार्ड)',
      voiceAutoReadToggle: 'साथी के जवाब अपने-आप पढ़कर सुनाएं',
      notificationsHeading: 'सूचना और रिमाइंडर प्राथमिकताएं',
      scamRemindersToggle: 'साप्ताहिक धोखाधड़ी सुरक्षा रिमाइंडर',
      saathiSimpleToggle: 'साथी की बहुत सरल भाषा मोड',
      privacyTitle: 'गोपनीयता और सुरक्षा गारंटी',
      aboutTitle: 'PaySaathi और तकनीक के बारे में',
      testSuiteTitle: 'इंटरैक्टिव परीक्षण परिदृश्य (डेमो सत्यापन)',
      runTestsBtn: 'सभी सुरक्षा परीक्षण चलाएं',
    },
    emergency: {
      title: 'आपातकालीन साइबर क्राइम मदद',
      subtitle: 'यदि पैसे कट गए हैं या OTP बता दिया है तो तुरंत कदम उठाएं।',
      helplineLabel: 'राष्ट्रीय साइबर क्राइम हेल्पलाइन (भारत)',
      helplineNumber: '1930',
      portalUrl: 'https://cybercrime.gov.in',
      callNow: 'अभी 1930 पर कॉल करें',
      openPortal: 'cybercrime.gov.in खोलें',
      bankGuidanceTitle: 'अपने बैंक को भी तुरंत कॉल करें',
      bankGuidance:
        'केवल अपने एटीएम/डेबिट कार्ड या पासबुक पर छपे आधिकारिक नंबर पर ही कॉल करें।',
      safetyKitPrompt: '7-कदम वाली सुरक्षा सूची और सबूत नोट्स चाहिए?',
      close: 'बंद करें',
    },
    saathi: {
      name: 'साथी',
      role: 'आपका डिजिटल सुरक्षा मित्र',
      subtitleRule: 'स्क्रीन-सहायक · कभी OTP/PIN नहीं मांगता',
      greeting:
        'नमस्ते! मैं साथी हूँ। किसी भी भुगतान, संदिग्ध संदेश या इस स्क्रीन के बारे में पूछें। मैं कभी आपसे OTP या PIN नहीं पूछूँगा।',
      inputPlaceholder: 'आसान शब्दों में साथी से पूछें...',
      send: 'पूछें',
      speakHint: 'बोलने के लिए माइक दबाएं या नीचे दिया कोई सवाल चुनें।',
      repeatBtn: 'दोबारा सुनें',
      simpleToggle: 'बहुत सरल शब्द',
      stopSpeaking: 'आवाज़ रोकें',
      listenBtn: 'सुनें',
      thinking: 'साथी सोच रहा है...',
      quickPrompts: {
        dashboard: [
          'इस स्क्रीन का उपयोग कैसे करें?',
          'भुगतान सुरक्षित है या नहीं कैसे जांचें?',
          'यदि कोई OTP मांगे तो क्या करें?',
          'हेल्पलाइन 1930 क्या है?',
        ],
        'pay-guard': [
          'यह भुगतान लाल चेतावनी क्यों दिखा रहा है?',
          'क्या फोन कॉल पर रहते हुए पैसे भेजना सुरक्षित है?',
          'UPI कलेक्ट रिक्वेस्ट क्या होती है?',
        ],
        'message-explainer': [
          'नकली बैंक SMS कैसे पहचानें?',
          'क्या SMS में आए KYC लिंक असली होते हैं?',
          'बिजली कटने की धमकी वाले SMS का क्या करें?',
        ],
        'scam-gym': [
          'स्कैम जिम कैसे काम करता है?',
          'ठग QR कोड स्कैन करने को क्यों कहते हैं?',
        ],
        'safety-kit': [
          'पैसे कट जाने पर सबसे पहले क्या करें?',
          '1930 हेल्पलाइन पर कॉल कैसे करें?',
        ],
        'fraud-report': [
          'क्या यहाँ रिपोर्ट करने से पुलिस शिकायत दर्ज होती है?',
          'एक रिपोर्ट को समीक्षाधीन क्यों रखा जाता है?',
        ],
        activity: [
          'मेरा इतिहास कहाँ सहेजा जाता है?',
          'क्या PaySaathi मेरे असली SMS सहेजता है?',
        ],
        settings: [
          'अक्षरों को बड़ा कैसे करें?',
          'भाषा कैसे बदलें?',
        ],
        'scan-pay': [
          'मैं यह QR कोड कैसे स्कैन करूँ?',
          'पैसे प्राप्त कैसे करें?',
          'क्या यह भुगतान सुरक्षित है?',
        ],
        'send-money': [
          'क्या यह भुगतान सुरक्षित है?',
          'पैसे प्राप्त कैसे करें?',
          'भुगतान से पहले सुरक्षा जांच क्यों होती है?',
        ],
        'bank-accounts': [
          'क्या PaySaathi मेरा UPI PIN या पासवर्ड सहेजता है?',
          'इस स्क्रीन का उपयोग कैसे करें?',
        ],
        'payment-history': [
          'भुगतान की स्थिति लंबित या अज्ञात क्यों दिखती है?',
          'क्या डेमो रसीद बैंक का असली प्रमाण है?',
        ],
        'saved-recipients': [
          'परिवार का संपर्क कैसे जोड़ें?',
          'क्या सहेजे गए संपर्क की भी जांच होती है?',
        ],
      },
    },
    common: {
      disclaimer:
        'PaySaathi केवल सुरक्षा मार्गदर्शन देता है और किसी भी लेन-देन के सुरक्षित होने की गारंटी नहीं देता।',
      loading: 'सुरक्षित जांच हो रही है...',
      saved: 'हाल की गतिविधि में सहेजा गया',
      back: 'वापस',
      confirm: 'पुष्टि करें',
      cancel: 'रद्द करें',
      clearHistory: 'इतिहास साफ़ करें',
    },
  },

  kn: {
    appName: 'PaySaathi',
    tagline: 'ಧ್ವನಿ ಮಾರ್ಗದರ್ಶಿತ ಸುರಕ್ಷಿತ ಪಾವತಿ ಸಹಾಯಕ',
    languageName: 'ಕನ್ನಡ',
    nav: {
      home: 'ಮುಖಪುಟ',
      payGuard: 'ಪಾವತಿ ತಪಾಸಣೆ',
      messages: 'ಸಂದೇಶ ತಪಾಸಣೆ',
      scamGym: 'ಸ್ಕ್ಯಾಮ್ ಅಭ್ಯಾಸ',
      safetyKit: 'ಸುರಕ್ಷತಾ ಕಿಟ್',
      report: 'ವರದಿ',
      activity: 'ಚಟುವಟಿಕೆ',
      settings: 'ಸೆಟ್ಟಿಂಗ್‌ಗಳು',
      emergency: '1930 ಸಹಾಯ',
      menu: 'ಮೆನು',
      toolsTitle: 'PaySaathi ಸಾಧನಗಳು',
      scanPay: 'ಸ್ಕ್ಯಾನ್ ಮತ್ತು ಪೇ',
      sendMoney: 'ಹಣ ಕಳುಹಿಸಿ',
      bankAccounts: 'ನನ್ನ ಬ್ಯಾಂಕ್ ಖಾತೆಗಳು',
      paymentHistory: 'ಪಾವತಿ ಇತಿಹಾಸ',
      savedRecipients: 'ಸಂಪರ್ಕಕ್ಕೆ ಪಾವತಿ',
      receipts: 'ವಹಿವಾಟು ರಸೀದಿಗಳು',
    },
    payments: {
      sectionTitle: 'ಪಾವತಿಗಳು (ಸುರಕ್ಷಿತ ಡೆಮೊ)',
      sectionSubtitle: 'ಪ್ರತಿ ಪಾವತಿಗೆ ಮುನ್ನ PaySaathi ವಂಚನೆ ತಪಾಸಣೆ ನಡೆಸುತ್ತದೆ.',
      demoModeTag: 'ಡೆಮೊ ಮೋಡ್ · ಬ್ರೌಸರ್‌ನಲ್ಲಿ ನಿಜವಾದ ಹಣ ವರ್ಗಾವಣೆ ಆಗುವುದಿಲ್ಲ',
      summaryCardTitle: 'ಪಾವತಿ ಖಾತೆ ಸಾರಾಂಶ',
      linkedStatusLabel: 'ಲಿಂಕ್ ಮಾಡಿದ ಖಾತೆ',
      preferredMethodLabel: 'ಆದ್ಯತೆಯ ವಿಧಾನ',
      recentTxLabel: 'ಇತ್ತೀಚಿನ ವಹಿವಾಟು',
      pendingAlertTitle: 'ಬಾಕಿ ಇರುವ ಪಾವತಿ ದೃಢೀಕರಣಕ್ಕಾಗಿ ಕಾಯುತ್ತಿದೆ',
      enterUpiAction: 'UPI ಐಡಿ ನಮೂದಿಸಿ',
      payContactAction: 'ಸಂಪರ್ಕಕ್ಕೆ ಪಾವತಿ',
      receiptsAction: 'ವಹಿವಾಟು ರಸೀದಿಗಳು',
      safetyAdviceHeading: 'ಹಣ ಕಳುಹಿಸುವ ಮೊದಲು ನೆನಪಿಡಿ',
      safetyAdvice: [
        'ಹಣ ಪಡೆಯಲು ಎಂದಿಗೂ QR ಕೋಡ್ ಸ್ಕ್ಯಾನ್ ಮಾಡಬೇಡಿ.',
        'ಹಣ ಸ್ವೀಕರಿಸಲು ಎಂದಿಗೂ ನಿಮ್ಮ UPI PIN ನಮೂದಿಸಬೇಡಿ.',
        'ಯಾವುದೇ ಪಾವತಿಯನ್ನು ಅನುಮೋದಿಸುವ ಮೊದಲು ಸ್ವೀಕರಿಸುವವರ ಹೆಸರು ಮತ್ತು ಮೊತ್ತವನ್ನು ಖಚಿತಪಡಿಸಿಕೊಳ್ಳಿ.',
        'ಫೋನ್ ಕರೆಯಲ್ಲಿ ಯಾರಾದರೂ ಅವಸರ ಮಾಡುತ್ತಿದ್ದರೆ ಅಥವಾ OTP ಕೇಳುತ್ತಿದ್ದರೆ ತಕ್ಷಣ ನಿಲ್ಲಿಸಿ.',
      ],
      verdictGreen: 'ಪ್ರಮುಖ ಎಚ್ಚರಿಕೆಯ ಚಿಹ್ನೆಗಳು ಕಂಡುಬಂದಿಲ್ಲ. ದಯವಿಟ್ಟು ಅನುಮೋದಿಸುವ ಮೊದಲು ಸ್ವೀಕರಿಸುವವರನ್ನು ಪರಿಶೀಲಿಸಿ.',
      verdictAmber: 'ಎಚ್ಚರಿಕೆ. ಕೆಲವು ಎಚ್ಚರಿಕೆಯ ಚಿಹ್ನೆಗಳು ಕಂಡುಬಂದಿವೆ. ಮುಂದುವರಿಯುವ ಮೊದಲು ಸ್ವೀಕರಿಸುವವರನ್ನು ಎಚ್ಚರಿಕೆಯಿಂದ ಪರಿಶೀಲಿಸಿ.',
      verdictRed: 'ಬಲವಾದ ವಂಚನೆ ಎಚ್ಚರಿಕೆ. ಈ ಪಾವತಿಯನ್ನು ನಿಲ್ಲಿಸಿ ಸ್ವೀಕರಿಸುವವರನ್ನು ಸ್ವತಂತ್ರವಾಗಿ ಪರಿಶೀಲಿಸಲು ನಾವು ಶಿಫಾರಸು ಮಾಡುತ್ತೇವೆ.',
      unverifiedReturnMsg: 'ಪಾವತಿ ಸ್ಥಿತಿಯನ್ನು ದೃಢೀಕರಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸುವ ಮೊದಲು ದಯವಿಟ್ಟು ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಅಥವಾ UPI ಆಪ್ ಪರಿಶೀಲಿಸಿ.',
      receiptDemoStamp: 'DEMO – NO REAL MONEY TRANSFERRED (ನಿಜವಾದ ಹಣ ವರ್ಗಾವಣೆ ಆಗಿಲ್ಲ)',
      receiptNotOfficialProof: 'ಸಿಮ್ಯುಲೇಟೆಡ್ ಡೆಮೊ ರಸೀದಿ — ಅಧಿಕೃತ ಬ್ಯಾಂಕ್ ಪುರಾವೆಯಲ್ಲ',
      noPinPromise: 'PaySaathi ಎಂದಿಗೂ ನಿಮ್ಮ UPI PIN, OTP ಅಥವಾ ಬ್ಯಾಂಕ್ ಪಾಸ್‌ವರ್ಡ್ ಅನ್ನು ಕೇಳುವುದಿಲ್ಲ ಅಥವಾ ಉಳಿಸುವುದಿಲ್ಲ.',
      checkStatusBtn: 'ಸ್ಥಿತಿ ಪರಿಶೀಲಿಸಿ',
      viewReceiptBtn: 'ರಸೀದಿ ನೋಡಿ',
    },
    dashboard: {
      welcomePrefix: 'ನಮಸ್ಕಾರ',
      subtitle: 'ಹಣ ಕಳುಹಿಸುವ ಮೊದಲು ಪರಿಶೀಲಿಸಿ. PaySaathi ಎಂದಿಗೂ OTP ಅಥವಾ PIN ಕೇಳುವುದಿಲ್ಲ.',
      languageLabel: 'ಭಾಷೆ',
      askSaathiBtn: 'ಸಾಥಿ ಜೊತೆ ಮಾತನಾಡಿ',
      payGuardTitle: 'ಪಾವತಿ ಸುರಕ್ಷತೆ ಪರಿಶೀಲಿಸಿ',
      payGuardDesc: 'ಹಣ ಕಳುಹಿಸುವ ಮೊದಲು UPI ಐಡಿ ಅಥವಾ ಕರೆಯ ಒತ್ತಡವನ್ನು ಪರಿಶೀಲಿಸಿ.',
      payGuardCta: 'ತಪಾಸಣೆ ಪ್ರಾರಂಭಿಸಿ',
      messageTitle: 'ಸಂದೇಶ ವಿವರಣೆಗಾರ',
      messageDesc: 'ಅನುಮಾನಾಸ್ಪದ SMS ಅಥವಾ WhatsApp ಸಂದೇಶವನ್ನು ಪರಿಶೀಲಿಸಿ.',
      scamGymTitle: 'ಸ್ಕ್ಯಾಮ್ ಜಿಮ್ (ಅಭ್ಯಾಸ)',
      scamGymDesc: 'ನಕಲಿ ಹಣದೊಂದಿಗೆ 10 ಸಾಮಾನ್ಯ ವಂಚನೆಗಳನ್ನು ಗುರುತಿಸಲು ಅಭ್ಯಾಸ ಮಾಡಿ.',
      safetyKitTitle: 'ಸುರಕ್ಷತಾ ಕಿಟ್',
      safetyKitDesc: 'ವಂಚನೆ ನಡೆದಿದ್ದರೆ 7 ತುರ್ತು ಕ್ರಮಗಳು ಮತ್ತು ಸಾಕ್ಷ್ಯ ಪಟ್ಟಿ.',
      reportTitle: 'ವಂಚನೆ ವರದಿ',
      reportDesc: 'ಅನುಮಾನಾಸ್ಪದ UPI ಐಡಿ ಅಥವಾ ಸಂಖ್ಯೆಯನ್ನು ವರದಿ ಮಾಡಿ.',
      activityTitle: 'ಇತ್ತೀಚಿನ ಚಟುವಟಿಕೆ',
      activityDesc: 'ನಿಮ್ಮ ಹಿಂದಿನ ಸುರಕ್ಷತಾ ತಪಾಸಣೆ ಮತ್ತು ಅಂಕಗಳನ್ನು ನೋಡಿ.',
      settingsTitle: 'ಪ್ರೊಫೈಲ್ ಮತ್ತು ಸೆಟ್ಟಿಂಗ್‌ಗಳು',
      settingsDesc: 'ದೊಡ್ಡ ಅಕ್ಷರಗಳು, ಸ್ಪಷ್ಟ ಬಣ್ಣ, ಧ್ವನಿ ವೇಗ ಮತ್ತು ಭಾಷೆ ಬದಲಿಸಿ.',
      emergencyTitle: 'ತುರ್ತು ಸೈಬರ್ ಕ್ರೈಮ್ ಸಹಾಯ',
      emergencyDesc: 'ಹಣ ಕಳೆದುಕೊಂಡಿದ್ದರೆ ಅಥವಾ OTP ಹಂಚಿಕೊಂಡಿದ್ದರೆ ತಕ್ಷಣ ಕ್ರಮ ಕೈಗೊಳ್ಳಿ:',
      emergencyMoreLink: 'ಬ್ಯಾಂಕ್ ಮತ್ತು ಸಾಕ್ಷ್ಯ ಮಾರ್ಗದರ್ಶನ ನೋಡಿ →',
      call1930: 'ಸಹಾಯವಾಣಿ 1930 ಗೆ ಕರೆ ಮಾಡಿ',
      visitPortal: 'cybercrime.gov.in ತೆರೆಯಿರಿ',
      recentHeading: 'ಇತ್ತೀಚಿನ ಚಟುವಟಿಕೆ',
      viewAll: 'ಎಲ್ಲಾ ನೋಡಿ',
      emptyRecent:
        'ಇನ್ನೂ ಯಾವುದೇ ಚಟುವಟಿಕೆ ಇಲ್ಲ. ಪಾವತಿ ಅಥವಾ ಸಂದೇಶ ತಪಾಸಣೆ ಬಳಸಿ ನೋಡಿ.',
      safetyRuleBanner:
        'ಸುರಕ್ಷತಾ ಭರವಸೆ: PaySaathi ನಿಮ್ಮ ಬ್ಯಾಂಕಿಗೆ ಸಂಪರ್ಕಗೊಳ್ಳುವುದಿಲ್ಲ, ನಿಜವಾದ ಹಣ ಕಳುಹಿಸುವುದಿಲ್ಲ ಮತ್ತು OTP ಅಥವಾ UPI PIN ಕೇಳುವುದಿಲ್ಲ.',
    },
    payGuard: {
      title: 'ಪೇ ಗಾರ್ಡ್ ಮತ್ತು ಒತ್ತಡ ಪತ್ತೆದಾರ',
      subtitle: 'ಪಾವತಿ ಮಾಡುವ ಮೊದಲು ಈ ಸರಳ ಪ್ರಶ್ನೆಗಳಿಗೆ ಉತ್ತರಿಸಿ.',
      presetsLabel: 'ತ್ವರಿತ ಡೆಮೊ ಪರೀಕ್ಷೆಗಳು',
      recipientName: 'ಹಣ ಪಡೆಯುವವರ ಹೆಸರು',
      recipientIdentifier: 'UPI ಐಡಿ ಅಥವಾ ಫೋನ್ ಸಂಖ್ಯೆ',
      amount: 'ಮೊತ್ತ (₹)',
      reason: 'ಪಾವತಿಯ ಕಾರಣ',
      questionsHeading: 'ಸುರಕ್ಷತಾ ಪ್ರಶ್ನೆಗಳು',
      qNewRecipient: 'ನೀವು ಹಿಂದೆಂದೂ ಹಣ ಕಳುಹಿಸದ ಹೊಸ ವ್ಯಕ್ತಿಯೇ?',
      qOnCall: 'ನೀವು ಈಗ ಫೋನ್ ಕರೆಯಲ್ಲಿ ಮಾತನಾಡುತ್ತಿದ್ದೀರಾ?',
      qPressuring: 'ಕರೆ ಮಾಡಿದವರು ನಿಮಗೆ ಒತ್ತಡ ಹಾಕುತ್ತಿದ್ದಾರೆಯೇ?',
      qUrgent: 'ತಕ್ಷಣವೇ ಈಗಲೇ ಹಣ ಕಳುಹಿಸಲು ಹೇಳಲಾಗಿದೆಯೇ?',
      qSecrecy: 'ಇದನ್ನು ಕುಟುಂಬದಿಂದ ರಹಸ್ಯವಾಗಿಡಲು ಹೇಳಲಾಗಿದೆಯೇ?',
      qAuthority: 'ಕರೆ ಮಾಡಿದವರು ಬ್ಯಾಂಕ್, ಪೊಲೀಸ್, ಸರ್ಕಾರ ಅಥವಾ ವಿದ್ಯುತ್ ಇಲಾಖೆ ಎಂದು ಹೇಳುತ್ತಿದ್ದಾರೆಯೇ?',
      qOtpPin: 'ಯಾರಾದರೂ ನಿಮ್ಮ OTP, UPI PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಕೇಳಿದ್ದಾರೆಯೇ?',
      qCollectRequest: 'ಇದು Pay ಒತ್ತಲು ಕೇಳುವ UPI ಕಲೆಕ್ಟ್ ವಿನಂತಿಯೇ?',
      authorityOptions: {
        none: 'ಇಲ್ಲ — ಪರಿಚಿತರು / ಅಂಗಡಿ / ವೈಯಕ್ತಿಕ',
        bank: 'ಹೌದು — ಬ್ಯಾಂಕ್ ಅಧಿಕಾರಿ',
        electricity: 'ಹೌದು — ವಿದ್ಯುತ್ / ಗ್ಯಾಸ್ ಇಲಾಖೆ',
        police: 'ಹೌದು — ಪೊಲೀಸ್ / ಸೈಬರ್ ಸೆಲ್',
        government: 'ಹೌದು — ಸರ್ಕಾರಿ / ತೆರಿಗೆ / ಪಿಂಚಣಿ ಅಧಿಕಾರಿ',
        other: 'ಹೌದು — ಇತರ ಅಧಿಕಾರಿ',
      },
      yes: 'ಹೌದು',
      no: 'ಇಲ್ಲ',
      checkNow: 'ಪಾವತಿ ಸುರಕ್ಷತೆ ಪರಿಶೀಲಿಸಿ',
      resetForm: 'ಫಾರ್ಮ್ ತೆರವುಗೊಳಿಸಿ',
      verdictGreen: 'ಹಸಿರು — ಪ್ರಮುಖ ಎಚ್ಚರಿಕೆಯ ಚಿಹ್ನೆಗಳು ಕಂಡುಬಂದಿಲ್ಲ',
      verdictAmber: 'ಹಳದಿ — ಎಚ್ಚರಿಕೆ: ಕಳುಹಿಸುವ ಮೊದಲು ಸ್ವತಂತ್ರವಾಗಿ ಪರಿಶೀಲಿಸಿ',
      verdictRed: 'ಕೆಂಪು — ಬಲವಾದ ಎಚ್ಚರಿಕೆ: ನಿಲ್ಲಿಸಿ ಮತ್ತು ಪರಿಶೀಲಿಸಿ',
      riskScoreLabel: 'ಮಾಹಿತಿ ಅಪಾಯದ ಅಂಕ',
      mlScoreLabel: 'ಸಿಮ್ಯುಲೇಟೆಡ್ ML ಅಂಕ',
      detectedSigns: 'ಪತ್ತೆಯಾದ ಎಚ್ಚರಿಕೆ ಚಿಹ್ನೆಗಳು',
      noSignsText: 'ಯಾವುದೇ ಪ್ರಮುಖ ಎಚ್ಚರಿಕೆಯ ಚಿಹ್ನೆಗಳು ಕಂಡುಬಂದಿಲ್ಲ.',
      recommendedActions: 'ನೀವು ಈಗ ಏನು ಮಾಡಬೇಕು',
      paymentDetailsTitle: 'ಪರಿಶೀಲಿಸಿದ ಪಾವತಿ ವಿವರಗಳು',
      recipientLabel: 'ಸ್ವೀಕರಿಸುವವರು',
      upiPhoneLabel: 'UPI / ಫೋನ್',
      amountLabel: 'ಮೊತ್ತ',
      reasonLabel: 'ಕಾರಣ',
      hybridTitle: 'ವಿವರಣಾತ್ಮಕ ವಂಚನೆ ಮತ್ತು ML ವಿಶ್ಲೇಷಣೆ',
      reputationLabel: 'ಖ್ಯಾತಿ ಡೇಟಾಬೇಸ್',
      noReputationMatch: 'ಹಿಂದಿನ ಸಮುದಾಯ ವರದಿಗಳು ಕಂಡುಬಂದಿಲ್ಲ',
      pipelineToggle: '5-ಹಂತದ ತಪಾಸಣಾ ವಿನ್ಯಾಸ ಮತ್ತು API ಮಾಹಿತಿ ನೋಡಿ',
      askSaathiResult: 'ಸಾಥಿಯಿಂದ ವಿವರಣೆ ಕೇಳಿ',
      saveToActivity: 'ಇತ್ತೀಚಿನ ಚಟುವಟಿಕೆಯಲ್ಲಿ ಉಳಿಸಿ',
      editAnother: 'ಮತ್ತೊಂದು ಪಾವತಿ ಪರಿಶೀಲಿಸಿ',
      backToHome: 'ಮುಖಪುಟಕ್ಕೆ ಹಿಂತಿರುಗಿ',
      readAloud: 'ಧ್ವನಿಯಲ್ಲಿ ಕೇಳಿ',
      liveRepMatch: 'ಖ್ಯಾತಿ ಡೇಟಾಬೇಸ್‌ನಲ್ಲಿ ಎಚ್ಚರಿಕೆ ದಾಖಲೆ ಕಂಡುಬಂದಿದೆ',
    },
    messageExplainer: {
      title: 'ಸಂದೇಶ ವಿವರಣೆಗಾರ',
      subtitle: 'SMS ಅಥವಾ WhatsApp ಸಂದೇಶ ನಿಜವೇ ಅಥವಾ ವಂಚನೆಯೇ ಎಂದು ಪರಿಶೀಲಿಸಿ.',
      pasteLabel: 'ಸಂದೇಶವನ್ನು ಇಲ್ಲಿ ಬರೆಯಿರಿ ಅಥವಾ ಪೇಸ್ಟ್ ಮಾಡಿ',
      placeholder: 'ಅನುಮಾನಾಸ್ಪದ ಸಂದೇಶವನ್ನು ಇಲ್ಲಿ ಪೇಸ್ಟ್ ಮಾಡಿ...',
      samplesLabel: 'ಮಾದರಿ ಸಂದೇಶವನ್ನು ಪ್ರಯತ್ನಿಸಿ',
      uploadScreenshot: 'ಸ್ಕ್ರೀನ್‌ಶಾಟ್ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ (ಡೆಮೊ OCR)',
      removeScreenshot: 'ಸ್ಕ್ರೀನ್‌ಶಾಟ್ ತೆಗೆದುಹಾಕಿ',
      screenshotPreviewLabel: 'ಅಪ್‌ಲೋಡ್ ಮಾಡಿದ ಸ್ಕ್ರೀನ್‌ಶಾಟ್ (ಡೆಮೊ OCR ಮುನ್ನೋಟ)',
      demoOcrNotice:
        'ಡೆಮೊ ಮೋಡ್: ಚಿತ್ರದ ಮುನ್ನೋಟವನ್ನು ತೋರಿಸುತ್ತದೆ ಮತ್ತು ಪರೀಕ್ಷೆಗಾಗಿ ಮಾದರಿ ಪಠ್ಯವನ್ನು ಲೋಡ್ ಮಾಡುತ್ತದೆ. AI ಗೆ ಕಳುಹಿಸುವ ಮೊದಲು OTP ಮತ್ತು ಫೋನ್ ಸಂಖ್ಯೆಗಳನ್ನು ಮರೆಮಾಡಲಾಗುತ್ತದೆ.',
      analyzeBtn: 'ಸಂದೇಶವನ್ನು ಪರಿಶೀಲಿಸಿ',
      clearBtn: 'ತೆರವುಗೊಳಿಸಿ',
      classificationLabel: 'ಸಂದೇಶದ ವರ್ಗ',
      maskedPrivacyLabel: 'ಗೌಪ್ಯತೆ ರಕ್ಷಣೆ ಅನ್ವಯಿಸಲಾಗಿದೆ',
      maskedCountNote: 'AI ವಿಶ್ಲೇಷಣೆಗೆ ಮುನ್ನ ಮರೆಮಾಡಿದ ಗೌಪ್ಯ ಮಾಹಿತಿ',
      rawNeverStoredNote: 'ಮೂಲ SMS ಸಂದೇಶಗಳನ್ನು ಶಾಶ್ವತವಾಗಿ ಉಳಿಸಲಾಗುವುದಿಲ್ಲ.',
      highlightedPhrasesLabel: 'ಅನುಮಾನಾಸ್ಪದ ಪದಗಳು',
      reasonsLabel: 'ಈ ಫಲಿತಾಂಶಕ್ಕೆ ಕಾರಣಗಳು',
      recommendedActionLabel: 'ಶಿಫಾರಸು ಮಾಡಿದ ಕ್ರಮ',
      saveActivity: 'ಚಟುವಟಿಕೆಯಲ್ಲಿ ಉಳಿಸಿ',
      engineLabel: 'ವಿಶ್ಲೇಷಣಾ ಎಂಜಿನ್',
    },
    scamGym: {
      title: 'ಸ್ಕ್ಯಾಮ್ ಜಿಮ್ — ಸುರಕ್ಷಿತ ಅಭ್ಯಾಸ',
      subtitle: '10 ನೈಜ ಜೀವನದ ಸನ್ನಿವೇಶಗಳೊಂದಿಗೆ ವಂಚನೆ ಗುರುತಿಸಲು ಅಭ್ಯಾಸ ಮಾಡಿ.',
      sandboxNotice: 'ನಕಲಿ ಹಣದ ಅಭ್ಯಾಸ ಮಾತ್ರ — ನಿಜವಾದ ಹಣ ಬಳಸಲಾಗುವುದಿಲ್ಲ',
      walletLabel: 'ಅಭ್ಯಾಸ ವಾಲೆಟ್',
      scoreLabel: 'ಸುರಕ್ಷತಾ ಅಂಕ',
      progressLabel: 'ಪೂರ್ಣಗೊಂಡ ಅಭ್ಯಾಸಗಳು',
      restartBtn: 'ಮತ್ತೆ ಪ್ರಾರಂಭಿಸಿ',
      startFromOne: 'ಅಭ್ಯಾಸ 1 ರಿಂದ ಪ್ರಾರಂಭಿಸಿ',
      recentRunsTitle: 'ಇತ್ತೀಚಿನ ಅಭ್ಯಾಸದ ಅಂಕಗಳು',
      chooseScenarioTitle: 'ಅಭ್ಯಾಸ ಮಾಡಲು ಯಾವುದೇ ಸನ್ನಿವೇಶವನ್ನು ಆರಿಸಿ',
      practiseBtn: 'ಅಭ್ಯಾಸ ಮಾಡಿ',
      scenarioOf: 'ರಲ್ಲಿ',
      fromLabel: 'ಕಳುಹಿಸಿದವರು',
      listenBtn: 'ಕೇಳಿ',
      safeChoiceTitle: 'ಸುರಕ್ಷಿತ ಆಯ್ಕೆ! (+100 ಅಂಕಗಳು)',
      unsafeChoiceTitle: 'ಅಸುರಕ್ಷಿತ ಆಯ್ಕೆ',
      goldenRuleLabel: 'ಮುಖ್ಯ ನಿಯಮ',
      nextScenario: 'ಮುಂದಿನ ಅಭ್ಯಾಸ',
      viewFinalResult: 'ಅಂತಿಮ ಫಲಿತಾಂಶ ನೋಡಿ',
      finishSave: 'ಮುಗಿಸಿ ಮತ್ತು ಅಂಕ ಉಳಿಸಿ',
      practiceComplete: 'ಅಭ್ಯಾಸ ಪೂರ್ಣಗೊಂಡಿದೆ!',
      allScenariosBtn: 'ಎಲ್ಲಾ 10 ಅಭ್ಯಾಸಗಳು',
      askSaathiHint: 'ಈ ಸನ್ನಿವೇಶದ ಬಗ್ಗೆ ಸಾಥಿಯನ್ನು ಕೇಳಿ',
      incompleteTranslationNote: '',
    },
    safetyKit: {
      title: 'ಸುರಕ್ಷತಾ ಕಿಟ್ (ವಂಚನೆ ನಂತರದ ಸಹಾಯ)',
      subtitle: 'ವಂಚನೆ ನಡೆದಿದೆ ಎಂದು ಅನುಮಾನ ಬಂದರೆ ಶಾಂತವಾಗಿ ಈ ಕ್ರಮಗಳನ್ನು ಅನುಸರಿಸಿ.',
      disclaimer:
        'ಮುಖ್ಯ ಸೂಚನೆ: ಇದು ಸಹಾಯಕ ಮಾರ್ಗದರ್ಶಿ ಮಾತ್ರ. ಇಲ್ಲಿ ವಿವರಗಳನ್ನು ಉಳಿಸುವುದರಿಂದ ಅಧಿಕೃತ ಪೊಲೀಸ್ ಅಥವಾ ಬ್ಯಾಂಕ್ ದೂರು ದಾಖಲಾಗುವುದಿಲ್ಲ.',
      stepsHeading: '7 ತುರ್ತು ಹಂತಗಳು',
      steps: [
        'ಹಂತ 1 – ಅನುಮಾನಾಸ್ಪದ ವಂಚಕರೊಂದಿಗೆ ಮಾತನಾಡುವುದನ್ನು ತಕ್ಷಣ ನಿಲ್ಲಿಸಿ ಮತ್ತು ಸಂಖ್ಯೆಯನ್ನು ಬ್ಲಾಕ್ ಮಾಡಿ.',
        'ಹಂತ 2 – OTP, PIN, ಪಾಸ್‌ವರ್ಡ್ ಅಥವಾ ಬ್ಯಾಂಕ್ ವಿವರಗಳನ್ನು ಹಂಚಿಕೊಳ್ಳಬೇಡಿ.',
        'ಹಂತ 3 – ನಿಮ್ಮ ಬ್ಯಾಂಕಿನ ಅಧಿಕೃತ ಸಹಾಯವಾಣಿ ಅಥವಾ ಶಾಖೆಯನ್ನು ತಕ್ಷಣ ಸಂಪರ್ಕಿಸಿ.',
        'ಹಂತ 4 – ಹಣ ಕಳೆದುಕೊಂಡಿದ್ದರೆ ತಕ್ಷಣ ರಾಷ್ಟ್ರೀಯ ಸೈಬರ್ ಕ್ರೈಮ್ ಸಹಾಯವಾಣಿ 1930 ಗೆ ಕರೆ ಮಾಡಿ.',
        'ಹಂತ 5 – ಅಧಿಕೃತ ಸೈಬರ್ ಕ್ರೈಮ್ ವೆಬ್‌ಸೈಟ್ https://cybercrime.gov.in ಗೆ ಭೇಟಿ ನೀಡಿ.',
        'ಹಂತ 6 – ಸ್ಕ್ರೀನ್‌ಶಾಟ್‌ಗಳು, ವಹಿವಾಟು ID, ಫೋನ್ ಸಂಖ್ಯೆಗಳು, ಸಂದೇಶಗಳು ಮತ್ತು ಸಮಯವನ್ನು ಉಳಿಸಿ.',
        'ಹಂತ 7 – ನಿಮ್ಮ ಖಾತೆ ಮತ್ತು ಕಾರ್ಡ್‌ಗಳನ್ನು ಸುರಕ್ಷಿತಗೊಳಿಸಲು ಬ್ಯಾಂಕಿನ ಸೂಚನೆಗಳನ್ನು ಅನುಸರಿಸಿ.',
      ],
      evidenceHeading: 'ಸಾಕ್ಷ್ಯ ಟಿಪ್ಪಣಿ ಮತ್ತು ಪರಿಶೀಲನಾ ಪಟ್ಟಿ',
      checklistLabels: {
        stoppedContact: 'ಕರೆ ಮಾಡಿದವರೊಂದಿಗೆ ಮಾತನಾಡುವುದನ್ನು ನಿಲ್ಲಿಸಿ ಸಂಖ್ಯೆ ಬ್ಲಾಕ್ ಮಾಡಿದ್ದೇನೆ',
        securedPinOtp: 'ಯಾವುದೇ OTP, PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಹಂಚಿಕೊಂಡಿಲ್ಲ',
        savedScreenshots: 'SMS, WhatsApp ಮತ್ತು ಪಾವತಿ ಪರದೆಯ ಸ್ಕ್ರೀನ್‌ಶಾಟ್ ಉಳಿಸಿದ್ದೇನೆ',
        notedTransactionId: 'ವಹಿವಾಟು ID / UTR ಸಂಖ್ಯೆ ಮತ್ತು ಸಮಯವನ್ನು ಬರೆದಿಟ್ಟಿದ್ದೇನೆ',
        calledBank: 'ಖಾತೆ ಸುರಕ್ಷಿತಗೊಳಿಸಲು ಬ್ಯಾಂಕಿನ ಅಧಿಕೃತ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿದ್ದೇನೆ',
        called1930: 'ರಾಷ್ಟ್ರೀಯ ಸೈಬರ್ ಕ್ರೈಮ್ ಸಹಾಯವಾಣಿ 1930 ಗೆ ಕರೆ ಮಾಡಿದ್ದೇನೆ',
        visitedPortal: 'ಅಧಿಕೃತ ದೂರು ದಾಖಲಿಸಲು cybercrime.gov.in ಭೇಟಿ ನೀಡಿದ್ದೇನೆ',
      },
      fields: {
        callerNumber: 'ಅನುಮಾನಾಸ್ಪದ ಕರೆ ಸಂಖ್ಯೆ',
        upiId: 'ಅನುಮಾನಾಸ್ಪದ UPI ಐಡಿ',
        transactionId: 'ವಹಿವಾಟು ID / UTR ಸಂಖ್ಯೆ',
        amount: 'ಮೊತ್ತ (₹)',
        dateTime: 'ದಿನಾಂಕ ಮತ್ತು ಸಮಯ',
        description: 'ಘಟನೆಯ ವಿವರಣೆ',
        notes: 'ಹೆಚ್ಚುವರಿ ಟಿಪ್ಪಣಿಗಳು',
      },
      saveEvidence: 'ಟಿಪ್ಪಣಿಗಳನ್ನು ಸ್ಥಳೀಯವಾಗಿ ಉಳಿಸಿ',
      savedLocally: 'ಸ್ಥಳೀಯವಾಗಿ ಉಳಿಸಲಾಗಿದೆ',
      copySummary: 'ಸಾರಾಂಶ ಕಾಪಿ ಮಾಡಿ',
      copied: 'ಸಾರಾಂಶ ಕಾಪಿ ಆಗಿದೆ!',
      downloadNotes: 'ಟಿಪ್ಪಣಿ ಡೌನ್‌ಲೋಡ್ ಮಾಡಿ (.txt)',
    },
    fraudReport: {
      title: 'ವಂಚನೆ ವರದಿ ಮತ್ತು ಎಚ್ಚರಿಕೆಗಳು',
      subtitle: 'ಅನುಮಾನಾಸ್ಪದ UPI ಐಡಿ, ಸಂಖ್ಯೆ ಅಥವಾ ಸಂದೇಶವನ್ನು ವರದಿ ಮಾಡಿ.',
      demoNotice:
        'ಪ್ರೋಟೋಟೈಪ್ ಸೂಚನೆ: ಇಲ್ಲಿ ಸಲ್ಲಿಸಿದ ವರದಿಗಳನ್ನು ಸ್ಥಳೀಯ ಡೆಮೊ ಡೇಟಾಬೇಸ್‌ನಲ್ಲಿ ಮಾತ್ರ ಉಳಿಸಲಾಗುತ್ತದೆ. ಒಂದೇ ದೃಢೀಕರಿಸದ ವರದಿಯಿಂದ ಯಾರನ್ನೂ ತಪ್ಪಿತಸ್ಥರೆಂದು ತೋರಿಸಲಾಗುವುದಿಲ್ಲ.',
      formTitle: 'ಅನುಮಾನಾಸ್ಪದ ವಿವರ ಸಲ್ಲಿಸಿ',
      reportTypeLabel: 'ವರದಿಯ ಪ್ರಕಾರ',
      identifierLabel: 'ಅನುಮಾನಾಸ್ಪದ UPI ಐಡಿ / ಫೋನ್ / ವೆಬ್‌ಸೈಟ್',
      dateLabel: 'ಘಟನೆಯ ದಿನಾಂಕ',
      amountLabel: 'ಮೊತ್ತ (ಐಚ್ಛಿಕ, ₹)',
      descriptionLabel: 'ವಿವರಣೆ',
      attachLabel: 'ಸಾಕ್ಷ್ಯ ಸ್ಕ್ರೀನ್‌ಶಾಟ್ ಲಗತ್ತಿಸಿ (ಡೆಮೊ)',
      submitBtn: 'ಡೆಮೊ ವರದಿ ಸಲ್ಲಿಸಿ',
      reputationHeading: 'ಡೆಮೊ ಖ್ಯಾತಿ ಡೇಟಾಬೇಸ್',
      reviewWorkflowNote:
        'ಪರಿಶೀಲನಾ ಹಂತಗಳು: ಸಲ್ಲಿಸಲಾಗಿದೆ → ಪರಿಶೀಲನೆಯಲ್ಲಿದೆ → ಪರಿಶೀಲಿಸಲಾಗಿದೆ → 3+ ದೃಢೀಕೃತ ವರದಿಗಳ ನಂತರ ಮಾತ್ರ ಎಚ್ಚರಿಕೆ.',
      searchPlaceholder: 'UPI ಐಡಿ ಅಥವಾ ಫೋನ್ ಸಂಖ್ಯೆ ಹುಡುಕಿ...',
      yourReportsTitle: 'ನಿಮ್ಮ ಸಲ್ಲಿಸಿದ ಡೆಮೊ ವರದಿಗಳು',
      emptyReports: 'ಇನ್ನೂ ಯಾವುದೇ ವರದಿಗಳನ್ನು ಸಲ್ಲಿಸಲಾಗಿಲ್ಲ.',
    },
    activity: {
      emptyTitle: 'ಇನ್ನೂ ಯಾವುದೇ ಚಟುವಟಿಕೆ ದಾಖಲಾಗಿಲ್ಲ',
      emptyDesc:
        'ಪಾವತಿ ತಪಾಸಣೆ, ಸಂದೇಶ ತಪಾಸಣೆ ಅಥವಾ ಸ್ಕ್ಯಾಮ್ ಜಿಮ್ ಬಳಸಿ ನಿಮ್ಮ ದಾಖಲೆಯನ್ನು ನೋಡಿ.',
      clearTitle: 'ಚಟುವಟಿಕೆ ಇತಿಹಾಸವನ್ನು ಅಳಿಸಬೇಕೇ?',
      clearMessage:
        'ಇದು ಈ ಸಾಧನದಲ್ಲಿ ಉಳಿಸಲಾದ ಎಲ್ಲಾ ಸುರಕ್ಷತಾ ತಪಾಸಣೆ ಮತ್ತು ಅಭ್ಯಾಸ ದಾಖಲೆಗಳನ್ನು ಅಳಿಸುತ್ತದೆ.',
      closeBtn: 'ಮುಚ್ಚಿ',
    },
    settings: {
      profileTitle: 'ನಿಮ್ಮ ಪ್ರೊಫೈಲ್',
      nameLabel: 'ನಿಮ್ಮ ಹೆಸರು',
      familyNameLabel: 'ನಂಬಿಕಸ್ತ ಕುಟುಂಬ ಸದಸ್ಯರು (ಐಚ್ಛಿಕ)',
      familyPhoneLabel: 'ಕುಟುಂಬದ ಫೋನ್ ಸಂಖ್ಯೆ (ಈ ಸಾಧನದಲ್ಲಿ ಮಾತ್ರ ಉಳಿಸಲಾಗುತ್ತದೆ)',
      saveProfileBtn: 'ಪ್ರೊಫೈಲ್ ಉಳಿಸಿ',
      profileSaved: 'ಪ್ರೊಫೈಲ್ ಉಳಿಸಲಾಗಿದೆ',
      accessibilityTitle: 'ಭಾಷೆ ಮತ್ತು ಸುಲಭ ಬಳಕೆ',
      preferredLanguage: 'ಆದ್ಯತೆಯ ಭಾಷೆ',
      textSize: 'ಅಕ್ಷರದ ಗಾತ್ರ',
      speechSpeed: 'ಧ್ವನಿ ವೇಗ',
      highContrastToggle: 'ಹೆಚ್ಚಿನ ಸ್ಪಷ್ಟತೆ ಮೋಡ್ (ಗಾಢ ಅಂಚುಗಳು ಮತ್ತು ಬಿಳಿ ಕಾರ್ಡ್‌ಗಳು)',
      voiceAutoReadToggle: 'ಸಾಥಿ ಉತ್ತರಗಳನ್ನು ಸ್ವಯಂಚಾಲಿತವಾಗಿ ಓದಿ ಹೇಳಿ',
      notificationsHeading: 'ಸೂಚನೆ ಮತ್ತು ಜ್ಞಾಪನೆ ಆದ್ಯತೆಗಳು',
      scamRemindersToggle: 'ವಾರದ ಸುರಕ್ಷತಾ ಜ್ಞಾಪನೆಗಳು',
      saathiSimpleToggle: 'ಸಾಥಿ ತುಂಬಾ ಸರಳ ಭಾಷಾ ಮೋಡ್',
      privacyTitle: 'ಗೌಪ್ಯತೆ ಮತ್ತು ಸುರಕ್ಷತಾ ಭರವಸೆಗಳು',
      aboutTitle: 'PaySaathi ಮತ್ತು ತಾಂತ್ರಿಕ ವಿನ್ಯಾಸದ ಬಗ್ಗೆ',
      testSuiteTitle: 'ಪರೀಕ್ಷಾ ಸನ್ನಿವೇಶಗಳ ಸ್ವಯಂ ಪರಿಶೀಲನೆ',
      runTestsBtn: 'ಸುರಕ್ಷತಾ ಪರೀಕ್ಷೆಗಳನ್ನು ಚಲಾಯಿಸಿ',
    },
    emergency: {
      title: 'ತುರ್ತು ಸೈಬರ್ ಕ್ರೈಮ್ ಸಹಾಯ',
      subtitle: 'ಹಣ ಕಳೆದುಕೊಂಡಿದ್ದರೆ ಅಥವಾ OTP ಹಂಚಿಕೊಂಡಿದ್ದರೆ ತಕ್ಷಣ ಕ್ರಮ ಕೈಗೊಳ್ಳಿ.',
      helplineLabel: 'ರಾಷ್ಟ್ರೀಯ ಸೈಬರ್ ಕ್ರೈಮ್ ಸಹಾಯವಾಣಿ (ಭಾರತ)',
      helplineNumber: '1930',
      portalUrl: 'https://cybercrime.gov.in',
      callNow: 'ಈಗಲೇ 1930 ಗೆ ಕರೆ ಮಾಡಿ',
      openPortal: 'cybercrime.gov.in ತೆರೆಯಿರಿ',
      bankGuidanceTitle: 'ನಿಮ್ಮ ಬ್ಯಾಂಕಿಗೂ ತಕ್ಷಣ ಕರೆ ಮಾಡಿ',
      bankGuidance:
        'ನಿಮ್ಮ ATM ಕಾರ್ಡ್ ಅಥವಾ ಪಾಸ್‌ಬುಕ್ ಹಿಂಭಾಗದಲ್ಲಿರುವ ಅಧಿಕೃತ ಸಂಖ್ಯೆಗೆ ಮಾತ್ರ ಕರೆ ಮಾಡಿ.',
      safetyKitPrompt: '7-ಹಂತದ ಸುರಕ್ಷತಾ ಪಟ್ಟಿ ಮತ್ತು ಸಾಕ್ಷ್ಯ ಟಿಪ್ಪಣಿಗಳು ಬೇಕೇ?',
      close: 'ಮುಚ್ಚಿ',
    },
    saathi: {
      name: 'ಸಾಥಿ',
      role: 'ನಿಮ್ಮ ಡಿಜಿಟಲ್ ಸುರಕ್ಷತಾ ಮಿತ್ರ',
      subtitleRule: 'ಪರದೆ-ಸಹಾಯಕ · ಎಂದಿಗೂ OTP/PIN ಕೇಳುವುದಿಲ್ಲ',
      greeting:
        'ನಮಸ್ಕಾರ! ನಾನು ಸಾಥಿ. ಯಾವುದೇ ಪಾವತಿ, ಸಂದೇಶ ಅಥವಾ ಈ ಪರದೆಯ ಬಗ್ಗೆ ಕೇಳಿ. ನಾನು ಎಂದಿಗೂ ನಿಮ್ಮ OTP ಅಥವಾ PIN ಕೇಳುವುದಿಲ್ಲ.',
      inputPlaceholder: 'ಸರಳ ಪದಗಳಲ್ಲಿ ಸಾಥಿಯನ್ನು ಕೇಳಿ...',
      send: 'ಕೇಳಿ',
      speakHint: 'ಮಾತನಾಡಲು ಮೈಕ್ ಒತ್ತಿ ಅಥವಾ ಕೆಳಗಿನ ಪ್ರಶ್ನೆಯನ್ನು ಆರಿಸಿ.',
      repeatBtn: 'ಮತ್ತೆ ಕೇಳಿ',
      simpleToggle: 'ತುಂಬಾ ಸರಳ ಪದಗಳು',
      stopSpeaking: 'ಧ್ವನಿ ನಿಲ್ಲಿಸಿ',
      listenBtn: 'ಕೇಳಿ',
      thinking: 'ಸಾಥಿ ಯೋಚಿಸುತ್ತಿದ್ದಾರೆ...',
      quickPrompts: {
        dashboard: [
          'ಈ ಪರದೆಯನ್ನು ಹೇಗೆ ಬಳಸುವುದು?',
          'ಪಾವತಿ ಸುರಕ್ಷಿತವೇ ಎಂದು ಹೇಗೆ ಪರಿಶೀಲಿಸುವುದು?',
          'ಯಾರಾದರೂ OTP ಕೇಳಿದರೆ ಏನು ಮಾಡಬೇಕು?',
          '1930 ಸಹಾಯವಾಣಿ ಎಂದರೇನು?',
        ],
        'pay-guard': [
          'ಈ ಪಾವತಿ ಕೆಂಪು ಎಚ್ಚರಿಕೆ ಏಕೆ ತೋರಿಸುತ್ತಿದೆ?',
          'ಫೋನ್ ಕರೆಯಲ್ಲಿ ಮಾತನಾಡುತ್ತಾ ಹಣ ಕಳುಹಿಸುವುದು ಸುರಕ್ಷಿತವೇ?',
          'UPI ಕಲೆಕ್ಟ್ ವಿನಂತಿ ಎಂದರೇನು?',
        ],
        'message-explainer': [
          'ನಕಲಿ ಬ್ಯಾಂಕ್ SMS ಗುರುತಿಸುವುದು ಹೇಗೆ?',
          'SMS ನಲ್ಲಿ ಬರುವ KYC ಲಿಂಕ್‌ಗಳು ನಿಜವೇ?',
          'ವಿದ್ಯುತ್ ಕಡಿತದ ಬೆದರಿಕೆ SMS ಬಂದರೆ ಏನು ಮಾಡಬೇಕು?',
        ],
        'scam-gym': [
          'ಸ್ಕ್ಯಾಮ್ ಜಿಮ್ ಹೇಗೆ ಕೆಲಸ ಮಾಡುತ್ತದೆ?',
          'ವಂಚಕರು QR ಕೋಡ್ ಸ್ಕ್ಯಾನ್ ಮಾಡಲು ಏಕೆ ಹೇಳುತ್ತಾರೆ?',
        ],
        'safety-kit': [
          'ಹಣ ಕಳೆದುಕೊಂಡರೆ ಮೊದಲು ಏನು ಮಾಡಬೇಕು?',
          '1930 ಸಹಾಯವಾಣಿಗೆ ಕರೆ ಮಾಡುವುದು ಹೇಗೆ?',
        ],
        'fraud-report': [
          'ಇಲ್ಲಿ ವರದಿ ಮಾಡುವುದರಿಂದ ಪೊಲೀಸ್ ದೂರು ದಾಖಲಾಗುತ್ತದೆಯೇ?',
          'ಒಂದೇ ವರದಿ ಏಕೆ ಪರಿಶೀಲನೆಯಲ್ಲಿದೆ ಎಂದು ತೋರಿಸುತ್ತದೆ?',
        ],
        activity: [
          'ನನ್ನ ಸುರಕ್ಷತಾ ಇತಿಹಾಸ ಎಲ್ಲಿ ಉಳಿಯುತ್ತದೆ?',
          'PaySaathi ನನ್ನ ನಿಜವಾದ SMS ಉಳಿಸುತ್ತದೆಯೇ?',
        ],
        settings: [
          'ಅಕ್ಷರಗಳನ್ನು ದೊಡ್ಡದಾಗಿ ಮಾಡುವುದು ಹೇಗೆ?',
          'ಭಾಷೆಯನ್ನು ಬದಲಾಯಿಸುವುದು ಹೇಗೆ?',
        ],
        'scan-pay': [
          'ಈ QR ಕೋಡ್ ಅನ್ನು ಹೇಗೆ ಸ್ಕ್ಯಾನ್ ಮಾಡುವುದು?',
          'ಹಣ ಪಡೆಯುವುದು ಹೇಗೆ?',
          'ಈ ಪಾವತಿ ಸುರಕ್ಷಿತವೇ?',
        ],
        'send-money': [
          'ಈ ಪಾವತಿ ಸುರಕ್ಷಿತವೇ?',
          'ಹಣ ಪಡೆಯುವುದು ಹೇಗೆ?',
          'ಪಾವತಿಗೆ ಮುನ್ನ ಸುರಕ್ಷತಾ ತಪಾಸಣೆ ಏಕೆ ನಡೆಯುತ್ತದೆ?',
        ],
        'bank-accounts': [
          'PaySaathi ನನ್ನ UPI PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಉಳಿಸುತ್ತದೆಯೇ?',
          'ಈ ಪರದೆಯನ್ನು ಹೇಗೆ ಬಳಸುವುದು?',
        ],
        'payment-history': [
          'ಪಾವತಿ ಸ್ಥಿತಿ ಬಾಕಿ ಅಥವಾ ತಿಳಿದಿಲ್ಲ ಎಂದು ಏಕೆ ತೋರಿಸುತ್ತದೆ?',
          'ಈ ಡೆಮೊ ರಸೀದಿಗಳು ಅಧಿಕೃತ ಬ್ಯಾಂಕ್ ಪುರಾವೆಯೇ?',
        ],
        'saved-recipients': [
          'ನಂಬಿಕಸ್ತ ಕುಟುಂಬ ಸದಸ್ಯರನ್ನು ಸೇರಿಸುವುದು ಹೇಗೆ?',
          'ಉಳಿಸಿದ ಸಂಪರ್ಕವನ್ನು ಸಹ ಸುರಕ್ಷತೆಗಾಗಿ ಪರಿಶೀಲಿಸಲಾಗುತ್ತದೆಯೇ?',
        ],
      },
    },
    common: {
      disclaimer:
        'PaySaathi ಸುರಕ್ಷತಾ ಮಾರ್ಗದರ್ಶನ ಮಾತ್ರ ನೀಡುತ್ತದೆ ಮತ್ತು ಯಾವುದೇ ಪಾವತಿ 100% ಸುರಕ್ಷಿತ ಎಂದು ಖಾತರಿ ನೀಡುವುದಿಲ್ಲ.',
      loading: 'ಸುರಕ್ಷಿತವಾಗಿ ಪರಿಶೀಲಿಸಲಾಗುತ್ತಿದೆ...',
      saved: 'ಇತ್ತೀಚಿನ ಚಟುವಟಿಕೆಯಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ',
      back: 'ಹಿಂದೆ',
      confirm: 'ದೃಢೀಕರಿಸಿ',
      cancel: 'ರದ್ದುಮಾಡಿ',
      clearHistory: 'ಇತಿಹಾಸ ಅಳಿಸಿ',
    },
  },
};
