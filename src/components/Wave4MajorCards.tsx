import React, { useMemo, useState } from 'react';
import {
  Award,
  Building2,
  CalendarPlus,
  CheckCircle2,
  ClipboardCopy,
  Download,
  Edit3,
  Flame,
  Gavel,
  Minus,
  Plus,
  Scale,
  Send,
  ShieldAlert,
  ShieldCheck,
  Tent,
  Trash2,
  Trophy,
} from 'lucide-react';
import {
  DistrictMilestone,
  FieldhouseState,
  HmsrCampDayId,
  HmsrSummerCampState,
  Wave4OperationsState,
} from '../types';
import { formatMetricCell, resolveUnitMetrics } from '../utils/officialUnitMetrics';
import {
  buildCharterPartnerImpactBrief,
  buildHmsrParentReadinessUpdateText,
  buildKlondikeAwardCertificatesHtml,
  buildPostRtAbsentUnitRecapText,
  buildThreeMonthMissingStaffTriageText,
  deleteDistrictMilestoneFromList,
  evaluateHmsrSummerCampReadiness,
  evaluateKlondikeMultiStationLeaderboard,
  evaluatePairedCharterFamilies,
  evaluatePostRtOutreach,
  formatKlondikeOfficialResultsText,
  getPolicy2027RefereeRuling,
  HMSR_CAMP_DAYS,
  POLICY_2027_REFEREE_RULINGS,
  Policy2027RefereeScenarioId,
  resolveWave4Operations,
  upsertDistrictMilestoneInList,
} from '../utils/wave4MajorSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Ignore clipboard fallback errors
  }
}

