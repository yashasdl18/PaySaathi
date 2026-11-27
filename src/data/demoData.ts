import {
  ActivityRecord,
  FraudReportItem,
  PayGuardInput,
  ReputationRecord,
  ScamGymScenario,
} from '../types/paysaathi';

export const INITIAL_REPUTATION_DB: ReputationRecord[] = [
  {
    id: 'rep-1',
    identifier: 'kyc.verify@okicici',
    type: 'upi',
    reportCount: 14,
    status: 'Verified Warning',
    category: 'Fake Bank KYC Impersonation',
    summary: 'Multiple reviewed reports of callers claiming bank KYC expiry and requesting urgent ₹10/₹5,000 verification.',
    lastReportedAt: '2026-11-24',
  },
  {
    id: 'rep-2',
    identifier: 'electricity.desk@ybl',
    type: 'upi',
    reportCount: 9,
    status: 'Verified Warning',
    category: 'Electricity Disconnection Threat',
    summary: 'Reviewed reports of fake BESCOM/MSEB meter disconnection calls threatening power cut at 9 PM.',
    lastReportedAt: '2026-11-25',
  },
  {
    id: 'rep-3',
    identifier: '9876501234',
    type: 'phone',
    reportCount: 11,
    status: 'Verified Warning',
    category: 'Fake Customer Care / Refund Scam',
    summary: 'Number circulated in fake helpline messages instructing victims to approve UPI collect requests.',
    lastReportedAt: '2026-11-23',
  },
  {
    id: 'rep-4',
    identifier: 'prize.claim99@paytm',
    type: 'upi',
    reportCount: 6,
    status: 'Verified Warning',
    category: 'Fake Lottery Processing Fee',
    summary: 'Demands upfront tax/processing fee for nonexistent lucky draw winnings.',
    lastReportedAt: '2026-11-22',
  },
  {
    id: 'rep-5',
    identifier: 'courier.customs@axl',
    type: 'upi',
    reportCount: 1,
    status: 'Under Review',
    category: 'Unverified Parcel Fee Claim',
    summary: 'Single unverified user submission currently awaiting moderation review before any public warning is issued.',
    lastReportedAt: '2026-11-26',
  },
];

export const INITIAL_FRAUD_REPORTS: FraudReportItem[] = [
  {
    id: 'fr-101',
    reportType: 'Suspicious UPI ID',
    identifier: 'kyc.verify@okicici',
    description: 'Caller claimed SBI KYC expired and asked for ₹4,999 to reactivate netbanking.',
    incidentDate: '2026-11-24',
    amount: '4999',
    status: 'Warning (Multiple Reports)',
    createdAt: '2026-11-24T10:15:00Z',
    isLocalDemo: true,
  },
  {
    id: 'fr-102',
    reportType: 'Fake Caller',
    identifier: '9876501234',
    description: 'Pretended to be customer support and sent a collect request to "refund" ₹1,200.',
    incidentDate: '2026-11-23',
    amount: '1200',
    status: 'Reviewed',
    createdAt: '2026-11-23T14:40:00Z',
    isLocalDemo: true,
  },
  {
    id: 'fr-103',
    reportType: 'Suspicious UPI ID',
    identifier: 'courier.customs@axl',
    description: 'Single report submitted by demo user regarding an unexpected customs parcel fee.',
    incidentDate: '2026-11-26',
    amount: '1500',
    status: 'Under Review',
    createdAt: '2026-11-26T09:05:00Z',
    isLocalDemo: true,
  },
];

export interface PayGuardPreset {
  id: string;
  label: string;
  badge: string;
  data: PayGuardInput;
}

