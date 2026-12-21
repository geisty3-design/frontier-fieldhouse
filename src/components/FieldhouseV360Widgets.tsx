import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Award,
  Bell,
  Check,
  ClipboardCopy,
  Clock,
  Compass,
  DollarSign,
  Edit3,
  FileSpreadsheet,
  FileText,
  Mail,
  MessageSquare,
  Phone,
  Play,
  Plus,
  Radio,
  RotateCcw,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  Trash2,
  Upload,
  Users,
  Utensils,
} from 'lucide-react';
import {
  CeremonyProgramState,
  CeremonyTypeId,
  CommissaryAisle,
  FieldCommandV360State,
  FrontierUnit,
  FundraiserCashBoxState,
  HmsrBellSlot,
  PatrolCommissaryState,
  UnitContactEntry,
  UnitLeader,
} from '../types';
import { triggerHaptic } from './HeaderMilestones';
import { PhotoBannerStrip } from './ProUiPrimitives';
import { openBrandedPdfHandout } from '../utils/v340Features';
import {
  ASM_RANK_CONFERENCE_DECK,
  buildAdultLeaderOutreachDraft,
  buildRoundtableRollCallContacts,
  CEREMONY_GEAR_CHECKLIST,
  COMMISSARY_AISLES,
  computeCompassBearingAndDistance,
  computeExpirationRadarAlerts,
  computeFundraiserCashBoxSummary,
  defaultCeremonySlotsFor,
  ensureFieldCommandV360,
  evaluateActiveHmsrBell,
  formatCeremonyProgramText,
  formatCommissaryShoppingText,
  formatDeActionQueueText,
  formatRadioAndPreFlightBrief,
  formatTreasurerReconciliationText,
  getOpenFollowUpContacts,
  HMSR_CAMPUS_LANDMARKS,
  parseMyScoutingCsvToUnits,
  PATROL_DIETARY_FLAGS,
  ScoutsBsaRankId,
  SHORT_TERM_CAMP_PREFLIGHT_ITEMS,
} from '../utils/v360FieldSuite';

// ============================================================================
// 1. ADULT LEADER CALL / SMS / EMAIL ACTION DOCK (USED IN UNIT DOSSIER ROSTER)
// ============================================================================

export const AdultLeaderContactDock: React.FC<{
  unit: FrontierUnit;
  leader: UnitLeader;
  commissionerName: string;
  onToast: (msg: string) => void;
}> = ({ unit, leader, commissionerName, onToast }) => {
  const draft = useMemo(
    () => buildAdultLeaderOutreachDraft(unit, leader, commissionerName),
    [unit, leader, commissionerName]
  );

  return (
    <div className="flex flex-wrap items-center gap-1.5 pt-1.5">
      {draft.telHref && (
        <a
          href={draft.telHref}
          onClick={() => triggerHaptic(6)}
          className="fh-btn-tonal inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[10px] font-bold"
          title={`Call ${leader.name}`}
        >
          <Phone className="h-3 w-3 text-emerald-400" />
          Call
        </a>
      )}
      {draft.smsHref && (
        <a
          href={draft.smsHref}
          onClick={() => triggerHaptic(6)}
          className="fh-btn-tonal inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[10px] font-bold"
          title={`Text ${leader.name}`}
        >
          <MessageSquare className="h-3 w-3 text-amber-400" />
          Text
        </a>
      )}
      {draft.mailtoHref && (
        <a
          href={draft.mailtoHref}
          onClick={() => triggerHaptic(6)}
          className="fh-btn-tonal inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[10px] font-bold"
          title={`Email ${leader.name}`}
        >
          <Mail className="h-3 w-3 text-sky-400" />
          Email
        </a>
      )}
      <button
        type="button"
        onClick={async () => {
          triggerHaptic(6);
          await navigator.clipboard?.writeText(draft.messageBody);
          onToast(`Copied check-in note for ${leader.name}`);
        }}
        className="fh-btn-tonal inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[10px] font-bold"
      >
        <ClipboardCopy className="h-3 w-3" />
        Copy Note
      </button>
      {leader.yptExpiresOn?.trim() && (
        <span
          className="rounded-full px-2 py-0.5 text-[10px] font-mono font-semibold"
          style={{
            backgroundColor: 'var(--fh-surface-highest)',
            color: 'var(--fh-ink-muted)',
          }}
        >
          YPT exp {leader.yptExpiresOn}
        </span>
      )}
    </div>
  );
};

// ============================================================================
// 2. COMMISSIONER OPS DECK: MY.SCOUTING CSV IMPORTER, FOLLOW-UPS & 60D RADAR
// ============================================================================

