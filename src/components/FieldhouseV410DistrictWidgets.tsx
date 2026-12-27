import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  Check,
  CheckCircle2,
  Compass,
  Copy,
  Download,
  Flame,
  HeartHandshake,
  Mic,
  Play,
  Plus,
  Radio,
  RotateCcw,
  Search,
  Send,
  Sparkles,
  Tent,
  Trash2,
  Users,
  Video,
} from 'lucide-react';
import {
  AwardNominationTrack,
  DistrictActivityCard,
  DistrictOpsV410State,
  FieldhouseState,
  FrontierUnitModelTag,
  RtPresenterStatus,
  VolunteerRecognitionSpotEntry,
} from '../types';
import {
  buildAolAndFamilyMatchSheetText,
  buildHybridFacebookLiveStreamPost,
  buildQuickUcRelayText,
  buildSpringProgramPromoBlurb,
  buildTroop377WelcomePocketHtml,
  buildTroop377WelcomeText,
  buildUnitSpotlightPromptText,
  buildVolunteerNominationPacketText,
  computeCommissionerCoverageGroups,
  computeFrontierRollCallMetrics,
  createScoutQuestActivityCard,
  formatFrontierRollCallForAndy,
  FRONTIER_COMMISSIONER_ROSTER,
  FRONTIER_DISTRICT_44_UNITS,
  getResolvedFrontier44Units,
  HYBRID_RT_STREAM_CHECKLIST,
  resolveDistrictOpsV410,
  SpringPromoKind,
  TROOP_377_ORIENTATION_ITEMS,
} from '../utils/v410DistrictSuite';