function downloadHtmlFile(filename: string, html: string): void {
  const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

// ============================================================================
// 1. WAVE 4 (V5.0.0) ITEM 1: PAIRED-UNIT (358B & 585F) & CHARTER-PARTNER SYNERGY
// ============================================================================

export const Wave4PairedCharterSynergyCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave4: (updated: Wave4OperationsState) => void;
  onOpenPairedVisitLog?: (pairedTarget: 'paired-358' | 'paired-585') => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave4, onOpenPairedVisitLog, onToast }) => {
  const families = useMemo(() => evaluatePairedCharterFamilies(state), [state]);
  const w4 = useMemo(() => resolveWave4Operations(state), [state]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div>
        <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
          v5.0 Wave 4 • Paired Pack + Troop &amp; Charter-Partner (COR / IH) Synergy
        </span>
        <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
          <Building2 className="h-4 w-4 text-amber-400" />
          358B &amp; 585F Paired Scouting Families — Continuity &amp; COR Impact Briefs
        </h3>
        <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
          Side-by-side Pack &amp; Troop health, Den Chief continuity, and confidential-safe Annual
          Charter-Partner reports (zero youth PII, zero private coaching note leakage).
        </p>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        {families.map((fam) => {
          const packM = resolveUnitMetrics(fam.pack?.unitMetrics);
          const troopM = resolveUnitMetrics(fam.troop?.unitMetrics);
          const is358 = fam.familyKey === '358';

          return (
            <div key={fam.familyKey} className="fieldhouse-subcard p-4 space-y-3">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <span className="text-sm font-extrabold text-amber-200">{fam.familyBadge}</span>
                  <div className="text-[11px] mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
                    {fam.sharedCharterPartner}
                    {fam.sharedCorName ? ` • COR: ${fam.sharedCorName}` : ''}
                  </div>
                </div>

                <div className="flex flex-wrap gap-1.5">
                  {onOpenPairedVisitLog && (
                    <button
                      type="button"
                      onClick={() =>
                        onOpenPairedVisitLog(is358 ? 'paired-358' : 'paired-585')
                      }
                      className="fh-btn-tonal px-2.5 py-1.5 text-[11px] font-extrabold"
                    >
                      + Log Paired Visit
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={async () => {
                      await copyText(buildCharterPartnerImpactBrief(state, fam.familyKey));
                      onToast(`Copied ${fam.familyBadge} COR Impact Brief`);
                    }}
                    className="fh-btn-primary inline-flex items-center gap-1 px-2.5 py-1.5 text-[11px] font-extrabold"
                  >
                    <ClipboardCopy className="h-3 w-3" />
                    Copy COR Brief
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2 text-xs">
                <div className="rounded-xl bg-black/25 p-2.5 border border-white/10 space-y-1">
                  <div className="font-extrabold text-amber-300">
                    Pack {fam.familyKey}
                    {is358 ? 'B' : 'F'}
                  </div>
                  <div className="text-[11px]">
                    Visits: <strong>{fam.packContactsInWindow}/5+</strong> • Metrics:{' '}
                    <strong>{fam.packMetricsEntered}/6</strong>
                  </div>
                  <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    Size {formatMetricCell(packM.size)} • Ret {formatMetricCell(packM.retention)}
                  </div>
                </div>

                <div className="rounded-xl bg-black/25 p-2.5 border border-white/10 space-y-1">
                  <div className="font-extrabold text-emerald-300">
                    Troop {fam.familyKey}
                    {is358 ? 'B' : 'F'}
                  </div>
                  <div className="text-[11px]">
                    Visits: <strong>{fam.troopContactsInWindow}/5+</strong> • Metrics:{' '}
                    <strong>{fam.troopMetricsEntered}/6</strong>
                  </div>
                  <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    Size {formatMetricCell(troopM.size)} • Ret {formatMetricCell(troopM.retention)}
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2 items-end">
                <div>
                  <span className="text-[10px] font-bold uppercase tracking-wider" style={{ color: 'var(--fh-ink-muted)' }}>
                    Active Den Chiefs ({fam.expectedBridgingAols} AOLs)
                  </span>
                  <div className="mt-1 flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateWave4(
                          is358
                            ? {
                                ...w4,
                                pairedDenChiefCount358: Math.max(0, w4.pairedDenChiefCount358 - 1),
                              }
                            : {
                                ...w4,
                                pairedDenChiefCount585: Math.max(0, w4.pairedDenChiefCount585 - 1),
                              }
                        )
                      }
                      className="fh-btn-tonal h-7 w-7 inline-flex items-center justify-center rounded-lg"
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <span className="w-7 text-center font-mono text-sm font-extrabold">
                      {fam.denChiefCount}
                    </span>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateWave4(
                          is358
                            ? { ...w4, pairedDenChiefCount358: w4.pairedDenChiefCount358 + 1 }
                            : { ...w4, pairedDenChiefCount585: w4.pairedDenChiefCount585 + 1 }
                        )
                      }
                      className="fh-btn-primary h-7 w-7 inline-flex items-center justify-center rounded-lg"
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                  </div>
                </div>

                <label className="block text-[10px] font-bold uppercase tracking-wider">
                  <span style={{ color: 'var(--fh-ink-muted)' }}>Next Joint Activity Date</span>
                  <input
                    type="date"
                    value={fam.jointEventDate}
                    onChange={(e) =>
                      onUpdateWave4(
                        is358
                          ? { ...w4, pairedJointEventDate358: e.target.value }
                          : { ...w4, pairedJointEventDate585: e.target.value }
                      )
                    }
                    className="mt-1 w-full rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 text-xs font-semibold"
                  />
                </label>
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 2. WAVE 4 (V5.0.0) ITEM 2: MULTI-STATION KLONDIKE LEADERBOARD & CERTIFICATES
// ============================================================================

export const Wave4KlondikeLeaderboardAndCertsCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave4: (updated: Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave4, onToast }) => {
  const rows = useMemo(() => evaluateKlondikeMultiStationLeaderboard(state), [state]);
  const w4 = useMemo(() => resolveWave4Operations(state), [state]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            v5.0 Wave 4 • Multi-Station Klondike &amp; First Aid Podium + Certificates
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Trophy className="h-4 w-4 text-amber-400" />
            District Patrol Standings &amp; Tie-Breaker Engine ({rows.length} Patrols Scored)
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            Aggregates live Station Judge scores + QR-beamed stations • Tie-break: Patrol Method +
            Scout Spirit, then Safety &amp; Gear (zero youth PII).
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={async () => {
              await copyText(formatKlondikeOfficialResultsText(state));
              onToast('Copied Official District Patrol Standings');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Standings
          </button>

          <button
            type="button"
            disabled={rows.length === 0}
            onClick={() => {
              const html = buildKlondikeAwardCertificatesHtml(state);
              downloadHtmlFile('Frontier-District-Patrol-Award-Certificates.html', html);
              onToast(`Downloaded ${rows.length} Printable Patrol Award Certificate(s)`);
            }}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold disabled:opacity-45"
          >
            <Download className="h-3.5 w-3.5" />
            Award Certificates (.HTML)
          </button>
        </div>
      </div>

      <input
        type="text"
        value={w4.klondikeEventTitleOverride}
        onChange={(e) =>
          onUpdateWave4({ ...w4, klondikeEventTitleOverride: e.target.value })
        }
        placeholder="Certificate Event Header (default: Frontier District Klondike Derby & First Aid Meet)"
        className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-2 text-xs"
      />

      {rows.length === 0 ? (
        <div className="fieldhouse-subcard p-4 text-xs text-center" style={{ color: 'var(--fh-ink-muted)' }}>
          No patrol station scores entered yet. Score patrols in the Station Judge card below (or on
          your Pixel Watch 4) to populate live multi-station rankings and printable certificates.
        </div>
      ) : (
        <div className="space-y-2">
          {rows.map((row) => (
            <div
              key={row.unitAndPatrolName}
              className="fieldhouse-subcard p-3 flex flex-wrap items-center justify-between gap-2"
            >
              <div className="flex items-center gap-2.5">
                <span
                  className={`inline-flex h-7 w-7 items-center justify-center rounded-full text-xs font-extrabold ${
                    row.rank === 1
                      ? 'bg-amber-400 text-slate-950'
                      : row.rank === 2
                        ? 'bg-slate-300 text-slate-950'
                        : row.rank === 3
                          ? 'bg-amber-700 text-amber-100'
                          : 'bg-white/10 text-slate-200'
                  }`}
                >
                  #{row.rank}
                </span>
                <div>
                  <div className="text-xs font-extrabold">{row.unitAndPatrolName}</div>
                  <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    {row.stationsCompleted} station(s) • Avg {row.averageScore}/100 • PM+Spirit{' '}
                    {row.patrolMethodAndSpiritTiebreak}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-2">
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                    row.ribbonTier === 'Gold Rush'
                      ? 'bg-amber-500/20 text-amber-300 border border-amber-400/40'
                      : row.ribbonTier === 'Silver Sled'
                        ? 'bg-slate-400/20 text-slate-200 border border-slate-300/30'
                        : 'bg-emerald-500/15 text-emerald-300 border border-emerald-400/30'
                  }`}
                >
                  {row.ribbonTier}
                </span>
                <span className="font-mono text-sm font-extrabold text-amber-300">
                  {row.totalPoints} pts
                </span>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 3. WAVE 4 (V5.0.0) ITEM 3: POST-ROUNDTABLE RECAP & 3-MONTH ABSENCE OUTREACH
// ============================================================================

export const Wave4PostRtRecapAndMissingOutreachCard: React.FC<{
  state: FieldhouseState;
  onToast: (msg: string) => void;
}> = ({ state, onToast }) => {
  const outreach = useMemo(() => evaluatePostRtOutreach(state), [state]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            v5.0 Wave 4 • Morning-After Roundtable Recap &amp; 3-Month Absence Triage
          </span>
          <h3 className="text-base font-extrabold mt-0.5">
            Absent-Unit Handout Follow-Up ({outreach.missingMySix.length}/6 Assigned Units Absent)
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            Send friendly 60-second breakout takeaways to any unit that missed Oley Roundtable, or
            copy the 3+ month district absence triage for Andy Rimby.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildThreeMonthMissingStaffTriageText(state));
            onToast('Copied 3+ Month Absence Triage for Andy & Abby');
          }}
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy 3-Mo Staff Triage ({outreach.missingThreePlusMonthCodes.length})
        </button>
      </div>

      {outreach.missingMySix.length === 0 ? (
        <div className="rounded-2xl bg-emerald-500/15 border border-emerald-400/30 p-3 text-xs font-bold text-emerald-200">
          ✓ All 6 of your assigned Frontier units are marked present at Roundtable!
        </div>
      ) : (
        <div className="flex flex-wrap gap-2">
          {outreach.missingMySix.map((u) => (
            <button
              key={u.unitId}
              type="button"
              onClick={async () => {
                await copyText(buildPostRtAbsentUnitRecapText(state, u.badgeLabel));
                onToast(`Copied Post-Roundtable Recap for ${u.badgeLabel} Key 3`);
              }}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            >
              <Send className="h-3 w-3" />
              Copy Recap for {u.badgeLabel}
            </button>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. WAVE 4 (V5.0.0) ITEM 4: HEADER 14-DAY MILESTONE RADAR FULL CRUD MANAGER
// ============================================================================

export const Wave4MilestoneRadarCrudCard: React.FC<{
  milestones: DistrictMilestone[];
  frontierOnly: boolean;
  onReplaceMilestones: (next: DistrictMilestone[]) => void;
  onToast: (msg: string) => void;
}> = ({ milestones, frontierOnly, onReplaceMilestones, onToast }) => {
  const [titleDraft, setTitleDraft] = useState('');
  const [dateDraft, setDateDraft] = useState('');
  const [locationDraft, setLocationDraft] = useState('');
  const [categoryDraft, setCategoryDraft] =
    useState<DistrictMilestone['category']>('Roundtable');
  const [isFrontierDraft, setIsFrontierDraft] = useState(true);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);

  const visible = useMemo(
    () => milestones.filter((m) => (!frontierOnly ? true : m.isFrontier)),
    [milestones, frontierOnly]
  );

  const handleAddMilestone = () => {
    if (!titleDraft.trim() || !dateDraft.trim()) {
      onToast('Enter a milestone title and YYYY-MM-DD date');
      return;
    }
    const created: DistrictMilestone = {
      id: `ms-manual-${Date.now()}`,
      title: titleDraft.trim(),
      date: dateDraft.trim(),
      category: categoryDraft,
      isFrontier: isFrontierDraft,
      location: locationDraft.trim() || undefined,
    };
    onReplaceMilestones(upsertDistrictMilestoneInList(milestones, created));
    setTitleDraft('');
    setDateDraft('');
    setLocationDraft('');
    onToast(`Added "${created.title}" (${created.date}) to 14-day header radar`);
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div>
        <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
          v5.0 Wave 4 • 14-Day Header Milestone Radar Manager (Local / Cloud Only — Zero Google
          Calendar Writes)
        </span>
        <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
          <CalendarPlus className="h-4 w-4 text-amber-400" />
          Add, Edit, or Remove Upcoming Scouting Milestones ({visible.length} Shown)
        </h3>
      </div>

      <div className="fieldhouse-subcard p-3.5 grid gap-2 sm:grid-cols-12 items-end">
        <label className="sm:col-span-4 block text-[10px] font-bold uppercase">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Milestone Title</span>
          <input
            type="text"
            value={titleDraft}
            onChange={(e) => setTitleDraft(e.target.value)}
            placeholder="e.g. Frontier Klondike Leader Check-In"
            className="mt-1 w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs font-semibold"
          />
        </label>

        <label className="sm:col-span-3 block text-[10px] font-bold uppercase">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Date</span>
          <input
            type="date"
            value={dateDraft}
            onChange={(e) => setDateDraft(e.target.value)}
            className="mt-1 w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs font-semibold"
          />
        </label>

        <label className="sm:col-span-3 block text-[10px] font-bold uppercase">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Category</span>
          <select
            value={categoryDraft}
            onChange={(e) => {
              const cat = e.target.value as DistrictMilestone['category'];
              setCategoryDraft(cat);
              setIsFrontierDraft(cat !== 'Council');
            }}
            className="mt-1 w-full rounded-lg border border-white/10 bg-black/40 px-2 py-1.5 text-xs font-semibold"
          >
            <option value="Roundtable">Frontier RT / District</option>
            <option value="Commissioner">Unit Commissioner</option>
            <option value="Troop 377">Troop 377F</option>
            <option value="2027 Policy">2027 Policy</option>
            <option value="Council">Council-Wide</option>
          </select>
        </label>

        <div className="sm:col-span-2">
          <button
            type="button"
            onClick={handleAddMilestone}
            className="fh-btn-primary w-full py-1.5 px-3 text-xs font-extrabold"
          >
            + Add Date
          </button>
        </div>
      </div>

      {visible.length > 0 && (
        <div className="space-y-2 max-h-64 overflow-y-auto pr-1">
          {visible.map((ms) => {
            const isEdit = editingId === ms.id;
            const isDel = confirmDeleteId === ms.id;
            return (
              <div key={ms.id} className="fieldhouse-subcard p-2.5 space-y-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="text-xs font-extrabold">
                    <span className="font-mono text-amber-300">{ms.date}</span> • {ms.title}{' '}
                    <span className="text-[10px] font-normal" style={{ color: 'var(--fh-ink-muted)' }}>
                      [{ms.isFrontier ? 'Frontier' : 'Council'} · {ms.category}]
                    </span>
                  </div>

                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onReplaceMilestones(
                          upsertDistrictMilestoneInList(milestones, {
                            ...ms,
                            isFrontier: !ms.isFrontier,
                          })
                        )
                      }
                      className="fh-btn-tonal px-2 py-1 text-[10px] font-bold"
                    >
                      {ms.isFrontier ? 'Frontier' : 'Council'}
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditingId(isEdit ? null : ms.id)}
                      className="fh-btn-tonal inline-flex items-center gap-1 px-2 py-1 text-[11px] font-bold"
                    >
                      <Edit3 className="h-3 w-3" />
                      {isEdit ? 'Done' : 'Edit'}
                    </button>
                    {isDel ? (
                      <button
                        type="button"
                        onClick={() => {
                          onReplaceMilestones(deleteDistrictMilestoneFromList(milestones, ms.id));
                          setConfirmDeleteId(null);
                          onToast(`Removed milestone "${ms.title}"`);
                        }}
                        className="rounded-lg bg-rose-600 px-2 py-1 text-[11px] font-extrabold text-white"
                      >
                        Confirm
                      </button>
                    ) : (
                      <button
                        type="button"
                        aria-label={`Delete ${ms.title}`}
                        onClick={() => setConfirmDeleteId(ms.id)}
                        className="fh-btn-tonal p-1 text-rose-300"
                      >
                        <Trash2 className="h-3 w-3" />
                      </button>
                    )}
                  </div>
                </div>

                {isEdit && (
                  <div className="grid gap-2 sm:grid-cols-3 pt-1">
                    <input
                      type="text"
                      value={ms.title}
                      onChange={(e) =>
                        onReplaceMilestones(
                          upsertDistrictMilestoneInList(milestones, {
                            ...ms,
                            title: e.target.value,
                          })
                        )
                      }
                      className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-xs font-bold"
                    />
                    <input
                      type="date"
                      value={ms.date}
                      onChange={(e) =>
                        onReplaceMilestones(
                          upsertDistrictMilestoneInList(milestones, {
                            ...ms,
                            date: e.target.value,
                          })
                        )
                      }
                      className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-xs"
                    />
                    <input
                      type="text"
                      value={ms.location || ''}
                      placeholder="Venue / Location"
                      onChange={(e) =>
                        onReplaceMilestones(
                          upsertDistrictMilestoneInList(milestones, {
                            ...ms,
                            location: e.target.value || undefined,
                          })
                        )
                      }
                      className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-xs"
                    />
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 5. WAVE 4 (V5.0.0) ITEM 5: TROOP 377F 2027 HMSR SUMMER CAMP READINESS COMMAND
// ============================================================================

export const Wave4HmsrSummerCampReadinessCard: React.FC<{
  state: FieldhouseState;
  onUpdateHmsrCamp: (updated: HmsrSummerCampState) => void;
  onUpdateWave4: (updated: Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateHmsrCamp, onUpdateWave4, onToast }) => {
  const model = useMemo(() => evaluateHmsrSummerCampReadiness(state), [state]);
  const w4 = useMemo(() => resolveWave4Operations(state), [state]);
  const hmsr = state.hmsrCamp;

  const updateDayCount = (
    day: HmsrCampDayId,
    field: 'registered21PlusCount' | 'female21PlusCount',
    delta: number
  ) => {
    const cur = w4.hmsrDailyAdultCoverage[day];
    const nextVal = Math.max(0, (cur[field] || 0) + delta);
    onUpdateWave4({
      ...w4,
      hmsrDailyAdultCoverage: {
        ...w4.hmsrDailyAdultCoverage,
        [day]: { ...cur, [field]: nextVal },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            v5.0 Wave 4 • 2027 HMSR Summer Camp Readiness &amp; Sun–Sat Adult Split-Shift Grid
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Tent className="h-4 w-4 text-emerald-400" />
            Hawk Mountain Summer Camp Coverage ({model.compactCoverageBadge})
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            Aggregate counts only — strictly zero youth PII • Checks Early-2027 GTSS overnight
            two-deep + female 21+ coverage across every day Sun–Sat.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildHmsrParentReadinessUpdateText(state));
            onToast('Copied Troop 377F HMSR Parent Readiness Update');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Parent Update
        </button>
      </div>

      {/* Deposit Tiers & AHMR Part C Physical Gap Counters */}
      <div className="grid gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
        {(
          [
            {
              label: 'Early-Bird Deposits',
              val: w4.hmsrPaidEarlyBirdCount,
              onDelta: (d: number) =>
                onUpdateWave4({
                  ...w4,
                  hmsrPaidEarlyBirdCount: Math.max(0, w4.hmsrPaidEarlyBirdCount + d),
                }),
            },
            {
              label: 'Regular Deposits',
              val: w4.hmsrPaidRegularCount,
              onDelta: (d: number) =>
                onUpdateWave4({
                  ...w4,
                  hmsrPaidRegularCount: Math.max(0, w4.hmsrPaidRegularCount + d),
                }),
            },
            {
              label: 'Campership Requests',
              val: w4.hmsrCampershipRequestedCount,
              onDelta: (d: number) =>
                onUpdateWave4({
                  ...w4,
                  hmsrCampershipRequestedCount: Math.max(0, w4.hmsrCampershipRequestedCount + d),
                }),
            },
            {
              label: `Part C Physicals (${model.youthPartCGap} due)`,
              val: hmsr.youthPartCPhysicalCount,
              onDelta: (d: number) =>
                onUpdateHmsrCamp({
                  ...hmsr,
                  youthPartCPhysicalCount: Math.max(0, hmsr.youthPartCPhysicalCount + d),
                }),
            },
          ] as const
        ).map((item) => (
          <div key={item.label} className="fieldhouse-subcard p-3 flex items-center justify-between">
            <div>
              <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
                {item.label}
              </div>
              <div className="text-base font-mono font-extrabold text-amber-200 mt-0.5">
                {item.val}
              </div>
            </div>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => item.onDelta(-1)}
                className="fh-btn-tonal h-7 w-7 inline-flex items-center justify-center rounded-lg"
              >
                <Minus className="h-3 w-3" />
              </button>
              <button
                type="button"
                onClick={() => item.onDelta(1)}
                className="fh-btn-primary h-7 w-7 inline-flex items-center justify-center rounded-lg"
              >
                <Plus className="h-3 w-3" />
              </button>
            </div>
          </div>
        ))}
      </div>

      {/* Sun-Sat Adult Two-Deep Split-Shift Matrix */}
      <div className="fieldhouse-subcard p-3.5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold">
            Sun–Sat Adult 21+ On-Site Coverage ({model.compliantDaysCount}/7 Days Compliant)
          </span>
          <button
            type="button"
            onClick={() =>
              onUpdateWave4({
                ...w4,
                hmsrFemaleYouthAttending: !w4.hmsrFemaleYouthAttending,
              })
            }
            className={`rounded-full px-3 py-1 text-[11px] font-extrabold transition ${
              w4.hmsrFemaleYouthAttending
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-300 border border-white/10'
            }`}
          >
            {w4.hmsrFemaleYouthAttending
              ? '✓ Female Scouts Attending (1+ Female 21+ Req Overnight)'
              : 'Female Scouts Attending: Off'}
          </button>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-2">
          {model.dailyCoverage.map((d) => (
            <div
              key={d.day}
              className={`rounded-xl p-2.5 border space-y-2 ${
                d.dayCompliant
                  ? 'bg-emerald-500/15 border-emerald-400/40'
                  : 'bg-black/30 border-amber-400/25'
              }`}
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-extrabold">{d.day}</span>
                {d.dayCompliant ? (
                  <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
                ) : (
                  <ShieldAlert className="h-3.5 w-3.5 text-amber-400" />
                )}
              </div>

              <div className="space-y-1">
                <div className="text-[10px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                  21+ Ldrs: <strong className="text-white">{d.registered21PlusCount}</strong>
                </div>
                <div className="flex gap-1">
                  <button
                    type="button"
                    onClick={() => updateDayCount(d.day, 'registered21PlusCount', -1)}
                    className="fh-btn-tonal flex-1 py-0.5 text-[11px] font-bold"
                  >
                    −
                  </button>
                  <button
                    type="button"
                    onClick={() => updateDayCount(d.day, 'registered21PlusCount', 1)}
                    className="fh-btn-primary flex-1 py-0.5 text-[11px] font-bold"
                  >
                    +
                  </button>
                </div>
              </div>

              {w4.hmsrFemaleYouthAttending && (
                <div className="space-y-1 pt-1 border-t border-white/10">
                  <div className="text-[10px] font-bold text-amber-200">
                    Fem 21+: <strong>{d.female21PlusCount}</strong>
                  </div>
                  <div className="flex gap-1">
                    <button
                      type="button"
                      onClick={() => updateDayCount(d.day, 'female21PlusCount', -1)}
                      className="fh-btn-tonal flex-1 py-0.5 text-[11px] font-bold"
                    >
                      −
                    </button>
                    <button
                      type="button"
                      onClick={() => updateDayCount(d.day, 'female21PlusCount', 1)}
                      className="fh-btn-tonal flex-1 py-0.5 text-[11px] font-bold text-amber-300"
                    >
                      +
                    </button>
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 6. WAVE 4 (V5.0.0) ITEM 6: JAN 1, 2027 ADVANCEMENT GRANDFATHERING & GTSS REFEREE
// ============================================================================

export const Wave4Jan2027AdvancementRefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [scenarioId, setScenarioId] = useState<Policy2027RefereeScenarioId>(
    'rank-underway-before-jan1'
  );
  const ruling = useMemo(() => getPolicy2027RefereeRuling(scenarioId), [scenarioId]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            v5.0 Wave 4 • Jan 1, 2027 Advancement Grandfathering &amp; GTSS Field Referee
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Scale className="h-4 w-4 text-amber-400" />
            Instant Citation &amp; Parent / Key-3 Policy Explanation Generator
          </h3>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(`${ruling.shareableExplanation}\nCitation: ${ruling.citation}`);
            onToast(`Copied "${ruling.shortTitle}" ruling & citation`);
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <Gavel className="h-3.5 w-3.5" />
          Copy Ruling &amp; Citation
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {POLICY_2027_REFEREE_RULINGS.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setScenarioId(item.id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              scenarioId === item.id
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {item.shortTitle}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 space-y-3 border border-emerald-400/30">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="rounded-full bg-emerald-500/20 px-3 py-1 text-xs font-extrabold text-emerald-300">
            {ruling.verdictBadge}
          </span>
          <span className="text-[11px] font-bold text-amber-300">{ruling.citation}</span>
        </div>

        <p className="text-xs leading-relaxed font-semibold">{ruling.rulingSummary}</p>

        <ul className="space-y-1.5 text-xs">
          {ruling.actionBullets.map((b, idx) => (
            <li key={idx} className="flex items-start gap-2">
              <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400 mt-0.5 shrink-0" />
              <span style={{ color: 'var(--fh-ink-muted)' }}>{b}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
};