export const PAY_GUARD_TEST_PRESETS: PayGuardPreset[] = [
  {
    id: 'normal-known',
    label: 'Known Milkman (Normal)',
    badge: 'GREEN Test',
    data: {
      recipientName: 'Mahesh Dairy',
      recipientIdentifier: 'mahesh.dairy@okaxis',
      amount: 1450,
      reason: 'Monthly milk bill',
      isNewRecipient: false,
      isOnPhoneCall: false,
      isCallerPressuring: false,
      isUrgent: false,
      isSecrecyRequested: false,
      callerClaimedAuthority: 'none',
      askedForOtpOrPin: false,
      isCollectRequest: false,
    },
  },
  {
    id: 'new-electrician',
    label: 'New Electrician (Verify)',
    badge: 'AMBER Test',
    data: {
      recipientName: 'Suresh Repairs',
      recipientIdentifier: 'suresh.fix@ybl',
      amount: 3200,
      reason: 'Ceiling fan repair work',
      isNewRecipient: true,
      isOnPhoneCall: false,
      isCallerPressuring: false,
      isUrgent: false,
      isSecrecyRequested: false,
      callerClaimedAuthority: 'none',
      askedForOtpOrPin: false,
      isCollectRequest: false,
    },
  },
  {
    id: 'fake-bank-otp',
    label: 'Fake Bank Call + OTP',
    badge: 'RED Test',
    data: {
      recipientName: 'SBI Verification Desk',
      recipientIdentifier: 'kyc.verify@okicici',
      amount: 9500,
      reason: 'Urgent account KYC verification to prevent block',
      isNewRecipient: true,
      isOnPhoneCall: true,
      isCallerPressuring: true,
      isUrgent: true,
      isSecrecyRequested: true,
      callerClaimedAuthority: 'bank',
      askedForOtpOrPin: true,
      isCollectRequest: false,
    },
  },
  {
    id: 'electricity-threat',
    label: 'Electricity Cut Threat',
    badge: 'RED Test',
    data: {
      recipientName: 'Power Board Officer',
      recipientIdentifier: 'electricity.desk@ybl',
      amount: 4850,
      reason: 'Electricity bill overdue disconnect tonight',
      isNewRecipient: true,
      isOnPhoneCall: true,
      isCallerPressuring: true,
      isUrgent: true,
      isSecrecyRequested: false,
      callerClaimedAuthority: 'electricity',
      askedForOtpOrPin: false,
      isCollectRequest: false,
    },
  },
  {
    id: 'collect-scam',
    label: 'UPI Collect Request Trap',
    badge: 'RED Test',
    data: {
      recipientName: 'OLX Buyer Rajesh',
      recipientIdentifier: '9876501234',
      amount: 8000,
      reason: 'Accept collect request to receive sofa advance',
      isNewRecipient: true,
      isOnPhoneCall: true,
      isCallerPressuring: true,
      isUrgent: true,
      isSecrecyRequested: false,
      callerClaimedAuthority: 'none',
      askedForOtpOrPin: false,
      isCollectRequest: true,
    },
  },
];

export interface SampleMessagePreset {
  id: string;
  title: string;
  category: string;
  text: string;
}

export const MESSAGE_EXPLAINER_SAMPLES: SampleMessagePreset[] = [
  {
    id: 'msg-bank-alert',
    title: 'Genuine-looking Bank Alert',
    category: 'Bank Alert',
    text: 'Dear Customer, Your A/c XX4821 is debited for Rs.650.00 on 26-11-26 via UPI Ref 633012984412. Avl Bal Rs.24,350.00. If not done by you, call your bank official helpline.',
  },
  {
    id: 'msg-otp',
    title: 'Standard OTP Message',
    category: 'OTP Message',
    text: '482910 is your One Time Password (OTP) for online login. Valid for 5 minutes. Never share your OTP with anyone including bank staff.',
  },
  {
    id: 'msg-promo',
    title: 'Promotional Message',
    category: 'Promotional',
    text: 'Festive Sale! Get 20% off on winter woollens at City Mart this weekend. Show code WARM20 at store billing counter.',
  },
  {
    id: 'msg-lottery',
    title: 'Fake Lottery Scam',
    category: 'Potential Scam',
    text: 'CONGRATULATIONS! Your mobile 9845011223 has won Rs.25,00,000 in National Lucky Draw! Pay Rs.2,500 processing fee urgently today at http://bit.ly/claim-prize-99 to unlock prize.',
  },
  {
    id: 'msg-kyc',
    title: 'Fake KYC Update Scam',
    category: 'Potential Scam',
    text: 'Dear customer, your bank KYC is pending. Your account will be blocked today! Update your KYC immediately by clicking https://sbi-kyc-update.xyz/verify and confirm OTP 552100.',
  },
  {
    id: 'msg-electricity',
    title: 'Account / Power Block Scam',
    category: 'Potential Scam',
    text: 'URGENT NOTICE: Your electricity connection will be disconnected tonight at 9:30 PM because your last bill was not updated. Call officer immediately on 9876501234.',
  },
  {
    id: 'msg-link',
    title: 'Suspicious Short Link',
    category: 'Suspicious',
    text: 'Your pension life certificate requires quick confirmation within 2 hours. Click here: http://tinyurl.com/pension-check-26',
  },
  {
    id: 'msg-customercare',
    title: 'Fake Customer Care',
    category: 'Potential Scam',
    text: 'For instant UPI failed transaction refund of Rs.3,400, call our Customer Care officer at +91 9876501234 and share the verification OTP.',
  },
];

