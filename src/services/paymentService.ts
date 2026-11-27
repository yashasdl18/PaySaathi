import {
  LinkedBankAccount,
  PaymentMethodType,
  PaymentProviderKind,
  PaymentStatus,
  PaymentTransaction,
  RiskVerdict,
} from '../types/paysaathi';
import { maskUpiId } from './upiQrParser';

export interface PaymentRequestPayload {
  recipientName: string;
  upiId: string;
  amount: number;
  note: string;
  bankAccount: LinkedBankAccount;
  method: PaymentMethodType;
  verdict: RiskVerdict;
  riskScore: number;
  safetySummary: string;
  warningIndicators: string[];
  qrDerivedInfo?: {
    merchantCode?: string;
    transactionRef?: string;
    amountFixed?: boolean;
  };
  simulatedOutcome?: 'Successful' | 'Pending' | 'Failed' | 'Cancelled' | 'Unknown';
}

export interface PaymentProviderAdapter {
  readonly kind: PaymentProviderKind;
  readonly label: string;
  readonly isLiveProduction: boolean;
  initiatePayment(
    request: PaymentRequestPayload
  ): Promise<PaymentTransaction>;
  checkStatus(transaction: PaymentTransaction): Promise<PaymentTransaction>;
}

function generateReferenceId(): string {
  const randomDigits = Math.floor(100000 + Math.random() * 900000);
  return `PS-DEMO-${randomDigits}`;
}

/**
 * 1. DemoPaymentService:
 * Simulates payment handoff and transaction statuses locally or via demo API.
 * NEVER transfers real money and NEVER requests UPI PIN.
 */
export const DemoPaymentService: PaymentProviderAdapter = {
  kind: 'DemoPaymentService',
  label: 'Demo Payment Simulator (No Real Money)',
  isLiveProduction: false,

  async initiatePayment(request: PaymentRequestPayload): Promise<PaymentTransaction> {
    const outcome: PaymentStatus = request.simulatedOutcome || 'Successful';
    const baseTx: PaymentTransaction = {
      id: `tx-${Date.now()}`,
      referenceId: generateReferenceId(),
      recipientName: request.recipientName,
      upiId: request.upiId,
      maskedUpiId: maskUpiId(request.upiId),
      amount: request.amount,
      note: request.note || 'Payment via PaySaathi Demo',
      bankAccountId: request.bankAccount.id,
      bankSummary: `${request.bankAccount.bankName} (${request.bankAccount.maskedAccountNumber})`,
      method: request.method,
      status: outcome,
      verdict: request.verdict,
      riskScore: request.riskScore,
      safetySummary: request.safetySummary,
      warningIndicators: request.warningIndicators,
      qrDerivedInfo: request.qrDerivedInfo,
      providerUsed: 'DemoPaymentService',
      createdAt: new Date().toISOString(),
      isDemo: true,
    };

    try {
      const response = await fetch('/api/payments/demo-handoff', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          recipientName: request.recipientName,
          upiId: request.upiId,
          amount: request.amount,
          note: request.note,
          simulatedOutcome: outcome,
          safetyChecked: true,
        }),
      });
      if (response.ok) {
        const data = (await response.json()) as {
          referenceId?: string;
          status?: PaymentStatus;
        };
        if (data.referenceId) baseTx.referenceId = data.referenceId;
        if (data.status) baseTx.status = data.status;
      }
    } catch {
      // Offline demo fallback preserves local simulated result
    }

    return baseTx;
  },

  async checkStatus(transaction: PaymentTransaction): Promise<PaymentTransaction> {
    if (transaction.status !== 'Pending' && transaction.status !== 'Unknown') {
      return transaction;
    }

    try {
      const response = await fetch(
        `/api/payments/status/${encodeURIComponent(transaction.referenceId)}`
      );
      if (response.ok) {
        const data = (await response.json()) as { status?: PaymentStatus };
        if (data.status) {
          return { ...transaction, status: data.status };
        }
      }
    } catch {
      // fallback deterministic check
    }

    return {
      ...transaction,
      status: 'Successful',
    };
  },
};

