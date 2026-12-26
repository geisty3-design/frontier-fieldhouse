import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowRight,
  Check,
  CheckCircle2,
  ClipboardCopy,
  ClipboardPaste,
  Plus,
  RotateCcw,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import {
  FieldhouseState,
  FrontierUnit,
  OfficialUnitMetrics,
  UnitContactEntry,
  UnitLeader,
} from '../types';
import {
  countEnteredUnitMetrics,
  formatMetricCell,
  OFFICIAL_UNIT_METRIC_SPECS,
  parsePastedMyScoutingMetrics,
  resolveUnitMetrics,
  stampUnitMetricsSnapshot,
} from '../utils/officialUnitMetrics';
import { formatContactForCommissionerTools as formatForCommissionerTools } from './ContactLoggerModal';
import {
  getUnsyncedMyScoutingContacts,
  SelectiveClearTarget,
} from '../utils/wave1OnboardingSuite';

const UNIT_BADGES: Record<string, string> = {
  'pack-307': 'Pack 307F',
  'pack-333': 'Pack 333F',
  'pack-358': 'Pack 358B',
  'troop-358': 'Troop 358B',
  'pack-585': 'Pack 585F',
  'troop-585': 'Troop 585F',
};

// ============================================================================
// 1. WAVE 1 ITEM 3: 60-SECOND GUIDED UNIT SETUP SHEET
// ============================================================================

interface LeaderDraftRow {
  id: string;
  role: string;
  name: string;
  email: string;
  phone: string;
  yptCurrent: boolean;
  positionTrained: boolean;
}

function buildInitialLeaderRows(unit: FrontierUnit): LeaderDraftRow[] {
  const existing = unit.leaders
    .filter((l) => l.name.trim().length > 0)
    .map((l) => ({
      id: l.id,
      role: l.role,
      name: l.name,
      email: l.email || '',
      phone: l.phone || '',
      yptCurrent: l.yptCurrent !== false,
      positionTrained: l.positionTrained !== false,
    }));

  const defaultRoles =
    unit.unitType === 'Pack'
      ? ['Cubmaster', 'Committee Chair', 'Chartered Org Rep (COR)']
      : ['Scoutmaster', 'Committee Chair', 'Chartered Org Rep (COR)'];

  const rows = [...existing];
  for (const r of defaultRoles) {
    if (!rows.some((x) => x.role.toLowerCase() === r.toLowerCase())) {
      rows.push({
        id: `ldr-${unit.id}-${r.toLowerCase().replace(/[^a-z0-9]/g, '')}-${Date.now()}`,
        role: r,
        name: '',
        email: '',
        phone: '',
        yptCurrent: true,
        positionTrained: true,
      });
    }
  }
  return rows;
}

