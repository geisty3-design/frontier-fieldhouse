import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Award,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ClipboardCopy,
  Edit3,
  HeartPulse,
  MapPin,
  Minus,
  Plus,
  ShieldAlert,
  Sparkles,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import {
  ChecklistItem,
  DroppedYouthOutreachState,
  FrontierUnit,
  HealthPulse,
  UnitContactEntry,
  UnitLeader,
} from '../types';
import { formatContactForCommissionerTools } from './ContactLoggerModal';

interface UnitsHubTabProps {
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  outreach: DroppedYouthOutreachState;
  renewalChecklist: ChecklistItem[];
  onOpenContactLogger: (unitTarget: string) => void;
  onUpdateUnit: (updated: FrontierUnit) => void;
  onToggleContactSynced: (contactId: string) => void;
  onUpdateOutreach: (updated: DroppedYouthOutreachState) => void;
  onToggleRenewalItem: (itemId: string) => void;
  onAddRenewalItem: (label: string, dueDate: string) => void;
  onToast: (msg: string) => void;
}

type PortfolioFilter = 'all' | 'packs' | 'troops' | 'needs-visit';

export function computeDaysSince(dateStr: string | null): number | null {
  if (!dateStr) return null;
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const contactUtc = Date.UTC(y, (m || 1) - 1, d || 1);
  return Math.max(0, Math.round((todayUtc - contactUtc) / 86400000));
}

const HEALTH_KEYS: { key: keyof HealthPulse; label: string }[] = [
  { key: 'membership', label: 'Membership' },
  { key: 'leadership', label: 'Leadership' },
  { key: 'program', label: 'Program' },
  { key: 'advancement', label: 'Advancement' },
  { key: 'renewalReadiness', label: 'Renewal' },
];

