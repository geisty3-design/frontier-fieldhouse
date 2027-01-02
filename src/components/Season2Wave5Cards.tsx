import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowUpRight,
  Check,
  ChevronDown,
  ChevronUp,
  ClipboardCopy,
  Compass,
  Inbox,
  MessageSquareHeart,
  Plus,
  Search,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import {
  FieldhouseState,
  CommandMissionModeId,
  FieldhouseSeasonalLensId,
  PinnedMissionPriorityItem,
  Season2Wave5OperationsState,
  Season2Wave10OperationsState,
  TabId,
} from '../types';
import {
  buildPriorityInboxGameplanText,
  buildSmartCoachingPrepBriefText,
  evaluateCrossRolePriorityInbox,
  evaluateSmartCoachingSuggestions,
  MISSION_MODES,
  resolveSeason2Wave5Operations,
  searchFieldhouseGlobalIndex,
} from '../utils/season2Wave5Suite';
import {
  evaluateActiveSeasonalLens,
  resolveSeason2Wave10Operations,
  SEASONAL_LENS_CATALOG,
} from '../utils/season2Wave10Suite';

function copyToClipboard(text: string) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text);
  }
}

// ============================================================================
// 1. UNIFIED "TONIGHT'S MISSION" COMMAND BAR & 14-DAY PRIORITY INBOX
// ============================================================================