export const SCAM_GYM_SCENARIOS: ScamGymScenario[] = [
  {
    id: 'sg-1',
    number: 1,
    title: 'Fake Bank Officer',
    category: 'Authority Impersonation',
    channel: 'Phone Call',
    fakeSender: '+91 98XXX 01234 (Claims to be SBI Manager)',
    amountAtRisk: 15000,
    story:
      'A polite caller says your bank account has suspicious activity and will be frozen in 10 minutes unless you transfer ₹15,000 to a "RBI Safety Account" for temporary verification.',
    promptQuestion: 'What is the safest step to take right now?',
    choices: [
      {
        id: 'a',
        label: 'Transfer ₹15,000 quickly so the account is not frozen.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -15000,
        feedback:
          'Unsafe! Banks and the RBI NEVER ask you to transfer money to a "safety account" to verify or protect your funds.',
      },
      {
        id: 'b',
        label: 'Hang up immediately and call the official bank helpline printed on your passbook.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Hanging up breaks the scammer’s pressure. Calling your bank’s real printed number keeps your ₹15,000 safe.',
      },
      {
        id: 'c',
        label: 'Ask them to wait while you tell them your debit card CVV to prove identity.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -15000,
        feedback:
          'Unsafe! Never share your card CVV, PIN, or OTP with any caller—not even someone claiming to be a bank manager.',
      },
    ],
    correctActionSummary: 'Disconnect the call and verify only through your bank’s official branch or passbook helpline.',
  },
  {
    id: 'sg-2',
    number: 2,
    title: 'Electricity Bill Disconnection Scam',
    category: 'Utility Threat',
    channel: 'SMS / WhatsApp',
    fakeSender: 'EB-ALERT (+91 91XXX 44210)',
    amountAtRisk: 4850,
    story:
      'At 8:15 PM you receive an SMS: "Your electricity will be cut tonight at 9:30 PM due to non-update of previous bill. Call officer 9876501234 immediately."',
    promptQuestion: 'How should you respond to this evening message?',
    choices: [
      {
        id: 'a',
        label: 'Call the mobile number in the SMS and pay ₹4,850 as instructed.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -4850,
        feedback:
          'Unsafe! Electricity boards do not threaten sudden night disconnection via random 10-digit personal mobile numbers.',
      },
      {
        id: 'b',
        label: 'Ignore the unknown number and check your bill status inside your official electricity board app or last paper bill.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Always check your official electricity provider portal or consumer bill directly without calling unknown mobile numbers.',
      },
      {
        id: 'c',
        label: 'Install the remote screen-sharing app they suggest so they can update your bill.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -4850,
        feedback:
          'Unsafe! Screen-sharing apps let scammers watch your phone and steal banking credentials.',
      },
    ],
    correctActionSummary: 'Never call mobile numbers from threatening SMS messages; check your bill via official channels.',
  },
  {
    id: 'sg-3',
    number: 3,
    title: 'Fake Lottery Winner',
    category: 'Reward Trap',
    channel: 'SMS / WhatsApp',
    fakeSender: 'National Lucky Draw Desk',
    amountAtRisk: 5000,
    story:
      'A WhatsApp message says your phone number won ₹25 Lakh! To release the prize, they ask you to pay ₹5,000 for "GST and file charges" via UPI.',
    promptQuestion: 'What should you do?',
    choices: [
      {
        id: 'a',
        label: 'Pay ₹5,000 because ₹25 Lakh is a huge amount.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -5000,
        feedback:
          'Unsafe! You cannot win a lottery you never entered, and real prizes never ask for upfront UPI fees.',
      },
      {
        id: 'b',
        label: 'Block and delete the message without sending any money or clicking links.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Unsolicited lottery wins asking for small processing fees are classic advance-fee scams.',
      },
      {
        id: 'c',
        label: 'Send your Aadhaar photo and bank account number so they can deduct the fee from the prize.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -5000,
        feedback:
          'Unsafe! Sharing identity documents and account details with unknown senders puts you at identity theft risk.',
      },
    ],
    correctActionSummary: 'Never pay fees or share documents to claim unexpected prizes or lotteries.',
  },
  {
    id: 'sg-4',
    number: 4,
    title: 'OTP Theft on Phone Call',
    category: 'Credential Theft',
    channel: 'Phone Call',
    fakeSender: 'Courier Delivery Support',
    amountAtRisk: 12000,
    story:
      'A caller says a medicine parcel for you is stuck at the gate and asks you to read out the 6-digit OTP that just arrived on your phone to confirm delivery.',
    promptQuestion: 'You see a bank SMS saying "OTP for ₹12,000 transaction". What do you do?',
    choices: [
      {
        id: 'a',
        label: 'Read out the OTP quickly because you want your parcel.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -12000,
        feedback:
          'Unsafe! That OTP was for a ₹12,000 bank transaction, not a courier parcel. Reading it out lets the scammer steal the money.',
      },
      {
        id: 'b',
        label: 'Refuse to share the OTP, read the full SMS carefully, and hang up.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Always read what an OTP message says it is for, and never share any bank OTP over a phone call.',
      },
      {
        id: 'c',
        label: 'Forward the entire SMS to the caller on WhatsApp.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -12000,
        feedback:
          'Unsafe! Forwarding the SMS gives the scammer the exact OTP code.',
      },
    ],
    correctActionSummary: 'Read the full OTP message carefully and never share it with callers.',
  },
  {
    id: 'sg-5',
    number: 5,
    title: 'QR Code Scam',
    category: 'Receive vs Pay Trap',
    channel: 'QR Code',
    fakeSender: 'Online Buyer',
    amountAtRisk: 7500,
    story:
      'You listed an old wooden chair for sale for ₹7,500. A buyer sends a QR code on WhatsApp and says: "Scan this QR code and enter your UPI PIN to receive ₹7,500 into your bank."',
    promptQuestion: 'Is scanning a QR code and entering your PIN needed to receive money?',
    choices: [
      {
        id: 'a',
        label: 'Yes, scan the QR code and enter my PIN to receive the ₹7,500.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -7500,
        feedback:
          'Unsafe! Scanning a QR code and entering your UPI PIN ALWAYS SENDS money out of your account—it NEVER receives money!',
      },
      {
        id: 'b',
        label: 'Refuse! Explain that you never scan QR codes or enter your UPI PIN to receive payments.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! You NEVER enter a UPI PIN or scan a QR code to receive money. Money comes in automatically.',
      },
      {
        id: 'c',
        label: 'Try scanning with ₹1 first to test.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -7500,
        feedback:
          'Unsafe! Scammers use small test amounts to gain trust before draining a larger sum.',
      },
    ],
    correctActionSummary: 'UPI PIN and QR scanning are ONLY for sending money, never for receiving money.',
  },
  {
    id: 'sg-6',
    number: 6,
    title: 'Fake Customer Care Number',
    category: 'Search Engine Trap',
    channel: 'Phone Call',
    fakeSender: 'Google Search Result Helpline',
    amountAtRisk: 6000,
    story:
      'Your ₹600 bill payment failed. You search online for "customer care phone number" and call the first number shown. The person asks you to do a ₹6,000 "verification transfer" to trigger a refund.',
    promptQuestion: 'What is the safest action?',
    choices: [
      {
        id: 'a',
        label: 'Disconnect immediately and use only the Help section inside your official payment/bank app.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Scammers place fake customer care numbers on search engines. Always get support numbers from the official app or bank website.',
      },
      {
        id: 'b',
        label: 'Send ₹6,000 assuming it will come back automatically with the ₹600 refund.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -6000,
        feedback:
          'Unsafe! Refunds never require you to transfer extra money first.',
      },
      {
        id: 'c',
        label: 'Give them remote access to your phone to speed up the refund.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -6000,
        feedback:
          'Unsafe! Never grant remote access to unknown customer care agents.',
      },
    ],
    correctActionSummary: 'Never trust random phone numbers found on search results; use official app help desks.',
  },
  {
    id: 'sg-7',
    number: 7,
    title: 'UPI Collect Request Trap',
    category: 'Payment Request Trick',
    channel: 'UPI App',
    fakeSender: 'cashback.offer@ybl',
    amountAtRisk: 3999,
    story:
      'You receive a UPI notification: "You received a Cashback Request of ₹3,999. Tap PAY and enter your UPI PIN to claim cashback."',
    promptQuestion: 'What happens if you tap PAY and enter your UPI PIN?',
    choices: [
      {
        id: 'a',
        label: '₹3,999 will be added to my bank balance.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -3999,
        feedback:
          'Unsafe! Tapping PAY on a collect request DEDUCTS ₹3,999 from your bank account.',
      },
      {
        id: 'b',
        label: 'Tap DECLINE or ignore it—genuine cashback arrives automatically without your PIN.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Declining unknown collect requests protects your money.',
      },
      {
        id: 'c',
        label: 'Call the UPI sender to ask how to claim it.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -3999,
        feedback:
          'Risky! Engaging with scammers exposes you to high-pressure talking tactics.',
      },
    ],
    correctActionSummary: 'Decline unexpected UPI collect requests—entering your PIN always deducts money.',
  },
  {
    id: 'sg-8',
    number: 8,
    title: 'Urgent Money Transfer (Impersonated Relative)',
    category: 'Emotional Pressure',
    channel: 'Phone Call',
    fakeSender: 'Unknown Number claiming to be Nephew',
    amountAtRisk: 10000,
    story:
      'Someone calls from an unknown number sounding panicked: "Uncle, I had a small bike accident! My phone broke so I am calling from a friend’s number. Send ₹10,000 urgently to this UPI ID and please don’t tell Mom or Dad!"',
    promptQuestion: 'What should you do before sending any money?',
    choices: [
      {
        id: 'a',
        label: 'Send ₹10,000 immediately because they sound panicked and asked for secrecy.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -10000,
        feedback:
          'Unsafe! Scammers use panic, broken-phone excuses, and secrecy ("don’t tell parents") to stop you from checking.',
      },
      {
        id: 'b',
        label: 'Pause, hang up, and call your nephew’s saved number or his parents to verify.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Calling the real saved family number immediately reveals if it is a scam.',
      },
      {
        id: 'c',
        label: 'Send ₹5,000 first so they can manage.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -5000,
        feedback:
          'Unsafe! Even a partial transfer to an unverified stranger cannot be easily reversed.',
      },
    ],
    correctActionSummary: 'Always verify urgent family requests by calling the saved family number directly.',
  },
  {
    id: 'sg-9',
    number: 9,
    title: 'Fake KYC / SIM Block Update',
    category: 'Phishing Link',
    channel: 'SMS / WhatsApp',
    fakeSender: 'TELECOM-KYC',
    amountAtRisk: 8500,
    story:
      'You get an SMS: "Your SIM card KYC is incomplete and will stop working in 2 hours. Click http://sim-kyc-help.xyz to update using ₹10 netbanking fee."',
    promptQuestion: 'What is the safe response?',
    choices: [
      {
        id: 'a',
        label: 'Open the link and enter netbanking login because ₹10 is very small.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -8500,
        feedback:
          'Unsafe! The ₹10 page is a fake website designed to steal your netbanking username, password, and OTP to drain thousands.',
      },
      {
        id: 'b',
        label: 'Do not click the link. Visit your telecom store or call official customer care if concerned.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Never enter banking credentials on links received in SMS.',
      },
      {
        id: 'c',
        label: 'Forward the link to friends to ask if they got it too.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: 0,
        feedback:
          'Be careful—forwarding malicious links can accidentally put friends at risk too. Delete it instead.',
      },
    ],
    correctActionSummary: 'Never click KYC links in SMS or enter banking passwords for ₹1/₹10 verification fees.',
  },
  {
    id: 'sg-10',
    number: 10,
    title: 'Suspicious High-Return Investment Offer',
    category: 'Investment Fraud',
    channel: 'SMS / WhatsApp',
    fakeSender: 'Golden Pension Club Group',
    amountAtRisk: 20000,
    story:
      'You are added to a messaging group promising "Double your retirement savings in 15 days — 100% guaranteed senior citizen plan! Transfer ₹20,000 today to join."',
    promptQuestion: 'How should you evaluate this offer?',
    choices: [
      {
        id: 'a',
        label: 'Join and send ₹20,000 because other people in the group posted screenshots of profits.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -20000,
        feedback:
          'Unsafe! Scammers use fake group members and doctored profit screenshots. No legitimate bank or fund guarantees doubling money in 15 days.',
      },
      {
        id: 'b',
        label: 'Exit and report the group. Consult a registered bank branch or trusted family advisor for investments.',
        isSafe: true,
        points: 100,
        virtualMoneyDelta: 0,
        feedback:
          'Correct! Unrealistic guaranteed high returns in chat groups are almost always financial scams.',
      },
      {
        id: 'c',
        label: 'Send ₹10,000 to test half the amount.',
        isSafe: false,
        points: 0,
        virtualMoneyDelta: -10000,
        feedback:
          'Unsafe! Scammers sometimes return small amounts early only to steal much larger deposits later.',
      },
    ],
    correctActionSummary: 'Avoid chat-group investment schemes promising guaranteed high returns in days.',
  },
];

