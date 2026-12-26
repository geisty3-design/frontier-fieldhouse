import React, { useEffect, useMemo, useState } from 'react';
import {
  CalendarPlus,
  Check,
  ClipboardCopy,
  Mic,
  MicOff,
  ShieldCheck,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { ContactFormat, FrontierUnit, UnitContactEntry } from '../types';
import { buildIcsAndDownload, triggerHaptic } from './HeaderMilestones';

export interface ContactLoggerPrefill {
  strengths?: string;
  goals?: string;
  followUp?: string;
}

interface ContactLoggerModalProps {
  isOpen: boolean;
  initialUnitTarget: string;
  initialPrefill?: ContactLoggerPrefill | null;
  editingContact?: UnitContactEntry | null;
  units: FrontierUnit[];
  onClose: () => void;
  onSaveContacts: (entries: UnitContactEntry[]) => void;
  onUpdateContact?: (updated: UnitContactEntry) => void;
  onDeleteContact?: (contactId: string) => void;
  onToast: (msg: string) => void;
}

const CONTACT_FORMATS: ContactFormat[] = [
  'In-Person Visit',
  'Phone/Text',
  'Email Outreach',
  'Committee Meeting',
  'District Event',
];

const COACHING_STRENGTH_CHIPS = [
  'Youth-led energy & Scout Spirit',
  'Strong two-deep SAFEguarding habits',
  'Welcoming new family engagement',
  'Proactive renewal & committee teamwork',
];

interface BrowserSpeechRecognition {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

export function formatContactForCommissionerTools(entry: {
  unitName: string;
  contactDate: string;
  contactFormat: ContactFormat;
  leadersSpokenWith: string;
  strengthsObserved: string;
  collaborativeGoals: string;
  followUpAction: string;
  followUpDueDate: string;
}): string {
  const lines = [
    `UNIT COMMISSIONER CONTACT — ${entry.unitName.toUpperCase()}`,
    `Date: ${entry.contactDate} | Format: ${entry.contactFormat}`,
    `Commissioner: Chad D. Geist (BSA ID: 14690091) — Frontier District, HMC`,
    `Unit Leaders Spoken With: ${entry.leadersSpokenWith || 'Unit Key 3 / Leadership'}`,
    ``,
    `STRENGTHS OBSERVED:`,
    `${entry.strengthsObserved || 'Steady program delivery aligned with the Scout Oath and Scout Law.'}`,
    ``,
    `COLLABORATIVE UNIT GOALS / SUPPORT REQUESTED:`,
    `${entry.collaborativeGoals || 'Unit leadership continuing seasonal program and membership renewal goals.'}`,
    ``,
    `COMMISSIONER FOLLOW-UP:`,
    `${entry.followUpAction || 'Continue regular monthly check-in.'}${
      entry.followUpDueDate ? ` (Target: ${entry.followUpDueDate})` : ''
    }`,
  ];
  return lines.join('\n');
}

export const ContactLoggerModal: React.FC<ContactLoggerModalProps> = ({
  isOpen,
  initialUnitTarget,
  initialPrefill,
  editingContact,
  units,
  onClose,
  onSaveContacts,
  onUpdateContact,
  onDeleteContact,
  onToast,
}) => {
  const todayStr = new Date().toISOString().slice(0, 10);

  const [target, setTarget] = useState<string>(initialUnitTarget || 'pack-358');
  const [contactDate, setContactDate] = useState<string>(todayStr);
  const [contactFormat, setContactFormat] = useState<ContactFormat>('In-Person Visit');
  const [leadersSpokenWith, setLeadersSpokenWith] = useState<string>('');
  const [strengthsObserved, setStrengthsObserved] = useState<string>('');
  const [collaborativeGoals, setCollaborativeGoals] = useState<string>('');
  const [followUpAction, setFollowUpAction] = useState<string>('');
  const [followUpDueDate, setFollowUpDueDate] = useState<string>('');
  const [syncedToMyScouting, setSyncedToMyScouting] = useState<boolean>(false);
  const [copiedPreview, setCopiedPreview] = useState<boolean>(false);
  const [confirmDelete, setConfirmDelete] = useState<boolean>(false);
  const [listeningField, setListeningField] = useState<'strengths' | 'goals' | null>(null);

  useEffect(() => {
    if (isOpen) {
      setCopiedPreview(false);
      setConfirmDelete(false);
      setListeningField(null);
      if (editingContact) {
        setTarget(editingContact.unitId);
        setContactDate(editingContact.contactDate);
        setContactFormat(editingContact.contactFormat);
        setLeadersSpokenWith(editingContact.leadersSpokenWith || '');
        setStrengthsObserved(editingContact.strengthsObserved || '');
        setCollaborativeGoals(editingContact.collaborativeGoals || '');
        setFollowUpAction(editingContact.followUpAction || '');
        setFollowUpDueDate(editingContact.followUpDueDate || '');
        setSyncedToMyScouting(Boolean(editingContact.syncedToMyScouting));
      } else {
        setTarget(initialUnitTarget || 'pack-358');
        setContactDate(new Date().toISOString().slice(0, 10));
        setContactFormat('In-Person Visit');
        setLeadersSpokenWith('');
        setStrengthsObserved(initialPrefill?.strengths ?? '');
        setCollaborativeGoals(initialPrefill?.goals ?? '');
        setFollowUpAction(initialPrefill?.followUp ?? '');
        setFollowUpDueDate('');
        setSyncedToMyScouting(false);
      }
    }
  }, [isOpen, initialUnitTarget, initialPrefill, editingContact]);

  const targetUnits = useMemo(() => {
    if (target === 'paired-358') return units.filter((u) => u.pairedGroup === '358');
    if (target === 'paired-585') return units.filter((u) => u.pairedGroup === '585');
    return units.filter((u) => u.id === target);
  }, [target, units]);

  const suggestedLeaderNames = useMemo(() => {
    const seen = new Set<string>();
    targetUnits.forEach((u) => {
      u.leaders.forEach((l) => {
        if (!l.name.includes('Placeholder') && !l.name.includes('Tap Edit')) {
          seen.add(l.name);
        }
      });
    });
    return Array.from(seen);
  }, [targetUnits]);

  if (!isOpen) return null;

  const displayUnitLabel =
    target === 'paired-358'
      ? 'Pack 358 + Troop 358 (Paired Visit)'
      : target === 'paired-585'
        ? 'Pack 585 + Troop 585 (Paired Visit)'
        : targetUnits[0]?.name || 'Selected Unit';

  const handleVoiceDictate = (field: 'strengths' | 'goals') => {
    const w = window as unknown as {
      SpeechRecognition?: new () => BrowserSpeechRecognition;
      webkitSpeechRecognition?: new () => BrowserSpeechRecognition;
    };
    const Ctor = w.SpeechRecognition || w.webkitSpeechRecognition;
    if (!Ctor) {
      onToast('Use your Pixel keyboard microphone icon for offline voice dictation.');
      return;
    }

    if (listeningField === field) {
      setListeningField(null);
      return;
    }

    try {
      const rec = new Ctor();
      rec.continuous = false;
      rec.interimResults = false;
      rec.lang = 'en-US';
      setListeningField(field);
      rec.onresult = (event) => {
        const transcript = event.results?.[0]?.[0]?.transcript?.trim() || '';
        if (transcript) {
          if (field === 'strengths') {
            setStrengthsObserved((prev) => (prev ? `${prev} ${transcript}` : transcript));
          } else {
            setCollaborativeGoals((prev) => (prev ? `${prev} ${transcript}` : transcript));
          }
        }
      };
      rec.onerror = () => setListeningField(null);
      rec.onend = () => setListeningField(null);
      rec.start();
    } catch {
      setListeningField(null);
      onToast('Voice dictation unavailable in this browser context.');
    }
  };

  const handleToggleLeaderChip = (name: string) => {
    triggerHaptic(6);
    const current = leadersSpokenWith
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
    if (current.includes(name)) {
      setLeadersSpokenWith(current.filter((n) => n !== name).join(', '));
    } else {
      setLeadersSpokenWith([...current, name].join(', '));
    }
  };

  const handleCopyForMyScouting = async () => {
    triggerHaptic(10);
    const formatted = formatContactForCommissionerTools({
      unitName: displayUnitLabel,
      contactDate,
      contactFormat,
      leadersSpokenWith,
      strengthsObserved,
      collaborativeGoals,
      followUpAction,
      followUpDueDate,
    });
    try {
      await navigator.clipboard.writeText(formatted);
      setCopiedPreview(true);
      onToast('Copied clean plain-text entry for my.scouting Commissioner Tools');
      setTimeout(() => setCopiedPreview(false), 2500);
    } catch {
      onToast('Clipboard unavailable — select text after saving.');
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (targetUnits.length === 0) return;
    triggerHaptic(12);

    const nowIso = new Date().toISOString();

    if (editingContact && onUpdateContact) {
      const targetUnit = units.find((u) => u.id === target) || targetUnits[0];
      onUpdateContact({
        ...editingContact,
        unitId: targetUnit.id,
        unitName: targetUnit.name,
        contactDate,
        contactFormat,
        leadersSpokenWith: leadersSpokenWith.trim() || `${targetUnit.name} Leadership`,
        strengthsObserved: strengthsObserved.trim(),
        collaborativeGoals: collaborativeGoals.trim(),
        followUpAction: followUpAction.trim(),
        followUpDueDate,
        syncedToMyScouting,
        updatedAt: nowIso,
      });
      onClose();
      return;
    }

    const createdEntries: UnitContactEntry[] = targetUnits.map((u, idx) => ({
      id: `cnt-${u.id}-${Date.now()}-${idx}`,
      unitId: u.id,
      unitName: u.name,
      contactDate,
      contactFormat,
      leadersSpokenWith: leadersSpokenWith.trim() || `${u.name} Leadership`,
      strengthsObserved:
        strengthsObserved.trim() ||
        'Positive Scout Spirit and steady unit delivery aligned with the Scout Oath & Law.',
      collaborativeGoals:
        collaborativeGoals.trim() ||
        'Unit leaders continuing program, advancement, and renewal readiness priorities.',
      followUpAction: followUpAction.trim(),
      followUpDueDate,
      syncedToMyScouting,
      createdAt: nowIso,
      updatedAt: nowIso,
    }));

    onSaveContacts(createdEntries);
    setLeadersSpokenWith('');
    setStrengthsObserved('');
    setCollaborativeGoals('');
    setFollowUpAction('');
    setFollowUpDueDate('');
    setSyncedToMyScouting(false);
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 backdrop-blur-sm sm:items-center p-0 sm:p-5"
      role="dialog"
      aria-modal="true"
      aria-labelledby="contact-logger-title"
    >
      <div className="fieldhouse-card w-full max-w-xl max-h-[92vh] overflow-y-auto rounded-t-[32px] sm:rounded-[32px] p-5 sm:p-7">
        <div
          className="flex items-start justify-between gap-3 pb-4"
          style={{ borderBottom: '1px solid var(--fh-outline)' }}
        >
          <div>
            <span
              className="inline-block rounded-full px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              {editingContact ? 'Edit Existing Log' : '30-Second Field Logger'}
            </span>
            <h2 id="contact-logger-title" className="mt-2 text-xl font-extrabold tracking-tight">
              {editingContact ? `Edit ${editingContact.unitName} Contact` : 'Log Collaborative Unit Contact'}
            </h2>
          </div>
          <button
            id="close-contact-logger-btn"
            type="button"
            onClick={onClose}
            className="fh-btn-tonal flex h-10 w-10 items-center justify-center"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-5">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label
                htmlFor="contact-unit-select"
                className="block text-xs font-bold mb-1.5"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                {editingContact ? 'Assigned Unit' : 'Unit or Paired Charter Visit'}
              </label>
              <select
                id="contact-unit-select"
                value={target}
                onChange={(e) => setTarget(e.target.value)}
                className="fh-input w-full font-semibold"
              >
                {!editingContact && (
                  <optgroup label="Paired Pack + Troop Visits">
                    <option value="paired-358">Paired Visit: Pack 358 + Troop 358</option>
                    <option value="paired-585">Paired Visit: Pack 585 + Troop 585</option>
                  </optgroup>
                )}
                <optgroup label="Individual Frontier Units (6)">
                  {units.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.name} ({u.unitType})
                    </option>
                  ))}
                </optgroup>
              </select>
            </div>

            <div>
              <label
                htmlFor="contact-date-input"
                className="block text-xs font-bold mb-1.5"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Contact Date
              </label>
              <input
                id="contact-date-input"
                type="date"
                required
                value={contactDate}
                onChange={(e) => setContactDate(e.target.value)}
                className="fh-input w-full font-mono"
              />
            </div>
          </div>

          {/* Contact Format Expressive Capsules */}
          <div>
            <span className="block text-xs font-bold mb-2" style={{ color: 'var(--fh-ink-muted)' }}>
              Contact Format
            </span>
            <div className="flex flex-wrap gap-2">
              {CONTACT_FORMATS.map((fmt) => {
                const active = contactFormat === fmt;
                return (
                  <button
                    key={fmt}
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      setContactFormat(fmt);
                    }}
                    className={`rounded-full px-3.5 py-2 text-xs font-bold transition ${
                      active ? 'fh-btn-primary shadow-sm' : 'fh-btn-tonal'
                    }`}
                  >
                    {fmt}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Leaders Spoken With */}
          <div>
            <label
              htmlFor="contact-leaders-input"
              className="block text-xs font-bold mb-1.5"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              Leaders Spoken With
            </label>
            {suggestedLeaderNames.length > 0 && (
              <div className="mb-2 flex flex-wrap gap-2">
                {suggestedLeaderNames.map((name) => {
                  const active = leadersSpokenWith.includes(name);
                  return (
                    <button
                      key={name}
                      type="button"
                      onClick={() => handleToggleLeaderChip(name)}
                      className="inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-bold transition"
                      style={{
                        backgroundColor: active
                          ? 'var(--fh-secondary-container)'
                          : 'var(--fh-surface)',
                        color: active
                          ? 'var(--fh-on-secondary-container)'
                          : 'var(--fh-ink-muted)',
                      }}
                    >
                      <Users className="h-3.5 w-3.5" />
                      {name}
                    </button>
                  );
                })}
              </div>
            )}
            <input
              id="contact-leaders-input"
              type="text"
              placeholder="e.g., Terence Wade, William Lander"
              value={leadersSpokenWith}
              onChange={(e) => setLeadersSpokenWith(e.target.value)}
              className="fh-input w-full"
            />
          </div>

          {/* Strengths Observed + Hands-Free Voice Dictation */}
          <div>
            <div className="flex items-center justify-between gap-2 mb-1.5">
              <label
                htmlFor="contact-strengths-input"
                className="text-xs font-bold"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Strengths Observed (Oath, Law &amp; SAFEguarding)
              </label>
              <button
                type="button"
                onClick={() => handleVoiceDictate('strengths')}
                className="inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold"
                style={{
                  backgroundColor:
                    listeningField === 'strengths'
                      ? 'var(--fh-primary)'
                      : 'var(--fh-surface-high)',
                  color:
                    listeningField === 'strengths'
                      ? 'var(--fh-on-primary)'
                      : 'var(--fh-ink)',
                }}
              >
                {listeningField === 'strengths' ? (
                  <>
                    <MicOff className="h-3 w-3" />
                    Listening...
                  </>
                ) : (
                  <>
                    <Mic className="h-3 w-3" />
                    Voice Dictate
                  </>
                )}
              </button>
            </div>

            <div className="mb-2 flex flex-wrap gap-1.5">
              {COACHING_STRENGTH_CHIPS.map((chip) => (
                <button
                  key={chip}
                  type="button"
                  onClick={() =>
                    setStrengthsObserved((prev) => (prev ? `${prev} ${chip}.` : `${chip}.`))
                  }
                  className="rounded-full px-3 py-1 text-[11px] font-semibold transition"
                  style={{
                    backgroundColor: 'var(--fh-surface)',
                    color: 'var(--fh-ink-muted)',
                  }}
                >
                  + {chip}
                </button>
              ))}
            </div>
            <textarea
              id="contact-strengths-input"
              rows={2}
              placeholder="What went well at the meeting, outing, or committee check-in?"
              value={strengthsObserved}
              onChange={(e) => setStrengthsObserved(e.target.value)}
              className="fh-input w-full"
            />
          </div>

          {/* Collaborative Goals + Voice Dictation */}
          <div>
            <div className="flex items-center justify-between gap-2 mb-1.5">
              <label
                htmlFor="contact-goals-input"
                className="text-xs font-bold"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Collaborative Unit-Owned Goals &amp; Needs (Confidential Tone)
              </label>
              <button
                type="button"
                onClick={() => handleVoiceDictate('goals')}
                className="inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold"
                style={{
                  backgroundColor:
                    listeningField === 'goals'
                      ? 'var(--fh-primary)'
                      : 'var(--fh-surface-high)',
                  color:
                    listeningField === 'goals'
                      ? 'var(--fh-on-primary)'
                      : 'var(--fh-ink)',
                }}
              >
                {listeningField === 'goals' ? (
                  <>
                    <MicOff className="h-3 w-3" />
                    Listening...
                  </>
                ) : (
                  <>
                    <Mic className="h-3 w-3" />
                    Voice Dictate
                  </>
                )}
              </button>
            </div>
            <textarea
              id="contact-goals-input"
              rows={2}
              placeholder="Goals set by unit leaders (keep sensitive unit struggles constructive & private; no youth PII)"
              value={collaborativeGoals}
              onChange={(e) => setCollaborativeGoals(e.target.value)}
              className="fh-input w-full"
            />
          </div>

          {/* Follow-up & Due Date + 1-Tap Calendar Export */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div className="sm:col-span-2">
              <label
                htmlFor="contact-followup-input"
                className="block text-xs font-bold mb-1.5"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Commissioner Follow-Up Action
              </label>
              <input
                id="contact-followup-input"
                type="text"
                placeholder="e.g., Send 2027 GTA grandfathering card & check registrar sync"
                value={followUpAction}
                onChange={(e) => setFollowUpAction(e.target.value)}
                className="fh-input w-full"
              />
            </div>
            <div>
              <label
                htmlFor="contact-due-input"
                className="block text-xs font-bold mb-1.5"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Follow-Up Due
              </label>
              <input
                id="contact-due-input"
                type="date"
                value={followUpDueDate}
                onChange={(e) => setFollowUpDueDate(e.target.value)}
                className="fh-input w-full font-mono"
              />
            </div>
          </div>

          {followUpDueDate && (
            <button
              type="button"
              onClick={() => {
                buildIcsAndDownload(
                  `${displayUnitLabel} Follow-Up: ${followUpAction || 'Unit Commissioner Check-In'}`,
                  followUpDueDate,
                  `Unit Leaders: ${leadersSpokenWith || 'Unit Key 3'}\nGoals: ${collaborativeGoals}`
                );
                onToast('Downloaded calendar reminder (.ics) for follow-up!');
              }}
              className="fh-btn-tonal inline-flex items-center gap-2 px-4 py-2 text-xs"
            >
              <CalendarPlus className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
              Add Follow-Up to Calendar (.ics)
            </button>
          )}

          {/* Synced to my.scouting toggle */}
          <label className="fieldhouse-subcard flex cursor-pointer items-center justify-between px-4 py-3.5">
            <span className="flex items-center gap-2.5 text-xs font-bold">
              <ShieldCheck className="h-4 w-4" style={{ color: 'var(--fh-secondary)' }} />
              Already pasted into my.scouting Commissioner Tools
            </span>
            <input
              id="contact-synced-checkbox"
              type="checkbox"
              checked={syncedToMyScouting}
              onChange={(e) => setSyncedToMyScouting(e.target.checked)}
              className="h-5 w-5 accent-[#d97706]"
            />
          </label>

          {/* Action Buttons */}
          <div className="flex flex-col gap-3 pt-1 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex flex-wrap items-center gap-2">
              <button
                id="copy-commissioner-tools-btn"
                type="button"
                onClick={handleCopyForMyScouting}
                className="fh-btn-tonal inline-flex min-h-[46px] items-center justify-center gap-2 px-5 py-2.5 text-xs"
              >
                {copiedPreview ? (
                  <Check className="h-4 w-4 text-emerald-400" />
                ) : (
                  <ClipboardCopy className="h-4 w-4" />
                )}
                {copiedPreview ? 'Copied for Commissioner Tools!' : 'Copy for Commissioner Tools'}
              </button>

              {editingContact && onDeleteContact && (
                <button
                  type="button"
                  onClick={() => {
                    if (!confirmDelete) {
                      setConfirmDelete(true);
                      return;
                    }
                    onDeleteContact(editingContact.id);
                    onClose();
                  }}
                  className="inline-flex min-h-[46px] items-center justify-center gap-1.5 rounded-full border border-rose-500/40 bg-rose-500/15 px-4 py-2.5 text-xs font-extrabold text-rose-300"
                >
                  <Trash2 className="h-4 w-4" />
                  {confirmDelete ? 'Confirm Delete Log' : 'Delete Log'}
                </button>
              )}
            </div>

            <button
              id="save-unit-contact-btn"
              type="submit"
              className="fh-btn-primary inline-flex min-h-[46px] items-center justify-center gap-2 px-6 py-2.5 text-sm shadow-md"
            >
              {editingContact
                ? 'Save Changes'
                : target.startsWith('paired-')
                  ? 'Save Paired 358/585 Log'
                  : 'Save Contact Log'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
