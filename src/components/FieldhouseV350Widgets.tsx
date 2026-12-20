import React, { useState } from 'react';
import {
  Check,
  CheckCircle2,
  ClipboardCopy,
  Compass,
  Download,
  FileText,
  Flame,
  LocateFixed,
  MapPin,
  Plus,
  QrCode,
  ShieldCheck,
  Sparkles,
  SunDim,
  Trash2,
  Trees,
  X,
} from 'lucide-react';
import {
  CampfireProgramSlot,
  FieldSafetyState,
  FrontierUnit,
  ShakedownSeasonId,
  TrailFieldOpsState,
  UnitContactEntry,
} from '../types';
import { DEFAULT_FIELD_SAFETY } from '../utils/v220DefaultsAndHelpers';
import { ActiveYearWindow, openBrandedPdfHandout } from '../utils/v340Features';
import {
  build911AndCampmasterDispatchBrief,
  buildCampfireProgramText,
  buildCampmasterClearancePassText,
  buildGeoQrUri,
  buildShakedownParentPdfText,
  buildSixUnitExecutiveMatrixRows,
  buildSixUnitMatrixCsv,
  buildSixUnitMatrixHandoutText,
  DEFAULT_TRAIL_FIELD_OPS,
  latLonToUtmGrid,
  LNT_WALKOUT_ITEMS,
  SCOUTMASTER_MINUTES_LIBRARY,
  SHAKEDOWN_DECKS,
  SHAKEDOWN_SEASON_LABELS,
} from '../utils/v350FieldSuite';
import { triggerHaptic } from './HeaderMilestones';
import { PhotoBannerStrip } from './ProUiPrimitives';
import { QrSheetPayload } from './QrAndReportModal';

// ============================================================================
// 1. 6-UNIT EXECUTIVE MATRIX & DISTRICT HUDDLE HEATMAP (FOR 6:15 PM HUDDLE)
// ============================================================================