export const INITIAL_ACTIVITIES: ActivityRecord[] = [
  {
    id: 'act-1',
    type: 'Payment Safety Check',
    title: 'Checked Mahesh Dairy (₹1,450)',
    summary: 'No major warning signs detected. Known recipient.',
    timestamp: '2026-11-26T08:30:00Z',
    status: 'Completed',
    verdict: 'GREEN',
    details: {
      Recipient: 'Mahesh Dairy (mahesh.dairy@okaxis)',
      Amount: '₹1,450',
      Verdict: 'GREEN — No major warning signs detected',
      Note: 'Always verify recipient details independently.',
    },
  },
  {
    id: 'act-2',
    type: 'Message Analysis',
    title: 'Analyzed "Electricity Disconnection Notice"',
    summary: 'Potential Scam — Fake urgent disconnection threat with mobile number.',
    timestamp: '2026-11-25T19:10:00Z',
    status: 'Warning Shown',
    verdict: 'RED',
    details: {
      Classification: 'Potential Scam',
      RiskScore: '86 / 100 (Informational)',
      Signals: ['Account or utility disconnection threat', 'Unverified mobile number'],
      Action: 'Did not call number; checked official electricity app.',
    },
  },
  {
    id: 'act-3',
    type: 'Scam Gym',
    title: 'Completed 3 Practice Scenarios',
    summary: 'Scored 300 / 300 points in fake-money safety sandbox.',
    timestamp: '2026-11-24T16:45:00Z',
    status: 'Passed',
    verdict: 'GREEN',
    details: {
      Scenarios: 'Fake Bank Officer, OTP Theft, QR Code Scam',
      Score: '300 pts',
      SandboxBalance: '₹50,000 virtual balance protected',
    },
  },
];