export const CommissionerOpsDeckV360: React.FC<{
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  commissionerName: string;
  onReplaceUnits: (updatedUnits: FrontierUnit[]) => void;
  onToggleFollowUpCompleted: (contactId: string) => void;
  onSelectUnit: (unitId: string) => void;
  onToast: (msg: string) => void;
}> = ({
  units,
  contacts,
  commissionerName,
  onReplaceUnits,
  onToggleFollowUpCompleted,
  onSelectUnit,
  onToast,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [showCsvPaste, setShowCsvPaste] = useState(false);
  const [csvDraft, setCsvDraft] = useState('');

  const openFollowUps = useMemo(() => getOpenFollowUpContacts(contacts), [contacts]);
  const radarAlerts = useMemo(
    () => computeExpirationRadarAlerts(units, commissionerName),
    [units, commissionerName]
  );

  const runCsvImport = (rawText: string) => {
    const res = parseMyScoutingCsvToUnits(rawText, units);
    if (res.adultsImportedOrUpdated === 0 && res.youthRowsCountedAndStripped === 0) {
      onToast('No matching Frontier units (307, 333, 358, 585) found in CSV');
      return;
    }
    triggerHaptic(12);
    onReplaceUnits(res.updatedUnits);
    setCsvDraft('');
    setShowCsvPaste(false);
    const youthMsg =
      res.youthRowsCountedAndStripped > 0
        ? ` • ${res.youthRowsCountedAndStripped} youth rows counted & stripped (zero PII stored)`
        : '';
    onToast(
      `Imported ${res.adultsImportedOrUpdated} adult leaders across ${res.unitsTouched.length} unit(s)${youthMsg}`
    );
  };

  return (
    <div className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <span
            className="text-[10px] font-extrabold uppercase tracking-widest block"
            style={{ color: 'var(--fh-primary)' }}
          >
            Zero-Typing Commissioner Tools · Zero Youth PII
          </span>
          <h3 className="text-base font-extrabold">
            my.scouting CSV Sync, Follow-Ups &amp; 60-Day Radar
          </h3>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <input
            ref={fileInputRef}
            type="file"
            accept=".csv,text/csv,text/plain"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (!file) return;
              const reader = new FileReader();
              reader.onload = () => runCsvImport(String(reader.result || ''));
              reader.readAsText(file);
              e.target.value = '';
            }}
          />
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs"
          >
            <Upload className="h-3.5 w-3.5" />
            Import my.scouting CSV
          </button>
          <button
            type="button"
            onClick={() => setShowCsvPaste((s) => !s)}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-2 text-xs"
          >
            <FileSpreadsheet className="h-3.5 w-3.5" />
            {showCsvPaste ? 'Close Paste' : 'Paste CSV'}
          </button>
        </div>
      </div>

      {showCsvPaste && (
        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Paste rows from a <strong>my.scouting Trained Leader</strong>, <strong>YPT Aging</strong>, or{' '}
            <strong>Unit Roster</strong> CSV. Adult Key-3 names, YPT dates, phone/email &amp; trained flags sync automatically; youth rows are counted in aggregate and stripped in memory.
          </p>
          <textarea
            rows={4}
            value={csvDraft}
            onChange={(e) => setCsvDraft(e.target.value)}
            placeholder="Unit,Member Type,Position,Full Name,YPT Expiration,Position Trained,Email,Phone"
            className="fh-input w-full font-mono text-xs"
          />
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => runCsvImport(csvDraft)}
              disabled={!csvDraft.trim()}
              className="fh-btn-primary px-4 py-2 text-xs disabled:opacity-40"
            >
              Sync Adult Leaders
            </button>
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Follow-Ups Due Inbox */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-extrabold flex items-center gap-1.5">
              <Clock className="h-3.5 w-3.5 text-amber-400" />
              Follow-Ups Due ({openFollowUps.length})
            </span>
            {openFollowUps.length === 0 && (
              <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[10px] font-bold text-emerald-300">
                Inbox Clear
              </span>
            )}
          </div>

          {openFollowUps.length === 0 ? (
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Any follow-up action you enter when logging a unit visit will surface here until checked off.
            </p>
          ) : (
            <div className="space-y-2 max-h-48 overflow-y-auto pr-1">
              {openFollowUps.map((item) => (
                <div
                  key={item.id}
                  className="rounded-2xl p-3 text-xs flex items-start justify-between gap-2"
                  style={{ backgroundColor: 'var(--fh-surface-low)' }}
                >
                  <div className="min-w-0">
                    <button
                      type="button"
                      onClick={() => onSelectUnit(item.unitId)}
                      className="font-extrabold hover:underline text-left"
                    >
                      {item.unitName}
                    </button>
                    {item.followUpDueDate && (
                      <span
                        className="ml-2 font-mono text-[10px]"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        Due {item.followUpDueDate}
                      </span>
                    )}
                    <p className="mt-0.5 leading-snug" style={{ color: 'var(--fh-ink-muted)' }}>
                      {item.followUpAction}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(8);
                      onToggleFollowUpCompleted(item.id);
                      onToast(`Completed follow-up for ${item.unitName}`);
                    }}
                    className="fh-btn-tonal shrink-0 rounded-full p-1.5"
                    title="Mark follow-up complete"
                  >
                    <Check className="h-3.5 w-3.5 text-emerald-400" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* 60-Day Unit Renewal & Key-3 YPT Expiration Radar */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-extrabold flex items-center gap-1.5">
              <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
              60-Day Renewal &amp; YPT Radar ({radarAlerts.length})
            </span>
            {radarAlerts.length === 0 && (
              <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[10px] font-bold text-emerald-300">
                No 60d Alerts
              </span>
            )}
          </div>

          {radarAlerts.length === 0 ? (
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Quiet until a real unit renewal or adult YPT expiration date (from Unit Roster or CSV import) enters the 60-day window.
            </p>
          ) : (
            <div className="space-y-2 max-h-48 overflow-y-auto pr-1">
              {radarAlerts.map((al) => {
                const badgeCls =
                  al.severity === 'expired'
                    ? 'bg-rose-500/20 text-rose-300'
                    : al.severity === 'critical-30d'
                      ? 'bg-amber-500/20 text-amber-300'
                      : 'bg-sky-500/20 text-sky-300';
                const cleanPhone = (al.smsPhone || '').replace(/[^\d+]/g, '');
                return (
                  <div
                    key={al.id}
                    className="rounded-2xl p-3 text-xs space-y-1.5"
                    style={{ backgroundColor: 'var(--fh-surface-low)' }}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <button
                        type="button"
                        onClick={() => onSelectUnit(al.unitId)}
                        className="font-extrabold truncate hover:underline text-left"
                      >
                        {al.subjectLabel}
                      </button>
                      <span className={`rounded-full px-2 py-0.5 text-[10px] font-bold shrink-0 ${badgeCls}`}>
                        {al.daysRemaining < 0
                          ? `Expired ${Math.abs(al.daysRemaining)}d`
                          : `${al.daysRemaining}d left`}
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-mono text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                        {al.unitName} · {al.expiresOn}
                      </span>
                      <div className="flex items-center gap-1">
                        {cleanPhone && (
                          <a
                            href={`sms:${cleanPhone}?body=${encodeURIComponent(al.reminderText)}`}
                            className="fh-btn-tonal rounded-full px-2.5 py-1 text-[10px] font-bold"
                          >
                            Text
                          </a>
                        )}
                        <button
                          type="button"
                          onClick={async () => {
                            await navigator.clipboard?.writeText(al.reminderText);
                            onToast(`Copied reminder for ${al.subjectLabel}`);
                          }}
                          className="fh-btn-tonal rounded-full px-2.5 py-1 text-[10px] font-bold"
                        >
                          Copy Reminder
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 3. ROUNDTABLE UNIT ROLL-CALL & "ASK ANDY / ABBY" DE ACTION QUEUE
// ============================================================================

export const RoundtableRollCallAndDeQueueCard: React.FC<{
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  meetingDate: string;
  workshopTopic: string;
  v360?: FieldCommandV360State;
  onUpdateV360: (updated: FieldCommandV360State) => void;
  onBatchSaveContacts: (entries: UnitContactEntry[]) => void;
  onToast: (msg: string) => void;
}> = ({
  units,
  contacts,
  meetingDate,
  workshopTopic,
  v360,
  onUpdateV360,
  onBatchSaveContacts,
  onToast,
}) => {
  const state = ensureFieldCommandV360(v360);
  const [unitTag, setUnitTag] = useState('Pack/Troop 358');
  const [questionDraft, setQuestionDraft] = useState('');

  const toggleAttending = (unitId: string) => {
    triggerHaptic(6);
    const exists = state.rtAttendingUnitIds.includes(unitId);
    const next = exists
      ? state.rtAttendingUnitIds.filter((id) => id !== unitId)
      : [...state.rtAttendingUnitIds, unitId];
    onUpdateV360({ ...state, rtAttendingUnitIds: next });
  };

  const attendingUnits = units.filter((u) => state.rtAttendingUnitIds.includes(u.id));

  const handleLogAttendingContacts = () => {
    const entries = buildRoundtableRollCallContacts(
      units,
      state.rtAttendingUnitIds,
      contacts,
      meetingDate,
      workshopTopic
    );
    if (entries.length === 0) {
      onToast('Selected units already have a District Event contact logged for this date');
      return;
    }
    triggerHaptic(12);
    onBatchSaveContacts(entries);
    onToast(`Logged ${entries.length} Roundtable touchpoint(s) to My 6 Units`);
  };

  const handleAddQuestion = () => {
    if (!questionDraft.trim()) return;
    triggerHaptic(8);
    onUpdateV360({
      ...state,
      deActionQueue: [
        ...state.deActionQueue,
        {
          id: `deq-${Date.now()}`,
          unitLabel: unitTag,
          question: questionDraft.trim(),
          resolved: false,
          createdAt: new Date().toISOString(),
        },
      ],
    });
    setQuestionDraft('');
  };

  const summaryText = formatDeActionQueueText(
    state.deActionQueue,
    attendingUnits.map((u) => u.name),
    meetingDate
  );

  return (
    <div className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <span
            className="text-[10px] font-extrabold uppercase tracking-widest block"
            style={{ color: 'var(--fh-primary)' }}
          >
            7:00 PM Live Floor Tracker
          </span>
          <h3 className="text-base font-extrabold">
            6-Unit Roll-Call &amp; Andy / Abby DE Action Queue
          </h3>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            disabled={state.rtAttendingUnitIds.length === 0}
            onClick={handleLogAttendingContacts}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs disabled:opacity-40"
          >
            <Users className="h-3.5 w-3.5" />
            Log RT Contact ({state.rtAttendingUnitIds.length})
          </button>
          <button
            type="button"
            onClick={async () => {
              await navigator.clipboard?.writeText(summaryText);
              onToast('Copied Roll-Call & DE Action List for Andy & Abby');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-2 text-xs"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy for Andy &amp; Abby
          </button>
        </div>
      </div>

      {/* 6-Unit Roll-Call Pills */}
      <div className="space-y-2">
        <span className="text-xs font-bold block" style={{ color: 'var(--fh-ink-muted)' }}>
          Tap units represented tonight ({state.rtAttendingUnitIds.length}/6 present):
        </span>
        <div className="flex flex-wrap gap-2">
          {units.map((u) => {
            const active = state.rtAttendingUnitIds.includes(u.id);
            return (
              <button
                key={u.id}
                type="button"
                onClick={() => toggleAttending(u.id)}
                className={`rounded-full px-3.5 py-2 text-xs font-extrabold transition ${
                  active
                    ? 'bg-emerald-500/20 text-emerald-300 ring-1 ring-emerald-400/50'
                    : 'fh-btn-tonal opacity-80'
                }`}
              >
                {active ? '✓ ' : ''}
                {u.name}
              </button>
            );
          })}
        </div>
      </div>

      {/* Ask Andy / Abby DE Action Queue */}
      <div className="fieldhouse-subcard p-4 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs font-extrabold">
            District / Council Follow-Up Queue ({state.deActionQueue.filter((i) => !i.resolved).length} open)
          </span>
          <button
            type="button"
            onClick={() => {
              const ok = openBrandedPdfHandout(
                'Frontier Roundtable Action Queue',
                `Prepared for Andy Rimby & Abby Wertman • ${meetingDate || '2nd Wednesday'}`,
                `FFH1|RT|${meetingDate}`,
                summaryText
              );
              if (!ok) onToast('Allow pop-ups to print 1-page PDF');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px]"
          >
            <FileText className="h-3 w-3" />
            1-Page PDF
          </button>
        </div>

        <div className="flex flex-col sm:flex-row gap-2">
          <select
            value={unitTag}
            onChange={(e) => setUnitTag(e.target.value)}
            className="fh-input text-xs sm:w-44"
          >
            <option value="Frontier General">Frontier General</option>
            {units.map((u) => (
              <option key={u.id} value={u.name}>
                {u.name}
              </option>
            ))}
            <option value="Troop 377">Troop 377</option>
          </select>
          <input
            type="text"
            value={questionDraft}
            onChange={(e) => setQuestionDraft(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') handleAddQuestion();
            }}
            placeholder="Add unit question (roster sync, facility COI, camp date...)"
            className="fh-input flex-1 text-xs"
          />
          <button
            type="button"
            onClick={handleAddQuestion}
            className="fh-btn-primary inline-flex items-center justify-center gap-1 px-3.5 py-2 text-xs shrink-0"
          >
            <Plus className="h-3.5 w-3.5" />
            Queue
          </button>
        </div>

        {state.deActionQueue.length > 0 && (
          <div className="space-y-2 pt-1">
            {state.deActionQueue.map((item) => (
              <div
                key={item.id}
                className="rounded-2xl px-3.5 py-2.5 text-xs flex items-center justify-between gap-2"
                style={{ backgroundColor: 'var(--fh-surface-low)' }}
              >
                <button
                  type="button"
                  onClick={() =>
                    onUpdateV360({
                      ...state,
                      deActionQueue: state.deActionQueue.map((x) =>
                        x.id === item.id ? { ...x, resolved: !x.resolved } : x
                      ),
                    })
                  }
                  className="flex items-start gap-2.5 text-left min-w-0 flex-1"
                >
                  <span
                    className={`mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded-md border ${
                      item.resolved
                        ? 'border-emerald-400 bg-emerald-500/20 text-emerald-300'
                        : 'border-white/25'
                    }`}
                  >
                    {item.resolved && <Check className="h-3 w-3" />}
                  </span>
                  <span className={item.resolved ? 'line-through opacity-60' : ''}>
                    <strong style={{ color: 'var(--fh-primary)' }}>[{item.unitLabel}]</strong>{' '}
                    {item.question}
                  </span>
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateV360({
                      ...state,
                      deActionQueue: state.deActionQueue.filter((x) => x.id !== item.id),
                    })
                  }
                  className="fh-btn-tonal rounded-full p-1.5 shrink-0 opacity-75 hover:opacity-100"
                  aria-label="Remove queue item"
                >
                  <Trash2 className="h-3 w-3" />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

// ============================================================================
// 4. EVENT FRS/GMRS RADIO NET & EARLY 2027 SHORT-TERM CAMP PRE-FLIGHT
// ============================================================================

export const EventRadioAndShortTermPreFlightCard: React.FC<{
  eventTitle: string;
  v360?: FieldCommandV360State;
  onUpdateV360: (updated: FieldCommandV360State) => void;
  onToast: (msg: string) => void;
}> = ({ eventTitle, v360, onUpdateV360, onToast }) => {
  const state = ensureFieldCommandV360(v360);
  const [editingRadios, setEditingRadios] = useState(false);

  const checkedStcCount = SHORT_TERM_CAMP_PREFLIGHT_ITEMS.filter(
    (i) => state.shortTermCampChecks[i.id]
  ).length;
  const briefText = formatRadioAndPreFlightBrief(
    state.radioChannels,
    state.shortTermCampChecks,
    eventTitle
  );

  return (
    <div className="fieldhouse-card overflow-hidden">
      <PhotoBannerStrip
        imageSrc="./images/klondike-sled.jpg"
        imageAlt="Frontier winter trail staging and radio command net"
        badge="District Activities Command"
        title="FRS/GMRS Radio Net & 2027 Short-Term Camp Pre-Flight"
        subtitle={`${checkedStcCount}/${SHORT_TERM_CAMP_PREFLIGHT_ITEMS.length} GTSS & 5-Yr STCA Items Verified`}
        rightSlot={
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => {
                const ok = openBrandedPdfHandout(
                  'District Event Radio & GTSS Pre-Flight',
                  eventTitle || 'Frontier District Activities Command',
                  `FFH1|RADIO|${checkedStcCount}`,
                  briefText
                );
                if (!ok) onToast('Allow pop-ups to print 1-page PDF');
              }}
              className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs"
            >
              <FileText className="h-3.5 w-3.5" />
              1-Page PDF
            </button>
            <button
              type="button"
              onClick={async () => {
                await navigator.clipboard?.writeText(briefText);
                onToast('Copied Event Radio & GTSS Pre-Flight Brief');
              }}
              className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1.5 text-xs"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy
            </button>
          </div>
        }
      />

      <div className="p-5 sm:p-6 grid grid-cols-1 lg:grid-cols-2 gap-5">
        {/* FRS/GMRS Radio Net */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-extrabold flex items-center gap-1.5">
              <Radio className="h-3.5 w-3.5 text-amber-400" />
              FRS / GMRS Walkie-Talkie Net
            </span>
            <button
              type="button"
              onClick={() => setEditingRadios((e) => !e)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px]"
            >
              {editingRadios ? <Check className="h-3 w-3" /> : <Edit3 className="h-3 w-3" />}
              {editingRadios ? 'Done' : 'Assign Leads'}
            </button>
          </div>

          <div className="space-y-2">
            {state.radioChannels.map((ch) => (
              <div
                key={ch.id}
                className="rounded-2xl p-3 text-xs space-y-2"
                style={{ backgroundColor: 'var(--fh-surface-low)' }}
              >
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <span className="font-mono font-extrabold" style={{ color: 'var(--fh-primary)' }}>
                      {ch.channelLabel}
                    </span>
                    <span className="ml-2 font-bold">{ch.assignment}</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(5);
                      onUpdateV360({
                        ...state,
                        radioChannels: state.radioChannels.map((x) =>
                          x.id === ch.id ? { ...x, checkedIn: !x.checkedIn } : x
                        ),
                      });
                    }}
                    className={`rounded-full px-2.5 py-1 text-[10px] font-extrabold shrink-0 ${
                      ch.checkedIn
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'fh-btn-tonal opacity-75'
                    }`}
                  >
                    {ch.checkedIn ? '✓ ON NET' : 'Check In'}
                  </button>
                </div>
                {editingRadios ? (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <input
                      type="text"
                      value={ch.channelLabel}
                      onChange={(e) =>
                        onUpdateV360({
                          ...state,
                          radioChannels: state.radioChannels.map((x) =>
                            x.id === ch.id ? { ...x, channelLabel: e.target.value } : x
                          ),
                        })
                      }
                      placeholder="Channel / Tone"
                      className="fh-input text-xs"
                    />
                    <input
                      type="text"
                      value={ch.leadAdult}
                      onChange={(e) =>
                        onUpdateV360({
                          ...state,
                          radioChannels: state.radioChannels.map((x) =>
                            x.id === ch.id ? { ...x, leadAdult: e.target.value } : x
                          ),
                        })
                      }
                      placeholder="Adult lead name"
                      className="fh-input text-xs"
                    />
                  </div>
                ) : (
                  <span className="block text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    Station Lead: <strong>{ch.leadAdult.trim() || 'Tap Assign Leads'}</strong>
                  </span>
                )}
              </div>
            ))}
          </div>
        </div>

        {/* Early 2027 GTSS Short-Term Camp Pre-Flight */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-extrabold flex items-center gap-1.5">
              <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
              Early 2027 District / Short-Term Camp Pre-Flight
            </span>
            <span
              className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                checkedStcCount === SHORT_TERM_CAMP_PREFLIGHT_ITEMS.length
                  ? 'bg-emerald-500/20 text-emerald-300'
                  : 'bg-amber-500/20 text-amber-300'
              }`}
            >
              {checkedStcCount}/{SHORT_TERM_CAMP_PREFLIGHT_ITEMS.length}
            </span>
          </div>

          <div className="space-y-2">
            {SHORT_TERM_CAMP_PREFLIGHT_ITEMS.map((item) => {
              const checked = Boolean(state.shortTermCampChecks[item.id]);
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    triggerHaptic(5);
                    onUpdateV360({
                      ...state,
                      shortTermCampChecks: {
                        ...state.shortTermCampChecks,
                        [item.id]: !checked,
                      },
                    });
                  }}
                  className="w-full rounded-2xl p-2.5 text-left text-xs flex items-start gap-2.5 transition"
                  style={{ backgroundColor: 'var(--fh-surface-low)' }}
                >
                  <span
                    className={`mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded-md border ${
                      checked
                        ? 'border-emerald-400 bg-emerald-500/20 text-emerald-300'
                        : 'border-white/25'
                    }`}
                  >
                    {checked && <Check className="h-3 w-3" />}
                  </span>
                  <div>
                    <span className="font-semibold block leading-snug">{item.label}</span>
                    <span className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
                      {item.citation}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 5. FUNDRAISER CASH BOX / WALK-UP POS & COURT OF HONOR CEREMONY SUITE
// ============================================================================

export const FundraiserCashBoxAndCeremonySuite: React.FC<{
  campaignTitle: string;
  v360?: FieldCommandV360State;
  onUpdateV360: (updated: FieldCommandV360State) => void;
  onToast: (msg: string) => void;
}> = ({ campaignTitle, v360, onUpdateV360, onToast }) => {
  const state = ensureFieldCommandV360(v360);
  const box = state.cashBox;
  const ceremony = state.ceremony;
  const [editingLedger, setEditingLedger] = useState(false);
  const [editingCeremony, setEditingCeremony] = useState(false);

  const summary = computeFundraiserCashBoxSummary(box);
  const updateBox = (patch: Partial<FundraiserCashBoxState>) =>
    onUpdateV360({ ...state, cashBox: { ...box, ...patch } });

  const updateCeremony = (patch: Partial<CeremonyProgramState>) =>
    onUpdateV360({ ...state, ceremony: { ...ceremony, ...patch } });

  const reconText = formatTreasurerReconciliationText(box, campaignTitle);
  const ceremonyText = formatCeremonyProgramText(ceremony);
  const ceremonyTotalMin = ceremony.slots.reduce((s, x) => s + (x.minutes || 0), 0);

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
      {/* LEFT: Fundraiser Delivery-Day Cash Box & Walk-Up POS */}
      <div className="fieldhouse-card p-5 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <span
              className="text-[10px] font-extrabold uppercase tracking-widest block"
              style={{ color: 'var(--fh-primary)' }}
            >
              Feb 8 Delivery &amp; Booth Tally
            </span>
            <h3 className="text-base font-extrabold">
              Cash Box, Walk-Up POS &amp; Treasurer Deposit
            </h3>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setEditingLedger((e) => !e)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-xs"
            >
              {editingLedger ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
              {editingLedger ? 'Done' : 'Edit Float / Totals'}
            </button>
            <button
              type="button"
              onClick={() => {
                const ok = openBrandedPdfHandout(
                  'Troop 377 Treasurer Deposit Sheet',
                  campaignTitle,
                  `FFH1|TREASURER|${summary.netTreasurerDeposit.toFixed(2)}`,
                  reconText
                );
                if (!ok) onToast('Allow pop-ups to print 1-page PDF');
              }}
              className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs"
            >
              <DollarSign className="h-3.5 w-3.5" />
              Treasurer PDF
            </button>
          </div>
        </div>

        {/* Live Telemetry Strip */}
        <div className="grid grid-cols-3 gap-2.5">
          <div className="fieldhouse-subcard p-3 text-center">
            <span className="text-[10px] uppercase font-bold block" style={{ color: 'var(--fh-ink-muted)' }}>
              Extra Left
            </span>
            <strong className="font-mono text-sm font-extrabold">
              {summary.extraDozensRemaining}d · {summary.extraBagsRemaining}b
            </strong>
          </div>
          <div className="fieldhouse-subcard p-3 text-center">
            <span className="text-[10px] uppercase font-bold block" style={{ color: 'var(--fh-ink-muted)' }}>
              Expected Box Cash
            </span>
            <strong className="font-mono text-sm font-extrabold text-amber-300">
              ${summary.expectedCashInBox.toFixed(0)}
            </strong>
          </div>
          <div className="fieldhouse-subcard p-3 text-center">
            <span className="text-[10px] uppercase font-bold block" style={{ color: 'var(--fh-ink-muted)' }}>
              Net Deposit
            </span>
            <strong className="font-mono text-sm font-extrabold text-emerald-300">
              ${summary.netTreasurerDeposit.toFixed(0)}
            </strong>
          </div>
        </div>

        {/* 1-Tap Walk-Up Extra Sales POS */}
        <div className="fieldhouse-subcard p-3.5 space-y-2.5">
          <span className="text-xs font-extrabold block">
            1-Tap Walk-Up Extra Inventory POS
          </span>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                updateBox({
                  extraDozensSold: box.extraDozensSold + 1,
                  cashCollectedDollars: box.cashCollectedDollars + box.donutPricePerDozen,
                });
              }}
              className="fh-btn-tonal flex items-center justify-between px-3 py-2 text-xs font-bold"
            >
              <span>+1 Dozen Sold (${box.donutPricePerDozen})</span>
              <span className="font-mono">{box.extraDozensSold}/{box.extraDozensLoaded}</span>
            </button>
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                updateBox({
                  extraBagsSold: box.extraBagsSold + 1,
                  cashCollectedDollars: box.cashCollectedDollars + box.coffeePricePerBag,
                });
              }}
              className="fh-btn-tonal flex items-center justify-between px-3 py-2 text-xs font-bold"
            >
              <span>+1 Bag Sold (${box.coffeePricePerBag})</span>
              <span className="font-mono">{box.extraBagsSold}/{box.extraBagsLoaded}</span>
            </button>
          </div>
        </div>

        {editingLedger && (
          <div className="fieldhouse-subcard p-4 grid grid-cols-2 gap-2.5 text-xs">
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Starting Cash Float ($)</span>
              <input
                type="number"
                min={0}
                value={box.startingFloatDollars}
                onChange={(e) => updateBox({ startingFloatDollars: Math.max(0, Number(e.target.value) || 0) })}
                className="fh-input w-full text-xs"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Cash Collected ($)</span>
              <input
                type="number"
                min={0}
                value={box.cashCollectedDollars}
                onChange={(e) => updateBox({ cashCollectedDollars: Math.max(0, Number(e.target.value) || 0) })}
                className="fh-input w-full text-xs"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Venmo / Checks ($)</span>
              <input
                type="number"
                min={0}
                value={box.digitalVenmoChecksDollars}
                onChange={(e) =>
                  updateBox({ digitalVenmoChecksDollars: Math.max(0, Number(e.target.value) || 0) })
                }
                className="fh-input w-full text-xs"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Supply Receipts Paid ($)</span>
              <input
                type="number"
                min={0}
                value={box.supplyReceiptsDollars}
                onChange={(e) => updateBox({ supplyReceiptsDollars: Math.max(0, Number(e.target.value) || 0) })}
                className="fh-input w-full text-xs"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Extra Dozens Loaded</span>
              <input
                type="number"
                min={0}
                value={box.extraDozensLoaded}
                onChange={(e) => updateBox({ extraDozensLoaded: Math.max(0, Number(e.target.value) || 0) })}
                className="fh-input w-full text-xs"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Extra Coffee Bags Loaded</span>
              <input
                type="number"
                min={0}
                value={box.extraBagsLoaded}
                onChange={(e) => updateBox({ extraBagsLoaded: Math.max(0, Number(e.target.value) || 0) })}
                className="fh-input w-full text-xs"
              />
            </label>
          </div>
        )}

        <div className="flex items-center justify-between gap-2 pt-1">
          <button
            type="button"
            onClick={async () => {
              await navigator.clipboard?.writeText(reconText);
              onToast('Copied Treasurer Reconciliation Summary');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Reconciliation
          </button>
          <button
            type="button"
            onClick={() => {
              updateBox({
                startingFloatDollars: 0,
                extraDozensLoaded: 0,
                extraDozensSold: 0,
                extraBagsLoaded: 0,
                extraBagsSold: 0,
                cashCollectedDollars: 0,
                digitalVenmoChecksDollars: 0,
                supplyReceiptsDollars: 0,
              });
              onToast('Zeroed Cash Box & Walk-Up Tally');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-xs opacity-75 hover:opacity-100"
          >
            <RotateCcw className="h-3 w-3" />
            Zero Box
          </button>
        </div>
      </div>

      {/* RIGHT: Court of Honor & Blue-and-Gold / Crossover Ceremony Builder */}
      <div className="fieldhouse-card p-5 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <span
              className="text-[10px] font-extrabold uppercase tracking-widest block"
              style={{ color: 'var(--fh-primary)' }}
            >
              Special Events Chair · ~{ceremonyTotalMin}m Run-of-Show
            </span>
            <h3 className="text-base font-extrabold">{ceremony.ceremonyTitle}</h3>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setEditingCeremony((e) => !e)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-xs"
            >
              {editingCeremony ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
              {editingCeremony ? 'Done' : 'Edit'}
            </button>
            <button
              type="button"
              onClick={() => {
                const ok = openBrandedPdfHandout(
                  ceremony.ceremonyTitle,
                  `${ceremony.ceremonyType} • ~${ceremonyTotalMin} Minutes`,
                  `FFH1|CEREMONY|${ceremony.ceremonyType}`,
                  ceremonyText
                );
                if (!ok) onToast('Allow pop-ups to print 1-page PDF');
              }}
              className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs"
            >
              <Award className="h-3.5 w-3.5" />
              Program PDF
            </button>
          </div>
        </div>

        {/* Ceremony Type Switcher */}
        <div className="flex gap-2">
          {(['Court of Honor', 'Blue & Gold / Crossover'] as CeremonyTypeId[]).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                updateCeremony({
                  ceremonyType: t,
                  ceremonyTitle:
                    t === 'Court of Honor'
                      ? 'Troop 377 Seasonal Court of Honor'
                      : 'Frontier Pack Blue & Gold / AOL Crossover',
                  slots: defaultCeremonySlotsFor(t),
                });
              }}
              className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                ceremony.ceremonyType === t ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
              }`}
            >
              {t}
            </button>
          ))}
        </div>

        <div className="space-y-2">
          {ceremony.slots.map((slot, idx) => (
            <div
              key={slot.id}
              className="fieldhouse-subcard px-3.5 py-2.5 text-xs flex items-center justify-between gap-2"
            >
              {editingCeremony ? (
                <div className="grid grid-cols-12 gap-2 w-full">
                  <input
                    type="text"
                    value={slot.title}
                    onChange={(e) =>
                      updateCeremony({
                        slots: ceremony.slots.map((s) =>
                          s.id === slot.id ? { ...s, title: e.target.value } : s
                        ),
                      })
                    }
                    className="fh-input col-span-7 text-xs"
                  />
                  <input
                    type="text"
                    value={slot.presenterRole}
                    onChange={(e) =>
                      updateCeremony({
                        slots: ceremony.slots.map((s) =>
                          s.id === slot.id ? { ...s, presenterRole: e.target.value } : s
                        ),
                      })
                    }
                    className="fh-input col-span-3 text-xs"
                  />
                  <input
                    type="number"
                    min={1}
                    value={slot.minutes}
                    onChange={(e) =>
                      updateCeremony({
                        slots: ceremony.slots.map((s) =>
                          s.id === slot.id ? { ...s, minutes: Math.max(1, Number(e.target.value) || 1) } : s
                        ),
                      })
                    }
                    className="fh-input col-span-2 text-xs"
                  />
                </div>
              ) : (
                <>
                  <div className="min-w-0">
                    <span className="font-extrabold block truncate">
                      {idx + 1}. {slot.title}
                    </span>
                    <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                      {slot.presenterRole}
                    </span>
                  </div>
                  <span className="font-mono text-[11px] font-bold shrink-0">
                    {slot.minutes}m
                  </span>
                </>
              )}
            </div>
          ))}
        </div>

        <div className="space-y-1.5 pt-1">
          {CEREMONY_GEAR_CHECKLIST.map((g) => {
            const done = Boolean(ceremony.checkedGearIds[g.id]);
            return (
              <button
                key={g.id}
                type="button"
                onClick={() =>
                  updateCeremony({
                    checkedGearIds: { ...ceremony.checkedGearIds, [g.id]: !done },
                  })
                }
                className="w-full text-left text-xs flex items-center gap-2 py-1 opacity-90 hover:opacity-100"
              >
                <span
                  className={`flex h-4 w-4 shrink-0 items-center justify-center rounded border ${
                    done
                      ? 'border-emerald-400 bg-emerald-500/20 text-emerald-300'
                      : 'border-white/25'
                  }`}
                >
                  {done && <Check className="h-3 w-3" />}
                </span>
                <span className={done ? 'line-through opacity-65' : ''}>{g.label}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 6. PATROL CAMPOUT MENU, ALLERGY MATRIX (ZERO PII) & AISLE GROCERY BUILDER
// ============================================================================

export const PatrolCommissaryAndMenuCard: React.FC<{
  patrolNames: string[];
  outingName: string;
  v360?: FieldCommandV360State;
  onUpdateV360: (updated: FieldCommandV360State) => void;
  onToast: (msg: string) => void;
}> = ({ patrolNames, outingName, v360, onUpdateV360, onToast }) => {
  const state = ensureFieldCommandV360(v360);
  const comm = state.commissary;
  const [editingMenus, setEditingMenus] = useState(false);
  const [aisleDraft, setAisleDraft] = useState<CommissaryAisle>('Produce');
  const [itemDraft, setItemDraft] = useState('');
  const [qtyDraft, setQtyDraft] = useState('');

  const updateComm = (patch: Partial<PatrolCommissaryState>) =>
    onUpdateV360({ ...state, commissary: { ...comm, ...patch } });

  const togglePatrolFlag = (patrol: string, flag: string) => {
    triggerHaptic(5);
    const current = comm.patrolDietaryFlags[patrol] || [];
    const next = current.includes(flag)
      ? current.filter((f) => f !== flag)
      : [...current, flag];
    updateComm({
      patrolDietaryFlags: { ...comm.patrolDietaryFlags, [patrol]: next },
    });
  };

  const addGrocery = () => {
    if (!itemDraft.trim()) return;
    triggerHaptic(6);
    updateComm({
      groceryItems: [
        ...comm.groceryItems,
        {
          id: `groc-${Date.now()}`,
          aisle: aisleDraft,
          itemLabel: itemDraft.trim(),
          quantityNote: qtyDraft.trim(),
          checked: false,
        },
      ],
    });
    setItemDraft('');
    setQtyDraft('');
  };

  const sheetText = formatCommissaryShoppingText(comm, outingName);

  return (
    <div className="fieldhouse-card overflow-hidden">
      <PhotoBannerStrip
        imageSrc="./images/camp-coffee.jpg"
        imageAlt="Morning campfire kettle and patrol commissary prep"
        badge="Grubmaster & Commissary · Zero Youth PII"
        title="Patrol Menu, Allergy Flags & Aisle Grocery List"
        subtitle={`${comm.groceryItems.filter((g) => g.checked).length}/${comm.groceryItems.length} Grocery Items Checked`}
        rightSlot={
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setEditingMenus((e) => !e)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-xs"
            >
              {editingMenus ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
              {editingMenus ? 'Done' : 'Edit Menu'}
            </button>
            <button
              type="button"
              onClick={() => {
                const ok = openBrandedPdfHandout(
                  'Troop 377 Grubmaster Shopping Sheet',
                  outingName || 'Weekend Campout Commissary',
                  `FFH1|GRUB|${comm.groceryItems.length}`,
                  sheetText
                );
                if (!ok) onToast('Allow pop-ups to print 1-page PDF');
              }}
              className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs"
            >
              <ShoppingBag className="h-3.5 w-3.5" />
              1-Page PDF
            </button>
          </div>
        }
      />

      <div className="p-5 sm:p-6 space-y-5">
        {/* GTSS Food Safety Toggles */}
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => updateComm({ threeTubSanitizeReady: !comm.threeTubSanitizeReady })}
            className={`rounded-full px-3.5 py-1.5 text-xs font-bold ${
              comm.threeTubSanitizeReady
                ? 'bg-emerald-500/20 text-emerald-300 ring-1 ring-emerald-400/40'
                : 'fh-btn-tonal opacity-80'
            }`}
          >
            {comm.threeTubSanitizeReady ? '✓ ' : ''}3-Tub Hot Wash &amp; Sanitizer Packed
          </button>
          <button
            type="button"
            onClick={() => updateComm({ coldChainUnder40Ready: !comm.coldChainUnder40Ready })}
            className={`rounded-full px-3.5 py-1.5 text-xs font-bold ${
              comm.coldChainUnder40Ready
                ? 'bg-emerald-500/20 text-emerald-300 ring-1 ring-emerald-400/40'
                : 'fh-btn-tonal opacity-80'
            }`}
          >
            {comm.coldChainUnder40Ready ? '✓ ' : ''}&lt;40°F Cooler Ice &amp; Bear-Bag Rope Checked
          </button>
          <button
            type="button"
            onClick={async () => {
              await navigator.clipboard?.writeText(sheetText);
              onToast('Copied Grubmaster Menu & Grocery Sheet');
            }}
            className="fh-btn-tonal ml-auto inline-flex items-center gap-1 px-3 py-1.5 text-xs"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Sheet
          </button>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
          {/* Weekend Meals + Patrol Dietary Matrix */}
          <div className="space-y-4">
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <span className="text-xs font-extrabold flex items-center gap-1.5">
                <Utensils className="h-3.5 w-3.5 text-amber-400" />
                Weekend Meal Plan
              </span>
              {comm.meals.map((meal) => (
                <div
                  key={meal.id}
                  className="rounded-2xl px-3 py-2 text-xs"
                  style={{ backgroundColor: 'var(--fh-surface-low)' }}
                >
                  <div className="flex items-center justify-between gap-2">
                    <strong className="font-extrabold">{meal.mealLabel}</strong>
                    <span className="text-[10px]" style={{ color: 'var(--fh-primary)' }}>
                      {meal.leadPatrol}
                    </span>
                  </div>
                  {editingMenus ? (
                    <input
                      type="text"
                      value={meal.menuPlan}
                      onChange={(e) =>
                        updateComm({
                          meals: comm.meals.map((m) =>
                            m.id === meal.id ? { ...m, menuPlan: e.target.value } : m
                          ),
                        })
                      }
                      placeholder="Enter planned meal (e.g. Dutch oven chili, foil packets...)"
                      className="fh-input mt-1.5 w-full text-xs"
                    />
                  ) : (
                    <p className="mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
                      {meal.menuPlan.trim() || 'Tap Edit Menu to set meal'}
                    </p>
                  )}
                </div>
              ))}
            </div>

            {/* Patrol-Level Allergy Flags (No Youth Names) */}
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <span className="text-xs font-extrabold block">
                Patrol Dietary &amp; Allergy Flags (Patrol-Level Only)
              </span>
              <div className="space-y-2">
                {patrolNames.map((patrol) => {
                  const activeFlags = comm.patrolDietaryFlags[patrol] || [];
                  return (
                    <div
                      key={patrol}
                      className="rounded-2xl p-2.5 text-xs space-y-1.5"
                      style={{ backgroundColor: 'var(--fh-surface-low)' }}
                    >
                      <strong className="font-bold block">{patrol}</strong>
                      <div className="flex flex-wrap gap-1.5">
                        {PATROL_DIETARY_FLAGS.map((flag) => {
                          const on = activeFlags.includes(flag);
                          return (
                            <button
                              key={flag}
                              type="button"
                              onClick={() => togglePatrolFlag(patrol, flag)}
                              className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${
                                on
                                  ? 'bg-rose-500/20 text-rose-300 ring-1 ring-rose-400/40'
                                  : 'fh-btn-tonal opacity-70'
                              }`}
                            >
                              {on ? '⚠ ' : ''}
                              {flag}
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Aisle-Sorted Grocery List Builder */}
          <div className="fieldhouse-subcard p-4 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-extrabold">Aisle-Sorted Grocery List</span>
              {comm.groceryItems.some((g) => g.checked) && (
                <button
                  type="button"
                  onClick={() =>
                    updateComm({
                      groceryItems: comm.groceryItems.filter((g) => !g.checked),
                    })
                  }
                  className="fh-btn-tonal px-2.5 py-1 text-[10px]"
                >
                  Clear Checked
                </button>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-12 gap-2">
              <select
                value={aisleDraft}
                onChange={(e) => setAisleDraft(e.target.value as CommissaryAisle)}
                className="fh-input text-xs sm:col-span-4"
              >
                {COMMISSARY_AISLES.map((a) => (
                  <option key={a} value={a}>
                    {a}
                  </option>
                ))}
              </select>
              <input
                type="text"
                value={itemDraft}
                onChange={(e) => setItemDraft(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') addGrocery();
                }}
                placeholder="Item (e.g. Oats, Ground Beef, Ice)"
                className="fh-input text-xs sm:col-span-5"
              />
              <div className="flex gap-1.5 sm:col-span-3">
                <input
                  type="text"
                  value={qtyDraft}
                  onChange={(e) => setQtyDraft(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') addGrocery();
                  }}
                  placeholder="Qty"
                  className="fh-input w-full text-xs"
                />
                <button
                  type="button"
                  onClick={addGrocery}
                  className="fh-btn-primary px-2.5 text-xs shrink-0"
                  aria-label="Add grocery item"
                >
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>

            {comm.groceryItems.length === 0 ? (
              <p className="text-xs py-4 text-center" style={{ color: 'var(--fh-ink-muted)' }}>
                Add patrol groceries above — items automatically sort by supermarket aisle for offline store check-off.
              </p>
            ) : (
              <div className="space-y-3 max-h-80 overflow-y-auto pr-1">
                {COMMISSARY_AISLES.map((aisle) => {
                  const items = comm.groceryItems.filter((g) => g.aisle === aisle);
                  if (items.length === 0) return null;
                  return (
                    <div key={aisle} className="space-y-1.5">
                      <span
                        className="text-[10px] font-extrabold uppercase tracking-wider block"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        {aisle}
                      </span>
                      {items.map((item) => (
                        <div
                          key={item.id}
                          className="rounded-xl px-3 py-2 text-xs flex items-center justify-between gap-2"
                          style={{ backgroundColor: 'var(--fh-surface-low)' }}
                        >
                          <button
                            type="button"
                            onClick={() =>
                              updateComm({
                                groceryItems: comm.groceryItems.map((x) =>
                                  x.id === item.id ? { ...x, checked: !x.checked } : x
                                ),
                              })
                            }
                            className="flex items-center gap-2 text-left flex-1"
                          >
                            <span
                              className={`flex h-4 w-4 shrink-0 items-center justify-center rounded border ${
                                item.checked
                                  ? 'border-emerald-400 bg-emerald-500/20 text-emerald-300'
                                  : 'border-white/25'
                              }`}
                            >
                              {item.checked && <Check className="h-3 w-3" />}
                            </span>
                            <span className={item.checked ? 'line-through opacity-60' : 'font-semibold'}>
                              {item.itemLabel}
                              {item.quantityNote ? ` (${item.quantityNote})` : ''}
                            </span>
                          </button>
                          <button
                            type="button"
                            onClick={() =>
                              updateComm({
                                groceryItems: comm.groceryItems.filter((x) => x.id !== item.id),
                              })
                            }
                            className="opacity-60 hover:opacity-100 p-1"
                            aria-label="Delete item"
                          >
                            <Trash2 className="h-3 w-3" />
                          </button>
                        </div>
                      ))}
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 7. HMSR OFFLINE CAMP BELL SCHEDULE & CAMPUS GPS BEARING GUIDE
// ============================================================================

export const HmsrBellAndCampusCompassCard: React.FC<{
  activeLat: number;
  activeLon: number;
  activeLocationLabel: string;
  v360?: FieldCommandV360State;
  onUpdateV360: (updated: FieldCommandV360State) => void;
}> = ({ activeLat, activeLon, activeLocationLabel, v360, onUpdateV360 }) => {
  const state = ensureFieldCommandV360(v360);
  const [now, setNow] = useState(() => new Date());
  const [editingBells, setEditingBells] = useState(false);

  useEffect(() => {
    const id = window.setInterval(() => setNow(new Date()), 30000);
    return () => window.clearInterval(id);
  }, []);

  const bellStatus = useMemo(
    () => evaluateActiveHmsrBell(state.hmsrBells, now),
    [state.hmsrBells, now]
  );

  const updateBellTime = (bellId: string, nextTime24: string) => {
    onUpdateV360({
      ...state,
      hmsrBells: state.hmsrBells.map((b) =>
        b.id === bellId ? { ...b, time24: nextTime24 } : b
      ),
    });
  };

  return (
    <div className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <span
            className="text-[10px] font-extrabold uppercase tracking-widest block"
            style={{ color: 'var(--fh-primary)' }}
          >
            Zero-Signal HMSR Ridge Reference
          </span>
          <h3 className="text-base font-extrabold">
            Daily Camp Bell Clock &amp; Campus Compass Bearings
          </h3>
        </div>

        {bellStatus.nextBell && (
          <div className="rounded-full bg-amber-500/15 px-3.5 py-1.5 text-xs font-extrabold text-amber-300 flex items-center gap-1.5">
            <Bell className="h-3.5 w-3.5" />
            Next: {bellStatus.nextBell.time24} {bellStatus.nextBell.label} ({bellStatus.minutesUntilNext}m)
          </div>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        {/* Daily Bell Schedule */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-extrabold">
              HMSR Daily Bell Schedule
            </span>
            <button
              type="button"
              onClick={() => setEditingBells((e) => !e)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px]"
            >
              {editingBells ? <Check className="h-3 w-3" /> : <Edit3 className="h-3 w-3" />}
              {editingBells ? 'Done' : 'Adjust Times'}
            </button>
          </div>

          <div className="space-y-1.5 max-h-72 overflow-y-auto pr-1">
            {state.hmsrBells.map((b: HmsrBellSlot) => {
              const isCurrent = bellStatus.currentBell?.id === b.id;
              return (
                <div
                  key={b.id}
                  className={`rounded-xl px-3 py-2 text-xs flex items-center justify-between gap-2 ${
                    isCurrent ? 'ring-1 ring-amber-400/50' : ''
                  }`}
                  style={{
                    backgroundColor: isCurrent
                      ? 'rgba(217, 119, 6, 0.16)'
                      : 'var(--fh-surface-low)',
                  }}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    {editingBells ? (
                      <input
                        type="time"
                        value={b.time24}
                        onChange={(e) => updateBellTime(b.id, e.target.value)}
                        className="fh-input text-xs w-24"
                      />
                    ) : (
                      <span
                        className="font-mono font-extrabold shrink-0"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        {b.time24}
                      </span>
                    )}
                    <span className="font-semibold truncate">{b.label}</span>
                  </div>
                  <span className="text-[10px] shrink-0" style={{ color: 'var(--fh-ink-muted)' }}>
                    {isCurrent ? 'NOW' : b.locationNote}
                  </span>
                </div>
              );
            })}
          </div>
        </div>

        {/* Offline Campus Compass Bearings */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div>
            <span className="text-xs font-extrabold flex items-center gap-1.5">
              <Compass className="h-3.5 w-3.5 text-emerald-400" />
              Offline Bearings from Active Waypoint
            </span>
            <span className="text-[11px] block mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Origin: {activeLocationLabel} ({activeLat.toFixed(4)}, {activeLon.toFixed(4)})
            </span>
          </div>

          <div className="space-y-2">
            {HMSR_CAMPUS_LANDMARKS.map((lm) => {
              const nav = computeCompassBearingAndDistance(
                activeLat,
                activeLon,
                lm.lat,
                lm.lon
              );
              return (
                <div
                  key={lm.id}
                  className="rounded-xl px-3 py-2 text-xs flex items-center justify-between gap-2"
                  style={{ backgroundColor: 'var(--fh-surface-low)' }}
                >
                  <div className="min-w-0">
                    <strong className="font-bold block truncate">{lm.name}</strong>
                    <span className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
                      {lm.areaTag}
                    </span>
                  </div>
                  <div className="text-right font-mono shrink-0">
                    <strong className="font-extrabold text-emerald-300 block">
                      {nav.cardinal} ({nav.bearingDeg}°)
                    </strong>
                    <span className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
                      {nav.distanceLabel}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 8. ASM SCOUTMASTER CONFERENCE & BOR PROMPT DECK (EPHEMERAL / ZERO PII SAVED)
// ============================================================================

export const AsmConferenceAndBorDeckCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedRank, setSelectedRank] = useState<ScoutsBsaRankId>('Tenderfoot');
  const [timerRunning, setTimerRunning] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  // STRICT PRIVACY DESIGN: Scratchpad is ephemeral React state ONLY — never written to localStorage or Firestore
  const [ephemeralScratchpad, setEphemeralScratchpad] = useState('');

  useEffect(() => {
    if (!timerRunning) return;
    const id = window.setInterval(() => setElapsedSeconds((s) => s + 1), 1000);
    return () => window.clearInterval(id);
  }, [timerRunning]);

  const guide =
    ASM_RANK_CONFERENCE_DECK.find((g) => g.rank === selectedRank) ||
    ASM_RANK_CONFERENCE_DECK[1];

  const mm = String(Math.floor(elapsedSeconds / 60)).padStart(2, '0');
  const ss = String(elapsedSeconds % 60).padStart(2, '0');

  return (
    <div className="fieldhouse-card overflow-hidden">
      <PhotoBannerStrip
        imageSrc="./images/compass-topo.jpg"
        imageAlt="Orienteering compass on topographic trail map"
        badge="Troop 377 ASM Field Guide · GTA 8.0.1.2"
        title="Scoutmaster Conference & Board of Review Deck"
        subtitle="Rank Reflection Prompts (Zero MBC Overlap • Zero Persisted Youth PII)"
        rightSlot={
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setTimerRunning((r) => !r);
              }}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-mono"
            >
              <Play className="h-3.5 w-3.5" />
              {mm}:{ss} {timerRunning ? 'Pause' : 'Start'}
            </button>
            {elapsedSeconds > 0 && (
              <button
                type="button"
                onClick={() => {
                  setTimerRunning(false);
                  setElapsedSeconds(0);
                }}
                className="fh-btn-tonal p-1.5 text-xs"
                title="Reset timer"
              >
                <RotateCcw className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
        }
      />

      <div className="p-5 sm:p-6 space-y-5">
        {/* Rank Selector Pills */}
        <div className="flex flex-wrap gap-2">
          {ASM_RANK_CONFERENCE_DECK.map((r) => (
            <button
              key={r.rank}
              type="button"
              onClick={() => {
                triggerHaptic(5);
                setSelectedRank(r.rank);
              }}
              className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
                selectedRank === r.rank ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
              }`}
            >
              {r.rank}
            </button>
          ))}
        </div>

        {/* GTA Focus & 2027 Grandfathering Checkpoint */}
        <div className="fieldhouse-subcard p-4 space-y-1.5 text-xs">
          <div className="flex items-center gap-1.5 font-extrabold" style={{ color: 'var(--fh-primary)' }}>
            <Sparkles className="h-3.5 w-3.5" />
            {guide.rank} Rank Focus: {guide.gtaFocus}
          </div>
          <p style={{ color: 'var(--fh-ink-muted)' }}>{guide.grandfathering2027Note}</p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          <div className="fieldhouse-subcard p-4 space-y-2.5">
            <span className="text-xs font-extrabold block">
              ASM / Scoutmaster Conference Prompts (Open-Ended, Never a Retest)
            </span>
            <ul className="space-y-2 text-xs leading-relaxed">
              {guide.conferencePrompts.map((p, idx) => (
                <li
                  key={idx}
                  className="rounded-xl p-2.5"
                  style={{ backgroundColor: 'var(--fh-surface-low)' }}
                >
                  {idx + 1}. {p}
                </li>
              ))}
            </ul>
          </div>

          <div className="fieldhouse-subcard p-4 space-y-2.5">
            <span className="text-xs font-extrabold block">
              Committee Board of Review Prep Prompts (GTA 8.0.2.0)
            </span>
            <ul className="space-y-2 text-xs leading-relaxed">
              {guide.borPrepPrompts.map((p, idx) => (
                <li
                  key={idx}
                  className="rounded-xl p-2.5"
                  style={{ backgroundColor: 'var(--fh-surface-low)' }}
                >
                  • {p}
                </li>
              ))}
            </ul>
          </div>
        </div>

        {/* Ephemeral Non-Saved Scratchpad */}
        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-extrabold">
              Ephemeral Conference Scratchpad (Never Saved to Disk or Cloud)
            </span>
            <button
              type="button"
              disabled={!ephemeralScratchpad.trim()}
              onClick={async () => {
                const formatted = `Scoutmaster Conference (${guide.rank} Rank — ${new Date().toISOString().slice(0, 10)}, ${mm}m): ${ephemeralScratchpad.trim()}`;
                await navigator.clipboard?.writeText(formatted);
                setEphemeralScratchpad('');
                setTimerRunning(false);
                setElapsedSeconds(0);
                onToast('Copied conference note for Scoutbook Plus & cleared scratchpad');
              }}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs disabled:opacity-40"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy for Scoutbook Plus &amp; Clear
            </button>
          </div>
          <textarea
            rows={2}
            value={ephemeralScratchpad}
            onChange={(e) => setEphemeralScratchpad(e.target.value)}
            placeholder="Jot quick goals/highlights during conference — clears automatically when copied or closed so zero youth PII persists..."
            className="fh-input w-full text-xs"
          />
        </div>
      </div>
    </div>
  );
};