export const UnitsHubTab: React.FC<UnitsHubTabProps> = ({
  units,
  contacts,
  outreach,
  renewalChecklist,
  onOpenContactLogger,
  onUpdateUnit,
  onToggleContactSynced,
  onUpdateOutreach,
  onToggleRenewalItem,
  onAddRenewalItem,
  onToast,
}) => {
  const [filter, setFilter] = useState<PortfolioFilter>('all');
  const [editingUnitId, setEditingUnitId] = useState<string | null>(null);
  const [expandedHistoryUnitId, setExpandedHistoryUnitId] = useState<string | null>(null);
  const [newRenewalText, setNewRenewalText] = useState('');
  const [newRenewalDate, setNewRenewalDate] = useState('');

  const currentYearPrefix = String(new Date().getFullYear());

  const enrichedUnits = useMemo(() => {
    return units.map((unit) => {
      const unitContacts = contacts
        .filter((c) => c.unitId === unit.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
      const latestDate = unitContacts[0]?.contactDate ?? null;
      const daysSince = computeDaysSince(latestDate);
      const annualContacts = unitContacts.filter((c) =>
        c.contactDate.startsWith(currentYearPrefix)
      ).length;
      const totalLoggedContacts = Math.max(annualContacts, unitContacts.length);
      const unsyncedCount = unitContacts.filter((c) => !c.syncedToMyScouting).length;
      return {
        unit,
        unitContacts,
        latestDate,
        daysSince,
        annualCount: totalLoggedContacts,
        unsyncedCount,
      };
    });
  }, [units, contacts, currentYearPrefix]);

  const needsVisitCount = useMemo(
    () => enrichedUnits.filter((item) => item.daysSince === null || item.daysSince >= 25).length,
    [enrichedUnits]
  );

  const filteredUnits = useMemo(() => {
    return enrichedUnits.filter((item) => {
      if (filter === 'packs') return item.unit.unitType === 'Pack';
      if (filter === 'troops') return item.unit.unitType === 'Troop';
      if (filter === 'needs-visit') return item.daysSince === null || item.daysSince >= 25;
      return true;
    });
  }, [enrichedUnits, filter]);

  const totalOutreachFamilies =
    outreach.activePaidRenewalNeedsSync +
    outreach.confirmedSteppingBackOrMoved +
    outreach.bouncedEmailsForPhoneText +
    outreach.awaitingReply;

  const adjustOutreachBucket = (
    field: keyof Pick<
      DroppedYouthOutreachState,
      | 'activePaidRenewalNeedsSync'
      | 'confirmedSteppingBackOrMoved'
      | 'bouncedEmailsForPhoneText'
      | 'awaitingReply'
    >,
    delta: number
  ) => {
    const nextVal = Math.max(0, outreach[field] + delta);
    onUpdateOutreach({
      ...outreach,
      [field]: nextVal,
      lastUpdated: new Date().toISOString().slice(0, 10),
    });
  };

  const handleCopyOutreachForAndyAndAbby = async () => {
    const text = [
      `FRONTIER DROPPED-YOUTH OUTREACH SUMMARY (${outreach.lastUpdated})`,
      `From: Chad D. Geist, Unit Commissioner (Packs 307, 333, 358, 585)`,
      `To: Andy Rimby (Frontier DC/RTC) & Abby Wertman (Frontier DE)`,
      `--------------------------------------------------`,
      `Total Families Contacted Across 4 Packs: ${totalOutreachFamilies}`,
      `• Active Paid Renewal Needing Council Roster Sync: ${outreach.activePaidRenewalNeedsSync}`,
      `• Confirmed Stepping Back or Moved Out of State: ${outreach.confirmedSteppingBackOrMoved}`,
      `• Bounced Emails Queued for Phone/Text Follow-Up: ${outreach.bouncedEmailsForPhoneText}`,
      `• Awaiting Family Reply: ${outreach.awaitingReply}`,
      ``,
      `Field Notes (Aggregate Only — No Youth PII):`,
      outreach.initialsAndUnitNotes,
    ].join('\n');

    try {
      await navigator.clipboard.writeText(text);
      onToast('Copied outreach summary for Andy Rimby & Abby Wertman');
    } catch {
      onToast('Unable to access clipboard directly.');
    }
  };

  const handlePulseChange = (unit: FrontierUnit, key: keyof HealthPulse, score: number) => {
    onUpdateUnit({
      ...unit,
      health: {
        ...unit.health,
        [key]: score,
      },
    });
  };

  const handleLeaderFieldChange = (
    unit: FrontierUnit,
    leaderId: string,
    field: keyof UnitLeader,
    val: string
  ) => {
    onUpdateUnit({
      ...unit,
      leaders: unit.leaders.map((l) => (l.id === leaderId ? { ...l, [field]: val } : l)),
    });
  };

  const handleAddLeaderSlot = (unit: FrontierUnit) => {
    const newLeader: UnitLeader = {
      id: `ldr-${Date.now()}`,
      role: 'Unit Leader',
      name: '',
      contactNote: '',
    };
    onUpdateUnit({
      ...unit,
      leaders: [...unit.leaders, newLeader],
    });
  };

  const handleDeleteLeaderSlot = (unit: FrontierUnit, leaderId: string) => {
    onUpdateUnit({
      ...unit,
      leaders: unit.leaders.filter((l) => l.id !== leaderId),
    });
  };

  const handleCopyHistoricalContact = async (c: UnitContactEntry) => {
    const text = formatContactForCommissionerTools(c);
    try {
      await navigator.clipboard.writeText(text);
      onToast(`Copied ${c.unitName} (${c.contactDate}) entry for my.scouting`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  return (
    <div className="space-y-5">
      {/* Portfolio Filter Pills & Paired Quick Actions */}
      <section aria-label="Unit Portfolio Filter Bar" className="fieldhouse-card rounded-2xl p-3.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#f59e0b]">
              6-Unit Commissioner Portfolio
            </h2>
            <p className="text-xs text-[#9cb3a5]">
              Collaborative coaching across Frontier Packs 307, 333, 358, 585 &amp; Troops 358, 585
            </p>
          </div>
          <div className="flex gap-1.5">
            <button
              id="quick-paired-358-btn"
              type="button"
              onClick={() => onOpenContactLogger('paired-358')}
              className="rounded-lg border border-[#84a98c]/35 bg-[#234235] px-2.5 py-1 text-[11px] font-bold text-[#d8f3dc] hover:bg-[#2c5242]"
            >
              + Paired 358 Visit
            </button>
            <button
              id="quick-paired-585-btn"
              type="button"
              onClick={() => onOpenContactLogger('paired-585')}
              className="rounded-lg border border-[#84a98c]/35 bg-[#234235] px-2.5 py-1 text-[11px] font-bold text-[#d8f3dc] hover:bg-[#2c5242]"
            >
              + Paired 585 Visit
            </button>
          </div>
        </div>

        <div className="mt-3 flex gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
          {[
            { id: 'all', label: `All (${units.length})` },
            { id: 'packs', label: `Packs (${units.filter((u) => u.unitType === 'Pack').length})` },
            { id: 'troops', label: `Troops (${units.filter((u) => u.unitType === 'Troop').length})` },
            { id: 'needs-visit', label: `Needs Visit 25+ Days (${needsVisitCount})` },
          ].map((pill) => {
            const active = filter === pill.id;
            return (
              <button
                key={pill.id}
                id={`unit-filter-${pill.id}`}
                type="button"
                onClick={() => setFilter(pill.id as PortfolioFilter)}
                className={`shrink-0 rounded-xl px-3 py-1.5 text-xs font-bold transition ${
                  active
                    ? 'bg-[#d97706] text-[#0f1f18] shadow-xs'
                    : 'border border-[#2a473a] bg-[#0f1f18] text-[#b7c7bd] hover:border-[#84a98c]/50'
                }`}
              >
                {pill.label}
              </button>
            );
          })}
        </div>
      </section>

      {/* 6 Unit Health Cards */}
      <section aria-label="Unit Health Cards" className="grid grid-cols-1 gap-3.5">
        {filteredUnits.map(({ unit, unitContacts, latestDate, daysSince, annualCount, unsyncedCount }) => {
          const isEditing = editingUnitId === unit.id;
          const isHistoryOpen = expandedHistoryUnitId === unit.id;

          // Green <25 days, Amber 25-34 days, Red 35+ days
          let statusBadgeClass = 'bg-emerald-950/90 text-emerald-300 border-emerald-500/40';
          let statusLabel = daysSince !== null ? `${daysSince}d ago` : 'No logs yet';
          if (daysSince === null || daysSince >= 35) {
            statusBadgeClass = 'bg-rose-950/90 text-rose-200 border-rose-500/45';
            statusLabel = daysSince !== null ? `${daysSince}d • Overdue (35+d)` : 'Needs Initial Log';
          } else if (daysSince >= 25) {
            statusBadgeClass = 'bg-amber-950/90 text-amber-200 border-amber-500/45';
            statusLabel = `${daysSince}d • Due Soon (25–34d)`;
          } else {
            statusLabel = `${daysSince}d • Current (<25d)`;
          }

          const progressPct = Math.min(100, Math.round((annualCount / unit.annualTargetContacts) * 100));
          const avgPulse = (
            (unit.health.membership +
              unit.health.leadership +
              unit.health.program +
              unit.health.advancement +
              unit.health.renewalReadiness) /
            5
          ).toFixed(1);

          return (
            <article key={unit.id} className="fieldhouse-card rounded-2xl p-4">
              {/* Top Row */}
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`rounded-md px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wider ${
                        unit.unitType === 'Pack'
                          ? 'bg-amber-500/20 text-amber-300 border border-amber-500/35'
                          : 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/35'
                      }`}
                    >
                      {unit.unitType}
                    </span>
                    <h3 className="text-lg font-extrabold text-[#f3f6f1]">{unit.name}</h3>
                    <span className={`rounded-lg border px-2 py-0.5 font-mono text-[11px] font-bold ${statusBadgeClass}`}>
                      {statusLabel}
                    </span>
                  </div>
                  <p className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-0.5 text-xs text-[#9cb3a5]">
                    <span className="inline-flex items-center gap-1">
                      <MapPin className="h-3.5 w-3.5 text-[#84a98c]" />
                      {unit.meetingNight} • {unit.meetingLocation}
                    </span>
                  </p>
                </div>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => setEditingUnitId(isEditing ? null : unit.id)}
                    className={`inline-flex items-center gap-1 rounded-xl border px-2.5 py-1.5 text-xs font-bold transition ${
                      isEditing
                        ? 'border-[#d97706] bg-[#d97706]/20 text-[#fef3c7]'
                        : 'border-[#2a473a] bg-[#0f1f18] text-[#cbd5ce] hover:border-[#84a98c]/50'
                    }`}
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    {isEditing ? 'Done' : 'Roster'}
                  </button>
                  <button
                    type="button"
                    onClick={() => onOpenContactLogger(unit.id)}
                    className="inline-flex items-center gap-1 rounded-xl bg-[#d97706] px-3 py-1.5 text-xs font-extrabold text-[#0f1f18] transition hover:bg-[#f59e0b]"
                  >
                    <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
                    Log Visit
                  </button>
                </div>
              </div>

              {/* Annual Contact Progress Bar (5+ Award of Excellence / Arrowhead Honor) */}
              <div className="mt-3 fieldhouse-subcard rounded-xl p-2.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="inline-flex items-center gap-1.5 font-bold text-[#dce6df]">
                    <Award className="h-3.5 w-3.5 text-[#f59e0b]" />
                    Annual Contacts (5+ Excellence / Arrowhead Target)
                  </span>
                  <span className="font-mono font-bold text-[#f59e0b]">
                    {annualCount} / {unit.annualTargetContacts}+
                    {unsyncedCount > 0 ? (
                      <span className="ml-1.5 rounded bg-amber-500/20 px-1.5 py-0.5 text-[10px] text-amber-200">
                        {unsyncedCount} unsynced
                      </span>
                    ) : null}
                  </span>
                </div>
                <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-[#0f1f18]">
                  <div
                    className={`h-full rounded-full transition-all ${
                      annualCount >= unit.annualTargetContacts ? 'bg-emerald-500' : 'bg-[#d97706]'
                    }`}
                    style={{ width: `${progressPct}%` }}
                  />
                </div>
                {latestDate && (
                  <p className="mt-1 text-[11px] text-[#9cb3a5]">
                    Last logged contact: <span className="font-mono text-[#dce6df]">{latestDate}</span>
                  </p>
                )}
              </div>

              {/* 1-5 Unit Health Pulse */}
              <div className="mt-3">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 text-xs font-bold text-[#cbd5ce]">
                    <HeartPulse className="h-3.5 w-3.5 text-[#84a98c]" />
                    Unit Health Pulse (Tap 1–5)
                  </span>
                  <span className="font-mono text-xs font-bold text-[#84a98c]">Avg {avgPulse}/5.0</span>
                </div>
                <div className="mt-1.5 grid grid-cols-2 gap-1.5 sm:grid-cols-5">
                  {HEALTH_KEYS.map(({ key, label }) => {
                    const val = unit.health[key];
                    return (
                      <div key={key} className="fieldhouse-subcard rounded-lg px-2 py-1.5">
                        <div className="flex items-center justify-between">
                          <span className="text-[10px] font-bold text-[#9cb3a5]">{label}</span>
                          <span className="font-mono text-[11px] font-bold text-[#f3f6f1]">{val}/5</span>
                        </div>
                        <div className="mt-1 flex gap-0.5">
                          {[1, 2, 3, 4, 5].map((n) => (
                            <button
                              key={n}
                              type="button"
                              aria-label={`${unit.name} ${label} score ${n}`}
                              onClick={() => handlePulseChange(unit, key, n)}
                              className={`h-4 flex-1 rounded-xs text-[9px] font-bold transition ${
                                n <= val
                                  ? val >= 4
                                    ? 'bg-emerald-500/85 text-[#0f1f18]'
                                    : val === 3
                                      ? 'bg-[#d97706] text-[#0f1f18]'
                                      : 'bg-rose-500/85 text-white'
                                  : 'bg-[#162921] text-[#6b8577]'
                              }`}
                            >
                              {n}
                            </button>
                          ))}
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* Key Leaders Display or Editor */}
              {!isEditing ? (
                <div className="mt-3 space-y-1.5">
                  <div className="flex flex-wrap gap-1.5">
                    {unit.leaders.map((ldr) => (
                      <span
                        key={ldr.id}
                        className="inline-flex items-center gap-1 rounded-lg border border-[#2a473a] bg-[#0f1f18]/80 px-2.5 py-1 text-xs text-[#dce6df]"
                      >
                        <Users className="h-3 w-3 text-[#84a98c]" />
                        <strong className="font-semibold text-[#f59e0b]">{ldr.role}:</strong> {ldr.name}
                      </span>
                    ))}
                  </div>
                  {unit.confidentialCoachingNote && (
                    <p className="rounded-lg border border-[#2a473a]/70 bg-[#0f1f18]/50 px-2.5 py-1.5 text-xs text-[#b7c7bd]">
                      <span className="font-bold text-[#84a98c]">Coaching Note:</span>{' '}
                      {unit.confidentialCoachingNote}
                    </p>
                  )}
                </div>
              ) : (
                <div className="mt-3 space-y-3 rounded-xl border border-[#d97706]/40 bg-[#0f1f18]/90 p-3">
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    <div>
                      <label className="block text-[11px] font-bold text-[#9cb3a5]">
                        Meeting Night &amp; Time
                      </label>
                      <input
                        type="text"
                        value={unit.meetingNight}
                        onChange={(e) => onUpdateUnit({ ...unit, meetingNight: e.target.value })}
                        className="mt-1 w-full rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f3f6f1]"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] font-bold text-[#9cb3a5]">
                        Meeting Location / Charter Hall
                      </label>
                      <input
                        type="text"
                        value={unit.meetingLocation}
                        onChange={(e) => onUpdateUnit({ ...unit, meetingLocation: e.target.value })}
                        className="mt-1 w-full rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f3f6f1]"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="block text-[11px] font-bold text-[#9cb3a5]">
                      Confidential Collaborative Coaching Note (Private)
                    </label>
                    <textarea
                      rows={2}
                      value={unit.confidentialCoachingNote}
                      onChange={(e) =>
                        onUpdateUnit({ ...unit, confidentialCoachingNote: e.target.value })
                      }
                      className="mt-1 w-full rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f3f6f1]"
                    />
                  </div>

                  <div className="space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-[11px] font-bold uppercase tracking-wider text-[#f59e0b]">
                        Editable Key Leader Roster
                      </span>
                      <button
                        type="button"
                        onClick={() => handleAddLeaderSlot(unit)}
                        className="inline-flex items-center gap-1 rounded-lg bg-[#234235] px-2 py-1 text-[11px] font-bold text-[#d8f3dc]"
                      >
                        <UserPlus className="h-3 w-3" />
                        Add Leader
                      </button>
                    </div>
                    {unit.leaders.map((ldr) => (
                      <div key={ldr.id} className="grid grid-cols-1 gap-1.5 sm:grid-cols-12 items-center">
                        <input
                          type="text"
                          placeholder="Role (e.g. Cubmaster)"
                          value={ldr.role}
                          onChange={(e) =>
                            handleLeaderFieldChange(unit, ldr.id, 'role', e.target.value)
                          }
                          className="sm:col-span-4 rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f59e0b] font-semibold"
                        />
                        <input
                          type="text"
                          placeholder="Leader Name"
                          value={ldr.name}
                          onChange={(e) =>
                            handleLeaderFieldChange(unit, ldr.id, 'name', e.target.value)
                          }
                          className="sm:col-span-4 rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f3f6f1]"
                        />
                        <div className="sm:col-span-4 flex items-center gap-1">
                          <input
                            type="text"
                            placeholder="Note / Phone"
                            value={ldr.contactNote}
                            onChange={(e) =>
                              handleLeaderFieldChange(unit, ldr.id, 'contactNote', e.target.value)
                            }
                            className="w-full rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#b7c7bd]"
                          />
                          <button
                            type="button"
                            onClick={() => handleDeleteLeaderSlot(unit, ldr.id)}
                            aria-label="Remove leader slot"
                            className="rounded-lg p-1.5 text-rose-300 hover:bg-rose-950/60"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {/* Expandable Recent Contact Logs */}
              <div className="mt-3 border-t border-[#2a473a]/70 pt-2">
                <button
                  type="button"
                  onClick={() => setExpandedHistoryUnitId(isHistoryOpen ? null : unit.id)}
                  className="flex w-full items-center justify-between text-xs font-bold text-[#9cb3a5] hover:text-[#f3f6f1]"
                >
                  <span>
                    Logged Commissioner Contacts ({unitContacts.length})
                  </span>
                  {isHistoryOpen ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
                </button>

                {isHistoryOpen && (
                  <div className="mt-2 space-y-2">
                    {unitContacts.length === 0 ? (
                      <p className="text-xs text-[#9cb3a5]">No contacts logged yet for {unit.name}.</p>
                    ) : (
                      unitContacts.map((c) => (
                        <div
                          key={c.id}
                          className="rounded-xl border border-[#2a473a] bg-[#0f1f18]/85 p-2.5 text-xs"
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-mono font-bold text-[#f59e0b]">
                              {c.contactDate} • {c.contactFormat}
                            </span>
                            <div className="flex items-center gap-1.5">
                              <button
                                type="button"
                                onClick={() => onToggleContactSynced(c.id)}
                                className={`inline-flex items-center gap-1 rounded-md border px-2 py-0.5 text-[10px] font-bold ${
                                  c.syncedToMyScouting
                                    ? 'border-emerald-500/40 bg-emerald-950/70 text-emerald-300'
                                    : 'border-amber-500/40 bg-amber-950/70 text-amber-200'
                                }`}
                              >
                                <Check className="h-3 w-3" />
                                {c.syncedToMyScouting ? 'my.scouting Synced' : 'Needs my.scouting Sync'}
                              </button>
                              <button
                                type="button"
                                onClick={() => handleCopyHistoricalContact(c)}
                                className="inline-flex items-center gap-1 rounded-md border border-[#2a473a] bg-[#162921] px-2 py-0.5 text-[10px] font-bold text-[#dce6df] hover:border-[#84a98c]"
                              >
                                <ClipboardCopy className="h-3 w-3" />
                                Copy
                              </button>
                            </div>
                          </div>
                          <p className="mt-1 text-[#cbd5ce]">
                            <strong>With:</strong> {c.leadersSpokenWith}
                          </p>
                          <p className="mt-0.5 text-[#b7c7bd]">
                            <strong>Strengths:</strong> {c.strengthsObserved}
                          </p>
                          <p className="mt-0.5 text-[#b7c7bd]">
                            <strong>Goals:</strong> {c.collaborativeGoals}
                          </p>
                          {c.followUpAction && (
                            <p className="mt-0.5 text-[#84a98c]">
                              <strong>Follow-Up:</strong> {c.followUpAction}
                              {c.followUpDueDate ? ` (Due ${c.followUpDueDate})` : ''}
                            </p>
                          )}
                        </div>
                      ))
                    )}
                  </div>
                )}
              </div>
            </article>
          );
        })}
      </section>

      {/* Renewal, Bridging & Dropped-Youth Outreach Tracker (No Youth PII) */}
      <section aria-label="Frontier Dropped-Youth Outreach Tracker" className="fieldhouse-card rounded-2xl p-4">
        <div className="flex flex-wrap items-start justify-between gap-2.5">
          <div>
            <div className="flex items-center gap-2">
              <span className="inline-flex items-center gap-1 rounded-md border border-emerald-500/35 bg-emerald-950/80 px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wider text-emerald-300">
                <ShieldAlert className="h-3 w-3" />
                No Youth PII • Aggregate Only
              </span>
              <span className="font-mono text-[11px] text-[#9cb3a5]">Updated {outreach.lastUpdated}</span>
            </div>
            <h2 className="mt-1 text-base font-extrabold text-[#f3f6f1]">
              Frontier Dropped-Youth Outreach (Packs 307, 333, 358 &amp; 585)
            </h2>
            <p className="text-xs text-[#9cb3a5]">
              Total Families Contacted:{' '}
              <strong className="font-mono text-sm text-[#f59e0b]">{totalOutreachFamilies}</strong>
            </p>
          </div>

          <button
            id="copy-andy-abby-summary-btn"
            type="button"
            onClick={handleCopyOutreachForAndyAndAbby}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#234235] border border-[#84a98c]/45 px-3 py-2 text-xs font-bold text-[#e6f4ea] transition hover:bg-[#2c5242]"
          >
            <ClipboardCopy className="h-3.5 w-3.5 text-[#f59e0b]" />
            Copy Summary for Andy &amp; Abby
          </button>
        </div>

        <div className="mt-3.5 grid grid-cols-1 gap-2.5 sm:grid-cols-2">
          {[
            {
              field: 'activePaidRenewalNeedsSync' as const,
              label: 'Active Paid Renewal Needing Council Roster Sync',
              tone: 'text-emerald-300',
              value: outreach.activePaidRenewalNeedsSync,
            },
            {
              field: 'bouncedEmailsForPhoneText' as const,
              label: 'Bounced Emails Queued for Phone/Text Follow-Up',
              tone: 'text-amber-300',
              value: outreach.bouncedEmailsForPhoneText,
            },
            {
              field: 'confirmedSteppingBackOrMoved' as const,
              label: 'Confirmed Stepping Back or Moved Out of State',
              tone: 'text-[#cbd5ce]',
              value: outreach.confirmedSteppingBackOrMoved,
            },
            {
              field: 'awaitingReply' as const,
              label: 'Awaiting Family Reply',
              tone: 'text-[#f59e0b]',
              value: outreach.awaitingReply,
            },
          ].map((bucket) => (
            <div
              key={bucket.field}
              className="fieldhouse-subcard flex items-center justify-between gap-3 rounded-xl p-3"
            >
              <div className="min-w-0">
                <p className="text-xs font-semibold leading-snug text-[#dce6df]">{bucket.label}</p>
                <p className={`mt-1 font-mono text-xl font-extrabold ${bucket.tone}`}>{bucket.value}</p>
              </div>
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  aria-label={`Decrease ${bucket.label}`}
                  onClick={() => adjustOutreachBucket(bucket.field, -1)}
                  className="flex h-8 w-8 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921] text-[#cbd5ce] hover:border-[#84a98c]"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  aria-label={`Increase ${bucket.label}`}
                  onClick={() => adjustOutreachBucket(bucket.field, 1)}
                  className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#d97706] text-[#0f1f18] font-bold hover:bg-[#f59e0b]"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        <div className="mt-3">
          <label htmlFor="outreach-aggregate-notes" className="block text-[11px] font-bold text-[#9cb3a5]">
            Aggregate &amp; Unit Notes (Strictly No Youth Names or Youth PII)
          </label>
          <textarea
            id="outreach-aggregate-notes"
            rows={2}
            value={outreach.initialsAndUnitNotes}
            onChange={(e) =>
              onUpdateOutreach({
                ...outreach,
                initialsAndUnitNotes: e.target.value,
                lastUpdated: new Date().toISOString().slice(0, 10),
              })
            }
            className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-xs text-[#dce6df] focus:border-[#d97706] focus:outline-none"
          />
        </div>
      </section>

      {/* Renewal & Bridging Checklist */}
      <section aria-label="2027 Renewal and Bridging Checklist" className="fieldhouse-card rounded-2xl p-4">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-[#f59e0b]" />
          <h2 className="text-base font-extrabold text-[#f3f6f1]">
            2027 Renewal, AOL Bridging &amp; SAFEguarding Checklist
          </h2>
        </div>
        <p className="mt-0.5 text-xs text-[#9cb3a5]">
          Dec 31, 2026 grace-period sunset • Common Feb 2028 cycle roadmap • Active AOL bridging fit options
        </p>

        <div className="mt-3 space-y-2">
          {renewalChecklist.map((item) => (
            <label
              key={item.id}
              className={`flex cursor-pointer items-start gap-3 rounded-xl border p-3 transition ${
                item.completed
                  ? 'border-emerald-600/30 bg-emerald-950/25 opacity-80'
                  : 'border-[#2a473a] bg-[#0f1f18]/80 hover:border-[#84a98c]/40'
              }`}
            >
              <input
                type="checkbox"
                checked={item.completed}
                onChange={() => onToggleRenewalItem(item.id)}
                className="mt-0.5 h-4 w-4 shrink-0 accent-[#d97706]"
              />
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span
                    className={`text-xs font-bold ${
                      item.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'
                    }`}
                  >
                    {item.label}
                  </span>
                  {item.dueDate && (
                    <span className="inline-flex items-center gap-1 rounded bg-[#162921] px-2 py-0.5 font-mono text-[10px] font-semibold text-[#f59e0b]">
                      {item.completed ? <CheckCircle2 className="h-3 w-3 text-emerald-400" /> : <AlertTriangle className="h-3 w-3" />}
                      {item.dueDate}
                    </span>
                  )}
                </div>
                {item.detail && <p className="mt-1 text-xs text-[#b7c7bd]">{item.detail}</p>}
              </div>
            </label>
          ))}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!newRenewalText.trim()) return;
            onAddRenewalItem(newRenewalText.trim(), newRenewalDate);
            setNewRenewalText('');
            setNewRenewalDate('');
          }}
          className="mt-3 flex flex-col gap-2 sm:flex-row"
        >
          <input
            type="text"
            placeholder="Add renewal or AOL bridging follow-up item..."
            value={newRenewalText}
            onChange={(e) => setNewRenewalText(e.target.value)}
            className="flex-1 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-xs text-[#f3f6f1] placeholder-[#6b8577]"
          />
          <input
            type="date"
            value={newRenewalDate}
            onChange={(e) => setNewRenewalDate(e.target.value)}
            className="rounded-xl border border-[#2a473a] bg-[#0f1f18] px-2.5 py-2 font-mono text-xs text-[#f3f6f1]"
          />
          <button
            type="submit"
            className="rounded-xl bg-[#234235] border border-[#84a98c]/40 px-3.5 py-2 text-xs font-bold text-[#e6f4ea] hover:bg-[#2c5242]"
          >
            + Add Item
          </button>
        </form>
      </section>
    </div>
  );
};
