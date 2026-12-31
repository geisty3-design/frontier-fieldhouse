import React, { useMemo, useState } from 'react';
import {
  CheckSquare,
  ClipboardCopy,
  Compass,
  FileCheck,
  Mail,
  MessageSquare,
  NotebookPen,
  QrCode,
  Send,
  Trash2,
} from 'lucide-react';
import {
  ContactFormat,
  FieldhouseState,
  LiveUnitVisitScratchpad,
  Season2Wave1OperationsState,
  Troop377ParentInfoSheetPlan,
  UnitContactEntry,
  UnitMeetingNightObservation,
} from '../types';
import { QrSheetPayload } from './QrAndReportModal';
import { MY_SIX_PORTFOLIO_SPECS } from '../utils/wave5FieldSuite';
import {
  AGE_APPROPRIATE_2027_ACTIVITY_MATRIX,
  buildMeetingObservationBriefText,
  buildOutreachDraft,
  buildRtSignInPosterAndStreakText,
  buildTroop377ParentInfoSheetText,
  convertScratchpadToContactEntry,
  createEmptyMeetingObservation,
  DEFAULT_VISIT_SCRATCHPAD,
  evaluateLiveVisitScratchpad,
  evaluatePortfolioMeetingObservations,
  evaluateRtAttendanceStreaks,
  evaluateTroop377ParentInfoSheet,
  formatAgeAppropriate2027ShareText,
  formatScratchpadForCommissionerTools,
  getAgeAppropriate2027ActivityRow,
  OUTREACH_DRAFT_TEMPLATES,
  OutreachDraftTemplateId,
  resolveSeason2Wave1Operations,
  stampTonightRtAttendanceSnapshot,
  VALID_CONTACT_FORMATS,
} from '../utils/season2Wave1Suite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

// ============================================================================
// 1. 1-TAP LIVE UNIT VISIT MODE ("IN THE BASEMENT NOW") -> CONTACT LOG
// ============================================================================

export const LiveUnitVisitScratchpadCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateSeason2Wave1: (updated: Season2Wave1OperationsState) => void;
  onSaveLoggedContact: (entry: UnitContactEntry) => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  scopedUnitId,
  onUpdateSeason2Wave1,
  onSaveLoggedContact,
  onToast,
}) => {
  const s2w1 = useMemo(() => resolveSeason2Wave1Operations(state), [state]);
  const pad = s2w1.visitScratchpad;
  const activeUnitId = scopedUnitId || pad.activeUnitId;
  const ctx = useMemo(
    () => evaluateLiveVisitScratchpad(state, activeUnitId),
    [state, activeUnitId]
  );

  const todayIso = useMemo(() => new Date().toISOString().slice(0, 10), []);

  const patchPad = (patch: Partial<LiveUnitVisitScratchpad>) => {
    onUpdateSeason2Wave1({
      ...s2w1,
      visitScratchpad: {
        ...pad,
        activeUnitId,
        ...patch,
      },
    });
  };

  const handleConvertAndLog = () => {
    const entry = convertScratchpadToContactEntry(
      state,
      todayIso,
      activeUnitId
    );
    onSaveLoggedContact(entry);
    onUpdateSeason2Wave1({
      ...s2w1,
      visitScratchpad: {
        ...DEFAULT_VISIT_SCRATCHPAD,
        activeUnitId,
      },
    });
    onToast(`Logged ${ctx.badgeLabel} visit & cleared scratchpad`);
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            In-Meeting Field Capture
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <NotebookPen className="w-4 h-4 text-amber-400" />
            Live Unit Visit Scratchpad (&ldquo;In the Basement Now&rdquo;)
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Pre-loads Key-3 names and last open follow-up so you can jot rough
            notes mid-meeting and convert straight into a logged my.scouting
            contact on exit.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={async () => {
              await copyText(
                formatScratchpadForCommissionerTools(
                  state,
                  todayIso,
                  activeUnitId
                )
              );
              onToast('Copied scratchpad for my.scouting Commissioner Tools');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy for my.scouting
          </button>

          <button
            type="button"
            onClick={handleConvertAndLog}
            className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <Send className="w-3.5 h-3.5" />
            Save as Contact Log
          </button>
        </div>
      </div>

      {!scopedUnitId && (
        <div className="flex flex-wrap gap-1.5">
          {MY_SIX_PORTFOLIO_SPECS.map((spec) => {
            const active = spec.unitId === activeUnitId;
            return (
              <button
                key={spec.unitId}
                type="button"
                onClick={() => patchPad({ activeUnitId: spec.unitId })}
                className={`px-2.5 py-1 rounded-xl text-xs font-bold border transition ${
                  active
                    ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                    : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
                }`}
              >
                {spec.badgeLabel}
              </button>
            );
          })}
        </div>
      )}

      <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 space-y-1">
        <div className="text-[11px] text-emerald-300 font-bold">
          {ctx.badgeLabel} Key Leaders: {ctx.knownLeadersSummary}
        </div>
        <div className="text-[11px] text-amber-200/90">
          Previous Open Follow-Up: {ctx.lastOpenFollowUpText}
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <input
          type="date"
          value={pad.visitDate || todayIso}
          onChange={(e) => patchPad({ visitDate: e.target.value })}
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white"
        />
        <select
          value={pad.contactFormat}
          onChange={(e) =>
            patchPad({ contactFormat: e.target.value as ContactFormat })
          }
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white"
        >
          {VALID_CONTACT_FORMATS.map((fmt) => (
            <option key={fmt} value={fmt}>
              {fmt}
            </option>
          ))}
        </select>
        <input
          type="text"
          value={pad.leadersPresentNote}
          onChange={(e) => patchPad({ leadersPresentNote: e.target.value })}
          placeholder="Leaders spoken with tonight"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <textarea
          rows={2}
          value={pad.quickStrengthsJot}
          onChange={(e) => patchPad({ quickStrengthsJot: e.target.value })}
          placeholder="Quick strengths observed (youth energy, flag ceremony, den/patrol teamwork...)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <textarea
          rows={2}
          value={pad.quickGoalsJot}
          onChange={(e) => patchPad({ quickGoalsJot: e.target.value })}
          placeholder="Collaborative unit goals / support requested..."
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <input
          type="text"
          value={pad.nextFollowUpJot}
          onChange={(e) => patchPad({ nextFollowUpJot: e.target.value })}
          placeholder="Your next commissioner follow-up action"
          className="sm:col-span-2 px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="date"
          value={pad.nextFollowUpDueDate}
          onChange={(e) => patchPad({ nextFollowUpDueDate: e.target.value })}
          aria-label="Follow-up due date"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 2. PACK VS. TROOP MEETING-NIGHT OBSERVATION CHECKLIST
// ============================================================================

export const MeetingNightObservationCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateSeason2Wave1: (updated: Season2Wave1OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateSeason2Wave1, onToast }) => {
  const s2w1 = useMemo(() => resolveSeason2Wave1Operations(state), [state]);
  const summary = useMemo(
    () => evaluatePortfolioMeetingObservations(state),
    [state]
  );

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchObs = (
    unitId: string,
    patch: Partial<UnitMeetingNightObservation>
  ) => {
    const existing =
      s2w1.meetingObservationsByUnit[unitId] ||
      createEmptyMeetingObservation(unitId);
    onUpdateSeason2Wave1({
      ...s2w1,
      meetingObservationsByUnit: {
        ...s2w1.meetingObservationsByUnit,
        [unitId]: {
          ...existing,
          ...patch,
          unitId,
        },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Pack vs. Troop Meeting Pacing
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <CheckSquare className="w-4 h-4 text-amber-400" />
            {scopedUnitId
              ? 'Meeting-Night Observation & Pacing Checklist'
              : '6-Unit Pack vs. Troop Meeting-Night Observation Checklist'}
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Tailors gentle coaching markers automatically for Cub Pack meetings
            (den rotation &amp; 60-min pacing) vs. Scouts BSA Troop meetings
            (SPL/PLC youth-led &amp; patrol corners).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {!scopedUnitId && (
            <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
              {summary.compactBadge}
            </span>
          )}
          <button
            type="button"
            onClick={async () => {
              await copyText(
                buildMeetingObservationBriefText(state, scopedUnitId)
              );
              onToast('Copied Meeting-Night Observation Reflection');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Reflection
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {visibleRows.map((row) => {
          const obs = row.observation;
          return (
            <div
              key={row.unitId}
              className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3.5 space-y-2.5"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="text-sm font-extrabold text-white">
                  {row.badgeLabel}{' '}
                  <span className="text-[11px] font-semibold text-amber-300">
                    ({row.programType} Rubric)
                  </span>
                </span>
                <span className="text-[11px] font-bold px-2 py-0.5 rounded-full bg-emerald-950 text-emerald-300 border border-emerald-800/50">
                  {row.checksPassedCount}/4 Markers
                </span>
              </div>

              <div className="space-y-1.5">
                {(
                  [
                    ['youthLedOpeningAndFlags', row.labels.check1],
                    ['denOrPatrolBreakoutActive', row.labels.check2],
                    ['handsOnGameOrSkillChallenge', row.labels.check3],
                    ['pacingAndClosingMinuteOnTime', row.labels.check4],
                  ] as const
                ).map(([field, label]) => {
                  const active = obs[field];
                  return (
                    <button
                      key={field}
                      type="button"
                      onClick={() => patchObs(row.unitId, { [field]: !active })}
                      className={`w-full px-2.5 py-1.5 rounded-lg text-[11px] font-bold border transition text-left ${
                        active
                          ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                          : 'bg-[#13261d] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
                      }`}
                    >
                      {active ? `✓ ${label}` : `○ ${label}`}
                    </button>
                  );
                })}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                <input
                  type="date"
                  value={obs.lastObservedDate}
                  onChange={(e) =>
                    patchObs(row.unitId, { lastObservedDate: e.target.value })
                  }
                  className="px-2.5 py-1.5 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white"
                />
                <input
                  type="text"
                  value={obs.positiveHighlightNote}
                  onChange={(e) =>
                    patchObs(row.unitId, {
                      positiveHighlightNote: e.target.value,
                    })
                  }
                  placeholder="Positive highlight to thank Key-3 for"
                  className="sm:col-span-2 px-2.5 py-1.5 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
                />
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 3. 1-TAP TEXT/EMAIL DRAFT TEMPLATES FOR KEY-3 & ANDY/ABBY
// ============================================================================

export const Key3AndDistrictOutreachDraftsCard: React.FC<{
  state: FieldhouseState;
  onToast: (msg: string) => void;
}> = ({ state, onToast }) => {
  const [selectedTemplate, setSelectedTemplate] =
    useState<OutreachDraftTemplateId>('pre-visit-checkin');
  const [selectedUnitId, setSelectedUnitId] = useState<string>('pack-358');

  const draft = useMemo(
    () => buildOutreachDraft(state, selectedTemplate, selectedUnitId),
    [state, selectedTemplate, selectedUnitId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Quick Commissioner Communications
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <MessageSquare className="w-4 h-4 text-amber-400" />
            1-Tap Key-3 &amp; District Staff Text / Email Drafts
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Warm, collaborative outreach drafts pre-addressed from your unit
            rosters—confidential coaching notes are strictly excluded.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={async () => {
              await copyText(`${draft.subject}\n\n${draft.body}`);
              onToast(`Copied "${draft.subject}" draft`);
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Message
          </button>
          <a
            href={draft.mailtoHref}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
          >
            <Mail className="w-3.5 h-3.5" />
            Email App
          </a>
          <a
            href={draft.smsHref}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
          >
            <MessageSquare className="w-3.5 h-3.5" />
            Text / SMS
          </a>
        </div>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {OUTREACH_DRAFT_TEMPLATES.map((tpl) => {
          const active = tpl.id === selectedTemplate;
          return (
            <button
              key={tpl.id}
              type="button"
              onClick={() => setSelectedTemplate(tpl.id)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold border transition ${
                active
                  ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
              }`}
            >
              {tpl.shortLabel}
            </button>
          );
        })}
      </div>

      {selectedTemplate !== 'andy-abby-monthly-pulse' && (
        <div className="flex flex-wrap gap-1.5">
          {MY_SIX_PORTFOLIO_SPECS.map((spec) => {
            const active = spec.unitId === selectedUnitId;
            return (
              <button
                key={spec.unitId}
                type="button"
                onClick={() => setSelectedUnitId(spec.unitId)}
                className={`px-2.5 py-1 rounded-lg text-[11px] font-bold border transition ${
                  active
                    ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                    : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
                }`}
              >
                {spec.badgeLabel}
              </button>
            );
          })}
        </div>
      )}

      <div className="rounded-xl bg-[#0b1812] border border-emerald-900/60 p-3.5 space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2 text-[11px]">
          <span className="font-extrabold text-amber-300">
            To: {draft.recipientLabel}
          </span>
          <span className="text-slate-300 font-semibold">
            Subject: {draft.subject}
          </span>
        </div>
        <pre className="whitespace-pre-wrap font-sans text-xs text-slate-200 leading-relaxed">
          {draft.body}
        </pre>
      </div>
    </section>
  );
};

// ============================================================================
// 4. OLEY ROUNDTABLE SIGN-IN QR POSTER & 44-UNIT ATTENDANCE STREAK TRACKER
// ============================================================================

export const RtSignInPosterAndStreakTrackerCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave1: (updated: Season2Wave1OperationsState) => void;
  onOpenQrSheet?: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave1, onOpenQrSheet, onToast }) => {
  const s2w1 = useMemo(() => resolveSeason2Wave1Operations(state), [state]);
  const ev = useMemo(() => evaluateRtAttendanceStreaks(state), [state]);
  const defaultMonth = useMemo(
    () =>
      (state.roundtable.nextMeetingDate || '').slice(0, 7) ||
      new Date().toISOString().slice(0, 7),
    [state.roundtable.nextMeetingDate]
  );
  const [monthIso, setMonthIso] = useState<string>(defaultMonth);

  const presentCodesTonight = state.districtOpsV410?.rtPresentUnitCodes || [];

  const handleStampSnapshot = () => {
    const cleanMonth = (monthIso || '').trim().slice(0, 7);
    if (!cleanMonth) return;
    const nextHistory = stampTonightRtAttendanceSnapshot(
      s2w1.rtMonthlyAttendanceHistory,
      presentCodesTonight,
      cleanMonth
    );
    onUpdateSeason2Wave1({
      ...s2w1,
      rtMonthlyAttendanceHistory: nextHistory,
    });
    onToast(
      `Archived ${cleanMonth} Roundtable roll-call (${presentCodesTonight.length}/44 units)`
    );
  };

  const removeMonth = (id: string) => {
    onUpdateSeason2Wave1({
      ...s2w1,
      rtMonthlyAttendanceHistory: s2w1.rtMonthlyAttendanceHistory.filter(
        (h) => h.id !== id
      ),
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Oley Welcome Table &amp; Multi-Month Attendance
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <QrCode className="w-4 h-4 text-amber-400" />
            Roundtable Sign-In QR Poster &amp; 44-Unit Attendance Streaks
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Print/display a table-tent sign-in QR for Christ Lutheran Church and
            archive monthly roll-calls to spot 3+ month absences across Frontier
            District (05).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          {onOpenQrSheet && (
            <button
              type="button"
              onClick={() => {
                const { qrText, fullPosterText } =
                  buildRtSignInPosterAndStreakText(state);
                onOpenQrSheet({
                  mode: 'qr',
                  title: 'Frontier Roundtable Table-Tent Sign-In QR',
                  subtitle:
                    state.roundtable.location ||
                    'Christ Lutheran Church, Oley, PA',
                  qrText,
                  fullText: fullPosterText,
                });
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
            >
              <QrCode className="w-3.5 h-3.5" />
              Table-Tent QR
            </button>
          )}
          <button
            type="button"
            onClick={async () => {
              const { fullPosterText } =
                buildRtSignInPosterAndStreakText(state);
              await copyText(fullPosterText);
              onToast('Copied Roundtable Sign-In & Streak Summary');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Streak Report
          </button>
        </div>
      </div>

      <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3.5 flex flex-wrap items-center justify-between gap-2.5">
        <div className="text-xs text-slate-200">
          Tonight&apos;s Roll-Call Marked:{' '}
          <strong className="text-amber-300">
            {presentCodesTonight.length} / 44 Frontier Units
          </strong>
        </div>
        <div className="flex items-center gap-2">
          <input
            type="month"
            value={monthIso}
            onChange={(e) => setMonthIso(e.target.value)}
            className="px-2.5 py-1.5 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white"
          />
          <button
            type="button"
            onClick={handleStampSnapshot}
            className="px-3 py-1.5 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-extrabold transition"
          >
            Stamp Month Snapshot
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-6 gap-2">
        {ev.mySixStreaks.map((item) => (
          <div
            key={item.unitId}
            className={`rounded-xl p-2.5 border text-center ${
              item.missedThreePlusConsecutive
                ? 'bg-rose-950/50 border-rose-500/40'
                : item.consecutiveMonthsPresent > 0
                  ? 'bg-emerald-950/50 border-emerald-600/40'
                  : 'bg-[#0b1812] border-emerald-900/40'
            }`}
          >
            <div className="text-[11px] font-extrabold text-white">
              {item.badgeLabel}
            </div>
            <div className="text-xs font-bold text-amber-300 mt-0.5">
              {item.consecutiveMonthsPresent}m streak
            </div>
            {item.missedThreePlusConsecutive && (
              <div className="text-[10px] font-bold text-rose-300">
                Missed 3+ RT
              </div>
            )}
          </div>
        ))}
      </div>

      {ev.districtUnitsMissedThreePlusCodes.length > 0 && (
        <div className="rounded-xl bg-amber-950/30 border border-amber-500/30 p-3 text-xs text-amber-100">
          <strong>
            Units Absent 3+ Logged Months (
            {ev.districtUnitsMissedThreePlusCodes.length}):
          </strong>{' '}
          {ev.districtUnitsMissedThreePlusCodes.join(', ')}
        </div>
      )}

      {s2w1.rtMonthlyAttendanceHistory.length > 0 && (
        <div className="space-y-1.5">
          {s2w1.rtMonthlyAttendanceHistory.slice(0, 6).map((snap) => (
            <div
              key={snap.id}
              className="rounded-lg bg-[#0b1812] border border-emerald-900/40 px-3 py-2 flex items-center justify-between gap-2 text-xs"
            >
              <span className="font-bold text-white">
                {snap.monthIso} —{' '}
                <span className="text-emerald-300">
                  {snap.presentUnitCodes.length}/44 Units Present
                </span>
              </span>
              <button
                type="button"
                aria-label={`Remove ${snap.monthIso}`}
                onClick={() => removeMonth(snap.id)}
                className="p-1 rounded bg-rose-950/60 text-rose-300 hover:bg-rose-900/60"
              >
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            </div>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F PERMISSION-SLIP & OUTING PARENT INFO SHEET GENERATOR
// ============================================================================

export const Troop377ParentInfoSheetCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave1: (updated: Season2Wave1OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave1, onToast }) => {
  const s2w1 = useMemo(() => resolveSeason2Wave1Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377ParentInfoSheet(state), [state]);
  const sheet = s2w1.troop377ParentInfoSheet;

  const patchSheet = (patch: Partial<Troop377ParentInfoSheetPlan>) => {
    onUpdateSeason2Wave1({
      ...s2w1,
      troop377ParentInfoSheet: {
        ...sheet,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Family Communications
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <FileCheck className="w-4 h-4 text-amber-400" />
            Permission-Slip &amp; Outing Parent Info Sheet Generator
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Generates a ready-to-send Troop 377F parent info block (meet/return
            times, 911 address, grub fee, gear list, and AHMR Parts A/B
            reminder) from your active outing setup.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377ParentInfoSheetText(state));
              onToast('Copied Troop 377F Parent Outing Info Sheet');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Parent Sheet
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <input
          type="text"
          value={sheet.departureMeetTimeAndSpot}
          onChange={(e) =>
            patchSheet({ departureMeetTimeAndSpot: e.target.value })
          }
          placeholder="Meet / departure time & lot (e.g., Fri 5:45 PM Church Lot)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={sheet.returnEstimateTimeAndSpot}
          onChange={(e) =>
            patchSheet({ returnEstimateTimeAndSpot: e.target.value })
          }
          placeholder="Return pickup estimate (e.g., Sun 11:30 AM Church Lot)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={sheet.venueAddressAnd911Note}
          onChange={(e) =>
            patchSheet({ venueAddressAnd911Note: e.target.value })
          }
          placeholder="Camp / trailhead 911 street address"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={sheet.emergencyAdultContactNote}
          onChange={(e) =>
            patchSheet({ emergencyAdultContactNote: e.target.value })
          }
          placeholder="Adult outing leader & cell contact"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <input
          type="number"
          min={0}
          step={1}
          value={sheet.perScoutFeeDollars || ''}
          onChange={(e) =>
            patchSheet({
              perScoutFeeDollars: Math.max(0, Number(e.target.value) || 0),
            })
          }
          placeholder="Per-Scout fee ($)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="date"
          value={sheet.feeDueDate}
          onChange={(e) => patchSheet({ feeDueDate: e.target.value })}
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white"
        />
        <input
          type="text"
          value={sheet.gearHighlightNote}
          onChange={(e) => patchSheet({ gearHighlightNote: e.target.value })}
          placeholder="Special gear highlight (boots, 0°F bag...)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>

      <button
        type="button"
        onClick={() =>
          patchSheet({
            ahmrAndPermissionReminderIncluded:
              !sheet.ahmrAndPermissionReminderIncluded,
          })
        }
        className={`w-full px-3 py-2 rounded-xl text-xs font-bold border transition text-left ${
          sheet.ahmrAndPermissionReminderIncluded
            ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
            : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
        }`}
      >
        {sheet.ahmrAndPermissionReminderIncluded
          ? '✓ Include Signed Permission Slip + AHMR Parts A/B & Labeled Meds Reminder'
          : '○ Include Signed Permission Slip + AHMR Parts A/B & Labeled Meds Reminder'}
      </button>
    </section>
  );
};

// ============================================================================
// 6. 2027 AGE- & RANK-APPROPRIATE ACTIVITY MATRIX (CUB VS. SCOUTS BSA)
// ============================================================================

export const AgeAppropriate2027ActivityMatrixCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    AGE_APPROPRIATE_2027_ACTIVITY_MATRIX[0].id
  );
  const row = useMemo(
    () => getAgeAppropriate2027ActivityRow(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2027 GTSS Age-Appropriate Guidelines
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Compass className="w-4 h-4 text-amber-400" />
            Age- &amp; Rank-Appropriate Activity Matrix (Cub vs. Scouts BSA)
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Side-by-side 2027 permissions across Lions/Tigers, Wolves/Bears,
            Webelos/AOL, and Scouts BSA for ranges, knives/axes, camping,
            service tools, climbing, and aquatics.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(formatAgeAppropriate2027ShareText(row));
            onToast(`Copied ${row.shortTitle} age matrix`);
          }}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy Age Matrix
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {AGE_APPROPRIATE_2027_ACTIVITY_MATRIX.map((item) => {
          const active = item.id === row.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setSelectedId(item.id)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold border transition ${
                active
                  ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/60 hover:border-emerald-700'
              }`}
            >
              {item.shortTitle}
            </button>
          );
        })}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 space-y-1">
          <div className="text-[11px] font-extrabold uppercase text-amber-300">
            Lions &amp; Tigers (Grades K–1)
          </div>
          <p className="text-xs text-slate-200 leading-relaxed">
            {row.lionsTigersRule}
          </p>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 space-y-1">
          <div className="text-[11px] font-extrabold uppercase text-amber-300">
            Wolves &amp; Bears (Grades 2–3)
          </div>
          <p className="text-xs text-slate-200 leading-relaxed">
            {row.wolvesBearsRule}
          </p>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 space-y-1">
          <div className="text-[11px] font-extrabold uppercase text-emerald-300">
            Webelos &amp; Arrow of Light (Grades 4–5)
          </div>
          <p className="text-xs text-slate-200 leading-relaxed">
            {row.webelosAolRule}
          </p>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 space-y-1">
          <div className="text-[11px] font-extrabold uppercase text-emerald-300">
            Scouts BSA (Ages 11–17)
          </div>
          <p className="text-xs text-slate-200 leading-relaxed">
            {row.scoutsBsaRule}
          </p>
        </div>
      </div>

      <div className="text-[11px] text-slate-400 font-semibold">
        Citation: {row.citation}
      </div>
    </section>
  );
};
