import React, { useMemo, useState } from 'react';
import {
  Check,
  CheckCircle2,
  ClipboardCopy,
  ClipboardPaste,
  Clock,
  Edit3,
  FileText,
  Mail,
  MapPin,
  MessageSquare,
  Phone,
  Plus,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Table,
  X,
} from 'lucide-react';
import {
  FieldhouseState,
  FrontierUnit,
  UnitContactEntry,
} from '../types';
import {
  formatMetricCell,
  OFFICIAL_UNIT_METRIC_SPECS,
} from '../utils/officialUnitMetrics';
import { maskConfidentialText } from '../utils/v310Helpers';
import {
  getActiveYearWindow,
  isContactInActiveWindow,
  openBrandedPdfHandout,
} from '../utils/v340Features';
import {
  applyMultiUnitMetricsBatch,
  buildCourteousKey3RenewalNudge,
  buildParkingLotPrepModel,
  buildSixFifteenCommissionerHuddleBrief,
  formatParkingLotPrepShareText,
  getOpenFollowUpInboxItems,
  parseMultiUnitMyScoutingBatch,
  scanAdultYptAndCharterRadar,
  UNIT_MODEL_BADGE_MAP,
} from '../utils/wave2CadenceSuite';
import { ContactLoggerPrefill } from './ContactLoggerModal';
import { triggerHaptic } from './HeaderMilestones';

// ============================================================================
// 1. WAVE 2 ITEM 1: MULTI-UNIT MY.SCOUTING PORTFOLIO BATCH TABLE IMPORTER MODAL
// ============================================================================