async function copyTextSafe(text: string): Promise<boolean> {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    return false;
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
// 1. FRONTIER DISTRICT (05) 44-UNIT MASTER DIRECTORY, RT ROLL-CALL & MATCHMAKER
// ============================================================================

interface Frontier44UnitMasterDirectoryCardProps {
  state: FieldhouseState;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onQueuePatrolForEvent: (patrolLabel: string) => void;
  onToast: (msg: string) => void;
}

export const Frontier44UnitMasterDirectoryCard: React.FC<
  Frontier44UnitMasterDirectoryCardProps
> = ({ state, onUpdateV410, onQueuePatrolForEvent, onToast }) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const resolvedUnits = useMemo(() => getResolvedFrontier44Units(state), [state]);
  const metrics = useMemo(() => computeFrontierRollCallMetrics(v410), [v410]);

  const [subMode, setSubMode] = useState<'rollcall' | 'matchmaker'>('rollcall');
  const [filterPill, setFilterPill] = useState<
    'all' | 'packs' | 'troops' | 'present' | 'missing3' | 'my6'
  >('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [monthStamp, setMonthStamp] = useState(() =>
    (state.roundtable.nextMeetingDate || new Date().toISOString()).slice(0, 7)
  );
  const [editingUnitCode, setEditingUnitCode] = useState<string | null>(null);
  const [editCorridor, setEditCorridor] = useState('');
  const [editNight, setEditNight] = useState('');

  // Matchmaker filters
  const [matchProgram, setMatchProgram] = useState<'All' | 'Pack' | 'Troop'>('Troop');
  const [matchModel, setMatchModel] = useState<'All' | FrontierUnitModelTag>('All');
  const [familyNeedNote, setFamilyNeedNote] = useState(
    'Spring Arrow of Light Bridging / Schedule Fit'
  );

  const presentSet = useMemo(() => new Set(v410.rtPresentUnitCodes), [v410.rtPresentUnitCodes]);
  const missingSet = useMemo(
    () => new Set(metrics.missingThreePlusMonthsCodes),
    [metrics.missingThreePlusMonthsCodes]
  );

  const filteredDirectory = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return resolvedUnits.filter((u) => {
      if (filterPill === 'packs' && u.program !== 'Pack') return false;
      if (filterPill === 'troops' && u.program !== 'Troop') return false;
      if (filterPill === 'present' && !presentSet.has(u.unitCode)) return false;
      if (filterPill === 'missing3' && !missingSet.has(u.unitCode)) return false;
      if (filterPill === 'my6' && !u.isChadsAssignedSix) return false;
      if (!q) return true;
      return (
        u.displayLabel.toLowerCase().includes(q) ||
        u.designation.toLowerCase().includes(q) ||
        u.corridorNote.toLowerCase().includes(q) ||
        u.assignedUc.toLowerCase().includes(q) ||
        u.modelTag.toLowerCase().includes(q)
      );
    });
  }, [resolvedUnits, filterPill, presentSet, missingSet, searchQuery]);

  const filteredMatchUnits = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return resolvedUnits.filter((u) => {
      if (matchProgram !== 'All' && u.program !== matchProgram) return false;
      if (matchModel !== 'All' && u.modelTag !== matchModel) return false;
      if (!q) return true;
      return (
        u.displayLabel.toLowerCase().includes(q) ||
        u.corridorNote.toLowerCase().includes(q) ||
        u.meetingNightNote.toLowerCase().includes(q)
      );
    });
  }, [resolvedUnits, matchProgram, matchModel, searchQuery]);

  const toggleUnitPresent = (unitCode: string) => {
    const exists = presentSet.has(unitCode);
    const next = exists
      ? v410.rtPresentUnitCodes.filter((c) => c !== unitCode)
      : [...v410.rtPresentUnitCodes, unitCode];
    onUpdateV410({
      ...v410,
      rtPresentUnitCodes: next,
    });
  };

  const handleSaveMonthRollCall = () => {
    const cleanMonth = monthStamp.trim() || new Date().toISOString().slice(0, 7);
    onUpdateV410({
      ...v410,
      rtAttendanceHistoryByMonth: {
        ...v410.rtAttendanceHistoryByMonth,
        [cleanMonth]: [...v410.rtPresentUnitCodes],
      },
    });
    onToast(
      `Saved ${cleanMonth} Roundtable roll-call (${v410.rtPresentUnitCodes.length}/44 Frontier units)`
    );
  };

  const toggleMatchSelection = (unitCode: string) => {
    const cur = v410.selectedMatchUnitCodes;
    if (cur.includes(unitCode)) {
      onUpdateV410({
        ...v410,
        selectedMatchUnitCodes: cur.filter((c) => c !== unitCode),
      });
      return;
    }
    if (cur.length >= 3) {
      onToast('Up to 3 units fit on a family visit card — tap one to swap');
      return;
    }
    onUpdateV410({
      ...v410,
      selectedMatchUnitCodes: [...cur, unitCode],
    });
  };

  return (
    <section
      id="v410-frontier-44-directory"
      className="fieldhouse-card p-5 sm:p-6 space-y-5"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="fh-pill fh-pill-gold">Frontier District 05 Roster</span>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              18 Packs • 26 Troops &amp; 0022
            </span>
          </div>
          <h3 className="text-base sm:text-lg font-extrabold flex items-center gap-2">
            <Compass className="h-5 w-5 text-amber-400 shrink-0" />
            <span>Frontier 44-Unit Directory, RT Roll-Call &amp; AOL Matchmaker</span>
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Official Frontier District roster (`101F`–`597F` &amp; `0022`) for Oley Roundtable check-in,
            event patrol dispatch, and AOL/relocation unit referrals (zero youth PII).
          </p>
        </div>

        <div className="flex items-center gap-1.5 rounded-full p-1" style={{ backgroundColor: 'var(--fh-surface-low)' }}>
          <button
            type="button"
            onClick={() => setSubMode('rollcall')}
            className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
              subMode === 'rollcall' ? 'fh-btn-primary' : 'opacity-75 hover:opacity-100'
            }`}
          >
            RT Roll-Call (44)
          </button>
          <button
            type="button"
            onClick={() => setSubMode('matchmaker')}
            className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
              subMode === 'matchmaker' ? 'fh-btn-primary' : 'opacity-75 hover:opacity-100'
            }`}
          >
            AOL Matchmaker
          </button>
        </div>
      </div>

      {/* Live Representation Bar */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-low)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs font-bold">
          <span>
            Tonight’s Oley RT Representation:{' '}
            <strong className="text-amber-300">
              {metrics.presentCount}/{metrics.totalUnits} ({metrics.representationPct}%)
            </strong>
          </span>
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Packs {metrics.presentPacksCount}/{metrics.totalPacks} ({metrics.packsPct}%) • Troops &amp;
            0022 {metrics.presentTroopsCount}/{metrics.totalTroops} ({metrics.troopsPct}%)
          </span>
        </div>
        <div className="h-2.5 w-full overflow-hidden rounded-full bg-black/30">
          <div
            className="h-full rounded-full transition-all duration-300"
            style={{
              width: `${Math.min(100, metrics.representationPct)}%`,
              background: 'linear-gradient(90deg, #d97706, #34d399)',
            }}
          />
        </div>

        <div className="flex flex-wrap items-center gap-2 pt-1">
          <input
            type="month"
            aria-label="Roundtable Month Stamp"
            value={monthStamp}
            onChange={(e) => setMonthStamp(e.target.value)}
            className="fh-input h-9 rounded-xl px-3 text-xs font-bold"
          />
          <button
            type="button"
            onClick={handleSaveMonthRollCall}
            className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
          >
            <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400" />
            Save Month Roll-Call
          </button>
          <button
            type="button"
            onClick={async () => {
              const summary = formatFrontierRollCallForAndy(state, monthStamp);
              const ok = await copyTextSafe(summary);
              onToast(ok ? 'Copied 44-unit RT Roll-Call summary for Andy Rimby' : 'Clipboard unavailable');
            }}
            className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
          >
            <Copy className="h-3.5 w-3.5" />
            Copy Summary for Andy
          </button>
          {v410.rtPresentUnitCodes.length > 0 && (
            <button
              type="button"
              onClick={() => onUpdateV410({ ...v410, rtPresentUnitCodes: [] })}
              className="h-9 rounded-xl px-3 text-xs font-bold opacity-70 hover:opacity-100"
            >
              Clear Tonight
            </button>
          )}
        </div>
      </div>

      {/* Search Box */}
      <div className="relative">
        <Search
          className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 opacity-60"
        />
        <input
          type="text"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Search 44 Frontier units by number (e.g. 307F, 377F, 529B, 0022), UC, or corridor..."
          className="fh-input h-10 w-full rounded-xl pl-10 pr-3 text-xs"
        />
      </div>

      {subMode === 'rollcall' ? (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-1.5">
            {(
              [
                ['all', `All (${metrics.totalUnits})`],
                ['packs', `Packs (${metrics.totalPacks})`],
                ['troops', `Troops & 0022 (${metrics.totalTroops})`],
                ['present', `Checked In (${metrics.presentCount})`],
                ['missing3', `Missing 3+ Mos (${metrics.missingThreePlusMonthsCodes.length})`],
                ['my6', 'My 6 Units'],
              ] as const
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                onClick={() => setFilterPill(id)}
                className={`rounded-full px-3 py-1.5 text-xs font-extrabold transition ${
                  filterPill === id ? 'fh-btn-primary' : 'fh-btn-secondary opacity-80'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5 max-h-[430px] overflow-y-auto pr-1">
            {filteredDirectory.map((u) => {
              const checkedIn = presentSet.has(u.unitCode);
              const missing3 = missingSet.has(u.unitCode);
              const isEditing = editingUnitCode === u.unitCode;

              return (
                <div
                  key={u.unitCode}
                  className="rounded-2xl p-3 space-y-2 transition"
                  style={{
                    backgroundColor: checkedIn
                      ? 'rgba(16, 185, 129, 0.14)'
                      : 'var(--fh-surface-low)',
                    border: checkedIn
                      ? '1px solid rgba(52, 211, 153, 0.45)'
                      : missing3
                        ? '1px solid rgba(251, 191, 36, 0.45)'
                        : '1px solid var(--fh-outline)',
                  }}
                >
                  <div className="flex items-start justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => toggleUnitPresent(u.unitCode)}
                      className="flex items-center gap-2 text-left min-w-0 flex-1"
                    >
                      <span
                        className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-md text-[11px] font-extrabold ${
                          checkedIn
                            ? 'bg-emerald-500 text-slate-950'
                            : 'border border-white/25'
                        }`}
                      >
                        {checkedIn ? <Check className="h-3.5 w-3.5" /> : null}
                      </span>
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="text-xs font-extrabold truncate">{u.displayLabel}</span>
                          <span className="rounded-full px-1.5 py-0.5 text-[10px] font-bold bg-black/25">
                            {u.modelTag}
                          </span>
                          {u.isChadsAssignedSix && (
                            <span className="rounded-full px-1.5 py-0.5 text-[10px] font-extrabold bg-amber-500/25 text-amber-300">
                              My UC
                            </span>
                          )}
                          {u.isTroop377Home && (
                            <span className="rounded-full px-1.5 py-0.5 text-[10px] font-extrabold bg-emerald-500/25 text-emerald-300">
                              Home ASM
                            </span>
                          )}
                        </div>
                        <p
                          className="truncate text-[11px]"
                          style={{ color: 'var(--fh-ink-muted)' }}
                        >
                          UC: {u.assignedUc} • {u.corridorNote}
                        </p>
                      </div>
                    </button>

                    <div className="flex items-center gap-1 shrink-0">
                      {u.program === 'Troop' && (
                        <button
                          type="button"
                          title="Queue unit patrol for Klondike / First Aid Meet / Scout Quest"
                          onClick={() => {
                            onQueuePatrolForEvent(`${u.displayLabel} • Patrol`);
                            onToast(`Queued ${u.displayLabel} in Event Patrol Dispatch`);
                          }}
                          className="rounded-lg px-2 py-1 text-[10px] font-extrabold bg-amber-500/20 text-amber-300 hover:bg-amber-500/30"
                        >
                          +Patrol
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => {
                          if (isEditing) {
                            setEditingUnitCode(null);
                          } else {
                            setEditingUnitCode(u.unitCode);
                            setEditCorridor(u.corridorNote);
                            setEditNight(
                              u.meetingNightNote === 'Set meeting night' ? '' : u.meetingNightNote
                            );
                          }
                        }}
                        className="rounded-lg px-2 py-1 text-[10px] font-bold opacity-70 hover:opacity-100"
                      >
                        {isEditing ? 'Close' : 'Info'}
                      </button>
                    </div>
                  </div>

                  {missing3 && (
                    <p className="text-[10px] font-bold text-amber-300">
                      Absent 3+ logged Roundtables — good candidate for friendly UC check-in
                    </p>
                  )}

                  {isEditing && (
                    <div className="space-y-1.5 pt-1 border-t border-white/10">
                      <input
                        type="text"
                        value={editCorridor}
                        onChange={(e) => setEditCorridor(e.target.value)}
                        placeholder="Town / Charter corridor (e.g. Oley, Birdsboro, Boyertown)"
                        className="fh-input h-8 w-full rounded-lg px-2.5 text-[11px]"
                      />
                      <div className="flex gap-1.5">
                        <input
                          type="text"
                          value={editNight}
                          onChange={(e) => setEditNight(e.target.value)}
                          placeholder="Meeting night (e.g. Tuesdays 7:00 PM)"
                          className="fh-input h-8 flex-1 rounded-lg px-2.5 text-[11px]"
                        />
                        <button
                          type="button"
                          onClick={() => {
                            const prevOv = v410.unitMetaOverrides[u.unitCode] || {};
                            onUpdateV410({
                              ...v410,
                              unitMetaOverrides: {
                                ...v410.unitMetaOverrides,
                                [u.unitCode]: {
                                  ...prevOv,
                                  corridorNote: editCorridor.trim(),
                                  meetingNightNote: editNight.trim(),
                                },
                              },
                            });
                            setEditingUnitCode(null);
                            onToast(`Updated ${u.displayLabel} directory info`);
                          }}
                          className="fh-btn-primary h-8 px-3 text-[11px] font-extrabold"
                        >
                          Save
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      ) : (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center gap-2">
            {(['All', 'Troop', 'Pack'] as const).map((prog) => (
              <button
                key={prog}
                type="button"
                onClick={() => setMatchProgram(prog)}
                className={`rounded-full px-3 py-1.5 text-xs font-extrabold ${
                  matchProgram === prog ? 'fh-btn-primary' : 'fh-btn-secondary'
                }`}
              >
                {prog === 'All' ? 'All Programs (44)' : prog === 'Troop' ? 'Troops & 0022 (26)' : 'Packs (18)'}
              </button>
            ))}
            {(['All', 'Family (F)', 'Boys (B)', 'Girls (G)', 'Crew / 0022'] as const).map((mTag) => (
              <button
                key={mTag}
                type="button"
                onClick={() => setMatchModel(mTag)}
                className={`rounded-full px-3 py-1.5 text-xs font-bold ${
                  matchModel === mTag ? 'bg-amber-500 text-slate-950 font-extrabold' : 'fh-btn-secondary opacity-80'
                }`}
              >
                {mTag === 'All' ? 'Any Model' : mTag}
              </button>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <input
              type="text"
              value={familyNeedNote}
              onChange={(e) => setFamilyNeedNote(e.target.value)}
              placeholder="Referral context (no youth PII — e.g. Spring AOL Bridging / Thursday conflict)"
              className="fh-input h-9 flex-1 min-w-[220px] rounded-xl px-3 text-xs"
            />
            <button
              type="button"
              onClick={async () => {
                const txt = buildAolAndFamilyMatchSheetText(
                  resolvedUnits,
                  v410.selectedMatchUnitCodes,
                  familyNeedNote
                );
                const ok = await copyTextSafe(txt);
                onToast(
                  ok
                    ? `Copied ${v410.selectedMatchUnitCodes.length}-unit family visit card`
                    : 'Clipboard unavailable'
                );
              }}
              className="fh-btn-primary h-9 px-4 text-xs font-extrabold inline-flex items-center gap-1.5"
            >
              <Copy className="h-3.5 w-3.5" />
              Copy 3-Unit Visit Sheet ({v410.selectedMatchUnitCodes.length}/3)
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5 max-h-[340px] overflow-y-auto pr-1">
            {filteredMatchUnits.map((u) => {
              const picked = v410.selectedMatchUnitCodes.includes(u.unitCode);
              return (
                <button
                  key={u.unitCode}
                  type="button"
                  onClick={() => toggleMatchSelection(u.unitCode)}
                  className="rounded-2xl p-3 text-left transition space-y-1"
                  style={{
                    backgroundColor: picked ? 'rgba(245, 158, 11, 0.16)' : 'var(--fh-surface-low)',
                    border: picked
                      ? '1px solid rgba(251, 191, 36, 0.6)'
                      : '1px solid var(--fh-outline)',
                  }}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-extrabold">{u.displayLabel}</span>
                    <span className="rounded-full px-2 py-0.5 text-[10px] font-extrabold bg-black/25">
                      {picked ? '✓ Selected' : u.modelTag}
                    </span>
                  </div>
                  <p className="text-[11px] truncate" style={{ color: 'var(--fh-ink-muted)' }}>
                    {u.corridorNote}
                  </p>
                  <p className="text-[10px] font-bold opacity-80">{u.meetingNightNote}</p>
                </button>
              );
            })}
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 2. HYBRID ROUNDTABLE PRODUCER & 3-MINUTE UNIT SPOTLIGHT DECK
// ============================================================================

interface HybridRoundtableProducerCardProps {
  state: FieldhouseState;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onToast: (msg: string) => void;
}

export const HybridRoundtableProducerCard: React.FC<HybridRoundtableProducerCardProps> = ({
  state,
  onUpdateV410,
  onToast,
}) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const [spotlightRemainingSec, setSpotlightRemainingSec] = useState(180);
  const [spotlightRunning, setSpotlightRunning] = useState(false);
  const [newMonth, setNewMonth] = useState('');
  const [newTopic, setNewTopic] = useState('');
  const [newPresenter, setNewPresenter] = useState('');

  useEffect(() => {
    if (!spotlightRunning) return;
    const t = setInterval(() => {
      setSpotlightRemainingSec((prev) => {
        if (prev <= 1) {
          setSpotlightRunning(false);
          onToast('3-Minute Unit Spotlight time complete!');
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(t);
  }, [spotlightRunning, onToast]);

  const checkedStreamCount = HYBRID_RT_STREAM_CHECKLIST.filter(
    (i) => v410.hybridStreamChecks[i.id]
  ).length;

  const selectedSpotlightLabel =
    FRONTIER_DISTRICT_44_UNITS.find((u) => u.unitCode === v410.spotlightUnitCode)?.displayLabel ||
    v410.spotlightUnitCode;

  const mm = String(Math.floor(spotlightRemainingSec / 60)).padStart(2, '0');
  const ss = String(spotlightRemainingSec % 60).padStart(2, '0');

  const cyclePresenterStatus = (id: string) => {
    const order: RtPresenterStatus[] = ['Confirmed', 'Invited', 'Needs Lead'];
    onUpdateV410({
      ...v410,
      rtPresenterPipeline: v410.rtPresenterPipeline.map((slot) => {
        if (slot.id !== id) return slot;
        const nextStatus = order[(order.indexOf(slot.status) + 1) % order.length];
        return { ...slot, status: nextStatus };
      }),
    });
  };

  return (
    <section id="v410-hybrid-rt-producer" className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="fh-pill fh-pill-sage">Oley Hybrid Stream</span>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Pre-Flight {checkedStreamCount}/{HYBRID_RT_STREAM_CHECKLIST.length}
            </span>
          </div>
          <h3 className="text-base sm:text-lg font-extrabold flex items-center gap-2">
            <Video className="h-5 w-5 text-emerald-400 shrink-0" />
            <span>Hybrid Facebook Live Producer &amp; 3-Minute Unit Spotlight</span>
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Christ Lutheran Oley stream tech check, 3-minute featured unit spotlight stage timer,
            and quarterly guest presenter pipeline.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            const post = buildHybridFacebookLiveStreamPost(state);
            const ok = await copyTextSafe(post);
            onToast(ok ? 'Copied Facebook Live Roundtable stream post' : 'Clipboard unavailable');
          }}
          className="fh-btn-primary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
        >
          <Radio className="h-3.5 w-3.5" />
          Copy FB Live Stream Post
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        {/* Left: Hybrid Pre-Flight Checklist */}
        <div
          className="rounded-2xl p-4 space-y-2.5"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
            Christ Lutheran Oley Stream &amp; Room Pre-Flight
          </div>
          {HYBRID_RT_STREAM_CHECKLIST.map((item) => {
            const done = Boolean(v410.hybridStreamChecks[item.id]);
            return (
              <button
                key={item.id}
                type="button"
                onClick={() =>
                  onUpdateV410({
                    ...v410,
                    hybridStreamChecks: {
                      ...v410.hybridStreamChecks,
                      [item.id]: !done,
                    },
                  })
                }
                className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-xs transition hover:bg-white/5"
              >
                <span
                  className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-md ${
                    done ? 'bg-emerald-500 text-slate-950' : 'border border-white/25'
                  }`}
                >
                  {done ? <Check className="h-3.5 w-3.5" /> : null}
                </span>
                <span className={done ? 'line-through opacity-65' : 'font-semibold'}>
                  {item.label}
                </span>
              </button>
            );
          })}
        </div>

        {/* Right: 3-Minute Unit Spotlight & Timer */}
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
              3-Minute Unit Highlight Stage Deck
            </span>
            <span className="font-mono text-base font-extrabold text-emerald-300">
              {mm}:{ss}
            </span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
            <select
              aria-label="Featured Frontier Unit"
              value={v410.spotlightUnitCode}
              onChange={(e) =>
                onUpdateV410({
                  ...v410,
                  spotlightUnitCode: e.target.value,
                })
              }
              className="fh-input h-9 rounded-xl px-3 text-xs font-bold"
            >
              {FRONTIER_DISTRICT_44_UNITS.map((u) => (
                <option key={u.unitCode} value={u.unitCode}>
                  {u.displayLabel} ({u.modelTag})
                </option>
              ))}
            </select>

            <input
              type="text"
              value={v410.spotlightWinNote}
              onChange={(e) =>
                onUpdateV410({
                  ...v410,
                  spotlightWinNote: e.target.value,
                })
              }
              placeholder="Featured win / outing highlight..."
              className="fh-input h-9 rounded-xl px-3 text-xs"
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => setSpotlightRunning((r) => !r)}
              className="fh-btn-primary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
            >
              <Play className="h-3.5 w-3.5" />
              {spotlightRunning ? 'Pause 3:00 Timer' : 'Start 3:00 Spotlight'}
            </button>
            <button
              type="button"
              onClick={() => {
                setSpotlightRunning(false);
                setSpotlightRemainingSec(180);
              }}
              className="fh-btn-secondary h-9 px-3 text-xs font-bold inline-flex items-center gap-1"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Reset
            </button>
            <button
              type="button"
              onClick={async () => {
                const prompt = buildUnitSpotlightPromptText(
                  selectedSpotlightLabel,
                  state.roundtable.nextMeetingDate
                );
                const ok = await copyTextSafe(prompt);
                onToast(ok ? `Copied 3-question prompt for ${selectedSpotlightLabel}` : 'Clipboard unavailable');
              }}
              className="fh-btn-secondary h-9 px-3 text-xs font-extrabold inline-flex items-center gap-1.5"
            >
              <Mic className="h-3.5 w-3.5 text-amber-300" />
              Copy Leader Prompt
            </button>
          </div>
        </div>
      </div>

      {/* Quarterly Guest Presenter Pipeline */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-low)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
          Quarterly RT Staff &amp; Guest Presenter Lineup
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {v410.rtPresenterPipeline.map((slot) => (
            <div
              key={slot.id}
              className="rounded-xl p-3 flex items-start justify-between gap-2 bg-black/20"
            >
              <div className="min-w-0 space-y-0.5">
                <div className="flex items-center gap-2">
                  <span className="text-xs font-extrabold text-amber-300">{slot.monthLabel}</span>
                  <button
                    type="button"
                    onClick={() => cyclePresenterStatus(slot.id)}
                    className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                      slot.status === 'Confirmed'
                        ? 'bg-emerald-500/25 text-emerald-300'
                        : slot.status === 'Invited'
                          ? 'bg-amber-500/25 text-amber-300'
                          : 'bg-rose-500/25 text-rose-300'
                    }`}
                  >
                    {slot.status}
                  </button>
                </div>
                <p className="text-xs font-bold">{slot.topicTitle}</p>
                <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Speaker: {slot.presenterName} • Lead: {slot.rtStaffLead}
                </p>
              </div>
              <button
                type="button"
                aria-label={`Remove ${slot.monthLabel}`}
                onClick={() =>
                  onUpdateV410({
                    ...v410,
                    rtPresenterPipeline: v410.rtPresenterPipeline.filter((s) => s.id !== slot.id),
                  })
                }
                className="opacity-50 hover:opacity-100 p-1"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          ))}
        </div>

        <div className="flex flex-wrap gap-2 pt-1">
          <input
            type="text"
            value={newMonth}
            onChange={(e) => setNewMonth(e.target.value)}
            placeholder="Month (e.g. May 2027)"
            className="fh-input h-8 w-28 rounded-lg px-2.5 text-xs"
          />
          <input
            type="text"
            value={newTopic}
            onChange={(e) => setNewTopic(e.target.value)}
            placeholder="Breakout / Guest topic..."
            className="fh-input h-8 flex-1 min-w-[160px] rounded-lg px-2.5 text-xs"
          />
          <input
            type="text"
            value={newPresenter}
            onChange={(e) => setNewPresenter(e.target.value)}
            placeholder="Guest speaker / RT lead"
            className="fh-input h-8 w-44 rounded-lg px-2.5 text-xs"
          />
          <button
            type="button"
            onClick={() => {
              if (!newMonth.trim() || !newTopic.trim()) return;
              onUpdateV410({
                ...v410,
                rtPresenterPipeline: [
                  ...v410.rtPresenterPipeline,
                  {
                    id: `rtp-${Date.now()}`,
                    monthLabel: newMonth.trim(),
                    topicTitle: newTopic.trim(),
                    presenterName: newPresenter.trim() || 'Guest Presenter TBD',
                    rtStaffLead: 'Chad Geist',
                    status: 'Invited',
                  },
                ],
              });
              setNewMonth('');
              setNewTopic('');
              setNewPresenter('');
              onToast('Added month to RT Guest Presenter pipeline');
            }}
            className="fh-btn-secondary h-8 px-3 text-xs font-extrabold inline-flex items-center gap-1"
          >
            <Plus className="h-3.5 w-3.5" />
            Add Slot
          </button>
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 3. SCOUT QUEST (FLEETWOOD PARK) & SPRING TRAINING / DAY CAMP COMMAND PACK
// ============================================================================

interface ScoutQuestAndSpringCommandCardProps {
  state: FieldhouseState;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onEnsureScoutQuestActivity: (card: DistrictActivityCard) => void;
  onToast: (msg: string) => void;
}

export const ScoutQuestAndSpringCommandCard: React.FC<ScoutQuestAndSpringCommandCardProps> = ({
  state,
  onUpdateV410,
  onEnsureScoutQuestActivity,
  onToast,
}) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const troops = useMemo(
    () => FRONTIER_DISTRICT_44_UNITS.filter((u) => u.program === 'Troop'),
    []
  );
  const packs = useMemo(
    () => FRONTIER_DISTRICT_44_UNITS.filter((u) => u.program === 'Pack'),
    []
  );

  const hasScoutQuestCard = state.districtActivities.some(
    (a) =>
      a.id === 'act-frontier-scout-quest-2027' ||
      a.title.toLowerCase().includes('scout quest')
  );

  const toggleStationHost = (code: string) => {
    const exists = v410.scoutQuestStationHostCodes.includes(code);
    onUpdateV410({
      ...v410,
      scoutQuestStationHostCodes: exists
        ? v410.scoutQuestStationHostCodes.filter((c) => c !== code)
        : [...v410.scoutQuestStationHostCodes, code],
    });
  };

  const toggleAolPack = (code: string) => {
    const exists = v410.scoutQuestAolPackCodes.includes(code);
    onUpdateV410({
      ...v410,
      scoutQuestAolPackCodes: exists
        ? v410.scoutQuestAolPackCodes.filter((c) => c !== code)
        : [...v410.scoutQuestAolPackCodes, code],
    });
  };

  const copyPromo = async (kind: SpringPromoKind, label: string) => {
    const blurb = buildSpringProgramPromoBlurb(kind, v410);
    const ok = await copyTextSafe(blurb);
    onToast(ok ? `Copied ${label} announcement blurb` : 'Clipboard unavailable');
  };

  return (
    <section id="v410-scout-quest-spring" className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="fh-pill fh-pill-gold">Spring District Activities</span>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Fleetwood Park • IOLS/BALOO • Daniel Boone Day Camp
            </span>
          </div>
          <h3 className="text-base sm:text-lg font-extrabold flex items-center gap-2">
            <Tent className="h-5 w-5 text-amber-400 shrink-0" />
            <span>&ldquo;Scout Quest&rdquo; (Fleetwood Park) &amp; Spring Training Command Pack</span>
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Track Frontier Troop career-station hosts, feeder Pack AOL invitations, and 1-tap spring
            announcements with Al Tomaselli, Andrew Heizmann &amp; Randy Harders.
          </p>
        </div>

        {!hasScoutQuestCard && (
          <button
            type="button"
            onClick={() => {
              onEnsureScoutQuestActivity(createScoutQuestActivityCard());
              onToast('Added Frontier Scout Quest (Fleetwood Park) to Activities Board');
            }}
            className="fh-btn-primary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
          >
            <Plus className="h-3.5 w-3.5" />
            Add Scout Quest to Kanban
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div
          className="rounded-2xl p-4 space-y-2.5"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div className="flex items-center justify-between text-xs font-extrabold">
            <span className="text-amber-300">
              Scout Quest Station Host Troops ({v410.scoutQuestStationHostCodes.length}/26)
            </span>
            <span style={{ color: 'var(--fh-ink-muted)' }}>Tap Troops hosting a station</span>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {troops.map((t) => {
              const active = v410.scoutQuestStationHostCodes.includes(t.unitCode);
              return (
                <button
                  key={t.unitCode}
                  type="button"
                  onClick={() => toggleStationHost(t.unitCode)}
                  className={`rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
                    active ? 'bg-amber-500 text-slate-950' : 'bg-black/25 opacity-75 hover:opacity-100'
                  }`}
                >
                  {t.designation}
                </button>
              );
            })}
          </div>
        </div>

        <div
          className="rounded-2xl p-4 space-y-2.5"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div className="flex items-center justify-between text-xs font-extrabold">
            <span className="text-emerald-300">
              AOL Guest Packs Invited ({v410.scoutQuestAolPackCodes.length}/18)
            </span>
            <span style={{ color: 'var(--fh-ink-muted)' }}>Tap Packs bringing AOL dens</span>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {packs.map((p) => {
              const active = v410.scoutQuestAolPackCodes.includes(p.unitCode);
              return (
                <button
                  key={p.unitCode}
                  type="button"
                  onClick={() => toggleAolPack(p.unitCode)}
                  className={`rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
                    active
                      ? 'bg-emerald-500 text-slate-950'
                      : 'bg-black/25 opacity-75 hover:opacity-100'
                  }`}
                >
                  {p.designation}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => copyPromo('scout-quest', 'Scout Quest (Fleetwood Park)')}
          className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
        >
          <Copy className="h-3.5 w-3.5 text-amber-300" />
          Copy Scout Quest Promo
        </button>
        <button
          type="button"
          onClick={() => copyPromo('iols-baloo', 'Spring IOLS & BALOO')}
          className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
        >
          <Copy className="h-3.5 w-3.5 text-emerald-300" />
          Copy IOLS / BALOO Blurb (Andrew Heizmann)
        </button>
        <button
          type="button"
          onClick={() => copyPromo('daniel-boone-camp', 'Daniel Boone Cub Day Camp')}
          className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
        >
          <Copy className="h-3.5 w-3.5 text-sky-300" />
          Copy Daniel Boone Day Camp Blurb
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 4. COMMISSIONER CORPS COVERAGE MAP & 1-TAP UC RELAY (6:15 PM HUDDLE)
// ============================================================================

interface CommissionerCorpsCoverageAndRelayCardProps {
  state: FieldhouseState;
  senderName: string;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onToast: (msg: string) => void;
}

export const CommissionerCorpsCoverageAndRelayCard: React.FC<
  CommissionerCorpsCoverageAndRelayCardProps
> = ({ state, senderName, onUpdateV410, onToast }) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const resolvedUnits = useMemo(() => getResolvedFrontier44Units(state), [state]);
  const groups = useMemo(() => computeCommissionerCoverageGroups(resolvedUnits), [resolvedUnits]);

  const [relayUnitCode, setRelayUnitCode] = useState('P-101F');
  const [relayNote, setRelayNote] = useState('');
  const [assignUcTarget, setAssignUcTarget] = useState('Chad Geist');

  const selectedRelayUnit =
    resolvedUnits.find((u) => u.unitCode === relayUnitCode) || resolvedUnits[0];

  useEffect(() => {
    if (selectedRelayUnit) {
      setAssignUcTarget(selectedRelayUnit.assignedUc);
    }
  }, [selectedRelayUnit]);

  const assignedCount = resolvedUnits.filter((u) => u.assignedUc !== 'Unassigned / Open').length;

  return (
    <section id="v410-uc-coverage-relay" className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="fh-pill fh-pill-sage">6:15 PM Commissioner Staff</span>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              {assignedCount}/44 Mapped • {44 - assignedCount} Open
            </span>
          </div>
          <h3 className="text-base sm:text-lg font-extrabold flex items-center gap-2">
            <HeartHandshake className="h-5 w-5 text-amber-400 shrink-0" />
            <span>Frontier Commissioner Corps Coverage Map &amp; 1-Tap UC Relay</span>
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            See unit assignments across all 44 Frontier units and relay quick Roundtable/event
            touchpoints to another Unit Commissioner in one tap.
          </p>
        </div>
      </div>

      {/* Coverage Buckets */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
        {groups.map((grp) => {
          const isOpenBucket = grp.commissionerName === 'Unassigned / Open';
          return (
            <div
              key={grp.commissionerName}
              className="rounded-2xl p-3.5 space-y-2"
              style={{
                backgroundColor: 'var(--fh-surface-low)',
                border: isOpenBucket
                  ? '1px dashed rgba(251, 191, 36, 0.45)'
                  : '1px solid var(--fh-outline)',
              }}
            >
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-extrabold">{grp.commissionerName}</span>
                <span className="rounded-full px-2 py-0.5 text-[10px] font-extrabold bg-black/25 text-amber-300">
                  {grp.units.length} unit{grp.units.length === 1 ? '' : 's'}
                </span>
              </div>
              <div className="flex flex-wrap gap-1">
                {grp.units.map((u) => (
                  <button
                    key={u.unitCode}
                    type="button"
                    onClick={() => setRelayUnitCode(u.unitCode)}
                    className={`rounded-md px-1.5 py-0.5 text-[10px] font-bold transition ${
                      relayUnitCode === u.unitCode
                        ? 'bg-amber-500 text-slate-950 font-extrabold'
                        : 'bg-black/25 opacity-85 hover:opacity-100'
                    }`}
                  >
                    {u.program === 'Pack' ? `P-${u.designation}` : u.designation === '0022' ? '0022' : `T-${u.designation}`}
                  </button>
                ))}
              </div>
            </div>
          );
        })}
      </div>

      {/* Quick UC Assignment & Relay Box */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-low)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
          Quick UC Relay &amp; Assignment Editor
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
          <select
            aria-label="Select Frontier Unit for Relay"
            value={relayUnitCode}
            onChange={(e) => setRelayUnitCode(e.target.value)}
            className="fh-input h-9 rounded-xl px-3 text-xs font-bold"
          >
            {resolvedUnits.map((u) => (
              <option key={u.unitCode} value={u.unitCode}>
                {u.displayLabel} (UC: {u.assignedUc})
              </option>
            ))}
          </select>

          <select
            aria-label="Assigned Unit Commissioner"
            value={assignUcTarget}
            onChange={(e) => {
              const nextUc = e.target.value;
              setAssignUcTarget(nextUc);
              const prevOv = v410.unitMetaOverrides[relayUnitCode] || {};
              onUpdateV410({
                ...v410,
                unitMetaOverrides: {
                  ...v410.unitMetaOverrides,
                  [relayUnitCode]: {
                    ...prevOv,
                    assignedUc: nextUc,
                  },
                },
              });
              onToast(`Mapped ${selectedRelayUnit.displayLabel} → ${nextUc}`);
            }}
            className="fh-input h-9 rounded-xl px-3 text-xs font-bold"
          >
            {FRONTIER_COMMISSIONER_ROSTER.map((uc) => (
              <option key={uc} value={uc}>
                UC: {uc}
              </option>
            ))}
          </select>

          <button
            type="button"
            onClick={async () => {
              const msg = buildQuickUcRelayText(selectedRelayUnit, relayNote, senderName);
              const ok = await copyTextSafe(msg);
              onToast(
                ok
                  ? `Copied UC Relay handoff for ${selectedRelayUnit.displayLabel}`
                  : 'Clipboard unavailable'
              );
            }}
            className="fh-btn-primary h-9 px-3.5 text-xs font-extrabold inline-flex items-center justify-center gap-1.5"
          >
            <Send className="h-3.5 w-3.5" />
            Copy Relay to {selectedRelayUnit.assignedUc.split(' ')[0]}
          </button>
        </div>

        <input
          type="text"
          value={relayNote}
          onChange={(e) => setRelayNote(e.target.value)}
          placeholder={`Quick touchpoint for ${selectedRelayUnit.displayLabel} (e.g. "Cubmaster asked at RT about BALOO dates & spring day camp")...`}
          className="fh-input h-9 w-full rounded-xl px-3 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 5. FRONTIER VOLUNTEER RECOGNITION & AWARD SPOTTER (NOV 15 PIPELINE)
// ============================================================================

interface VolunteerRecognitionSpotterCardProps {
  state: FieldhouseState;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onToast: (msg: string) => void;
}

export const VolunteerRecognitionSpotterCard: React.FC<
  VolunteerRecognitionSpotterCardProps
> = ({ state, onUpdateV410, onToast }) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const [adultName, setAdultName] = useState('');
  const [unitCode, setUnitCode] = useState('P-307F');
  const [awardTrack, setAwardTrack] = useState<AwardNominationTrack>('Frontiersman Award');
  const [citationNote, setCitationNote] = useState('');

  // Personal Arrowhead / Commissioner Excellence live snapshot
  const currentYear = new Date().getFullYear();
  const unitsWith5PlusContacts = useMemo(() => {
    return state.units.filter((u) => {
      const count = state.contacts.filter(
        (c) => c.unitId === u.id && c.contactDate.startsWith(String(currentYear))
      ).length;
      return count >= (u.annualTargetContacts || 5);
    }).length;
  }, [state.units, state.contacts, currentYear]);

  const handleLogSpot = () => {
    if (!adultName.trim() || !citationNote.trim()) {
      onToast('Enter adult volunteer name and a short service citation');
      return;
    }
    const entry: VolunteerRecognitionSpotEntry = {
      id: `spot-${Date.now()}`,
      date: new Date().toISOString().slice(0, 10),
      adultVolunteerName: adultName.trim(),
      unitCode,
      awardTrack,
      citationNote: citationNote.trim(),
      updatedAt: new Date().toISOString(),
    };
    onUpdateV410({
      ...v410,
      volunteerRecognitionLog: [entry, ...v410.volunteerRecognitionLog],
    });
    setAdultName('');
    setCitationNote('');
    onToast(`Logged ${awardTrack} citation for ${entry.adultVolunteerName}`);
  };

  return (
    <section id="v410-volunteer-recognition" className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="fh-pill fh-pill-gold">Frontiersman &amp; District Award of Merit</span>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              My 6 Units @ 5+ Contacts: {unitsWith5PlusContacts}/{state.units.length}
            </span>
          </div>
          <h3 className="text-base sm:text-lg font-extrabold flex items-center gap-2">
            <Award className="h-5 w-5 text-amber-400 shrink-0" />
            <span>Frontier Volunteer Recognition &amp; Award Nomination Spotter</span>
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Capture dated adult volunteer impact all year so November 15{' '}
            <strong>Frontiersman Award</strong>, <strong>District Award of Merit</strong>, and{' '}
            <strong>Silver Beaver</strong> citations are ready for Andy Rimby &amp; Eric Parks (adult
            volunteers only — zero youth PII).
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            const pkt = buildVolunteerNominationPacketText(v410.volunteerRecognitionLog);
            const ok = await copyTextSafe(pkt);
            onToast(
              ok
                ? `Copied ${v410.volunteerRecognitionLog.length} award citation(s)`
                : 'Clipboard unavailable'
            );
          }}
          className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
        >
          <Copy className="h-3.5 w-3.5 text-amber-300" />
          Copy Nov 15 Citation Packet ({v410.volunteerRecognitionLog.length})
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
        <input
          type="text"
          value={adultName}
          onChange={(e) => setAdultName(e.target.value)}
          placeholder="Adult Scouter name (no youth PII)"
          className="fh-input h-9 rounded-xl px-3 text-xs"
        />
        <select
          aria-label="Volunteer Unit"
          value={unitCode}
          onChange={(e) => setUnitCode(e.target.value)}
          className="fh-input h-9 rounded-xl px-3 text-xs font-bold"
        >
          <option value="Frontier District">Frontier District Staff</option>
          {FRONTIER_DISTRICT_44_UNITS.map((u) => (
            <option key={u.unitCode} value={u.displayLabel}>
              {u.displayLabel}
            </option>
          ))}
        </select>
        <select
          aria-label="Award Nomination Track"
          value={awardTrack}
          onChange={(e) => setAwardTrack(e.target.value as AwardNominationTrack)}
          className="fh-input h-9 rounded-xl px-3 text-xs font-bold"
        >
          <option value="Frontiersman Award">Frontiersman Award</option>
          <option value="District Award of Merit">District Award of Merit</option>
          <option value="Silver Beaver">Silver Beaver</option>
          <option value="Thank-You Note">Immediate Thank-You Note</option>
        </select>
      </div>

      <div className="flex flex-wrap gap-2">
        <input
          type="text"
          value={citationNote}
          onChange={(e) => setCitationNote(e.target.value)}
          placeholder="What they did above & beyond (e.g. Ran Hypothermia Ridge station at Klondike & mentored new Den Leaders)..."
          className="fh-input h-9 flex-1 min-w-[220px] rounded-xl px-3 text-xs"
        />
        <button
          type="button"
          onClick={handleLogSpot}
          className="fh-btn-primary h-9 px-4 text-xs font-extrabold inline-flex items-center gap-1.5"
        >
          <Sparkles className="h-3.5 w-3.5" />
          Log Citation
        </button>
      </div>

      {v410.volunteerRecognitionLog.length > 0 && (
        <div className="space-y-2 max-h-52 overflow-y-auto pr-1">
          {v410.volunteerRecognitionLog.map((entry) => (
            <div
              key={entry.id}
              className="rounded-xl p-3 flex items-start justify-between gap-2"
              style={{
                backgroundColor: 'var(--fh-surface-low)',
                border: '1px solid var(--fh-outline)',
              }}
            >
              <div className="space-y-0.5 min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="text-xs font-extrabold">{entry.adultVolunteerName}</span>
                  <span className="rounded-full px-2 py-0.5 text-[10px] font-bold bg-black/25">
                    {entry.unitCode}
                  </span>
                  <span className="rounded-full px-2 py-0.5 text-[10px] font-extrabold bg-amber-500/20 text-amber-300">
                    {entry.awardTrack}
                  </span>
                  <span className="text-[10px] opacity-65">{entry.date}</span>
                </div>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  {entry.citationNote}
                </p>
              </div>
              <button
                type="button"
                aria-label="Delete citation"
                onClick={() =>
                  onUpdateV410({
                    ...v410,
                    volunteerRecognitionLog: v410.volunteerRecognitionLog.filter(
                      (x) => x.id !== entry.id
                    ),
                  })
                }
                className="opacity-50 hover:opacity-100 p-1"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 6. TROOP 377F SPRING AOL CROSSOVER & JAN 31 HMSR EARLY-BIRD READINESS KIT
// ============================================================================

interface Troop377CrossoverAndEarlyBirdCardProps {
  state: FieldhouseState;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onToast: (msg: string) => void;
}

export const Troop377CrossoverAndEarlyBirdCard: React.FC<
  Troop377CrossoverAndEarlyBirdCardProps
> = ({ state, onUpdateV410, onToast }) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const [addPackCode, setAddPackCode] = useState('P-101F');

  const allPacks = useMemo(
    () => FRONTIER_DISTRICT_44_UNITS.filter((u) => u.program === 'Pack'),
    []
  );

  const totalExpectedCrossover = v410.troop377CrossoverFeederCounts.reduce(
    (sum, f) => sum + Math.max(0, f.expectedAolCount),
    0
  );
  const completedOrientationSteps = TROOP_377_ORIENTATION_ITEMS.filter(
    (i) => v410.troop377OrientationChecks[i.id]
  ).length;

  const adjustFeederCount = (packCode: string, delta: number) => {
    onUpdateV410({
      ...v410,
      troop377CrossoverFeederCounts: v410.troop377CrossoverFeederCounts.map((f) =>
        f.packCode === packCode
          ? { ...f, expectedAolCount: Math.max(0, f.expectedAolCount + delta) }
          : f
      ),
    });
  };

  const toggleFeederVisit = (packCode: string) => {
    onUpdateV410({
      ...v410,
      troop377CrossoverFeederCounts: v410.troop377CrossoverFeederCounts.map((f) =>
        f.packCode === packCode ? { ...f, visitCompleted: !f.visitCompleted } : f
      ),
    });
  };

  return (
    <section id="v410-troop377-crossover-kit" className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="fh-pill fh-pill-gold">Troop 377F Family Onboarding</span>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Onboarding {completedOrientationSteps}/{TROOP_377_ORIENTATION_ITEMS.length} • Zero Youth PII
            </span>
          </div>
          <h3 className="text-base sm:text-lg font-extrabold flex items-center gap-2">
            <Flame className="h-5 w-5 text-amber-400 shrink-0" />
            <span>Troop 377F Spring AOL Crossover &amp; Jan 31 HMSR Early-Bird Kit</span>
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Aggregate feeder-Pack crossover counts, Jan 31 HMSR early-bird deposit tracker, and
            1-tap shareable &ldquo;Welcome to Troop 377F&rdquo; mobile family pocket guide.
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => {
              const html = buildTroop377WelcomePocketHtml(state);
              downloadHtmlFile('Welcome-to-Troop-377F-Family-Guide.html', html);
              onToast('Downloaded Welcome-to-Troop-377F-Family-Guide.html');
            }}
            className="fh-btn-primary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
          >
            <Download className="h-3.5 w-3.5" />
            Welcome .HTML Card
          </button>
          <button
            type="button"
            onClick={async () => {
              const txt = buildTroop377WelcomeText(state);
              const ok = await copyTextSafe(txt);
              onToast(ok ? 'Copied Troop 377F Welcome overview' : 'Clipboard unavailable');
            }}
            className="fh-btn-secondary h-9 px-3.5 text-xs font-extrabold inline-flex items-center gap-1.5"
          >
            <Copy className="h-3.5 w-3.5" />
            Copy Text
          </button>
        </div>
      </div>

      {/* Aggregate Counters */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <div
          className="rounded-2xl p-4 flex items-center justify-between gap-3"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div>
            <div className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Incoming AOL Crossover Pipeline
            </div>
            <div className="text-xl font-extrabold text-amber-300">
              {totalExpectedCrossover} Bridging Scout{totalExpectedCrossover === 1 ? '' : 's'}
            </div>
          </div>
          <Users className="h-6 w-6 text-amber-400 opacity-75" />
        </div>

        <div
          className="rounded-2xl p-4 flex items-center justify-between gap-3"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div>
            <div className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Jan 31 HMSR Early-Bird Deposits ($20 Hold / $550)
            </div>
            <div className="text-xl font-extrabold text-emerald-300">
              {v410.troop377Jan31EarlyBirdCount} Locked In
            </div>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                onUpdateV410({
                  ...v410,
                  troop377Jan31EarlyBirdCount: Math.max(0, v410.troop377Jan31EarlyBirdCount - 1),
                })
              }
              className="fh-btn-secondary h-8 w-8 rounded-xl text-sm font-extrabold"
            >
              −
            </button>
            <button
              type="button"
              onClick={() =>
                onUpdateV410({
                  ...v410,
                  troop377Jan31EarlyBirdCount: v410.troop377Jan31EarlyBirdCount + 1,
                })
              }
              className="fh-btn-primary h-8 w-8 rounded-xl text-sm font-extrabold"
            >
              +
            </button>
          </div>
        </div>
      </div>

      {/* Feeder Frontier Packs */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-low)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
            Feeder Frontier Packs → Troop 377F (Aggregate Counts Only)
          </span>
          <div className="flex items-center gap-1.5">
            <select
              aria-label="Add Feeder Pack"
              value={addPackCode}
              onChange={(e) => setAddPackCode(e.target.value)}
              className="fh-input h-8 rounded-lg px-2 text-xs font-bold"
            >
              {allPacks.map((p) => (
                <option key={p.unitCode} value={p.unitCode}>
                  {p.displayLabel}
                </option>
              ))}
            </select>
            <button
              type="button"
              onClick={() => {
                if (v410.troop377CrossoverFeederCounts.some((f) => f.packCode === addPackCode)) {
                  onToast(`${addPackCode} is already on your feeder board`);
                  return;
                }
                onUpdateV410({
                  ...v410,
                  troop377CrossoverFeederCounts: [
                    ...v410.troop377CrossoverFeederCounts,
                    { packCode: addPackCode, expectedAolCount: 0, visitCompleted: false },
                  ],
                });
              }}
              className="fh-btn-secondary h-8 px-2.5 text-xs font-extrabold"
            >
              + Pack
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {v410.troop377CrossoverFeederCounts.map((f) => {
            const label =
              allPacks.find((p) => p.unitCode === f.packCode)?.displayLabel || f.packCode;
            return (
              <div
                key={f.packCode}
                className="rounded-xl p-3 flex items-center justify-between gap-2 bg-black/20"
              >
                <div className="space-y-1">
                  <div className="text-xs font-extrabold">{label}</div>
                  <button
                    type="button"
                    onClick={() => toggleFeederVisit(f.packCode)}
                    className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                      f.visitCompleted
                        ? 'bg-emerald-500/25 text-emerald-300'
                        : 'bg-white/10 opacity-75'
                    }`}
                  >
                    {f.visitCompleted ? '✓ Troop Visit Hosted' : 'Invite to Visit'}
                  </button>
                </div>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => adjustFeederCount(f.packCode, -1)}
                    className="fh-btn-secondary h-7 w-7 rounded-lg text-xs font-extrabold"
                  >
                    −
                  </button>
                  <span className="w-6 text-center text-xs font-extrabold">
                    {f.expectedAolCount}
                  </span>
                  <button
                    type="button"
                    onClick={() => adjustFeederCount(f.packCode, 1)}
                    className="fh-btn-primary h-7 w-7 rounded-lg text-xs font-extrabold"
                  >
                    +
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* 5-Step New-Family Orientation Checklist */}
      <div
        className="rounded-2xl p-4 space-y-2"
        style={{
          backgroundColor: 'var(--fh-surface-low)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
          New-Scout &amp; Family Onboarding Checklist
        </div>
        {TROOP_377_ORIENTATION_ITEMS.map((item) => {
          const done = Boolean(v410.troop377OrientationChecks[item.id]);
          return (
            <button
              key={item.id}
              type="button"
              onClick={() =>
                onUpdateV410({
                  ...v410,
                  troop377OrientationChecks: {
                    ...v410.troop377OrientationChecks,
                    [item.id]: !done,
                  },
                })
              }
              className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-xs transition hover:bg-white/5"
            >
              <span
                className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-md ${
                  done ? 'bg-emerald-500 text-slate-950' : 'border border-white/25'
                }`}
              >
                {done ? <Check className="h-3.5 w-3.5" /> : null}
              </span>
              <span className={done ? 'line-through opacity-65' : 'font-semibold'}>
                {item.label}
              </span>
            </button>
          );
        })}
      </div>
    </section>
  );
};