export const TonightsMissionCommandBar: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave5: (next: Season2Wave5OperationsState) => void;
  onUpdateSeason2Wave10?: (next: Season2Wave10OperationsState) => void;
  onNavigateTarget: (tab: TabId, unitId?: string) => void;
  onOpenContactLogger: (unitTarget?: string, prefillGoal?: string) => void;
  onOpenGlobalSearch: () => void;
  onOpenMyScoutingQueue: () => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  onUpdateSeason2Wave5,
  onUpdateSeason2Wave10,
  onNavigateTarget,
  onOpenContactLogger,
  onOpenGlobalSearch,
  onOpenMyScoutingQueue,
  onToast,
}) => {
  const s2w5 = useMemo(() => resolveSeason2Wave5Operations(state), [state]);
  const s2w10 = useMemo(() => resolveSeason2Wave10Operations(state), [state]);
  const seasonalEval = useMemo(
    () => evaluateActiveSeasonalLens(state),
    [state]
  );
  const inboxEval = useMemo(
    () => evaluateCrossRolePriorityInbox(state),
    [state]
  );

  const [newPinTitle, setNewPinTitle] = useState('');
  const [newPinScope, setNewPinScope] = useState<
    'units' | 'roundtable' | 'troop377'
  >('units');
  const [newPinDate, setNewPinDate] = useState('');

  const effectiveMeta =
    MISSION_MODES.find((m) => m.id === inboxEval.effectiveMissionMode) ||
    MISSION_MODES[1];

  const handleAddPin = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = newPinTitle.trim();
    if (!trimmed) return;
    const created: PinnedMissionPriorityItem = {
      id: `pin-${Date.now()}`,
      title: trimmed,
      roleScope: newPinScope,
      dueDate: newPinDate,
      completed: false,
      updatedAt: new Date().toISOString(),
    };
    onUpdateSeason2Wave5({
      ...s2w5,
      pinnedPriorities: [created, ...s2w5.pinnedPriorities],
    });
    setNewPinTitle('');
    setNewPinDate('');
    onToast('Pinned priority to Tonight’s Mission Inbox');
  };

  const handlePickSeason = (lens: FieldhouseSeasonalLensId) => {
    if (!onUpdateSeason2Wave10) return;
    onUpdateSeason2Wave10({
      ...s2w10,
      seasonalLensMode: lens,
    });
    const label =
      lens === 'auto'
        ? `Auto Season (${seasonalEval.meta.shortLabel})`
        : SEASONAL_LENS_CATALOG.find((c) => c.id === lens)?.shortLabel || lens;
    onToast(`Seasonal Lens: ${label}`);
  };

  return (
    <section
      aria-label="Tonight's Mission Command Center"
      className="fieldhouse-card px-4 py-3.5 space-y-2.5"
    >
      {/* Sleek Single-Row Command Bar */}
      <div className="flex flex-wrap items-center justify-between gap-2.5">
        <div className="flex flex-wrap items-center gap-2 min-w-0">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-500/20 border border-amber-400/40 px-3 py-1 text-[11px] font-extrabold text-amber-200">
            <Compass className="h-3.5 w-3.5 text-amber-300" />
            Tonight&apos;s Mission
          </span>

          {/* Mission Mode Selector Pills */}
          <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
            {MISSION_MODES.map((m) => {
              const active = s2w5.activeMissionMode === m.id;
              return (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => {
                    onUpdateSeason2Wave5({
                      ...s2w5,
                      activeMissionMode: m.id as CommandMissionModeId,
                    });
                    if (m.id !== 'auto') {
                      onNavigateTarget(m.targetTab);
                    }
                  }}
                  className={`rounded-full px-2.5 py-1 text-[11px] font-bold whitespace-nowrap border transition ${
                    active
                      ? 'bg-emerald-500/20 text-emerald-200 border-emerald-400/50'
                      : 'bg-white/5 text-slate-300 border-white/10 hover:border-white/25'
                  }`}
                >
                  {m.shortLabel}
                </button>
              );
            })}
          </div>
        </div>

        {/* Context-Aware 2–3 Instant Mission Actions */}
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={onOpenGlobalSearch}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            title="Search all 6 units, 44 Frontier units, Troop 377F & 2027 GTSS (Ctrl+K)"
          >
            <Search className="h-3.5 w-3.5 text-amber-300" />
            <span>Search</span>
            <kbd className="hidden sm:inline rounded bg-black/30 px-1.5 py-0.5 font-mono text-[10px] opacity-75">
              Ctrl+K
            </kbd>
          </button>

          {inboxEval.effectiveMissionMode === 'unit-visit' && (
            <button
              type="button"
              onClick={() => onOpenContactLogger()}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            >
              + Log Visit
            </button>
          )}

          {inboxEval.effectiveMissionMode === 'oley-rt' && (
            <button
              type="button"
              onClick={() => onNavigateTarget('roundtable')}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            >
              Open RT Agenda
            </button>
          )}

          {inboxEval.effectiveMissionMode === 'district-field' && (
            <button
              type="button"
              onClick={() => onNavigateTarget('roundtable')}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            >
              Field &amp; Windchill HQ
            </button>
          )}

          {inboxEval.effectiveMissionMode === 'troop-377' && (
            <button
              type="button"
              onClick={() => onNavigateTarget('troop377')}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            >
              Troop 377F Gate
            </button>
          )}

          <button
            type="button"
            onClick={() =>
              onUpdateSeason2Wave5({
                ...s2w5,
                commandCenterExpanded: !s2w5.commandCenterExpanded,
              })
            }
            aria-expanded={s2w5.commandCenterExpanded}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
          >
            <Inbox className="h-3.5 w-3.5 text-emerald-300" />
            <span>14-Day Inbox</span>
            <span
              className={`rounded-full px-1.5 py-0.5 font-mono text-[10px] font-black ${
                inboxEval.urgentCount > 0
                  ? 'bg-amber-500/30 text-amber-200'
                  : 'bg-white/10 text-slate-300'
              }`}
            >
              {inboxEval.items.length}
            </span>
            {s2w5.commandCenterExpanded ? (
              <ChevronUp className="h-3.5 w-3.5" />
            ) : (
              <ChevronDown className="h-3.5 w-3.5" />
            )}
          </button>
        </div>
      </div>

      {/* Inline Seasonal Lens Strip (Auto / Fall / Winter / Spring / Summer) */}
      {onUpdateSeason2Wave10 && (
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-white/10 pt-2">
          <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
            <span className="text-[10px] font-extrabold uppercase tracking-wider text-slate-400 mr-1">
              Season:
            </span>
            <button
              type="button"
              onClick={() => handlePickSeason('auto')}
              className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold border whitespace-nowrap transition ${
                s2w10.seasonalLensMode === 'auto'
                  ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                  : 'bg-white/5 text-slate-300 border-white/10 hover:border-white/25'
              }`}
            >
              Auto ({seasonalEval.meta.wristBadge})
            </button>
            {SEASONAL_LENS_CATALOG.map((lens) => {
              const isSelected = s2w10.seasonalLensMode === lens.id;
              return (
                <button
                  key={lens.id}
                  type="button"
                  onClick={() => handlePickSeason(lens.id)}
                  className={`rounded-full px-2 py-0.5 text-[10px] font-bold border whitespace-nowrap transition ${
                    isSelected
                      ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                      : 'bg-white/5 text-slate-300 border-white/10 hover:border-white/25'
                  }`}
                >
                  {lens.wristBadge}
                </button>
              );
            })}
          </div>
          <span className="font-mono text-[10px] text-slate-400 truncate">
            {s2w10.activeSeasonLabel}
          </span>
        </div>
      )}

      {/* Subtle 1-Line Active Mission Headline when collapsed */}
      {!s2w5.commandCenterExpanded && (
        <div
          className="flex flex-wrap items-center justify-between gap-2 text-[11px] pt-0.5"
          style={{ color: 'var(--fh-ink-muted)' }}
        >
          <span className="truncate">
            <strong className="text-amber-300">{effectiveMeta.shortLabel}:</strong>{' '}
            {inboxEval.effectiveMissionHeadline}
          </span>
          {inboxEval.unsyncedContactsCount > 0 && (
            <button
              type="button"
              onClick={onOpenMyScoutingQueue}
              className="text-amber-300 font-extrabold underline"
            >
              {inboxEval.unsyncedContactsCount} unsynced my.scouting log(s) →
            </button>
          )}
        </div>
      )}

      {/* Expanded Cross-Role 14-Day Priority Inbox */}
      {s2w5.commandCenterExpanded && (
        <div className="fieldhouse-subcard p-3.5 space-y-3 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="font-extrabold text-amber-300">
                Cross-Role 14-Day Priority Inbox ({inboxEval.items.length})
              </span>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Unifies 25+ day unit visits, follow-ups, Frontier RT milestones &amp; Troop 377F deadlines
              </p>
            </div>

            <div className="flex items-center gap-1.5">
              {s2w5.dismissedAutoPriorityIds.length > 0 && (
                <button
                  type="button"
                  onClick={() =>
                    onUpdateSeason2Wave5({
                      ...s2w5,
                      dismissedAutoPriorityIds: [],
                    })
                  }
                  className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold"
                >
                  Restore Hidden ({s2w5.dismissedAutoPriorityIds.length})
                </button>
              )}
              <button
                type="button"
                onClick={() => {
                  copyToClipboard(buildPriorityInboxGameplanText(state));
                  onToast('Copied 14-Day Cross-Role Scouting Gameplan');
                }}
                className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-[11px] font-extrabold"
              >
                <ClipboardCopy className="h-3 w-3" />
                Copy 14-Day Plan
              </button>
            </div>
          </div>

          {/* Pin Custom Priority Form */}
          <form
            onSubmit={handleAddPin}
            className="grid gap-2 sm:grid-cols-12 items-center"
          >
            <input
              type="text"
              value={newPinTitle}
              onChange={(e) => setNewPinTitle(e.target.value)}
              placeholder="Pin a priority for tonight (e.g., Bring BALOO flyer for Pack 333F)..."
              className="sm:col-span-6 rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
            />
            <select
              value={newPinScope}
              onChange={(e) =>
                setNewPinScope(
                  e.target.value as 'units' | 'roundtable' | 'troop377'
                )
              }
              className="sm:col-span-2 rounded-lg border border-white/10 bg-black/40 px-2 py-1.5 text-xs"
            >
              <option value="units">My 6 Units</option>
              <option value="roundtable">Frontier RT</option>
              <option value="troop377">Troop 377F</option>
            </select>
            <input
              type="date"
              value={newPinDate}
              onChange={(e) => setNewPinDate(e.target.value)}
              className="sm:col-span-2 rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 text-xs"
            />
            <button
              type="submit"
              className="sm:col-span-2 fh-btn-tonal inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs font-extrabold"
            >
              <Plus className="h-3.5 w-3.5" />
              Pin Item
            </button>
          </form>

          {inboxEval.items.length === 0 ? (
            <div
              className="rounded-xl border border-white/10 bg-black/20 p-3 text-center text-xs"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              All 14-day queues across your 6 units, Oley Roundtable, and Troop 377F are clear.
            </div>
          ) : (
            <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
              {inboxEval.items.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-white/10 bg-black/25 px-3 py-2"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <span className="rounded-full bg-amber-500/20 px-2 py-0.5 text-[10px] font-extrabold text-amber-200">
                        {item.roleBadge}
                      </span>
                      <span
                        className={`rounded-full px-2 py-0.5 font-mono text-[10px] font-bold ${
                          item.urgencyRank === 0
                            ? 'bg-rose-500/25 text-rose-200'
                            : item.urgencyRank === 1
                              ? 'bg-amber-500/20 text-amber-200'
                              : 'bg-white/10 text-slate-300'
                        }`}
                      >
                        {item.dueBadge}
                      </span>
                      <span className="font-bold truncate">{item.title}</span>
                    </div>
                    <p
                      className="text-[11px] truncate mt-0.5"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {item.subtitle}
                    </p>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() => {
                        if (item.sourceKind === 'my-scouting') {
                          onOpenMyScoutingQueue();
                        } else {
                          onNavigateTarget(item.targetTab, item.targetUnitId);
                        }
                      }}
                      className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-extrabold"
                    >
                      Jump
                      <ArrowUpRight className="h-3 w-3" />
                    </button>

                    {item.isPinnedCustom ? (
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateSeason2Wave5({
                            ...s2w5,
                            pinnedPriorities: s2w5.pinnedPriorities.filter(
                              (p) => p.id !== item.id
                            ),
                          })
                        }
                        aria-label="Complete pinned priority"
                        className="rounded-lg bg-emerald-500/20 p-1.5 text-emerald-300 hover:bg-emerald-500/30"
                      >
                        <Check className="h-3.5 w-3.5" />
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateSeason2Wave5({
                            ...s2w5,
                            dismissedAutoPriorityIds: [
                              ...s2w5.dismissedAutoPriorityIds,
                              item.id,
                            ],
                          })
                        }
                        aria-label="Hide priority item"
                        className="rounded-lg bg-white/5 p-1.5 text-slate-400 hover:text-white"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 2. GLOBAL SUB-10MS OFFLINE SEARCH MODAL (CTRL+K / CMD+K)
// ============================================================================

export const GlobalFieldhouseSearchModal: React.FC<{
  isOpen: boolean;
  state: FieldhouseState;
  onClose: () => void;
  onNavigateResult: (tab: TabId, unitId?: string) => void;
}> = ({ isOpen, state, onClose, onNavigateResult }) => {
  const [query, setQuery] = useState('');
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (isOpen) {
      setTimeout(() => inputRef.current?.focus(), 20);
    } else {
      setQuery('');
    }
  }, [isOpen]);

  const results = useMemo(
    () => searchFieldhouseGlobalIndex(state, query, 24),
    [state, query]
  );

  if (!isOpen) return null;

  const quickQueries = [
    '358',
    '585',
    'BALOO',
    'Tenting',
    'Heater',
    'HMSR',
    'Roundtable',
    '377F',
  ];

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Instant Fieldhouse Search"
      className="fixed inset-0 z-50 flex items-start justify-center bg-black/75 p-4 pt-14 backdrop-blur-sm"
      onClick={onClose}
    >
      <div
        className="fieldhouse-card w-full max-w-2xl p-4 sm:p-5 space-y-4 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Search className="h-4 w-4 text-amber-400" />
            <h2 className="text-sm sm:text-base font-extrabold">
              Instant Fieldhouse Search (6 Units • 44 Frontier Units • Troop 377F • 2027 GTSS)
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close search"
            className="rounded-full bg-white/10 p-1.5 hover:bg-white/20"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <input
          ref={inputRef}
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search any unit number (e.g. 307, 529B, 0022), leader, campout, BALOO, heater ban, tenting..."
          className="w-full rounded-xl border border-amber-400/40 bg-black/40 px-4 py-3 text-sm font-medium focus:outline-none"
        />

        {!query.trim() ? (
          <div className="space-y-2 text-xs">
            <span
              className="text-[11px] font-bold uppercase tracking-wider"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              1-Tap Offline Quick Lookups
            </span>
            <div className="flex flex-wrap gap-1.5">
              {quickQueries.map((chip) => (
                <button
                  key={chip}
                  type="button"
                  onClick={() => setQuery(chip)}
                  className="rounded-full border border-white/15 bg-white/5 px-3 py-1 text-xs font-bold hover:border-amber-400/40"
                >
                  {chip}
                </button>
              ))}
            </div>
          </div>
        ) : results.length === 0 ? (
          <p
            className="py-6 text-center text-xs"
            style={{ color: 'var(--fh-ink-muted)' }}
          >
            No offline matches for &ldquo;{query}&rdquo;. Try a unit number (101–597, 0022), leader name, or 2027 GTSS keyword.
          </p>
        ) : (
          <div className="max-h-[55vh] overflow-y-auto space-y-2 pr-1">
            {results.map((res) => (
              <button
                key={res.id}
                type="button"
                onClick={() => {
                  onNavigateResult(res.targetTab, res.targetUnitId);
                  onClose();
                }}
                className="fieldhouse-subcard flex w-full items-start justify-between gap-3 p-3 text-left transition hover:border-amber-400/45"
              >
                <div className="min-w-0 space-y-0.5">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <span className="rounded-full bg-amber-500/20 px-2 py-0.5 text-[10px] font-extrabold text-amber-200">
                      {res.category}
                    </span>
                    <span className="rounded-full bg-white/10 px-2 py-0.5 font-mono text-[10px] font-bold">
                      {res.badge}
                    </span>
                  </div>
                  <div className="text-xs sm:text-sm font-extrabold">
                    {res.title}
                  </div>
                  <p
                    className="text-[11px] line-clamp-2"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    {res.subtitle}
                  </p>
                </div>
                <ArrowUpRight className="h-4 w-4 shrink-0 text-amber-300 mt-1" />
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

// ============================================================================
// 3. DETERMINISTIC SMART COACHING SUGGESTION ENGINE CARD
// ============================================================================

export const SmartCoachingSuggestionEngineCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string | null;
  onStartCoachingContact: (
    unitId: string,
    collaborativeGoal: string,
    followUpAction: string
  ) => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  scopedUnitId = null,
  onStartCoachingContact,
  onToast,
}) => {
  const summary = useMemo(
    () => evaluateSmartCoachingSuggestions(state),
    [state]
  );
  const rows = useMemo(
    () =>
      scopedUnitId
        ? summary.suggestions.filter((s) => s.unitId === scopedUnitId)
        : summary.suggestions,
    [summary.suggestions, scopedUnitId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Collaborative Unit Coaching Advisor
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-amber-300" />
            Smart Next-Question Prompts from Entered Metrics &amp; Visit Cadence
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.configuredUnitsCount}/6 units with baseline data •{' '}
            {summary.highPriorityCount} high-attention touchpoint(s) • 100% confidentiality-safe
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(
              buildSmartCoachingPrepBriefText(state, scopedUnitId)
            );
            onToast('Copied Collaborative Coaching Prep Sheet');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Coaching Prep
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {rows.map((row) => (
          <div
            key={row.unitId}
            className="fieldhouse-subcard p-3.5 space-y-2 text-xs"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="font-extrabold text-amber-300">
                {row.badgeLabel} ({row.programType})
              </span>
              <span
                className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                  row.urgencyLevel === 'high'
                    ? 'bg-rose-500/20 text-rose-200'
                    : row.urgencyLevel === 'medium'
                      ? 'bg-amber-500/20 text-amber-200'
                      : 'bg-emerald-500/20 text-emerald-200'
                }`}
              >
                {row.signalBadge}
              </span>
            </div>

            <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              {row.observedFact}
            </p>

            <div className="rounded-xl border border-white/10 bg-black/25 p-2.5 leading-relaxed">
              <span className="inline-flex items-center gap-1 font-extrabold text-emerald-300 text-[11px]">
                <MessageSquareHeart className="h-3 w-3" />
                Suggested Question:
              </span>{' '}
              &ldquo;{row.collaborativeQuestion}&rdquo;
            </div>

            <div className="flex items-center justify-between gap-2 pt-1">
              <span
                className="text-[11px] truncate"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Next: {row.suggestedFollowUp}
              </span>
              <button
                type="button"
                onClick={() =>
                  onStartCoachingContact(
                    row.unitId,
                    row.collaborativeQuestion,
                    row.suggestedFollowUp
                  )
                }
                className="fh-btn-tonal shrink-0 px-2.5 py-1 text-[11px] font-extrabold"
              >
                Prefill Log →
              </button>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};
