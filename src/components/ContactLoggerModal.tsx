import React, { useEffect, useMemo, useState } from 'react';
import { Check, ClipboardCopy, ShieldCheck, Users, X } from 'lucide-react';
import { ContactFormat, FrontierUnit, UnitContactEntry } from '../types';

interface ContactLoggerModalProps {
  isOpen: boolean;
  initialUnitTarget: string; // unitId or 'paired-358' | 'paired-585'
  units: FrontierUnit[];
  onClose: () => void;
  onSaveContacts: (entries: UnitContactEntry[]) => void;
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
  units,
  onClose,
  onSaveContacts,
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

  useEffect(() => {
    if (isOpen) {
      setTarget(initialUnitTarget || 'pack-358');
      setContactDate(new Date().toISOString().slice(0, 10));
      setCopiedPreview(false);
    }
  }, [isOpen, initialUnitTarget]);

  const targetUnits = useMemo(() => {
    if (target === 'paired-358') {
      return units.filter((u) => u.pairedGroup === '358');
    }
    if (target === 'paired-585') {
      return units.filter((u) => u.pairedGroup === '585');
    }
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

  const handleToggleLeaderChip = (name: string) => {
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

    const nowIso = new Date().toISOString();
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
      followUpAction: followUpAction.trim() || 'Check in ahead of next Frontier Roundtable.',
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
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 backdrop-blur-xs sm:items-center p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="contact-logger-title"
    >
      <div className="fieldhouse-card w-full max-w-xl max-h-[92vh] overflow-y-auto rounded-t-2xl sm:rounded-2xl p-4 sm:p-5">
        <div className="flex items-start justify-between gap-3 border-b border-[#2a473a] pb-3">
          <div>
            <span className="text-[11px] font-bold uppercase tracking-wider text-[#f59e0b]">
              30-Second Unit Commissioner Logger
            </span>
            <h2 id="contact-logger-title" className="text-lg font-extrabold text-[#f3f6f1]">
              Log Collaborative Unit Contact
            </h2>
          </div>
          <button
            id="close-contact-logger-btn"
            type="button"
            onClick={onClose}
            className="rounded-lg border border-[#2a473a] bg-[#0f1f18] p-1.5 text-[#9cb3a5] hover:text-white"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-3.5 space-y-3.5">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label htmlFor="contact-unit-select" className="block text-xs font-bold text-[#cbd5ce]">
                Unit or Paired Charter Visit
              </label>
              <select
                id="contact-unit-select"
                value={target}
                onChange={(e) => setTarget(e.target.value)}
                className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2.5 text-sm font-semibold text-[#f3f6f1] focus:border-[#d97706] focus:outline-none"
              >
                <optgroup label="Paired Pack + Troop Visits">
                  <option value="paired-358">Paired Visit: Pack 358 + Troop 358</option>
                  <option value="paired-585">Paired Visit: Pack 585 + Troop 585</option>
                </optgroup>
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
              <label htmlFor="contact-date-input" className="block text-xs font-bold text-[#cbd5ce]">
                Contact Date
              </label>
              <input
                id="contact-date-input"
                type="date"
                required
                value={contactDate}
                onChange={(e) => setContactDate(e.target.value)}
                className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2.5 font-mono text-sm text-[#f3f6f1] focus:border-[#d97706] focus:outline-none"
              />
            </div>
          </div>

          {/* Contact Format Pills */}
          <div>
            <span className="block text-xs font-bold text-[#cbd5ce]">Contact Format</span>
            <div className="mt-1.5 flex flex-wrap gap-1.5">
              {CONTACT_FORMATS.map((fmt) => (
                <button
                  key={fmt}
                  type="button"
                  onClick={() => setContactFormat(fmt)}
                  className={`rounded-lg px-2.5 py-1.5 text-xs font-bold transition ${
                    contactFormat === fmt
                      ? 'bg-[#d97706] text-[#0f1f18]'
                      : 'border border-[#2a473a] bg-[#0f1f18] text-[#b7c7bd] hover:border-[#84a98c]/40'
                  }`}
                >
                  {fmt}
                </button>
              ))}
            </div>
          </div>

          {/* Leaders Spoken With */}
          <div>
            <label htmlFor="contact-leaders-input" className="block text-xs font-bold text-[#cbd5ce]">
              Leaders Spoken With
            </label>
            {suggestedLeaderNames.length > 0 && (
              <div className="mt-1 flex flex-wrap gap-1.5">
                {suggestedLeaderNames.map((name) => {
                  const active = leadersSpokenWith.includes(name);
                  return (
                    <button
                      key={name}
                      type="button"
                      onClick={() => handleToggleLeaderChip(name)}
                      className={`inline-flex items-center gap-1 rounded-md px-2 py-0.5 text-[11px] font-semibold transition ${
                        active
                          ? 'bg-[#234235] text-[#d8f3dc] border border-[#84a98c]'
                          : 'bg-[#0f1f18] text-[#9cb3a5] border border-[#2a473a]'
                      }`}
                    >
                      <Users className="h-3 w-3" />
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
              className="mt-1.5 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-sm text-[#f3f6f1] placeholder-[#6b8577] focus:border-[#d97706] focus:outline-none"
            />
          </div>

          {/* Strengths Observed */}
          <div>
            <label htmlFor="contact-strengths-input" className="block text-xs font-bold text-[#cbd5ce]">
              Strengths Observed (Oath, Law &amp; SAFEguarding)
            </label>
            <div className="mt-1 flex flex-wrap gap-1">
              {COACHING_STRENGTH_CHIPS.map((chip) => (
                <button
                  key={chip}
                  type="button"
                  onClick={() =>
                    setStrengthsObserved((prev) => (prev ? `${prev} ${chip}.` : `${chip}.`))
                  }
                  className="rounded-md border border-[#2a473a] bg-[#0f1f18]/80 px-2 py-0.5 text-[11px] text-[#9cb3a5] hover:border-[#84a98c]/50 hover:text-[#f3f6f1]"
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
              className="mt-1.5 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-sm text-[#f3f6f1] placeholder-[#6b8577] focus:border-[#d97706] focus:outline-none"
            />
          </div>

          {/* Collaborative Goals / Needs */}
          <div>
            <label htmlFor="contact-goals-input" className="block text-xs font-bold text-[#cbd5ce]">
              Collaborative Unit-Owned Goals &amp; Support Needs (Confidential Coaching Tone)
            </label>
            <textarea
              id="contact-goals-input"
              rows={2}
              placeholder="Goals set by unit leaders (keep sensitive unit struggles constructive & private; no youth PII)"
              value={collaborativeGoals}
              onChange={(e) => setCollaborativeGoals(e.target.value)}
              className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-sm text-[#f3f6f1] placeholder-[#6b8577] focus:border-[#d97706] focus:outline-none"
            />
          </div>

          {/* Follow-up & Due Date */}
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div className="sm:col-span-2">
              <label htmlFor="contact-followup-input" className="block text-xs font-bold text-[#cbd5ce]">
                Commissioner Follow-Up Action
              </label>
              <input
                id="contact-followup-input"
                type="text"
                placeholder="e.g., Send 2027 GTA grandfathering card & check registrar sync"
                value={followUpAction}
                onChange={(e) => setFollowUpAction(e.target.value)}
                className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-sm text-[#f3f6f1] placeholder-[#6b8577] focus:border-[#d97706] focus:outline-none"
              />
            </div>
            <div>
              <label htmlFor="contact-due-input" className="block text-xs font-bold text-[#cbd5ce]">
                Follow-Up Due
              </label>
              <input
                id="contact-due-input"
                type="date"
                value={followUpDueDate}
                onChange={(e) => setFollowUpDueDate(e.target.value)}
                className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 font-mono text-sm text-[#f3f6f1] focus:border-[#d97706] focus:outline-none"
              />
            </div>
          </div>

          {/* Synced to my.scouting toggle */}
          <label className="flex cursor-pointer items-center justify-between rounded-xl border border-[#2a473a] bg-[#0f1f18]/80 px-3 py-2.5">
            <span className="flex items-center gap-2 text-xs font-semibold text-[#dce6df]">
              <ShieldCheck className="h-4 w-4 text-[#84a98c]" />
              Synced to my.scouting Commissioner Tools
            </span>
            <input
              id="contact-synced-checkbox"
              type="checkbox"
              checked={syncedToMyScouting}
              onChange={(e) => setSyncedToMyScouting(e.target.checked)}
              className="h-4 w-4 accent-[#d97706]"
            />
          </label>

          {/* Action Buttons */}
          <div className="flex flex-col gap-2 pt-1 sm:flex-row sm:justify-between">
            <button
              id="copy-commissioner-tools-btn"
              type="button"
              onClick={handleCopyForMyScouting}
              className="inline-flex items-center justify-center gap-2 rounded-xl border border-[#84a98c]/45 bg-[#234235] px-3.5 py-2.5 text-xs font-bold text-[#e6f4ea] transition hover:bg-[#2c5242]"
            >
              {copiedPreview ? <Check className="h-4 w-4 text-emerald-300" /> : <ClipboardCopy className="h-4 w-4" />}
              {copiedPreview ? 'Copied for Commissioner Tools!' : 'Copy for Commissioner Tools'}
            </button>

            <button
              id="save-unit-contact-btn"
              type="submit"
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#d97706] px-5 py-2.5 text-sm font-extrabold text-[#0f1f18] shadow-md transition hover:bg-[#f59e0b]"
            >
              {target.startsWith('paired-') ? 'Save Paired Pack + Troop Log' : 'Save Contact Log'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