export const MultiUnitBatchMetricsModal: React.FC<{
  isOpen: boolean;
  units: FrontierUnit[];
  onApplyUnits: (updatedUnits: FrontierUnit[]) => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ isOpen, units, onApplyUnits, onClose, onToast }) => {
  const [rawBatchText, setRawBatchText] = useState('');
  const [stampSnapshots, setStampSnapshots] = useState(true);
  const [recordedDate, setRecordedDate] = useState(() => new Date().toISOString().slice(0, 10));

  const matches = useMemo(
    () => parseMultiUnitMyScoutingBatch(rawBatchText, units),
    [rawBatchText, units]
  );

  if (!isOpen) return null;

  const handleReadClipboard = async () => {
    try {
      const clip = await navigator.clipboard.readText();
      if (clip && clip.trim()) {
        setRawBatchText(clip);
      } else {
        onToast('Clipboard is empty');
      }
    } catch {
      onToast('Paste directly into the box below (Ctrl+V / long-press Paste)');
    }
  };

  const handleApplyBatch = () => {
    if (matches.length === 0) return;
    triggerHaptic(12);
    const updatedUnits = applyMultiUnitMetricsBatch(
      units,
      matches,
      stampSnapshots,
      recordedDate,
      'Batch my.scouting Sync'
    );
    onApplyUnits(updatedUnits);
    setRawBatchText('');
    onToast(
      `Updated ${matches.length} unit(s) from my.scouting${stampSnapshots ? ` & stamped ${recordedDate} snapshots` : ''}`
    );
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-3 sm:p-5 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-label="Multi-Unit my.scouting Batch Importer"
    >
      <div className="fieldhouse-card max-h-[92vh] w-full max-w-4xl overflow-y-auto p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
              Wave 2 • Portfolio Batch Importer
            </span>
            <h3 className="font-display text-xl font-extrabold mt-0.5">
              1-Paste All 6 Units from my.scouting Commissioner Tools
            </h3>
            <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Highlight &amp; copy your multi-row Assigned Units table from my.scouting (Packs 307F, 333F, 358B, 585F &amp; Troops 358B, 585F) to update all matched units at once.
            </p>
          </div>
          <button type="button" onClick={onClose} className="fh-btn-tonal p-2">
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="space-y-2">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Paste Multi-Row my.scouting Table (Tab, Pipe, or Multi-Line Blocks)
            </span>
            <button
              type="button"
              onClick={handleReadClipboard}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold text-amber-300"
            >
              <ClipboardPaste className="h-3.5 w-3.5" />
              Read Clipboard
            </button>
          </div>

          <textarea
            rows={5}
            value={rawBatchText}
            onChange={(e) => setRawBatchText(e.target.value)}
            placeholder={
              'Example:\nPack 307\t82%\t21\t+10%\t75%\tYes\t89%\nPack 358\t85%\t24\t+12%\t78%\tYes\t90%\nTroop 358\t90%\t18\t+6%\t80%\tYes\t92%'
            }
            className="fh-input w-full font-mono text-xs"
          />
        </div>

        <div className="flex flex-wrap items-center justify-between gap-3 fieldhouse-subcard p-3">
          <label className="inline-flex items-center gap-2 text-xs font-bold cursor-pointer">
            <input
              type="checkbox"
              checked={stampSnapshots}
              onChange={(e) => setStampSnapshots(e.target.checked)}
              className="h-4 w-4 rounded accent-amber-500"
            />
            Stamp dated snapshot on matched units (for real ↑/↓ movement deltas)
          </label>
          {stampSnapshots && (
            <label className="inline-flex items-center gap-2 text-xs font-bold">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Snapshot Date:</span>
              <input
                type="date"
                value={recordedDate}
                onChange={(e) => setRecordedDate(e.target.value)}
                className="fh-input py-1 px-2 font-mono text-xs"
              />
            </label>
          )}
        </div>

        {matches.length > 0 ? (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold text-emerald-300">
                Matched {matches.length} of {units.length} Frontier Portfolio Units:
              </span>
            </div>
            <div className="overflow-x-auto rounded-2xl border border-slate-300 bg-white text-slate-900 shadow-sm">
              <table className="w-full min-w-[680px] text-left text-xs tabular-nums">
                <thead>
                  <tr className="border-b border-slate-200 text-[11px] font-bold">
                    <th className="px-3 py-2 text-slate-700">Matched Unit</th>
                    {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => (
                      <th
                        key={spec.key}
                        className={`px-2.5 py-2 text-center ${
                          spec.isRetentionColumn
                            ? 'bg-[#003f87] text-white font-extrabold'
                            : 'text-slate-700'
                        }`}
                      >
                        {spec.shortLabel}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-200">
                  {matches.map((m) => (
                    <tr key={m.unitId}>
                      <td className="px-3 py-2 font-extrabold text-slate-900">
                        {m.badgeLabel}{' '}
                        <span className="text-[10px] font-mono text-emerald-700">
                          ({m.matchedCount}/6)
                        </span>
                      </td>
                      {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => (
                        <td
                          key={spec.key}
                          className={`px-2.5 py-2 text-center font-mono font-extrabold ${
                            spec.isRetentionColumn
                              ? 'bg-[#003f87] text-white'
                              : 'text-slate-900'
                          }`}
                        >
                          {formatMetricCell(m.mergedMetrics[spec.key])}
                        </td>
                      ))}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ) : (
          rawBatchText.trim().length > 0 && (
            <div className="fieldhouse-subcard p-3 text-xs text-amber-300">
              Include each unit name on its row or block header (e.g. <code>Pack 307</code>,{' '}
              <code>Pack 333</code>, <code>Pack 358</code>, <code>Troop 358</code>,{' '}
              <code>Pack 585</code>, <code>Troop 585</code>) followed by its my.scouting metrics.
            </div>
          )
        )}

        <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal px-4 py-2 text-xs font-bold"
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={matches.length === 0}
            onClick={handleApplyBatch}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-5 py-2 text-xs font-extrabold disabled:opacity-40"
          >
            <Check className="h-4 w-4" />
            Apply {matches.length > 0 ? `${matches.length} Matched Unit(s)` : 'Batch'}
          </button>
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 2. WAVE 2 ITEM 3: PRE-VISIT "PARKING-LOT PREP CARD" MODAL (30-SECOND BRIEF)
// ============================================================================

export const ParkingLotPrepModal: React.FC<{
  isOpen: boolean;
  initialUnitId: string;
  state: FieldhouseState;
  privacyBlurMode: boolean;
  onToggleFollowUpCompleted: (contactId: string) => void;
  onStartVisitLog: (unitId: string, prefill: ContactLoggerPrefill) => void;
  onOpenQuickUnitSetup?: (unitId: string) => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({
  isOpen,
  initialUnitId,
  state,
  privacyBlurMode,
  onToggleFollowUpCompleted,
  onStartVisitLog,
  onOpenQuickUnitSetup,
  onClose,
  onToast,
}) => {
  const [unitId, setUnitId] = useState(initialUnitId || 'pack-307');

  React.useEffect(() => {
    if (isOpen && initialUnitId) {
      setUnitId(initialUnitId);
    }
  }, [isOpen, initialUnitId]);

  const activeWindow = useMemo(
    () =>
      getActiveYearWindow(
        state.contacts,
        Boolean(state.commissionerRecognition?.useScoutingYear)
      ),
    [state.contacts, state.commissionerRecognition?.useScoutingYear]
  );

  const unit = state.units.find((u) => u.id === unitId) || state.units[0];

  const prep = useMemo(() => {
    if (!unit) return null;
    const annualCount = state.contacts.filter(
      (c) => c.unitId === unit.id && isContactInActiveWindow(c.contactDate, activeWindow)
    ).length;
    return buildParkingLotPrepModel(unit, state.contacts, annualCount);
  }, [unit, state.contacts, activeWindow]);

  if (!isOpen || !prep) return null;

  const handleCopyPrep = () => {
    const text = formatParkingLotPrepShareText(prep);
    navigator.clipboard?.writeText(text).catch(() => {});
    onToast(`Copied ${prep.badgeLabel} Parking-Lot Prep Card (confidential notes excluded)`);
  };

  const handleLaunchVisitLogger = () => {
    const openSummary =
      prep.openFollowUps.length > 0
        ? `Checked in on prior follow-up: ${prep.openFollowUps.map((f) => f.followUpAction).join('; ')}`
        : prep.lastContact?.collaborativeGoals || '';
    onClose();
    onStartVisitLog(prep.unit.id, {
      strengths: '',
      goals: openSummary,
      followUp: '',
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-3 sm:p-5 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-label="Pre-Visit Parking-Lot Prep Card"
    >
      <div className="fieldhouse-card max-h-[92vh] w-full max-w-2xl overflow-y-auto p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
              Wave 2 • 30-Second Pre-Visit Brief
            </span>
            <h3 className="font-display text-xl font-extrabold mt-0.5">
              {prep.badgeLabel} Parking-Lot Prep Card
            </h3>
            <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
              {prep.unit.charteredOrg || 'Charter Org TBD'} •{' '}
              {prep.unit.meetingNight || 'Meeting Night TBD'} •{' '}
              {prep.unit.meetingLocation || 'Venue TBD'}
            </p>
          </div>
          <button type="button" onClick={onClose} className="fh-btn-tonal p-2">
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* 6-Unit Switcher Pills */}
        <div className="flex flex-wrap gap-1.5">
          {state.units.map((u) => {
            const label = UNIT_MODEL_BADGE_MAP[u.id] || u.name;
            const active = u.id === prep.unit.id;
            return (
              <button
                key={u.id}
                type="button"
                onClick={() => setUnitId(u.id)}
                className={`rounded-full px-3 py-1 text-xs font-extrabold transition ${
                  active ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {label}
              </button>
            );
          })}
        </div>

        {/* Top Visit Currency & Annual Goal Strip */}
        <div className="grid grid-cols-3 gap-2.5 text-center text-xs tabular-nums">
          <div className="fieldhouse-subcard p-3">
            <span className="block text-[10px] uppercase opacity-70">Last Contact</span>
            <strong className="font-mono text-base font-extrabold">
              {prep.daysSinceLastVisit === null ? 'First Visit' : `${prep.daysSinceLastVisit}d ago`}
            </strong>
          </div>
          <div className="fieldhouse-subcard p-3">
            <span className="block text-[10px] uppercase opacity-70">Annual 5+ Goal</span>
            <strong className="font-mono text-base font-extrabold text-emerald-300">
              {prep.annualContactsCount}/{prep.unit.annualTargetContacts}+
            </strong>
          </div>
          <div className="fieldhouse-subcard p-3">
            <span className="block text-[10px] uppercase opacity-70">Open Follow-Ups</span>
            <strong
              className={`font-mono text-base font-extrabold ${
                prep.openFollowUps.length > 0 ? 'text-amber-300' : 'text-emerald-300'
              }`}
            >
              {prep.openFollowUps.length}
            </strong>
          </div>
        </div>

        {/* 6 Official my.scouting Metrics Strip with Deltas */}
        <div className="space-y-1.5">
          <div className="flex items-center justify-between text-xs">
            <span className="font-extrabold uppercase tracking-wider text-amber-400 text-[11px]">
              Official my.scouting Unit Metrics ({prep.enteredMetricsCount}/6)
            </span>
            {onOpenQuickUnitSetup && (
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenQuickUnitSetup(prep.unit.id);
                }}
                className="text-[11px] font-extrabold text-amber-300 hover:underline"
              >
                Edit / 1-Paste →
              </button>
            )}
          </div>
          <div className="grid grid-cols-3 sm:grid-cols-6 overflow-hidden rounded-xl border border-slate-300 bg-white text-slate-900">
            {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => {
              const val = formatMetricCell(prep.metrics[spec.key]);
              const delta = prep.deltas[spec.key];
              return (
                <div
                  key={spec.key}
                  className={`flex flex-col items-center justify-center p-2 text-center ${
                    spec.isRetentionColumn
                      ? 'bg-[#003f87] text-white'
                      : 'border-r border-b sm:border-b-0 border-slate-200'
                  }`}
                >
                  <span className="text-[10px] font-bold truncate max-w-full">
                    {spec.shortLabel}
                  </span>
                  <strong className="font-mono text-sm font-extrabold">{val}</strong>
                  {delta && (
                    <span className="mt-0.5 rounded-full bg-black/10 px-1.5 text-[9px] font-mono font-extrabold">
                      {delta.deltaLabel}
                    </span>
                  )}
                </div>
              );
            })}
          </div>
        </div>

        {/* Open Follow-Ups From Prior Visits */}
        <div className="fieldhouse-subcard p-3.5 space-y-2">
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
            Open Follow-Up Commitments ({prep.openFollowUps.length})
          </span>
          {prep.openFollowUps.length === 0 ? (
            <p className="text-xs opacity-75">
              Zero open follow-ups pending for {prep.badgeLabel}.
            </p>
          ) : (
            <div className="space-y-1.5">
              {prep.openFollowUps.map((f) => (
                <div
                  key={f.contactId}
                  className="flex items-center justify-between gap-2 rounded-xl bg-black/25 px-3 py-2 text-xs"
                >
                  <div className="min-w-0">
                    <p className="font-bold">{f.followUpAction}</p>
                    <p className="text-[11px] opacity-70">
                      Logged {f.contactDate}
                      {f.followUpDueDate ? ` • Due ${f.followUpDueDate}` : ''}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      onToggleFollowUpCompleted(f.contactId);
                      onToast('Marked follow-up completed!');
                    }}
                    className="fh-btn-tonal shrink-0 inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-extrabold text-emerald-300"
                  >
                    <Check className="h-3.5 w-3.5" />
                    Done
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Adult Key-3 Quick Call / SMS / Email */}
        <div className="fieldhouse-subcard p-3.5 space-y-2">
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-300">
            Adult Key-3 &amp; Unit Leaders ({prep.namedLeaders.length})
          </span>
          {prep.namedLeaders.length === 0 ? (
            <p className="text-xs opacity-75">
              No adult Key-3 names entered yet — tap 60s Setup to add leaders.
            </p>
          ) : (
            <div className="space-y-1.5">
              {prep.namedLeaders.map((ldr) => (
                <div
                  key={ldr.id}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-black/20 px-3 py-2 text-xs"
                >
                  <div>
                    <span className="font-extrabold">{ldr.name}</span>{' '}
                    <span className="opacity-75">({ldr.role})</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    {ldr.phone && (
                      <>
                        <a
                          href={`tel:${ldr.phone}`}
                          className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                        >
                          <Phone className="h-3 w-3 text-emerald-300" />
                          Call
                        </a>
                        <a
                          href={`sms:${ldr.phone}`}
                          className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                        >
                          <MessageSquare className="h-3 w-3 text-amber-300" />
                          Text
                        </a>
                      </>
                    )}
                    {ldr.email && (
                      <a
                        href={`mailto:${ldr.email}`}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                      >
                        <Mail className="h-3 w-3 text-sky-300" />
                        Email
                      </a>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Last Visit Summary & Private Coaching Reminder */}
        {prep.lastContact && (
          <div className="fieldhouse-subcard p-3.5 text-xs space-y-1">
            <span className="text-[10px] font-extrabold uppercase tracking-wider opacity-70">
              Last Logged Contact ({prep.lastContact.contactDate} • {prep.lastContact.contactFormat})
            </span>
            <p className="font-semibold">{prep.lastContact.collaborativeGoals}</p>
          </div>
        )}

        {prep.unit.confidentialCoachingNote.trim() && (
          <div className="fieldhouse-subcard p-3.5 text-xs space-y-1 border border-amber-500/30">
            <span className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
              Private Commissioner Memory (Never Exported)
            </span>
            <p className="opacity-90">
              {maskConfidentialText(prep.unit.confidentialCoachingNote, privacyBlurMode)}
            </p>
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={handleCopyPrep}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy Brief
            </button>
            {(prep.unit.meetingAddress || prep.unit.meetingLocation) && (
              <a
                href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
                  prep.unit.meetingAddress || prep.unit.meetingLocation
                )}`}
                target="_blank"
                rel="noreferrer"
                className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold"
              >
                <MapPin className="h-3.5 w-3.5 text-emerald-300" />
                Maps
              </a>
            )}
          </div>

          <button
            type="button"
            onClick={handleLaunchVisitLogger}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-5 py-2 text-xs font-extrabold"
          >
            <Plus className="h-4 w-4" />
            Start {prep.badgeLabel} Visit Log
          </button>
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 3. WAVE 2 ITEMS 4, 5 & 6: UNIFIED FOLLOW-UP INBOX, YPT/CHARTER RADAR & 6:15 BRIEF
// ============================================================================

type Wave2CommandTab = 'followups' | 'ypt-charter' | 'huddle-brief';

export const Wave2FollowUpAndYptRadarCard: React.FC<{
  state: FieldhouseState;
  onToggleFollowUpCompleted: (contactId: string) => void;
  onEditContact?: (contact: UnitContactEntry) => void;
  onSelectUnit: (unitId: string) => void;
  onUpdateUnit: (updated: FrontierUnit) => void;
  onOpenBatchMetricsModal: () => void;
  onOpenParkingLotPrep: (unitId: string) => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  onToggleFollowUpCompleted,
  onEditContact,
  onSelectUnit,
  onUpdateUnit,
  onOpenBatchMetricsModal,
  onOpenParkingLotPrep,
  onToast,
}) => {
  const [activeDeck, setActiveDeck] = useState<Wave2CommandTab>('followups');
  const [editingDatesUnitId, setEditingDatesUnitId] = useState<string | null>(null);

  const followUps = useMemo(
    () => getOpenFollowUpInboxItems(state.contacts),
    [state.contacts]
  );
  const overdueCount = useMemo(
    () => followUps.filter((f) => f.urgency === 'overdue').length,
    [followUps]
  );

  const radarAlerts = useMemo(
    () => scanAdultYptAndCharterRadar(state.units),
    [state.units]
  );
  const attentionAlerts = useMemo(
    () => radarAlerts.filter((a) => a.severity !== 'healthy'),
    [radarAlerts]
  );

  const huddleBriefText = useMemo(
    () => buildSixFifteenCommissionerHuddleBrief(state),
    [state]
  );

  const handleCopyHuddleBrief = () => {
    triggerHaptic(8);
    navigator.clipboard?.writeText(huddleBriefText).catch(() => {});
    onToast('Copied 6:15 PM Huddle Brief for Andy Rimby & Abby Wertman');
  };

  const handleOpenHuddlePdf = () => {
    triggerHaptic(8);
    const today = new Date().toISOString().slice(0, 10);
    const ok = openBrandedPdfHandout(
      '6:15 PM District Commissioner Huddle Brief',
      `Frontier District (05) · ${state.profileOverride?.name || 'Chad D. Geist'} · ${today}`,
      `Frontier 6-Unit Huddle (${today})`,
      huddleBriefText
    );
    if (!ok) onToast('Allow pop-ups to open 1-page Huddle Brief PDF');
  };

  return (
    <section
      aria-label="Wave 2 Commissioner Cadence, YPT Radar and 6:15 Huddle Suite"
      className="fieldhouse-card p-5 sm:p-6 space-y-4"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Wave 2 • Commissioner Cadence &amp; Jan 1 Zero-Grace Radar
          </span>
          <h3 className="font-display text-xl font-extrabold mt-0.5">
            Follow-Up Inbox, YPT/Charter Radar &amp; 6:15 PM Huddle Brief
          </h3>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={onOpenBatchMetricsModal}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-extrabold text-amber-300"
          >
            <Table className="h-3.5 w-3.5" />
            Batch Paste 6 Units
          </button>
          <button
            type="button"
            onClick={() => onOpenParkingLotPrep(state.units[0]?.id || 'pack-307')}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-extrabold text-emerald-300"
          >
            <Sparkles className="h-3.5 w-3.5" />
            Parking-Lot Prep
          </button>
        </div>
      </div>

      {/* Sub-deck pills */}
      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => setActiveDeck('followups')}
          className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
            activeDeck === 'followups' ? 'fh-btn-primary' : 'fh-btn-tonal'
          }`}
        >
          Open Follow-Ups ({followUps.length}
          {overdueCount > 0 ? ` · ${overdueCount} Overdue` : ''})
        </button>
        <button
          type="button"
          onClick={() => setActiveDeck('ypt-charter')}
          className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
            activeDeck === 'ypt-charter' ? 'fh-btn-primary' : 'fh-btn-tonal'
          }`}
        >
          YPT &amp; Charter Radar ({attentionAlerts.length} Due)
        </button>
        <button
          type="button"
          onClick={() => setActiveDeck('huddle-brief')}
          className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
            activeDeck === 'huddle-brief' ? 'fh-btn-primary' : 'fh-btn-tonal'
          }`}
        >
          6:15 PM Andy &amp; Abby Brief
        </button>
      </div>

      {/* TAB 1: UNIFIED CROSS-PORTFOLIO FOLLOW-UP INBOX */}
      {activeDeck === 'followups' && (
        <div className="space-y-2.5">
          {followUps.length === 0 ? (
            <div className="fieldhouse-subcard p-4 text-xs flex items-center gap-2.5 text-emerald-300">
              <CheckCircle2 className="h-4 w-4 shrink-0" />
              <span>
                All unit follow-up commitments are clear! Any follow-up action you enter when logging a visit appears here automatically.
              </span>
            </div>
          ) : (
            followUps.map((item) => {
              const badgeTone =
                item.urgency === 'overdue'
                  ? 'bg-rose-500/20 text-rose-300 border-rose-500/40'
                  : item.urgency === 'due-soon'
                    ? 'bg-amber-500/20 text-amber-300 border-amber-500/40'
                    : 'bg-white/10 text-slate-200 border-white/15';
              const dueLabel =
                item.daysUntilDue === null
                  ? 'No due date'
                  : item.daysUntilDue < 0
                    ? `Overdue ${Math.abs(item.daysUntilDue)}d (${item.followUpDueDate})`
                    : item.daysUntilDue === 0
                      ? `Due Today (${item.followUpDueDate})`
                      : `Due in ${item.daysUntilDue}d (${item.followUpDueDate})`;
              const rawEntry = state.contacts.find((c) => c.id === item.contactId);

              return (
                <div
                  key={item.contactId}
                  className="fieldhouse-subcard p-3.5 flex flex-wrap items-center justify-between gap-3 text-xs"
                >
                  <div className="space-y-1 min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => onSelectUnit(item.unitId)}
                        className="font-extrabold text-amber-300 hover:underline"
                      >
                        {item.badgeLabel}
                      </button>
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] font-extrabold ${badgeTone}`}>
                        <Clock className="inline h-3 w-3 mr-1 -mt-0.5" />
                        {dueLabel}
                      </span>
                    </div>
                    <p className="font-bold text-sm">{item.followUpAction}</p>
                    <p className="text-[11px] opacity-70">
                      From {item.contactDate} contact with {item.leadersSpokenWith}
                    </p>
                  </div>

                  <div className="flex items-center gap-1.5">
                    {onEditContact && rawEntry && (
                      <button
                        type="button"
                        onClick={() => onEditContact(rawEntry)}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-xs font-bold"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Edit
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => {
                        onToggleFollowUpCompleted(item.contactId);
                        onToast(`Completed ${item.badgeLabel} follow-up!`);
                      }}
                      className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs font-extrabold"
                    >
                      <Check className="h-3.5 w-3.5" />
                      Done
                    </button>
                  </div>
                </div>
              );
            })
          )}
        </div>
      )}

      {/* TAB 2: ADULT KEY-3 YPT / SAFEGUARDING & CHARTER EXPIRATION RADAR */}
      {activeDeck === 'ypt-charter' && (
        <div className="space-y-3">
          {radarAlerts.length === 0 ? (
            <div className="fieldhouse-subcard p-4 text-xs space-y-1.5">
              <p className="font-bold text-amber-300">
                No adult YPT/SAFEguarding or unit Charter expiration dates entered yet.
              </p>
              <p style={{ color: 'var(--fh-ink-muted)' }}>
                Tap any unit pill below to enter real adult YPT expiration dates &amp; Charter dates from my.scouting so Frontier Fieldhouse warns you at 90 / 60 / 30 days ahead of the Jan 1, 2027 zero-grace rule.
              </p>
            </div>
          ) : (
            <div className="space-y-2">
              {radarAlerts.map((alert) => {
                const pillStyle =
                  alert.severity === 'expired'
                    ? 'bg-rose-500/20 text-rose-300 border-rose-500/40'
                    : alert.severity === 'critical-30'
                      ? 'bg-amber-500/25 text-amber-200 border-amber-500/50'
                      : alert.severity === 'upcoming-60' || alert.severity === 'watch-90'
                        ? 'bg-sky-500/20 text-sky-200 border-sky-400/40'
                        : 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30';
                const statusText =
                  alert.daysRemaining !== null && alert.daysRemaining < 0
                    ? `EXPIRED ${Math.abs(alert.daysRemaining)}d ago`
                    : `${alert.daysRemaining}d left (${alert.expiresOn})`;
                const unitObj = state.units.find((u) => u.id === alert.unitId);

                return (
                  <div
                    key={alert.id}
                    className="fieldhouse-subcard p-3 flex flex-wrap items-center justify-between gap-2 text-xs"
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      {alert.severity === 'healthy' ? (
                        <ShieldCheck className="h-4 w-4 shrink-0 text-emerald-400" />
                      ) : (
                        <ShieldAlert className="h-4 w-4 shrink-0 text-amber-400" />
                      )}
                      <div className="min-w-0">
                        <p className="font-bold truncate">{alert.subjectLabel}</p>
                        <span className={`inline-block mt-0.5 rounded-full border px-2 py-0.5 text-[10px] font-mono font-extrabold ${pillStyle}`}>
                          {statusText}
                        </span>
                      </div>
                    </div>

                    {unitObj && alert.severity !== 'healthy' && (
                      <button
                        type="button"
                        onClick={() => {
                          const unitAlerts = radarAlerts.filter((a) => a.unitId === unitObj.id);
                          const msg = buildCourteousKey3RenewalNudge(
                            unitObj,
                            unitAlerts,
                            state.profileOverride?.name || 'Chad D. Geist'
                          );
                          navigator.clipboard?.writeText(msg).catch(() => {});
                          onToast(`Copied courteous Key-3 renewal nudge for ${alert.badgeLabel}`);
                        }}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1.5 text-[11px] font-extrabold text-amber-300"
                      >
                        <ClipboardCopy className="h-3.5 w-3.5" />
                        Copy Key-3 Nudge
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          )}

          {/* Quick Inline Date Editor per Unit */}
          <div className="space-y-2 pt-1">
            <span className="block text-[11px] font-extrabold uppercase tracking-wider opacity-75">
              Quick-Enter Charter &amp; Adult YPT Dates by Unit:
            </span>
            <div className="flex flex-wrap gap-1.5">
              {state.units.map((u) => {
                const badge = UNIT_MODEL_BADGE_MAP[u.id] || u.name;
                const active = editingDatesUnitId === u.id;
                return (
                  <button
                    key={u.id}
                    type="button"
                    onClick={() => setEditingDatesUnitId(active ? null : u.id)}
                    className={`rounded-full px-3 py-1 text-xs font-bold transition ${
                      active ? 'fh-btn-primary' : 'fh-btn-tonal'
                    }`}
                  >
                    {badge} {u.charterExpiresOn ? '✓' : '+ Dates'}
                  </button>
                );
              })}
            </div>

            {editingDatesUnitId && (() => {
              const targetUnit = state.units.find((u) => u.id === editingDatesUnitId);
              if (!targetUnit) return null;
              const badge = UNIT_MODEL_BADGE_MAP[targetUnit.id] || targetUnit.name;
              return (
                <div className="fieldhouse-subcard p-3.5 space-y-3 text-xs">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <strong className="font-extrabold text-amber-300">
                      {badge} — Charter &amp; Adult SAFEguarding/YPT Dates
                    </strong>
                    <button
                      type="button"
                      onClick={() => {
                        const unitAlerts = radarAlerts.filter((a) => a.unitId === targetUnit.id);
                        const msg = buildCourteousKey3RenewalNudge(
                          targetUnit,
                          unitAlerts,
                          state.profileOverride?.name || 'Chad D. Geist'
                        );
                        navigator.clipboard?.writeText(msg).catch(() => {});
                        onToast(`Copied Key-3 renewal check-in for ${badge}`);
                      }}
                      className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                    >
                      <ClipboardCopy className="h-3 w-3" />
                      Copy Nudge
                    </button>
                  </div>

                  <label className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-bold">Unit Charter Expiration Date:</span>
                    <input
                      type="date"
                      value={targetUnit.charterExpiresOn || ''}
                      onChange={(e) =>
                        onUpdateUnit({
                          ...targetUnit,
                          charterExpiresOn: e.target.value,
                          updatedAt: new Date().toISOString(),
                        })
                      }
                      className="fh-input py-1 px-2.5 font-mono text-xs"
                    />
                  </label>

                  {targetUnit.leaders.length === 0 ? (
                    <p className="opacity-70">
                      No adult leaders added on {badge} yet — use 60s Unit Setup to add adult Key-3 leaders first.
                    </p>
                  ) : (
                    <div className="space-y-2">
                      {targetUnit.leaders.map((ldr) => (
                        <div
                          key={ldr.id}
                          className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-black/20 px-3 py-2"
                        >
                          <span className="font-bold">
                            {ldr.name || '(Unnamed)'} <span className="opacity-70">({ldr.role})</span>
                          </span>
                          <label className="inline-flex items-center gap-1.5">
                            <span className="text-[11px] opacity-75">YPT Exp:</span>
                            <input
                              type="date"
                              value={ldr.yptExpiresOn || ''}
                              onChange={(e) => {
                                const val = e.target.value;
                                onUpdateUnit({
                                  ...targetUnit,
                                  leaders: targetUnit.leaders.map((item) =>
                                    item.id === ldr.id
                                      ? { ...item, yptExpiresOn: val, yptCurrent: Boolean(val) }
                                      : item
                                  ),
                                  updatedAt: new Date().toISOString(),
                                });
                              }}
                              className="fh-input py-1 px-2 font-mono text-xs"
                            />
                          </label>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              );
            })()}
          </div>
        </div>
      )}

      {/* TAB 3: 6:15 PM DISTRICT COMMISSIONER HUDDLE BRIEF */}
      {activeDeck === 'huddle-brief' && (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Confidential-safe summary for Andy Rimby &amp; Abby Wertman (zero youth PII, private notes excluded)
            </span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleCopyHuddleBrief}
                className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-extrabold"
              >
                <ClipboardCopy className="h-3.5 w-3.5" />
                Copy for Andy &amp; Abby
              </button>
              <button
                type="button"
                onClick={handleOpenHuddlePdf}
                className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-bold"
              >
                <FileText className="h-3.5 w-3.5" />
                1-Page PDF
              </button>
            </div>
          </div>

          <pre className="fieldhouse-subcard max-h-72 overflow-y-auto whitespace-pre-wrap p-3.5 font-mono text-[11px] leading-relaxed">
            {huddleBriefText}
          </pre>
        </div>
      )}
    </section>
  );
};