export const GuidedUnitSetupModal: React.FC<{
  isOpen: boolean;
  units: FrontierUnit[];
  initialUnitId: string;
  onSaveUnitSetup: (
    updatedUnit: FrontierUnit,
    trustedLeadersToRemember: Array<{ email: string; name: string; role: string; unitId: string }>
  ) => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({ isOpen, units, initialUnitId, onSaveUnitSetup, onClose, onToast }) => {
  const [activeUnitId, setActiveUnitId] = useState(initialUnitId);
  const activeUnit = useMemo(
    () => units.find((u) => u.id === activeUnitId) || units[0],
    [units, activeUnitId]
  );

  const [charteredOrg, setCharteredOrg] = useState('');
  const [corName, setCorName] = useState('');
  const [charterExpiresOn, setCharterExpiresOn] = useState('');
  const [meetingNight, setMeetingNight] = useState('');
  const [meetingLocation, setMeetingLocation] = useState('');
  const [meetingAddress, setMeetingAddress] = useState('');
  const [leaderRows, setLeaderRows] = useState<LeaderDraftRow[]>([]);
  const [metricsDraft, setMetricsDraft] = useState<OfficialUnitMetrics>(() =>
    resolveUnitMetrics(activeUnit)
  );
  const [pasteBoxText, setPasteBoxText] = useState('');

  useEffect(() => {
    if (isOpen && initialUnitId) {
      setActiveUnitId(initialUnitId);
    }
  }, [isOpen, initialUnitId]);

  useEffect(() => {
    if (!activeUnit) return;
    setCharteredOrg(activeUnit.charteredOrg || '');
    setCorName(activeUnit.corName || '');
    setCharterExpiresOn(activeUnit.charterExpiresOn || '');
    setMeetingNight(activeUnit.meetingNight || '');
    setMeetingLocation(activeUnit.meetingLocation || '');
    setMeetingAddress(activeUnit.meetingAddress || '');
    setLeaderRows(buildInitialLeaderRows(activeUnit));
    setMetricsDraft(resolveUnitMetrics(activeUnit));
    setPasteBoxText('');
  }, [activeUnit]);

  if (!isOpen || !activeUnit) return null;

  const pastePreview = parsePastedMyScoutingMetrics(pasteBoxText);

  const handleApplyPasteInModal = () => {
    if (pastePreview.matchedCount === 0) return;
    setMetricsDraft((prev) => ({
      training: pastePreview.parsed.training || prev.training,
      size: pastePreview.parsed.size || prev.size,
      growth: pastePreview.parsed.growth || prev.growth,
      advancementsLeadership:
        pastePreview.parsed.advancementsLeadership || prev.advancementsLeadership,
      outdoorSuperActivity:
        pastePreview.parsed.outdoorSuperActivity || prev.outdoorSuperActivity,
      retention: pastePreview.parsed.retention || prev.retention,
    }));
    setPasteBoxText('');
    onToast(`Parsed ${pastePreview.matchedCount}/6 my.scouting metrics`);
  };

  const commitActiveUnit = (moveNext: boolean) => {
    const cleanLeaders: UnitLeader[] = leaderRows
      .filter((r) => r.name.trim().length > 0)
      .map((r) => ({
        id: r.id,
        role: r.role.trim() || (activeUnit.unitType === 'Pack' ? 'Pack Leader' : 'Troop Leader'),
        name: r.name.trim(),
        contactNote: '',
        email: r.email.trim() || undefined,
        phone: r.phone.trim() || undefined,
        yptCurrent: r.yptCurrent,
        positionTrained: r.positionTrained,
      }));

    const inferredCor =
      corName.trim() ||
      cleanLeaders.find((l) => /\bcor\b|chartered\s*org/i.test(l.role))?.name ||
      '';

    const sizeDigits = metricsDraft.size.trim().match(/^\d+$/);
    const youthMemberCount = sizeDigits
      ? parseInt(sizeDigits[0], 10)
      : metricsDraft.size.trim() === ''
        ? 0
        : activeUnit.youthMemberCount || 0;

    const candidateUnit: FrontierUnit = {
      ...activeUnit,
      charteredOrg: charteredOrg.trim(),
      corName: inferredCor,
      charterExpiresOn: charterExpiresOn.trim(),
      meetingNight: meetingNight.trim(),
      meetingLocation: meetingLocation.trim(),
      meetingAddress: meetingAddress.trim(),
      youthMemberCount,
      unitMetrics: {
        training: metricsDraft.training.trim(),
        size: metricsDraft.size.trim(),
        growth: metricsDraft.growth.trim(),
        advancementsLeadership: metricsDraft.advancementsLeadership.trim(),
        outdoorSuperActivity: metricsDraft.outdoorSuperActivity.trim(),
        retention: metricsDraft.retention.trim(),
      },
      leaders: cleanLeaders,
      updatedAt: new Date().toISOString(),
    };

    const nextSnapshots =
      countEnteredUnitMetrics(candidateUnit.unitMetrics) > 0
        ? stampUnitMetricsSnapshot(candidateUnit)
        : candidateUnit.unitMetricsHistory || [];

    const trustedToRemember = cleanLeaders
      .filter((l) => Boolean(l.email && l.email.includes('@')))
      .map((l) => ({
        email: l.email!,
        name: l.name,
        role: l.role,
        unitId: activeUnit.id,
      }));

    onSaveUnitSetup(
      {
        ...candidateUnit,
        unitMetricsHistory: nextSnapshots,
      },
      trustedToRemember
    );

    const badge = UNIT_BADGES[activeUnit.id] || activeUnit.name;
    if (moveNext) {
      const idx = units.findIndex((u) => u.id === activeUnit.id);
      const nextUnit = units[(idx + 1) % units.length];
      setActiveUnitId(nextUnit.id);
      onToast(`Saved ${badge} — switched to ${UNIT_BADGES[nextUnit.id] || nextUnit.name}`);
    } else {
      onToast(`Saved ${badge} setup`);
      onClose();
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-3 sm:p-5 backdrop-blur-sm">
      <div className="fieldhouse-card max-h-[92vh] w-full max-w-3xl overflow-y-auto p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="inline-flex items-center gap-1 text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
              <Sparkles className="h-3.5 w-3.5" />
              Wave 1 • 60-Second Real Unit Setup Sheet
            </span>
            <h3 className="font-display text-xl font-extrabold mt-0.5">
              {UNIT_BADGES[activeUnit.id] || activeUnit.name} — All-in-One Setup
            </h3>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Enter only your real unit schedule, Key-3 adult contacts, and official my.scouting metrics on one screen.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close setup sheet"
            className="fh-btn-tonal p-2"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* 6-Unit Quick Switcher Pills */}
        <div className="flex flex-wrap gap-1.5">
          {units.map((u) => {
            const configured =
              Boolean(u.charteredOrg || u.meetingNight || u.leaders.length > 0) ||
              countEnteredUnitMetrics(u) > 0;
            const isCurrent = u.id === activeUnit.id;
            return (
              <button
                key={u.id}
                type="button"
                onClick={() => setActiveUnitId(u.id)}
                className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold transition ${
                  isCurrent
                    ? 'bg-amber-500 text-slate-950 shadow'
                    : 'bg-white/5 text-slate-200 border border-white/10 hover:bg-white/10'
                }`}
              >
                <span
                  className={`h-2 w-2 rounded-full ${
                    configured ? 'bg-emerald-400' : 'bg-slate-500'
                  }`}
                />
                {UNIT_BADGES[u.id] || u.name}
              </button>
            );
          })}
        </div>

        {/* Section 1: Charter Partner & Meeting Venue */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
            1. Charter Partner, Meeting Night & Venue
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <label className="flex flex-col gap-1 text-xs">
              <span className="font-bold opacity-80">Chartered Organization</span>
              <input
                type="text"
                value={charteredOrg}
                onChange={(e) => setCharteredOrg(e.target.value)}
                placeholder="e.g. St. John's Lutheran Church"
                className="rounded-xl border border-white/15 bg-black/30 px-3 py-2 text-xs"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs">
              <span className="font-bold opacity-80">Meeting Night & Time</span>
              <input
                type="text"
                value={meetingNight}
                onChange={(e) => setMeetingNight(e.target.value)}
                placeholder="e.g. Tuesdays 6:30 PM"
                className="rounded-xl border border-white/15 bg-black/30 px-3 py-2 text-xs"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs">
              <span className="font-bold opacity-80">Meeting Facility / Room</span>
              <input
                type="text"
                value={meetingLocation}
                onChange={(e) => setMeetingLocation(e.target.value)}
                placeholder="e.g. Fellowship Hall"
                className="rounded-xl border border-white/15 bg-black/30 px-3 py-2 text-xs"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs">
              <span className="font-bold opacity-80">Street Address (for Maps)</span>
              <input
                type="text"
                value={meetingAddress}
                onChange={(e) => setMeetingAddress(e.target.value)}
                placeholder="Street, Town, PA"
                className="rounded-xl border border-white/15 bg-black/30 px-3 py-2 text-xs"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs">
              <span className="font-bold opacity-80">Chartered Org Rep (COR)</span>
              <input
                type="text"
                value={corName}
                onChange={(e) => setCorName(e.target.value)}
                placeholder="Adult COR Name"
                className="rounded-xl border border-white/15 bg-black/30 px-3 py-2 text-xs"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs">
              <span className="font-bold opacity-80">Charter Expiration Date</span>
              <input
                type="date"
                value={charterExpiresOn}
                onChange={(e) => setCharterExpiresOn(e.target.value)}
                className="rounded-xl border border-white/15 bg-black/30 px-3 py-2 font-mono text-xs"
              />
            </label>
          </div>
        </div>

        {/* Section 2: Key-3 & Adult Leaders (Auto-Registers Trusted Gmail Senders) */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <div className="text-xs font-extrabold uppercase tracking-wider text-emerald-300">
                2. Key-3 & Adult Leaders (Adult Only — Zero Youth PII)
              </div>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Blank name rows are skipped. Leader emails entered here are auto-trusted in Gmail Sync.
              </p>
            </div>
            <button
              type="button"
              onClick={() =>
                setLeaderRows((prev) => [
                  ...prev,
                  {
                    id: `ldr-${activeUnit.id}-${Date.now()}`,
                    role: activeUnit.unitType === 'Pack' ? 'Den Leader' : 'Assistant Scoutmaster',
                    name: '',
                    email: '',
                    phone: '',
                    yptCurrent: true,
                    positionTrained: true,
                  },
                ])
              }
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-extrabold"
            >
              <Plus className="h-3 w-3" />
              Add Adult Row
            </button>
          </div>

          <div className="space-y-2">
            {leaderRows.map((row, idx) => (
              <div
                key={row.id}
                className="grid grid-cols-1 sm:grid-cols-12 gap-2 rounded-xl bg-black/25 p-2.5 items-center"
              >
                <input
                  type="text"
                  value={row.role}
                  onChange={(e) =>
                    setLeaderRows((prev) =>
                      prev.map((r, i) => (i === idx ? { ...r, role: e.target.value } : r))
                    )
                  }
                  placeholder="Role"
                  className="sm:col-span-3 rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs font-bold"
                />
                <input
                  type="text"
                  value={row.name}
                  onChange={(e) =>
                    setLeaderRows((prev) =>
                      prev.map((r, i) => (i === idx ? { ...r, name: e.target.value } : r))
                    )
                  }
                  placeholder="Adult Full Name"
                  className="sm:col-span-3 rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                />
                <input
                  type="email"
                  value={row.email}
                  onChange={(e) =>
                    setLeaderRows((prev) =>
                      prev.map((r, i) => (i === idx ? { ...r, email: e.target.value } : r))
                    )
                  }
                  placeholder="Adult Email (Trusted)"
                  className="sm:col-span-3 rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                />
                <input
                  type="tel"
                  value={row.phone}
                  onChange={(e) =>
                    setLeaderRows((prev) =>
                      prev.map((r, i) => (i === idx ? { ...r, phone: e.target.value } : r))
                    )
                  }
                  placeholder="Phone"
                  className="sm:col-span-2 rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                />
                <div className="sm:col-span-1 flex items-center justify-end gap-1">
                  <button
                    type="button"
                    title={row.positionTrained ? 'Position Trained' : 'Mark Trained'}
                    onClick={() =>
                      setLeaderRows((prev) =>
                        prev.map((r, i) =>
                          i === idx ? { ...r, positionTrained: !r.positionTrained } : r
                        )
                      )
                    }
                    className={`rounded-md px-1.5 py-1 text-[10px] font-extrabold ${
                      row.positionTrained
                        ? 'bg-emerald-500/25 text-emerald-200'
                        : 'bg-white/10 text-slate-400'
                    }`}
                  >
                    Trn
                  </button>
                  <button
                    type="button"
                    aria-label="Remove row"
                    onClick={() =>
                      setLeaderRows((prev) => prev.filter((_, i) => i !== idx))
                    }
                    className="rounded-md p-1 text-rose-300 hover:bg-rose-500/20"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Section 3: Official 6-Column my.scouting Unit Metrics + 1-Paste */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="text-xs font-extrabold uppercase tracking-wider text-sky-300">
            3. Official 6-Column my.scouting Unit Metrics (Optional 1-Paste)
          </div>

          <div className="flex flex-col sm:flex-row gap-2">
            <input
              type="text"
              value={pasteBoxText}
              onChange={(e) => setPasteBoxText(e.target.value)}
              placeholder="Paste my.scouting row here (e.g. 85%   24   +12%   74%   Yes   88%)"
              className="flex-1 rounded-xl border border-sky-400/30 bg-black/30 px-3 py-2 font-mono text-xs"
            />
            <button
              type="button"
              disabled={pastePreview.matchedCount === 0}
              onClick={handleApplyPasteInModal}
              className="fh-btn-tonal inline-flex items-center justify-center gap-1.5 px-3.5 py-2 text-xs font-extrabold text-sky-200 disabled:opacity-40"
            >
              <ClipboardPaste className="h-3.5 w-3.5" />
              Fill {pastePreview.matchedCount}/6
            </button>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-6 gap-2">
            {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => (
              <label key={spec.key} className="flex flex-col gap-1">
                <span className="text-[10px] font-extrabold truncate">{spec.shortLabel}</span>
                <input
                  type="text"
                  value={metricsDraft[spec.key]}
                  onChange={(e) =>
                    setMetricsDraft((prev) => ({ ...prev, [spec.key]: e.target.value }))
                  }
                  placeholder={spec.placeholder}
                  className="rounded-lg border border-white/15 bg-black/30 px-2 py-1.5 font-mono text-xs font-bold"
                />
              </label>
            ))}
          </div>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal px-4 py-2 text-xs font-bold"
          >
            Cancel
          </button>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => commitActiveUnit(true)}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-4 py-2 text-xs font-extrabold text-amber-300"
            >
              Save & Next Unit
              <ArrowRight className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() => commitActiveUnit(false)}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-5 py-2 text-xs font-extrabold"
            >
              <Check className="h-4 w-4" />
              Save {UNIT_BADGES[activeUnit.id] || activeUnit.name}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 2. WAVE 1 ITEM 6: UNSYNCED MY.SCOUTING PASTE QUEUE ("COMPUTER NIGHT TRAY")
// ============================================================================

export const UnsyncedMyScoutingQueueModal: React.FC<{
  isOpen: boolean;
  contacts: UnitContactEntry[];
  onToggleContactSynced: (contactId: string) => void;
  onMarkAllSynced: () => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}> = ({
  isOpen,
  contacts,
  onToggleContactSynced,
  onMarkAllSynced,
  onClose,
  onToast,
}) => {
  const unsynced = useMemo(() => getUnsyncedMyScoutingContacts(contacts), [contacts]);
  const [recentlySyncedIds, setRecentlySyncedIds] = useState<string[]>([]);

  if (!isOpen) return null;

  const nextUp = unsynced[0] || null;
  const nextUpFormatted = nextUp ? formatForCommissionerTools(nextUp) : '';

  const handleCopyNextAndMarkSynced = () => {
    if (!nextUp) return;
    navigator.clipboard?.writeText(nextUpFormatted).catch(() => {});
    setRecentlySyncedIds((prev) => [nextUp.id, ...prev].slice(0, 10));
    onToggleContactSynced(nextUp.id);
    onToast(`Copied ${nextUp.unitName} (${nextUp.contactDate}) & marked synced!`);
  };

  const handleCopyAllRemaining = () => {
    if (unsynced.length === 0) return;
    const batch = unsynced
      .map((c) => formatForCommissionerTools(c))
      .join('\n\n====================================\n\n');
    navigator.clipboard?.writeText(batch).catch(() => {});
    onToast(`Copied all ${unsynced.length} unsynced contact(s) to clipboard`);
  };

  const recentlySyncedEntries = recentlySyncedIds
    .map((id) => contacts.find((c) => c.id === id))
    .filter((c): c is UnitContactEntry => Boolean(c && c.syncedToMyScouting));

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-3 sm:p-5 backdrop-blur-sm">
      <div className="fieldhouse-card max-h-[90vh] w-full max-w-2xl overflow-y-auto p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
              Wave 1 • Computer Night Tray
            </span>
            <h3 className="font-display text-xl font-extrabold mt-0.5">
              Unsynced my.scouting Contact Queue ({unsynced.length})
            </h3>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              One tap copies the next plain-text contact note for my.scouting Commissioner Tools and marks it synced.
            </p>
          </div>
          <button type="button" onClick={onClose} className="fh-btn-tonal p-2">
            <X className="h-4 w-4" />
          </button>
        </div>

        {nextUp ? (
          <div className="space-y-3">
            <div className="rounded-2xl border border-amber-400/40 bg-amber-500/10 p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
                    Next Up ({1} of {unsynced.length} remaining)
                  </span>
                  <h4 className="text-base font-extrabold">
                    {nextUp.unitName} • {nextUp.contactDate} ({nextUp.contactFormat})
                  </h4>
                </div>
                <button
                  type="button"
                  onClick={handleCopyNextAndMarkSynced}
                  className="fh-btn-primary inline-flex min-h-[42px] items-center gap-2 px-4 text-xs font-extrabold shadow-lg"
                >
                  <ClipboardCopy className="h-4 w-4" />
                  Copy Next & Mark Synced
                </button>
              </div>

              <pre className="whitespace-pre-wrap rounded-xl bg-black/40 p-3 font-mono text-xs leading-relaxed border border-white/10">
                {nextUpFormatted}
              </pre>
            </div>

            {unsynced.length > 1 && (
              <div className="space-y-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-extrabold opacity-80">
                    Queued Behind Next ({unsynced.length - 1})
                  </span>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={handleCopyAllRemaining}
                      className="fh-btn-tonal px-2.5 py-1 text-[11px] font-extrabold"
                    >
                      Copy All ({unsynced.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        onMarkAllSynced();
                        onToast('Marked all contacts synced to my.scouting');
                      }}
                      className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold text-emerald-300"
                    >
                      Mark All Synced
                    </button>
                  </div>
                </div>

                {unsynced.slice(1).map((item) => (
                  <div
                    key={item.id}
                    className="flex items-center justify-between gap-2 rounded-xl bg-black/25 px-3 py-2 text-xs"
                  >
                    <div className="min-w-0">
                      <div className="font-extrabold truncate">
                        {item.unitName} · {item.contactDate} · {item.contactFormat}
                      </div>
                      <div className="text-[11px] opacity-75 truncate">
                        {item.strengthsObserved || item.collaborativeGoals || 'Logged contact'}
                      </div>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        onClick={() => {
                          navigator.clipboard
                            ?.writeText(formatForCommissionerTools(item))
                            .catch(() => {});
                          onToast(`Copied ${item.unitName} log`);
                        }}
                        className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold"
                      >
                        Copy
                      </button>
                      <button
                        type="button"
                        onClick={() => onToggleContactSynced(item.id)}
                        className="fh-btn-tonal px-2.5 py-1 text-[11px] font-extrabold text-emerald-300"
                      >
                        ✓ Synced
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        ) : (
          <div className="fieldhouse-subcard p-6 text-center space-y-2">
            <CheckCircle2 className="h-8 w-8 text-emerald-400 mx-auto" />
            <h4 className="text-base font-extrabold">All Field Contacts Synced!</h4>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Zero unsynced logs waiting for my.scouting Commissioner Tools.
            </p>
          </div>
        )}

        {recentlySyncedEntries.length > 0 && (
          <div className="fieldhouse-subcard p-3 space-y-1.5">
            <div className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-300">
              Synced This Session (Tap Re-queue to undo)
            </div>
            {recentlySyncedEntries.map((item) => (
              <div
                key={item.id}
                className="flex items-center justify-between gap-2 text-xs py-1"
              >
                <span className="opacity-85">
                  ✓ {item.unitName} ({item.contactDate})
                </span>
                <button
                  type="button"
                  onClick={() => {
                    onToggleContactSynced(item.id);
                    setRecentlySyncedIds((prev) => prev.filter((id) => id !== item.id));
                  }}
                  className="fh-btn-tonal inline-flex items-center gap-1 px-2 py-0.5 text-[11px]"
                >
                  <RotateCcw className="h-3 w-3" />
                  Re-queue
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
// 3. WAVE 1 ITEM 7: SELECTIVE SINGLE-UNIT / SINGLE-ORG CLEAR MODAL
// ============================================================================

export const SelectiveSectionClearModal: React.FC<{
  isOpen: boolean;
  state: FieldhouseState;
  initialUnitId?: string | null;
  onExecuteSelectiveClear: (target: SelectiveClearTarget) => void;
  onClose: () => void;
}> = ({ isOpen, state, initialUnitId, onExecuteSelectiveClear, onClose }) => {
  const [selectedScope, setSelectedScope] = useState<string>(
    initialUnitId ? `unit:${initialUnitId}` : 'unit:pack-307'
  );
  const [includeUnitContacts, setIncludeUnitContacts] = useState(false);

  useEffect(() => {
    if (isOpen && initialUnitId) {
      setSelectedScope(`unit:${initialUnitId}`);
    }
  }, [isOpen, initialUnitId]);

  if (!isOpen) return null;

  const isUnitScope = selectedScope.startsWith('unit:');
  const activeUnitId = isUnitScope ? selectedScope.slice(5) : '';
  const activeUnit = state.units.find((u) => u.id === activeUnitId);
  const unitContactCount = activeUnitId
    ? state.contacts.filter((c) => c.unitId === activeUnitId).length
    : 0;

  const handleConfirm = () => {
    if (selectedScope.startsWith('unit:')) {
      onExecuteSelectiveClear({
        kind: 'unit',
        unitId: selectedScope.slice(5),
        includeContacts: includeUnitContacts,
      });
    } else if (selectedScope === 'frontier-rt') {
      onExecuteSelectiveClear({ kind: 'frontier-rt' });
    } else if (selectedScope === 'troop-377') {
      onExecuteSelectiveClear({ kind: 'troop-377' });
    } else if (selectedScope.startsWith('campaign:')) {
      onExecuteSelectiveClear({
        kind: 'troop-campaign',
        campaignId: selectedScope.slice(9),
      });
    }
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-3 sm:p-5 backdrop-blur-sm">
      <div className="fieldhouse-card w-full max-w-lg p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="inline-flex items-center gap-1 text-[11px] font-extrabold uppercase tracking-wider text-rose-300">
              <AlertTriangle className="h-3.5 w-3.5" />
              Wave 1 • Selective Section Reset
            </span>
            <h3 className="font-display text-xl font-extrabold mt-0.5">
              Clear One Unit or Organization Only
            </h3>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Resets only the selected unit or section to blank — keeping every other unit, role, and log untouched.
            </p>
          </div>
          <button type="button" onClick={onClose} className="fh-btn-tonal p-2">
            <X className="h-4 w-4" />
          </button>
        </div>

        <label className="flex flex-col gap-1.5 text-xs">
          <span className="font-extrabold">Choose Section to Clear:</span>
          <select
            value={selectedScope}
            onChange={(e) => setSelectedScope(e.target.value)}
            className="rounded-xl border border-white/15 bg-black/40 px-3 py-2.5 text-xs font-bold"
          >
            <optgroup label="Individual Commissioner Units (6)">
              {state.units.map((u) => (
                <option key={u.id} value={`unit:${u.id}`}>
                  {UNIT_BADGES[u.id] || u.name} ({countEnteredUnitMetrics(u)}/6 metrics · {u.leaders.length} leaders)
                </option>
              ))}
            </optgroup>
            <optgroup label="District & Troop 377 Organizations">
              <option value="frontier-rt">
                Frontier District Roundtable & District Activities ({state.districtActivities.length} cards)
              </option>
              <option value="troop-377">
                All Troop 377F Campaigns, HMSR Camp & Outings ({state.troopCampaigns.length} campaigns)
              </option>
              {state.troopCampaigns.map((c) => (
                <option key={c.id} value={`campaign:${c.id}`}>
                  Single Troop 377 Campaign: {c.title}
                </option>
              ))}
            </optgroup>
          </select>
        </label>

        {isUnitScope && activeUnit && (
          <div className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
            <div className="font-bold text-amber-200">
              {UNIT_BADGES[activeUnit.id] || activeUnit.name} Reset Preview:
            </div>
            <p style={{ color: 'var(--fh-ink-muted)' }}>
              Clears Chartered Org, Meeting Night/Venue, Key-3 roster, my.scouting metrics ({formatMetricCell(activeUnit.unitMetrics?.retention || '')} retention), snapshots, and coaching notes for {activeUnit.name} only.
            </p>
            <label className="flex items-center gap-2 pt-1 cursor-pointer">
              <input
                type="checkbox"
                checked={includeUnitContacts}
                onChange={(e) => setIncludeUnitContacts(e.target.checked)}
                className="rounded"
              />
              <span className="font-bold">
                Also delete {activeUnit.name}&apos;s {unitContactCount} contact log{unitContactCount === 1 ? '' : 's'}
              </span>
            </label>
          </div>
        )}

        <div className="flex items-center justify-end gap-2 pt-2">
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal px-4 py-2 text-xs font-bold"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleConfirm}
            className="inline-flex items-center gap-1.5 rounded-full bg-rose-500 px-4 py-2 text-xs font-extrabold text-white shadow hover:bg-rose-400 transition"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Clear Selected Section Only
          </button>
        </div>
      </div>
    </div>
  );
};