export const SixUnitExecutiveMatrixCard: React.FC<{
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  yearWindow: ActiveYearWindow;
  commissionerName: string;
  computeDaysSinceFn: (dateStr: string | null) => number | null;
  onSelectUnit: (unitId: string) => void;
  onToast: (msg: string) => void;
}> = ({
  units,
  contacts,
  yearWindow,
  commissionerName,
  computeDaysSinceFn,
  onSelectUnit,
  onToast,
}) => {
  const rows = buildSixUnitExecutiveMatrixRows(
    units,
    contacts,
    yearWindow,
    computeDaysSinceFn
  );

  const scoreCellColor = (val: number) =>
    val >= 4
      ? 'bg-emerald-500/20 text-emerald-200'
      : val === 3
        ? 'bg-amber-500/20 text-amber-200'
        : 'bg-rose-500/25 text-rose-200';

  const handleDownloadCsv = () => {
    triggerHaptic(8);
    const csv = buildSixUnitMatrixCsv(rows, yearWindow.shortLabel);
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `frontier-6-unit-matrix-${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast('Exported 6-Unit District Huddle CSV');
  };

  const handleOpenMatrixPdf = () => {
    triggerHaptic(8);
    const fullText = buildSixUnitMatrixHandoutText(
      rows,
      yearWindow.shortLabel,
      commissionerName
    );
    const ok = openBrandedPdfHandout(
      'Frontier 6-Unit Executive Matrix',
      `6:15 PM District Commissioner Huddle · ${yearWindow.shortLabel}`,
      `Frontier 6-Unit Matrix (${yearWindow.shortLabel})`,
      fullText
    );
    if (!ok) onToast('Allow pop-ups to open 1-page Matrix PDF');
  };

  return (
    <section
      aria-label="6-Unit Executive Matrix and District Huddle Heatmap"
      className="fieldhouse-card overflow-hidden"
    >
      <PhotoBannerStrip
        imageSrc="./images/frontier-ridge.jpg"
        imageAlt="Sunrise mist over Appalachian ridge"
        badge={`6:15 PM STAFF HUDDLE · ${yearWindow.shortLabel.toUpperCase()}`}
        title="6-Unit Executive Heatmap"
        subtitle="Side-by-side health pillars, Key-3 training & cadence for Andy & Abby"
        heightClass="h-36 sm:h-40"
        rightSlot={
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={handleDownloadCsv}
              className="fh-glass-pill inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-bold"
            >
              <Download className="h-3.5 w-3.5 text-emerald-300" />
              CSV
            </button>
            <button
              type="button"
              onClick={handleOpenMatrixPdf}
              className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3 text-xs shadow"
            >
              <FileText className="h-3.5 w-3.5" />
              1-Page PDF
            </button>
          </div>
        }
      />

      <div className="p-5 sm:p-6 space-y-4">
        <div className="overflow-x-auto no-scrollbar">
          <table className="w-full min-w-[640px] text-left text-xs tabular-nums">
            <thead>
              <tr
                className="text-[10px] font-extrabold uppercase tracking-wider"
                style={{
                  color: 'var(--fh-ink-muted)',
                  borderBottom: '1px solid var(--fh-outline)',
                }}
              >
                <th className="py-2.5 pr-3">Unit</th>
                <th className="px-1.5 py-2.5 text-center" title="Membership">M</th>
                <th className="px-1.5 py-2.5 text-center" title="Leadership">L</th>
                <th className="px-1.5 py-2.5 text-center" title="Program">P</th>
                <th className="px-1.5 py-2.5 text-center" title="Advancement">A</th>
                <th className="px-1.5 py-2.5 text-center" title="2027 Renewal">R</th>
                <th className="px-2.5 py-2.5 text-center">Avg</th>
                <th className="px-2.5 py-2.5 text-center">Key-3</th>
                <th className="px-2.5 py-2.5 text-center">Last Visit</th>
                <th className="px-2.5 py-2.5 text-center">5+ Goal</th>
                <th className="py-2.5 pl-2 text-right">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-white/5">
              {rows.map((r) => {
                const u = r.unit;
                const visitTone =
                  r.daysSince === null || r.daysSince >= 35
                    ? 'text-rose-300'
                    : r.daysSince >= 25
                      ? 'text-amber-300'
                      : 'text-emerald-300';
                return (
                  <tr
                    key={u.id}
                    onClick={() => {
                      triggerHaptic(6);
                      onSelectUnit(u.id);
                    }}
                    className="cursor-pointer transition hover:bg-white/5"
                  >
                    <td className="py-3 pr-3">
                      <div className="font-extrabold">{u.name}</div>
                      <div
                        className="truncate max-w-[160px] text-[11px]"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        {u.charteredOrg}
                      </div>
                    </td>
                    {[
                      u.health.membership,
                      u.health.leadership,
                      u.health.program,
                      u.health.advancement,
                      u.health.renewalReadiness,
                    ].map((score, idx) => (
                      <td key={idx} className="px-1 py-3 text-center">
                        <span
                          className={`inline-flex h-6 w-6 items-center justify-center rounded-lg font-mono font-extrabold ${scoreCellColor(score)}`}
                        >
                          {score}
                        </span>
                      </td>
                    ))}
                    <td className="px-2.5 py-3 text-center font-mono font-extrabold">
                      {r.avgPulse.toFixed(1)}
                    </td>
                    <td className="px-2.5 py-3 text-center font-mono">
                      {r.trainedPct}%
                    </td>
                    <td className={`px-2.5 py-3 text-center font-mono font-bold ${visitTone}`}>
                      {r.daysSince === null ? '—' : `${r.daysSince}d`}
                    </td>
                    <td className="px-2.5 py-3 text-center font-mono font-bold">
                      <span
                        className={
                          r.annualCount >= r.targetContacts
                            ? 'text-emerald-300'
                            : 'opacity-80'
                        }
                      >
                        {r.annualCount}/{r.targetContacts}
                      </span>
                    </td>
                    <td className="py-3 pl-2 text-right">
                      <span
                        className={`rounded-full px-2.5 py-1 text-[10px] font-extrabold ${
                          r.statusLabel === 'Priority Visit'
                            ? 'bg-rose-500/20 text-rose-200'
                            : r.statusLabel === 'Due <10d'
                              ? 'bg-amber-500/20 text-amber-200'
                              : 'bg-emerald-500/20 text-emerald-200'
                        }`}
                      >
                        {r.statusLabel}
                      </span>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
        <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          Tap any unit row to open its full photographic dossier · Legend: M = Membership · L = Leadership · P = Program · A = Advancement · R = 2027 Renewal
        </p>
      </div>
    </section>
  );
};

// ============================================================================
// 2. TRAIL & CAMPFIRE PRO SUITE (GPS/UTM + CAMPFIRE + SHAKEDOWN + LNT PASS)
// ============================================================================

export const TrailFieldOpsSuite: React.FC<{
  trailOps?: TrailFieldOpsState;
  fieldSafety?: FieldSafetyState;
  outingName: string;
  onUpdateTrailOps: (updated: TrailFieldOpsState) => void;
  onUpdateFieldSafety: (updated: FieldSafetyState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}> = ({
  trailOps,
  fieldSafety,
  outingName,
  onUpdateTrailOps,
  onUpdateFieldSafety,
  onOpenQrSheet,
  onToast,
}) => {
  const ops = trailOps || DEFAULT_TRAIL_FIELD_OPS;
  const safety = fieldSafety || DEFAULT_FIELD_SAFETY;

  const [gpsBusy, setGpsBusy] = useState(false);
  const [addingWaypoint, setAddingWaypoint] = useState(false);
  const [newWpLabel, setNewWpLabel] = useState('');
  const [addingCampfireSlot, setAddingCampfireSlot] = useState(false);
  const [newSlotTitle, setNewSlotTitle] = useState('');
  const [newSlotLead, setNewSlotLead] = useState('Raven Patrol');
  const [newSlotKind, setNewSlotKind] = useState<CampfireProgramSlot['kind']>('Skit');
  const [mcRedStageOpen, setMcRedStageOpen] = useState(false);

  const activeWaypoint =
    ops.waypoints.find((w) => w.id === ops.activeWaypointId) || ops.waypoints[0];
  const utmGrid = latLonToUtmGrid(activeWaypoint.lat, activeWaypoint.lon);

  const selectedMinute =
    SCOUTMASTER_MINUTES_LIBRARY.find((m) => m.id === ops.selectedMinuteId) ||
    SCOUTMASTER_MINUTES_LIBRARY[0];
  const totalCampfireMin = ops.campfireSlots.reduce((s, x) => s + x.minutes, 0);

  const activeDeck = SHAKEDOWN_DECKS[ops.activeShakedownSeason];
  const checkedDeckCount = activeDeck.filter((i) => ops.checkedShakedownIds[i.id]).length;

  const lntCheckedCount = LNT_WALKOUT_ITEMS.filter((i) => ops.checkedLntIds[i.id]).length;
  const allLntChecked = lntCheckedCount === LNT_WALKOUT_ITEMS.length;

  const handleLockHardwareGps = () => {
    if (typeof navigator === 'undefined' || !('geolocation' in navigator)) {
      onToast('Hardware GPS unavailable in this browser');
      return;
    }
    setGpsBusy(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setGpsBusy(false);
        const elevFt =
          typeof pos.coords.altitude === 'number'
            ? Math.round(pos.coords.altitude * 3.28084)
            : undefined;
        const pinnedId = `wp-gps-${Date.now()}`;
        const label = newWpLabel.trim() || `Live Trailhead Pin (${new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })})`;
        const nextWp = {
          id: pinnedId,
          label,
          lat: pos.coords.latitude,
          lon: pos.coords.longitude,
          elevationFt: elevFt,
          accuracyMeters: pos.coords.accuracy,
          note: 'Locked via device hardware GPS (offline WGS84)',
        };
        onUpdateTrailOps({
          ...ops,
          activeWaypointId: pinnedId,
          waypoints: [nextWp, ...ops.waypoints],
        });
        setNewWpLabel('');
        setAddingWaypoint(false);
        triggerHaptic(14);
        onToast(`Locked GPS: ${latLonToUtmGrid(nextWp.lat, nextWp.lon)}`);
      },
      () => {
        setGpsBusy(false);
        onToast('GPS permission declined or unavailable — using pinned HMSR/Frontier grid');
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-7 items-start">
      {/* 1. OFFLINE GPS WAYPOINT, UTM/USNG TOPO GRID & 911/CAMPMASTER DISPATCH */}
      <section className="lg:col-span-6 fieldhouse-card overflow-hidden">
        <PhotoBannerStrip
          imageSrc="./images/compass-topo.jpg"
          imageAlt="Brass orienteering compass on topographic contour map"
          badge="OFFLINE WGS84 & UTM TOPO GRID"
          title="GPS Waypoints & 911 Dispatch"
          subtitle={utmGrid}
          heightClass="h-36 sm:h-40"
          rightSlot={
            <button
              type="button"
              onClick={handleLockHardwareGps}
              disabled={gpsBusy}
              className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3 text-xs shadow"
            >
              <LocateFixed className={`h-3.5 w-3.5 ${gpsBusy ? 'animate-pulse' : ''}`} />
              {gpsBusy ? 'Locking...' : 'Lock GPS'}
            </button>
          }
        />

        <div className="p-6 space-y-4">
          <div className="flex flex-wrap items-center gap-1.5">
            {ops.waypoints.map((wp) => (
              <button
                key={wp.id}
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  onUpdateTrailOps({ ...ops, activeWaypointId: wp.id });
                }}
                className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                  wp.id === activeWaypoint.id ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
                }`}
              >
                {wp.label.slice(0, 26)}
              </button>
            ))}
            <button
              type="button"
              onClick={() => setAddingWaypoint((v) => !v)}
              className="fh-btn-tonal rounded-full px-2.5 py-1.5 text-xs font-bold"
              title="Name next GPS pin"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>

          {addingWaypoint && (
            <div className="flex gap-2">
              <input
                type="text"
                value={newWpLabel}
                onChange={(e) => setNewWpLabel(e.target.value)}
                placeholder="Label for live GPS pin (e.g. Klondike Sled Check-In)..."
                className="fh-input flex-1 text-xs"
              />
              <button
                type="button"
                onClick={handleLockHardwareGps}
                className="fh-btn-primary px-3.5 py-2 text-xs"
              >
                Pin GPS
              </button>
            </div>
          )}

          <div className="fieldhouse-subcard p-4 space-y-2 tabular-nums text-xs">
            <div className="flex items-center justify-between gap-2">
              <span className="font-extrabold">{activeWaypoint.label}</span>
              {activeWaypoint.elevationFt && (
                <span className="rounded-full bg-emerald-500/20 px-2.5 py-0.5 font-mono text-[11px] font-bold text-emerald-200">
                  {activeWaypoint.elevationFt} ft
                </span>
              )}
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1 font-mono text-[11px]">
              <div className="rounded-xl bg-black/20 px-3 py-2">
                <span className="block text-[10px] opacity-65">LAT / LON (WGS84)</span>
                <strong>
                  {activeWaypoint.lat.toFixed(5)}, {activeWaypoint.lon.toFixed(5)}
                </strong>
              </div>
              <div className="rounded-xl bg-black/20 px-3 py-2">
                <span className="block text-[10px] opacity-65">UTM TOPO GRID</span>
                <strong className="text-amber-300">{utmGrid}</strong>
              </div>
            </div>
            {activeWaypoint.note && (
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {activeWaypoint.note}
              </p>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={async () => {
                triggerHaptic(8);
                const brief = build911AndCampmasterDispatchBrief(
                  activeWaypoint,
                  safety.nearestMedicalFacility,
                  safety.councilEmergencyContact
                );
                await navigator.clipboard?.writeText(brief);
                onToast('Copied 911 / Campmaster UTM & Lat-Lon Dispatch Brief');
              }}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-2 text-xs"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy 911 / Campmaster Brief
            </button>

            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                const geoUri = buildGeoQrUri(activeWaypoint);
                const brief = build911AndCampmasterDispatchBrief(
                  activeWaypoint,
                  safety.nearestMedicalFacility,
                  safety.councilEmergencyContact
                );
                onOpenQrSheet({
                  mode: 'qr',
                  title: activeWaypoint.label,
                  subtitle: `${utmGrid} · Scan to open pin in Maps / OnX`,
                  qrText: geoUri,
                  fullText: brief,
                });
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold"
            >
              <QrCode className="h-3.5 w-3.5" />
              Geo QR Pin
            </button>

            <a
              href={`https://maps.google.com/?q=${activeWaypoint.lat.toFixed(5)},${activeWaypoint.lon.toFixed(5)}`}
              target="_blank"
              rel="noopener noreferrer"
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold"
            >
              <MapPin className="h-3.5 w-3.5" />
              Maps
            </a>
          </div>
        </div>
      </section>

      {/* 2. CAMPFIRE RUN-OF-SHOW & RED-LANTERN NIGHT-VISION STAGE MODE */}
      <section className="lg:col-span-6 fieldhouse-card overflow-hidden">
        <PhotoBannerStrip
          imageSrc="./images/hmsr-camp.jpg"
          imageAlt="Evening campfire ring under pines"
          badge={`~${totalCampfireMin} MIN ARC · SCOUT-LAW VETTED`}
          title="Campfire & Scoutmaster Minute"
          subtitle={ops.campfireTitle}
          heightClass="h-36 sm:h-40"
          rightSlot={
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(10);
                  setMcRedStageOpen(true);
                }}
                className="inline-flex h-8 items-center gap-1.5 rounded-full bg-rose-950/90 px-3 text-xs font-extrabold text-rose-200 ring-1 ring-rose-500/40"
              >
                <SunDim className="h-3.5 w-3.5 text-rose-400" />
                Red Stage
              </button>
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  const txt = buildCampfireProgramText(ops);
                  openBrandedPdfHandout(
                    ops.campfireTitle,
                    `~${totalCampfireMin}-Minute Campfire Run-of-Show · Zero Youth PII`,
                    ops.campfireTitle,
                    txt
                  );
                }}
                className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3 text-xs shadow"
              >
                <FileText className="h-3.5 w-3.5" />
                PDF
              </button>
            </div>
          }
        />

        <div className="p-6 space-y-4">
          <div className="space-y-2">
            <div className="flex items-center justify-between text-xs">
              <span className="font-extrabold uppercase tracking-wider opacity-75">
                Program Arc ({ops.campfireSlots.length} Slots)
              </span>
              <button
                type="button"
                onClick={() => setAddingCampfireSlot((v) => !v)}
                className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
              >
                <Plus className="h-3 w-3" />
                {addingCampfireSlot ? 'Close' : 'Slot'}
              </button>
            </div>

            {addingCampfireSlot && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!newSlotTitle.trim()) return;
                  const slot: CampfireProgramSlot = {
                    id: `cf-${Date.now()}`,
                    kind: newSlotKind,
                    title: newSlotTitle.trim(),
                    leadPatrolOrRole: newSlotLead.trim() || 'Patrol',
                    minutes: 5,
                    scoutLawVetted: true,
                  };
                  onUpdateTrailOps({
                    ...ops,
                    campfireSlots: [...ops.campfireSlots, slot],
                  });
                  setNewSlotTitle('');
                  setAddingCampfireSlot(false);
                }}
                className="fieldhouse-subcard p-3 space-y-2 text-xs"
              >
                <div className="flex gap-2">
                  <select
                    value={newSlotKind}
                    onChange={(e) =>
                      setNewSlotKind(e.target.value as CampfireProgramSlot['kind'])
                    }
                    className="fh-input text-xs"
                  >
                    {(['Opening', 'Song', 'Skit', 'Run-On', 'Minute', 'Closing'] as const).map(
                      (k) => (
                        <option key={k} value={k}>
                          {k}
                        </option>
                      )
                    )}
                  </select>
                  <input
                    type="text"
                    value={newSlotLead}
                    onChange={(e) => setNewSlotLead(e.target.value)}
                    placeholder="Patrol or Role..."
                    className="fh-input flex-1 text-xs"
                  />
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={newSlotTitle}
                    onChange={(e) => setNewSlotTitle(e.target.value)}
                    placeholder="Song or skit title..."
                    className="fh-input flex-1 text-xs"
                  />
                  <button type="submit" className="fh-btn-primary px-3.5 py-1.5 text-xs">
                    Add
                  </button>
                </div>
              </form>
            )}

            <div className="space-y-1.5 max-h-60 overflow-y-auto pr-0.5">
              {ops.campfireSlots.map((slot, idx) => (
                <div
                  key={slot.id}
                  className="fieldhouse-subcard flex items-center justify-between gap-2 px-3.5 py-2.5 text-xs"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-[10px] font-extrabold text-amber-300">
                        #{idx + 1} · {slot.kind} ({slot.minutes}m)
                      </span>
                      <span className="text-[11px] opacity-75">· {slot.leadPatrolOrRole}</span>
                    </div>
                    <p className="truncate font-bold">{slot.title}</p>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateTrailOps({
                          ...ops,
                          campfireSlots: ops.campfireSlots.map((s) =>
                            s.id === slot.id
                              ? { ...s, scoutLawVetted: !s.scoutLawVetted }
                              : s
                          ),
                        })
                      }
                      title="Scout Law & SAFEguarding skit/song check"
                      className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                        slot.scoutLawVetted
                          ? 'bg-emerald-500/20 text-emerald-300'
                          : 'bg-amber-500/20 text-amber-300'
                      }`}
                    >
                      {slot.scoutLawVetted ? 'Vetted ✓' : 'Check'}
                    </button>
                    {ops.campfireSlots.length > 2 && (
                      <button
                        type="button"
                        aria-label={`Remove ${slot.title}`}
                        onClick={() =>
                          onUpdateTrailOps({
                            ...ops,
                            campfireSlots: ops.campfireSlots.filter((s) => s.id !== slot.id),
                          })
                        }
                        className="p-1 text-rose-400 opacity-70 hover:opacity-100"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* Scoutmaster / Commissioner Minute Library Picker */}
          <div className="fieldhouse-subcard p-4 space-y-2.5 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="inline-flex items-center gap-1.5 font-extrabold text-amber-300">
                <Flame className="h-3.5 w-3.5" />
                Scoutmaster Minute Library
              </span>
              <div className="flex flex-wrap gap-1">
                {SCOUTMASTER_MINUTES_LIBRARY.map((m, i) => (
                  <button
                    key={m.id}
                    type="button"
                    onClick={() => onUpdateTrailOps({ ...ops, selectedMinuteId: m.id })}
                    className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                      selectedMinute.id === m.id ? 'fh-btn-primary' : 'fh-btn-tonal opacity-75'
                    }`}
                  >
                    #{i + 1} {m.themeBadge}
                  </button>
                ))}
              </div>
            </div>
            <p className="font-bold">{selectedMinute.title}</p>
            <p className="leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
              {selectedMinute.body}
            </p>
          </div>
        </div>
      </section>

      {/* 3. SEASON-AWARE PATROL GEAR SHAKEDOWN DECK */}
      <section className="lg:col-span-6 fieldhouse-card overflow-hidden">
        <PhotoBannerStrip
          imageSrc="./images/klondike-sled.jpg"
          imageAlt="Klondike winter trail sled and pack gear"
          badge={`${checkedDeckCount}/${activeDeck.length} SHAKEDOWN VERIFIED`}
          title="Seasonal Patrol Gear Shakedown"
          subtitle={SHAKEDOWN_SEASON_LABELS[ops.activeShakedownSeason]}
          heightClass="h-32 sm:h-36"
          rightSlot={
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                const txt = buildShakedownParentPdfText(ops.activeShakedownSeason);
                openBrandedPdfHandout(
                  SHAKEDOWN_SEASON_LABELS[ops.activeShakedownSeason],
                  'Troop 377 & Frontier District Pre-Trip Parent Packing Guide',
                  SHAKEDOWN_SEASON_LABELS[ops.activeShakedownSeason],
                  txt
                );
              }}
              className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3 text-xs shadow"
            >
              <FileText className="h-3.5 w-3.5" />
              Parent PDF
            </button>
          }
        />

        <div className="p-6 space-y-4">
          <div className="flex flex-wrap gap-1.5">
            {(Object.keys(SHAKEDOWN_SEASON_LABELS) as ShakedownSeasonId[]).map((sid) => (
              <button
                key={sid}
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  onUpdateTrailOps({ ...ops, activeShakedownSeason: sid });
                }}
                className={`rounded-full px-3 py-1.5 text-xs font-bold ${
                  ops.activeShakedownSeason === sid
                    ? 'fh-btn-primary'
                    : 'fh-btn-tonal opacity-80'
                }`}
              >
                {SHAKEDOWN_SEASON_LABELS[sid].split(' (')[0]}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {activeDeck.map((item) => {
              const checked = Boolean(ops.checkedShakedownIds[item.id]);
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    triggerHaptic(6);
                    onUpdateTrailOps({
                      ...ops,
                      checkedShakedownIds: {
                        ...ops.checkedShakedownIds,
                        [item.id]: !checked,
                      },
                    });
                  }}
                  className={`fieldhouse-subcard flex items-start gap-2.5 p-3.5 text-left text-xs transition ${
                    checked ? 'ring-1 ring-emerald-400/40' : ''
                  }`}
                >
                  <span
                    className={`mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full ${
                      checked
                        ? 'bg-emerald-500/25 text-emerald-300'
                        : 'bg-white/10 opacity-60'
                    }`}
                  >
                    <Check className="h-3 w-3" />
                  </span>
                  <div className="min-w-0">
                    <p className="font-bold leading-snug">{item.label}</p>
                    <p
                      className="mt-0.5 text-[11px] leading-snug"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {item.detail}
                    </p>
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </section>

      {/* 4. SUNDAY MORNING LEAVE NO TRACE CAMPSITE WALK-OUT & RANGER CLEARANCE PASS */}
      <section className="lg:col-span-6 fieldhouse-card overflow-hidden">
        <PhotoBannerStrip
          imageSrc="./images/trail-bridge.jpg"
          imageAlt="Sunlit Appalachian timber footbridge over clear creek"
          badge={`${lntCheckedCount}/${LNT_WALKOUT_ITEMS.length} LNT SWEEP`}
          title="Sunday Leave No Trace Walk-Out"
          subtitle="Pre-departure fire, micro-trash & trailer pin clearance"
          heightClass="h-32 sm:h-36"
          rightSlot={
            allLntChecked ? (
              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/25 px-3 py-1 text-xs font-extrabold text-emerald-200">
                <ShieldCheck className="h-3.5 w-3.5" />
                Site Clear
              </span>
            ) : undefined
          }
        />

        <div className="p-6 space-y-4">
          <div className="space-y-2">
            {LNT_WALKOUT_ITEMS.map((item) => {
              const checked = Boolean(ops.checkedLntIds[item.id]);
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    triggerHaptic(6);
                    onUpdateTrailOps({
                      ...ops,
                      checkedLntIds: {
                        ...ops.checkedLntIds,
                        [item.id]: !checked,
                      },
                    });
                  }}
                  className="fieldhouse-subcard flex w-full items-center justify-between gap-3 px-3.5 py-2.5 text-left text-xs"
                >
                  <div className="min-w-0">
                    <p className={`font-bold ${checked ? 'text-emerald-300' : ''}`}>
                      {item.label}
                    </p>
                    <p
                      className="truncate text-[11px]"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {item.detail}
                    </p>
                  </div>
                  <span
                    className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full ${
                      checked
                        ? 'bg-emerald-500/25 text-emerald-300'
                        : 'bg-white/10 opacity-60'
                    }`}
                  >
                    <Check className="h-3.5 w-3.5" />
                  </span>
                </button>
              );
            })}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                const allTrue: Record<string, boolean> = {};
                LNT_WALKOUT_ITEMS.forEach((i) => {
                  allTrue[i.id] = true;
                });
                onUpdateTrailOps({ ...ops, checkedLntIds: allTrue });
              }}
              className="fh-btn-tonal px-3.5 py-2 text-xs font-bold"
            >
              Check All 6
            </button>

            <button
              type="button"
              onClick={() => {
                triggerHaptic(14);
                const stamp = new Date().toLocaleString('en-US', {
                  month: 'short',
                  day: 'numeric',
                  year: 'numeric',
                  hour: 'numeric',
                  minute: '2-digit',
                });
                const allTrue: Record<string, boolean> = {};
                LNT_WALKOUT_ITEMS.forEach((i) => {
                  allTrue[i.id] = true;
                });
                onUpdateTrailOps({
                  ...ops,
                  checkedLntIds: allTrue,
                  lastLntClearanceStamp: stamp,
                });
                onUpdateFieldSafety({
                  ...safety,
                  annualCampoutNights: safety.annualCampoutNights + 2,
                  annualServiceHours: safety.annualServiceHours + 4,
                  lastGoodTurnProject: `LNT Campsite Sweep — ${outingName}`,
                });
                const passText = buildCampmasterClearancePassText(
                  outingName,
                  LNT_WALKOUT_ITEMS.length,
                  LNT_WALKOUT_ITEMS.length,
                  stamp
                );
                onOpenQrSheet({
                  mode: 'qr',
                  title: 'Campmaster LNT Clearance Pass',
                  subtitle: `Troop 377 · ${outingName} · Cleared ${stamp}`,
                  qrText: `FFH1|LNT|Troop 377|${outingName}|Cleared ${stamp}`,
                  fullText: passText,
                });
                onToast('Logged +2 Campout Nights & +4 Conservation Hours — Clearance Pass Ready');
              }}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-2 text-xs"
            >
              <Trees className="h-3.5 w-3.5" />
              Log Weekend &amp; Show Campmaster Pass
            </button>
          </div>
        </div>
      </section>

      {/* FULL-SCREEN ZERO-BLUE-LIGHT RED-LANTERN MC CAMPFIRE TELEPROMPTER */}
      {mcRedStageOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Red-Lantern Campfire MC Stage Teleprompter"
          className="fixed inset-0 z-50 flex flex-col justify-between bg-black p-5 sm:p-8 text-red-500 overflow-y-auto"
        >
          <div className="mx-auto w-full max-w-2xl space-y-5">
            <div className="flex items-center justify-between border-b border-red-900/60 pb-4">
              <div>
                <span className="text-[11px] font-extrabold uppercase tracking-widest text-red-500/80">
                  ZERO-BLUE-LIGHT NIGHT-VISION MC STAGE MODE
                </span>
                <h2 className="font-display text-2xl font-bold text-red-400 mt-0.5">
                  {ops.campfireTitle} (~{totalCampfireMin}m)
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setMcRedStageOpen(false)}
                className="inline-flex items-center gap-1.5 rounded-full border border-red-700/60 bg-red-950/60 px-4 py-2 text-xs font-extrabold text-red-300"
              >
                <X className="h-4 w-4" />
                Exit Stage
              </button>
            </div>

            <div className="space-y-3">
              {ops.campfireSlots.map((slot, idx) => (
                <div
                  key={slot.id}
                  className="rounded-2xl border border-red-900/50 bg-red-950/25 px-4 py-3"
                >
                  <div className="flex items-center justify-between text-xs font-mono font-bold text-red-400/80">
                    <span>
                      #{idx + 1} · {slot.kind.toUpperCase()} ({slot.minutes} MIN)
                    </span>
                    <span>{slot.leadPatrolOrRole}</span>
                  </div>
                  <p className="mt-1 text-base font-extrabold text-red-300">{slot.title}</p>
                </div>
              ))}
            </div>

            <div className="rounded-3xl border border-red-800/60 bg-red-950/30 p-5 space-y-2">
              <span className="text-[11px] font-extrabold uppercase tracking-wider text-red-400">
                SCOUTMASTER / COMMISSIONER MINUTE — {selectedMinute.title.toUpperCase()}
              </span>
              <p className="text-base leading-relaxed font-semibold text-red-300">
                {selectedMinute.body}
              </p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
