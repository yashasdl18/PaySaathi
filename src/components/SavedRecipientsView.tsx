import { useState } from 'react';
import {
  ArrowLeft,
  Edit3,
  Plus,
  Send,
  ShieldCheck,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import { TranslationBundle } from '../i18n/translations';
import { isValidUpiId } from '../services/upiQrParser';
import { SavedRecipient, SendMoneyDraft } from '../types/paysaathi';
import { ConfirmModal } from './ui/ConfirmModal';

interface SavedRecipientsViewProps {
  recipients: SavedRecipient[];
  onSaveRecipients: (next: SavedRecipient[]) => void;
  onPayRecipient: (draft: SendMoneyDraft) => void;
  onBackToDashboard: () => void;
  t: TranslationBundle;
}

export function SavedRecipientsView({
  recipients,
  onSaveRecipients,
  onPayRecipient,
  onBackToDashboard,
  t,
}: SavedRecipientsViewProps) {
  const [editingId, setEditingId] = useState<string | null>(null);
  const [displayName, setDisplayName] = useState('');
  const [upiId, setUpiId] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState('');
  const [deleteTarget, setDeleteTarget] = useState<SavedRecipient | null>(null);

  const resetForm = () => {
    setEditingId(null);
    setDisplayName('');
    setUpiId('');
    setPhoneNumber('');
    setDescription('');
    setError('');
  };

  const handleEditStart = (rec: SavedRecipient) => {
    setEditingId(rec.id);
    setDisplayName(rec.displayName);
    setUpiId(rec.upiId);
    setPhoneNumber(rec.phoneNumber || '');
    setDescription(rec.description || '');
    setError('');
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');

    if (!displayName.trim()) {
      setError('Please enter a name for this contact.');
      return;
    }
    if (!upiId.trim() || !isValidUpiId(upiId.trim())) {
      setError('Please enter a valid UPI ID (e.g., shop.name@okaxis).');
      return;
    }

    if (editingId) {
      const updated = recipients.map((r) =>
        r.id === editingId
          ? {
              ...r,
              displayName: displayName.trim(),
              upiId: upiId.trim(),
              phoneNumber: phoneNumber.trim() || undefined,
              description: description.trim() || undefined,
            }
          : r
      );
      onSaveRecipients(updated);
    } else {
      const newRec: SavedRecipient = {
        id: `rec-${Date.now()}`,
        displayName: displayName.trim(),
        upiId: upiId.trim(),
        phoneNumber: phoneNumber.trim() || undefined,
        description: description.trim() || undefined,
        createdAt: new Date().toISOString().slice(0, 10),
      };
      onSaveRecipients([newRec, ...recipients]);
    }
    resetForm();
  };

  const handleConfirmDelete = () => {
    if (!deleteTarget) return;
    onSaveRecipients(recipients.filter((r) => r.id !== deleteTarget.id));
    if (editingId === deleteTarget.id) resetForm();
    setDeleteTarget(null);
  };

  return (
    <div className="space-y-6">
      <div>
        <button
          type="button"
          onClick={onBackToDashboard}
          className="mb-2 inline-flex min-h-[44px] items-center gap-1.5 text-sm font-bold text-blue-800 hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>{t.common.back}</span>
        </button>
        <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-950">
          {t.nav.savedRecipients}
        </h1>
        <p className="mt-1 text-base text-slate-700 hc-muted">
          Save trusted family members and local shops. PaySaathi still runs a safety check before paying any saved contact.
        </p>
      </div>

      <div className="rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-semibold text-emerald-950 flex items-center gap-2.5 hc-card">
        <ShieldCheck className="h-5 w-5 text-emerald-700 shrink-0" />
        <span>
          Safety Guarantee: Even saved contacts go through Pay Guard pre-payment checks before authorization.
        </span>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Saved Contacts List */}
        <section className="space-y-3">
          <div className="flex items-center gap-2">
            <Users className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-xl font-bold text-slate-950">
              Your Saved Recipients ({recipients.length})
            </h2>
          </div>

          {recipients.length === 0 ? (
            <div className="rounded-2xl border border-slate-200 bg-white p-6 text-base text-slate-600 hc-card">
              No saved recipients yet. Use the form to add trusted family members or regular shops.
            </div>
          ) : (
            <div className="space-y-3">
              {recipients.map((rec) => (
                <div
                  key={rec.id}
                  className="rounded-2xl border border-slate-200 bg-white p-5 space-y-3 hc-card"
                >
                  <div>
                    <h3 className="font-display text-lg font-bold text-slate-950">
                      {rec.displayName}
                    </h3>
                    <p className="font-mono-tabular text-sm font-semibold text-blue-900">
                      {rec.upiId}
                    </p>
                    {rec.phoneNumber && (
                      <p className="text-sm text-slate-600 tabular-nums">
                        Phone: {rec.phoneNumber}
                      </p>
                    )}
                    {rec.description && (
                      <p className="text-sm text-slate-700 mt-1">{rec.description}</p>
                    )}
                  </div>

                  <div className="flex flex-wrap gap-2 pt-1">
                    <button
                      type="button"
                      onClick={() =>
                        onPayRecipient({
                          method: 'Saved Contact',
                          recipientName: rec.displayName,
                          upiId: rec.upiId,
                          phoneNumber: rec.phoneNumber,
                          note: rec.description || '',
                        })
                      }
                      className="flex min-h-[44px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-4 py-2 text-sm font-bold text-white hover:bg-blue-900 whitespace-nowrap"
                    >
                      <Send className="h-4 w-4" />
                      <span>Pay Safely</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => handleEditStart(rec)}
                      className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm font-bold text-slate-800 hover:bg-slate-50"
                    >
                      <Edit3 className="h-4 w-4" />
                      <span>Edit</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => setDeleteTarget(rec)}
                      className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2 text-sm font-bold text-red-900 hover:bg-red-100"
                    >
                      <Trash2 className="h-4 w-4" />
                      <span>Delete</span>
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Add / Edit Contact Form */}
        <form
          onSubmit={handleSubmit}
          className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 space-y-4 h-fit hc-card"
        >
          <div className="flex items-center gap-2">
            <UserPlus className="h-5 w-5 text-blue-800" />
            <h2 className="font-display text-xl font-bold text-slate-950">
              {editingId ? 'Edit Saved Recipient' : 'Add Trusted Recipient'}
            </h2>
          </div>

          {error && (
            <div
              role="alert"
              className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-semibold text-red-900"
            >
              {error}
            </div>
          )}

          <div>
            <label htmlFor="sr-name" className="block text-sm font-bold text-slate-900 mb-1">
              Recipient Name *
            </label>
            <input
              id="sr-name"
              type="text"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              placeholder="e.g., Apollo Pharmacy"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div>
            <label htmlFor="sr-upi" className="block text-sm font-bold text-slate-900 mb-1">
              UPI ID *
            </label>
            <input
              id="sr-upi"
              type="text"
              value={upiId}
              onChange={(e) => setUpiId(e.target.value)}
              placeholder="e.g., apollo.care@ybl"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base font-mono-tabular"
            />
          </div>

          <div>
            <label htmlFor="sr-phone" className="block text-sm font-bold text-slate-900 mb-1">
              Mobile Number (Optional)
            </label>
            <input
              id="sr-phone"
              type="tel"
              value={phoneNumber}
              onChange={(e) => setPhoneNumber(e.target.value)}
              placeholder="e.g., 9845011122"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base tabular-nums"
            />
          </div>

          <div>
            <label htmlFor="sr-desc" className="block text-sm font-bold text-slate-900 mb-1">
              Note / Relationship (Optional)
            </label>
            <input
              id="sr-desc"
              type="text"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="e.g., Monthly medicine store"
              className="min-h-[48px] w-full rounded-xl border border-slate-300 px-3.5 py-2 text-base"
            />
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              type="submit"
              className="flex min-h-[50px] flex-1 items-center justify-center gap-2 rounded-xl bg-blue-800 px-5 py-3 text-base font-bold text-white hover:bg-blue-900"
            >
              <Plus className="h-5 w-5" />
              <span>{editingId ? 'Save Changes' : 'Save Recipient'}</span>
            </button>
            {editingId && (
              <button
                type="button"
                onClick={resetForm}
                className="min-h-[50px] rounded-xl border border-slate-300 bg-white px-5 py-3 text-base font-bold text-slate-800 hover:bg-slate-50"
              >
                {t.common.cancel}
              </button>
            )}
          </div>
        </form>
      </div>

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Delete Saved Recipient?"
        message={
          deleteTarget
            ? `Remove ${deleteTarget.displayName} (${deleteTarget.upiId}) from your saved recipients?`
            : ''
        }
        confirmLabel="Delete Contact"
        cancelLabel={t.common.cancel}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
