import React, { useState } from 'react';
import {
  Calendar,
  ChevronDown,
  ChevronUp,
  CloudCheck,
  Compass,
  Filter,
  Plus,
  Settings,
  WifiOff,
} from 'lucide-react';
import { DistrictMilestone } from '../types';
import { USER_PROFILE } from '../seedData';

interface HeaderMilestonesProps {
  milestones: DistrictMilestone[];
  frontierOnly: boolean;
  onToggleFrontierOnly: () => void;
  onOpenQuickContact: () => void;
  onOpenSettings: () => void;
  isOnline: boolean;
  cloudSyncedUserEmail: string | null;
}

export function getDaysUntil(dateStr: string): number {
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const targetUtc = Date.UTC(y, (m || 1) - 1, d || 1);
  return Math.round((targetUtc - todayUtc) / 86400000);
}

export const HeaderMilestones: React.FC<HeaderMilestonesProps> = ({
  milestones,
  frontierOnly,
  onToggleFrontierOnly,
  onOpenQuickContact,
  onOpenSettings,
  isOnline,
  cloudSyncedUserEmail,
}) => {
  const [expanded, setExpanded] = useState(true);

  const visibleMilestones = milestones
    .filter((m) => (!frontierOnly || m.isFrontier))
    .map((m) => ({ ...m, daysUntil: getDaysUntil(m.date) }))
    .filter((m) => m.daysUntil >= -1 && m.daysUntil <= 14)
    .sort((a, b) => a.daysUntil - b.daysUntil);

  // Fallback to next 3 upcoming items if user opens the app months later outside Dec 2026 window
  const upcomingFallback = milestones
    .filter((m) => (!frontierOnly || m.isFrontier))
    .map((m) => ({ ...m, daysUntil: getDaysUntil(m.date) }))
    .filter((m) => m.daysUntil >= 0)
    .sort((a, b) => a.daysUntil - b.daysUntil)
    .slice(0, 3);

  const displayList = visibleMilestones.length > 0 ? visibleMilestones : upcomingFallback;

  return (
    <header className="sticky top-0 z-30 border-b border-[#2a473a] bg-[#0f1f18]/95 backdrop-blur-md">
      <div className="mx-auto max-w-3xl px-3.5 pt-3 pb-2.5">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#162921] border border-[#d97706]/45 text-[#f59e0b] shadow-sm">
              <Compass className="h-5 w-5" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h1 className="truncate text-base font-extrabold tracking-tight text-[#f3f6f1] sm:text-lg">
                  Frontier Fieldhouse
                </h1>
                {!isOnline ? (
                  <span className="inline-flex items-center gap-1 rounded-md bg-amber-950/80 border border-amber-600/40 px-1.5 py-0.5 text-[10px] font-semibold text-amber-300">
                    <WifiOff className="h-3 w-3" />
                    Offline
                  </span>
                ) : cloudSyncedUserEmail ? (
                  <span
                    title={`Synced as ${cloudSyncedUserEmail}`}
                    className="inline-flex items-center gap-1 rounded-md bg-emerald-950/80 border border-emerald-500/35 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-300"
                  >
                    <CloudCheck className="h-3 w-3" />
                    Synced
                  </span>
                ) : null}
              </div>
              <p className="truncate text-[11px] font-medium text-[#9cb3a5]">
                {USER_PROFILE.name} • <span className="font-mono">BSA #{USER_PROFILE.bsaId}</span> •{' '}
                {USER_PROFILE.district}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              id="header-quick-log-btn"
              type="button"
              onClick={onOpenQuickContact}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#d97706] px-3 py-2 text-xs font-bold text-[#0f1f18] shadow-sm transition hover:bg-[#f59e0b] active:scale-[0.98]"
            >
              <Plus className="h-4 w-4 stroke-[2.5]" />
              <span className="hidden xs:inline sm:inline">Log Contact</span>
              <span className="sm:hidden">Log</span>
            </button>
            <button
              id="header-settings-btn"
              type="button"
              onClick={onOpenSettings}
              aria-label="Open Settings and Backup"
              className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-[#2a473a] bg-[#162921] text-[#cbd5ce] transition hover:border-[#84a98c]/50 hover:text-white"
            >
              <Settings className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* 14-Day Scouting Milestones Strip */}
        <div className="mt-2.5 rounded-xl border border-[#2a473a]/90 bg-[#162921]/90 px-2.5 py-1.5">
          <div className="flex items-center justify-between gap-2">
            <button
              id="toggle-milestones-strip-btn"
              type="button"
              onClick={() => setExpanded((prev) => !prev)}
              className="flex items-center gap-1.5 text-left text-[11px] font-bold uppercase tracking-wider text-[#f59e0b]"
            >
              <Calendar className="h-3.5 w-3.5 shrink-0" />
              <span>Next 14-Day Milestones ({displayList.length})</span>
              {expanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
            </button>

            <button
              id="header-frontier-filter-toggle"
              type="button"
              onClick={onToggleFrontierOnly}
              className={`inline-flex items-center gap-1 rounded-lg px-2 py-0.5 text-[10px] font-bold transition ${
                frontierOnly
                  ? 'bg-[#234235] text-[#d8f3dc] border border-[#84a98c]/40'
                  : 'bg-[#0f1f18] text-[#9cb3a5] border border-[#2a473a]'
              }`}
              title="Hide council-wide non-Frontier calendar listings unless toggled off"
            >
              <Filter className="h-2.5 w-2.5" />
              {frontierOnly ? 'Frontier Only: ON' : 'Showing Council-Wide'}
            </button>
          </div>

          {expanded && (
            <div className="mt-1.5 flex gap-2 overflow-x-auto no-scrollbar pb-0.5">
              {displayList.length === 0 ? (
                <p className="text-xs text-[#9cb3a5] py-0.5">
                  No milestones in the next 14 days. Check Tab 2 &amp; Tab 3 for upcoming winter dates.
                </p>
              ) : (
                displayList.map((ms) => {
                  const badgeTone =
                    ms.daysUntil <= 3
                      ? 'bg-amber-500/20 text-amber-200 border-amber-500/40'
                      : 'bg-[#0f1f18] text-[#b7c7bd] border-[#2a473a]';
                  const dayLabel =
                    ms.daysUntil === 0
                      ? 'Today'
                      : ms.daysUntil === 1
                        ? 'Tomorrow'
                        : ms.daysUntil < 0
                          ? 'Active'
                          : `In ${ms.daysUntil}d`;

                  return (
                    <div
                      key={ms.id}
                      className="flex min-w-[215px] max-w-[260px] shrink-0 flex-col justify-between rounded-lg border border-[#2a473a] bg-[#0f1f18]/85 px-2.5 py-1.5"
                    >
                      <div className="flex items-center justify-between gap-1.5">
                        <span className="text-[10px] font-bold uppercase tracking-wide text-[#84a98c]">
                          {ms.category}
                        </span>
                        <span className={`rounded border px-1.5 py-0.2 font-mono text-[10px] font-semibold ${badgeTone}`}>
                          {dayLabel} • {ms.date.slice(5)}
                        </span>
                      </div>
                      <p className="mt-0.5 line-clamp-2 text-xs font-semibold leading-snug text-[#f3f6f1]">
                        {ms.title}
                      </p>
                    </div>
                  );
                })
              )}
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