/**
 * 2. UpiIntentService:
 * Architectures Android native UPI deep-link handoff (`upi://pay?...`).
 * In browser preview, real Android UPI app handoff is not supported; returning
 * from another app never assumes a transaction succeeded ("Unknown" status).
 */
export const UpiIntentService: PaymentProviderAdapter & {
  buildUpiIntentUri: (request: PaymentRequestPayload) => string;
} = {
  kind: 'UpiIntentService',
  label: 'Android Native UPI Intent Architecture',
  isLiveProduction: false,

  buildUpiIntentUri(request: PaymentRequestPayload): string {
    const params = new URLSearchParams({
      pa: request.upiId,
      pn: request.recipientName,
      am: request.amount.toFixed(2),
      cu: 'INR',
      tn: request.note || 'PaySaathi verified payment',
    });
    return `upi://pay?${params.toString()}`;
  },

  async initiatePayment(request: PaymentRequestPayload): Promise<PaymentTransaction> {
    // Browser prototype cannot launch native Android UPI apps reliably or verify return callback.
    // Never assume success when handing off to an external app without verified PSP callback!
    return {
      id: `tx-${Date.now()}`,
      referenceId: generateReferenceId(),
      recipientName: request.recipientName,
      upiId: request.upiId,
      maskedUpiId: maskUpiId(request.upiId),
      amount: request.amount,
      note: request.note || 'UPI Intent Handoff Preview',
      bankAccountId: request.bankAccount.id,
      bankSummary: `${request.bankAccount.bankName} (${request.bankAccount.maskedAccountNumber})`,
      method: request.method,
      status: 'Unknown',
      verdict: request.verdict,
      riskScore: request.riskScore,
      safetySummary:
        'UPI Intent URI generated for native Android handoff. Browser preview does not execute real UPI payments; returning from an external app never assumes success.',
      warningIndicators: request.warningIndicators,
      qrDerivedInfo: request.qrDerivedInfo,
      providerUsed: 'UpiIntentService',
      createdAt: new Date().toISOString(),
      isDemo: true,
    };
  },

  async checkStatus(transaction: PaymentTransaction): Promise<PaymentTransaction> {
    return transaction;
  },
};

/**
 * 3. AuthorizedProviderService:
 * Future-ready integration boundary for a licensed NPCI/PSP/Payment Aggregator backend.
 * Provider API keys and merchant secrets stay strictly on the server (never in React).
 */
export const AuthorizedProviderService: PaymentProviderAdapter = {
  kind: 'AuthorizedProviderService',
  label: 'Authorized Payment Provider Interface (Requires Server Credentials)',
  isLiveProduction: false,

  async initiatePayment(request: PaymentRequestPayload): Promise<PaymentTransaction> {
    return {
      id: `tx-${Date.now()}`,
      referenceId: generateReferenceId(),
      recipientName: request.recipientName,
      upiId: request.upiId,
      maskedUpiId: maskUpiId(request.upiId),
      amount: request.amount,
      note: request.note || 'Authorized Provider Pending Integration',
      bankAccountId: request.bankAccount.id,
      bankSummary: `${request.bankAccount.bankName} (${request.bankAccount.maskedAccountNumber})`,
      method: request.method,
      status: 'Awaiting Authorization',
      verdict: request.verdict,
      riskScore: request.riskScore,
      safetySummary:
        'Authorized provider credentials are not configured in this college prototype. Connect a licensed PSP partner on the backend server for live transactions.',
      warningIndicators: request.warningIndicators,
      qrDerivedInfo: request.qrDerivedInfo,
      providerUsed: 'AuthorizedProviderService',
      createdAt: new Date().toISOString(),
      isDemo: true,
    };
  },

  async checkStatus(transaction: PaymentRequestPayload & PaymentTransaction): Promise<PaymentTransaction> {
    return transaction;
  },
};

export const PaymentService = {
  demo: DemoPaymentService,
  upiIntent: UpiIntentService,
  authorizedProvider: AuthorizedProviderService,
};
