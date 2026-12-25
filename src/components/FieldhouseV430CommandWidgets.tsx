import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Calendar,
  CheckCircle2,
  ClipboardCopy,
  Compass,
  Download,
  QrCode,
  Scale,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Sun,
  Truck,
  Vote,
} from 'lucide-react';
import {
  DistrictOpsV410State,
  FieldOpsV430State,
  FieldVenueAlmanacId,
  FieldhouseState,
  StationJudgeEntry,
} from '../types';
import { encodeQrMatrix } from '../utils/qrCode';
import { parseScannedQrPayload } from '../utils/workspaceMergeAndClean';
import {
  EAP_INCIDENT_CHECKLIST_ITEMS,
  FRONTIER_VENUE_ALMANAC_SPECS,
  QrBeamPresetId,
  SIX_PORTFOLIO_UNIT_LABELS,
  buildDeliveryDayDispatchHtml,
  buildDeliveryDayDispatchText,
  buildGentleUnitJan1CheckInMessage,
  buildJan1CorCutoverBriefForDistrict,
  buildManualSingleEventIcs,
  buildQrBeamPresets,
  computeDaysUntilJan1Cutover,
  computeDeliveryDayTotals,
  computeOfflineDaylightAlmanac,
  evaluateGrandfathering2027,
  evaluateLeadershipAndActivityScenario2027,
  evaluateTentingScenario2027,
  resolveFieldOpsV430,
} from '../utils/v430CommandSuite';
import { resolveDistrictOpsV410 } from '../utils/v410DistrictSuite';

function copyTextHelper(text: string, label: string, onToast: (msg: string) => void) {
  if (navigator.clipboard?.writeText) {
    navigator.clipboard
      .writeText(text)
      .then(() => onToast(`Copied ${label}`))
      .catch(() => onToast(`Ready to copy ${label}`));
  } else {
    onToast(`Copied ${label}`);
  }
}

function downloadFileHelper(filename: string, mime: string, content: string, onToast: (msg: string) => void) {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  onToast(`Downloaded ${filename}`);
}

const OfflineSvgQr: React.FC<{ payload: string; sizePx?: number }> = ({ payload, sizePx = 188 }) => {
  const matrix = useMemo(() => encodeQrMatrix(payload || 'FRONTIER FIELDHOUSE'), [payload]);
  const n = matrix.length;
  const quiet = 3;
  const total = n + quiet * 2;

  return (
    <div className="inline-flex items-center justify-center rounded-2xl bg-white p-2.5 shadow-lg">
      <svg
        width={sizePx}
        height={sizePx}
        viewBox={`0 0 ${total} ${total}`}
        shapeRendering="crispEdges"
        role="img"
        aria-label="Offline scannable QR code"
      >
        <rect x={0} y={0} width={total} height={total} fill="#ffffff" />
        {matrix.map((row, r) =>
          row.map((dark, c) =>
            dark ? (
              <rect
                key={`${r}-${c}`}
                x={c + quiet}
                y={r + quiet}
                width={1}
                height={1}
                fill="#09130f"
              />
            ) : null
          )
        )}
      </svg>
    </div>
  );
};

// ============================================================================
// 1. JAN 1, 2027 CUTOVER & CHARTER-PARTNER (COR) TRIAGE MATRIX (MY 6 UNITS)
// ============================================================================

export const Jan1CorCutoverTriageCard: React.FC<{
  state: FieldhouseState;
  onUpdateV430: (updated: FieldOpsV430State) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateV430, onToast }) => {
  const v430 = resolveFieldOpsV430(state);
  const daysLeft = computeDaysUntilJan1Cutover();

  const corReadyCount = SIX_PORTFOLIO_UNIT_LABELS.filter(
    (u) => v430.corTriageByUnit[u.unitId]?.corSignoffReady
  ).length;
  const key3ReadyCount = SIX_PORTFOLIO_UNIT_LABELS.filter(
    (u) => v430.corTriageByUnit[u.unitId]?.key3ActiveAndSafeguardingCurrent
  ).length;
  const feb2028Count = SIX_PORTFOLIO_UNIT_LABELS.filter(
    (u) => v430.corTriageByUnit[u.unitId]?.feb2028CycleBriefed
  ).length;

  const updateRow = (
    unitId: string,
    patch: Partial<FieldOpsV430State['corTriageByUnit'][string]>
  ) => {
    const cur = v430.corTriageByUnit[unitId] || {
      unitId,
      corSignoffReady: false,
      key3ActiveAndSafeguardingCurrent: false,
      councilSyncExceptionsCount: 0,
      charterAgreementDate: '',
      feb2028CycleBriefed: false,
    };
    onUpdateV430({
      ...v430,
      corTriageByUnit: {
        ...v430.corTriageByUnit,
        [unitId]: { ...cur, ...patch, unitId },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            V4.3 • Jan 1, 2027 Grace-Period Cutover &amp; COR Triage
          </span>
          <h3 className="text-base font-extrabold mt-0.5">
            6-Unit Charter Partner (COR) &amp; Active-Registration Matrix
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            {daysLeft > 0
              ? `${daysLeft} day(s) until Dec 31, 2026 grace periods expire — active registration & SAFEguarding required Jan 1, 2027.`
              : 'Jan 1, 2027 active-registration cutover in effect • prepping Feb 2028 common renewal cycle.'}
          </p>
        </div>

        <div className="flex flex-wrap gap-2 text-xs font-extrabold">
          <span className="rounded-full bg-emerald-500/15 px-3 py-1 text-emerald-300">
            COR {corReadyCount}/6
          </span>
          <span className="rounded-full bg-amber-500/15 px-3 py-1 text-amber-300">
            Key-3 &amp; SAFEguarding {key3ReadyCount}/6
          </span>
          <span className="rounded-full bg-sky-500/15 px-3 py-1 text-sky-300">
            Feb ’28 Briefed {feb2028Count}/6
          </span>
        </div>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {SIX_PORTFOLIO_UNIT_LABELS.map((u) => {
          const row = v430.corTriageByUnit[u.unitId] || {
            unitId: u.unitId,
            corSignoffReady: false,
            key3ActiveAndSafeguardingCurrent: false,
            councilSyncExceptionsCount: 0,
            charterAgreementDate: '',
            feb2028CycleBriefed: false,
          };
          const allClear =
            row.corSignoffReady &&
            row.key3ActiveAndSafeguardingCurrent &&
            row.councilSyncExceptionsCount === 0;

          return (
            <div key={u.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <span className="text-sm font-extrabold">{u.badge}</span>
                <button
                  type="button"
                  onClick={() =>
                    copyTextHelper(
                      buildGentleUnitJan1CheckInMessage(u.badge),
                      `${u.badge} Jan 1 check-in`,
                      onToast
                    )
                  }
                  className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                >
                  <ClipboardCopy className="h-3 w-3" />
                  Check-In Note
                </button>
              </div>

              <div className="flex flex-wrap gap-1.5">
                <button
                  type="button"
                  onClick={() => updateRow(u.unitId, { corSignoffReady: !row.corSignoffReady })}
                  className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold transition ${
                    row.corSignoffReady
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {row.corSignoffReady ? '✓ COR Sign-Off' : 'COR Pending'}
                </button>

                <button
                  type="button"
                  onClick={() =>
                    updateRow(u.unitId, {
                      key3ActiveAndSafeguardingCurrent: !row.key3ActiveAndSafeguardingCurrent,
                    })
                  }
                  className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold transition ${
                    row.key3ActiveAndSafeguardingCurrent
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {row.key3ActiveAndSafeguardingCurrent ? '✓ Key-3 & YPT' : 'Key-3 / YPT Check'}
                </button>

                <button
                  type="button"
                  onClick={() =>
                    updateRow(u.unitId, { feb2028CycleBriefed: !row.feb2028CycleBriefed })
                  }
                  className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold transition ${
                    row.feb2028CycleBriefed
                      ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {row.feb2028CycleBriefed ? '✓ Feb ’28 Cycle' : 'Feb ’28 Cycle'}
                </button>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1 text-xs">
                <div className="flex items-center gap-1.5">
                  <span style={{ color: 'var(--fh-ink-muted)' }}>Sync Exceptions:</span>
                  <button
                    type="button"
                    onClick={() =>
                      updateRow(u.unitId, {
                        councilSyncExceptionsCount: Math.max(0, row.councilSyncExceptionsCount - 1),
                      })
                    }
                    className="fh-btn-tonal h-6 w-6 text-xs font-extrabold"
                  >
                    −
                  </button>
                  <span
                    className={`min-w-[18px] text-center font-extrabold ${
                      row.councilSyncExceptionsCount > 0 ? 'text-amber-400' : 'text-emerald-400'
                    }`}
                  >
                    {row.councilSyncExceptionsCount}
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      updateRow(u.unitId, {
                        councilSyncExceptionsCount: row.councilSyncExceptionsCount + 1,
                      })
                    }
                    className="fh-btn-tonal h-6 w-6 text-xs font-extrabold"
                  >
                    +
                  </button>
                </div>

                <input
                  type="date"
                  aria-label={`${u.badge} Charter Agreement Date`}
                  value={row.charterAgreementDate}
                  onChange={(e) => updateRow(u.unitId, { charterAgreementDate: e.target.value })}
                  className="rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-[11px]"
                />
              </div>

              {allClear && (
                <div className="text-[11px] font-bold text-emerald-400">
                  ✓ Ready for Jan 1, 2027 Active-Registration Cutover
                </div>
              )}
            </div>
          );
        })}
      </div>

      <button
        type="button"
        onClick={() =>
          copyTextHelper(
            buildJan1CorCutoverBriefForDistrict(state),
            'Jan 1 Cutover Brief for Andy & Abby',
            onToast
          )
        }
        className="fh-btn-primary inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs font-extrabold"
      >
        <ShieldCheck className="h-4 w-4" />
        Copy Jan 1 Cutover &amp; COR Brief for Andy Rimby &amp; Abby Wertman
      </button>
    </section>
  );
};

// ============================================================================
// 2. FEB 8, 2027 FUNDRAISER DELIVERY-DAY TAILGATE DISPATCH (TROOP 377F)
// ============================================================================

export const DeliveryDayTailgateDispatchCard: React.FC<{
  state: FieldhouseState;
  onUpdateV430: (updated: FieldOpsV430State) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateV430, onToast }) => {
  const v430 = resolveFieldOpsV430(state);
  const totals = computeDeliveryDayTotals(v430.deliveryDayBays);
  const [newBayLabel, setNewBayLabel] = useState('');
  const [newBayLead, setNewBayLead] = useState('');

  const updateBay = (
    bayId: string,
    patch: Partial<FieldOpsV430State['deliveryDayBays'][number]>
  ) => {
    onUpdateV430({
      ...v430,
      deliveryDayBays: v430.deliveryDayBays.map((b) => (b.id === bayId ? { ...b, ...patch } : b)),
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            V4.3 • Feb 8, 2027 Delivery-Day Tailgate Dispatch
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Truck className="h-4 w-4 text-amber-400" />
            Krispy Kreme &amp; Giving Bean Pickup Bay Tracker
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Aggregate patrol &amp; adult pickup bays (strictly zero youth PII) — synced two-way with
            Pixel Watch 4 Tailgate Tally.
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            onUpdateV430({ ...v430, masterTruckVerified: !v430.masterTruckVerified })
          }
          className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
            v430.masterTruckVerified
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
          }`}
        >
          {v430.masterTruckVerified ? '✓ Master Truck Count Verified' : 'Verify Truck Unload'}
        </button>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 text-center">
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Sorted
          </div>
          <div className="text-sm font-extrabold text-amber-300">
            {totals.sortedCount}/{totals.totalBays}
          </div>
        </div>
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Loaded Out
          </div>
          <div className="text-sm font-extrabold text-emerald-400">
            {totals.pickedUpCount}/{totals.totalBays}
          </div>
        </div>
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Glazed Doz
          </div>
          <div className="text-sm font-extrabold">{totals.totalGlazedDozens}</div>
        </div>
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Assorted Doz
          </div>
          <div className="text-sm font-extrabold">{totals.totalAssortedDozens}</div>
        </div>
        <div className="fieldhouse-subcard p-2.5 col-span-2 sm:col-span-1">
          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Giving Bean
          </div>
          <div className="text-sm font-extrabold">{totals.totalCoffeeBags} bags</div>
        </div>
      </div>

      <div className="space-y-2.5">
        {v430.deliveryDayBays.map((bay) => (
          <div key={bay.id} className="fieldhouse-subcard p-3.5 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <div className="text-xs font-extrabold">{bay.bayLabel}</div>
                <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Lead: <strong>{bay.leadAdult}</strong>
                </div>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => updateBay(bay.id, { sortedReady: !bay.sortedReady })}
                  className={`rounded-xl px-2.5 py-1 text-[11px] font-extrabold ${
                    bay.sortedReady
                      ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {bay.sortedReady ? '✓ Sorted' : 'Sort'}
                </button>
                <button
                  type="button"
                  onClick={() =>
                    updateBay(bay.id, {
                      sortedReady: !bay.pickedUpComplete ? true : bay.sortedReady,
                      pickedUpComplete: !bay.pickedUpComplete,
                    })
                  }
                  className={`rounded-xl px-2.5 py-1 text-[11px] font-extrabold ${
                    bay.pickedUpComplete
                      ? 'bg-emerald-500/25 text-emerald-300 border border-emerald-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {bay.pickedUpComplete ? '✓ Loaded' : 'Load Out'}
                </button>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-2 text-xs">
              <label className="flex flex-col gap-1">
                <span className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Glazed Doz
                </span>
                <input
                  type="number"
                  min={0}
                  value={bay.glazedDozensOrdered}
                  onChange={(e) =>
                    updateBay(bay.id, {
                      glazedDozensOrdered: Math.max(0, parseInt(e.target.value || '0', 10) || 0),
                    })
                  }
                  className="rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-bold"
                />
              </label>

              <label className="flex flex-col gap-1">
                <span className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Assorted Doz
                </span>
                <input
                  type="number"
                  min={0}
                  value={bay.assortedDozensOrdered}
                  onChange={(e) =>
                    updateBay(bay.id, {
                      assortedDozensOrdered: Math.max(0, parseInt(e.target.value || '0', 10) || 0),
                    })
                  }
                  className="rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-bold"
                />
              </label>

              <label className="flex flex-col gap-1">
                <span className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Coffee Bags
                </span>
                <input
                  type="number"
                  min={0}
                  value={bay.coffeeBagsOrdered}
                  onChange={(e) =>
                    updateBay(bay.id, {
                      coffeeBagsOrdered: Math.max(0, parseInt(e.target.value || '0', 10) || 0),
                    })
                  }
                  className="rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-bold"
                />
              </label>
            </div>
          </div>
        ))}
        {v430.deliveryDayBays.length === 0 && (
          <p className="fieldhouse-subcard p-3.5 text-center text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            No pickup bays configured yet — add your patrol or staging bays below.
          </p>
        )}
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault();
          if (!newBayLabel.trim()) return;
          onUpdateV430({
            ...v430,
            deliveryDayBays: [
              ...v430.deliveryDayBays,
              {
                id: `bay-${Date.now()}`,
                bayLabel: newBayLabel.trim(),
                leadAdult: newBayLead.trim() || 'Chad Geist',
                glazedDozensOrdered: 0,
                assortedDozensOrdered: 0,
                coffeeBagsOrdered: 0,
                sortedReady: false,
                pickedUpComplete: false,
                varianceNote: '',
              },
            ],
          });
          setNewBayLabel('');
          setNewBayLead('');
          onToast('Added pickup bay');
        }}
        className="grid grid-cols-1 sm:grid-cols-12 gap-2"
      >
        <input
          type="text"
          placeholder="Add Pickup Bay / Patrol name..."
          value={newBayLabel}
          onChange={(e) => setNewBayLabel(e.target.value)}
          className="sm:col-span-6 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <input
          type="text"
          placeholder="Adult Lead (optional)"
          value={newBayLead}
          onChange={(e) => setNewBayLead(e.target.value)}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <button type="submit" className="fh-btn-tonal sm:col-span-2 py-2 text-xs font-extrabold">
          + Add Bay
        </button>
      </form>

      <input
        type="text"
        placeholder="Tailgate variance / extra boxes note (e.g., +2 extra glazed dozens available)"
        value={v430.deliveryVarianceSummary}
        onChange={(e) => onUpdateV430({ ...v430, deliveryVarianceSummary: e.target.value })}
        className="w-full rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
      />

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() =>
            copyTextHelper(buildDeliveryDayDispatchText(state), 'Feb 8 Tailgate Sheet', onToast)
          }
          className="fh-btn-primary inline-flex flex-1 min-h-[42px] items-center justify-center gap-1.5 px-4 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Tailgate Dispatch
        </button>

        <button
          type="button"
          onClick={() =>
            downloadFileHelper(
              'Troop-377F-Feb-8-2027-Delivery-Dispatch.html',
              'text/html;charset=utf-8',
              buildDeliveryDayDispatchHtml(state),
              onToast
            )
          }
          className="fh-btn-tonal inline-flex flex-1 min-h-[42px] items-center justify-center gap-1.5 px-4 text-xs font-extrabold"
        >
          <Download className="h-3.5 w-3.5" />
          Download Bay Sheet (.HTML)
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 3. 100% OFFLINE QR "FIELDHOUSE BEAM" & MAYOR SCORE PACKET IMPORTER
// ============================================================================

export const OfflineQrFieldhouseBeamCard: React.FC<{
  state: FieldhouseState;
  onImportStationPacket?: (stationName: string, entries: StationJudgeEntry[]) => void;
  onToast: (msg: string) => void;
}> = ({ state, onImportStationPacket, onToast }) => {
  const presets = useMemo(() => buildQrBeamPresets(state), [state]);
  const [selectedId, setSelectedId] = useState<QrBeamPresetId>('oley-rt');
  const [incomingRaw, setIncomingRaw] = useState('');

  const activeSpec = presets.find((p) => p.id === selectedId) || presets[0];

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-400">
            V4.3 • 100% Offline QR &ldquo;Fieldhouse Beam&rdquo;
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <QrCode className="h-4 w-4 text-amber-400" />
            Zero-Signal Church Basement &amp; Campsite QR Handouts
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Generated locally via ISO/IEC 18004 matrix — also available right on your Pixel Watch 4
            wrist screen.
          </p>
        </div>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {presets.map((p) => (
          <button
            key={p.id}
            type="button"
            onClick={() => setSelectedId(p.id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              p.id === activeSpec.id
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {p.title}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 flex flex-col sm:flex-row items-center gap-4">
        <OfflineSvgQr payload={activeSpec.payload} sizePx={176} />
        <div className="flex-1 space-y-2 text-center sm:text-left">
          <div className="text-sm font-extrabold">{activeSpec.title}</div>
          <div className="text-xs text-amber-300 font-semibold">{activeSpec.subtitle}</div>
          <pre className="whitespace-pre-wrap rounded-xl bg-black/30 p-2.5 text-[11px] leading-relaxed text-slate-200 font-mono">
            {activeSpec.payload}
          </pre>
          <button
            type="button"
            onClick={() => copyTextHelper(activeSpec.payload, activeSpec.title, onToast)}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Beam Payload
          </button>
        </div>
      </div>

      {onImportStationPacket && (
        <div className="fieldhouse-subcard p-3.5 space-y-2">
          <div className="text-xs font-extrabold">
            Mayor HQ Offline Score Packet Receiver (<code>FFH1|STATION|...</code>)
          </div>
          <div className="flex flex-col sm:flex-row gap-2">
            <input
              type="text"
              placeholder="Paste scanned FFH1|STATION|Station Name|Patrol,24,23,25,24 payload..."
              value={incomingRaw}
              onChange={(e) => setIncomingRaw(e.target.value)}
              className="flex-1 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-mono"
            />
            <button
              type="button"
              onClick={() => {
                const parsed = parseScannedQrPayload(incomingRaw);
                if (parsed.kind === 'station' && parsed.entries && parsed.entries.length > 0) {
                  onImportStationPacket(
                    parsed.stationName || 'Imported Station',
                    parsed.entries
                  );
                  setIncomingRaw('');
                } else {
                  onToast('Enter a valid FFH1|STATION|... score packet');
                }
              }}
              className="fh-btn-primary px-4 py-2 text-xs font-extrabold"
            >
              Merge into Mayor Standings
            </button>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. INTERACTIVE 2027 "CAN WE DO THIS?" POLICY & GRANDFATHERING SIMULATOR
// ============================================================================

export const Interactive2027PolicySimulatorCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [mode, setMode] = useState<'tenting' | 'leadership' | 'grandfathering'>('tenting');

  // Tenting inputs
  const [program, setProgram] = useState<'Scouts BSA' | 'Cub Scouts'>('Scouts BSA');
  const [soloTent, setSoloTent] = useState(false);
  const [adultInTent, setAdultInTent] = useState(false);
  const [adultIsParent, setAdultIsParent] = useState(true);
  const [sameGender, setSameGender] = useState(true);
  const [olderAge, setOlderAge] = useState(14);
  const [youngerAge, setYoungerAge] = useState(13);

  // Leadership / Activity inputs
  const [reg21Total, setReg21Total] = useState(2);
  const [mbcOnlyCount, setMbcOnlyCount] = useState(0);
  const [isOvernight, setIsOvernight] = useState(true);
  const [femaleYouth, setFemaleYouth] = useState(true);
  const [femaleAdultOvernight, setFemaleAdultOvernight] = useState(true);
  const [eScooterPlanned, setEScooterPlanned] = useState(false);

  // Grandfathering inputs
  const [advType, setAdvType] = useState<'Rank' | 'Merit Badge'>('Rank');
  const [underwayPre2027, setUnderwayPre2027] = useState(true);

  const verdict = useMemo(() => {
    if (mode === 'tenting') {
      return evaluateTentingScenario2027({
        program,
        adultInTentWithYouth: adultInTent,
        adultIsParentOrGuardian: adultIsParent,
        sameGenderYouth: sameGender,
        olderYouthAge: olderAge,
        youngerYouthAge: youngerAge,
        soloTent,
      });
    }
    if (mode === 'leadership') {
      return evaluateLeadershipAndActivityScenario2027({
        totalRegistered21PlusAdults: reg21Total,
        mbcOnlyAdultsIncludedAbove: mbcOnlyCount,
        isOvernight,
        femaleYouthPresent: femaleYouth,
        registeredFemale21PlusPresentOvernight: femaleAdultOvernight,
        eBikeOrEScooterPlanned: eScooterPlanned,
      });
    }
    return evaluateGrandfathering2027(advType, underwayPre2027);
  }, [
    mode,
    program,
    adultInTent,
    adultIsParent,
    sameGender,
    olderAge,
    youngerAge,
    soloTent,
    reg21Total,
    mbcOnlyCount,
    isOvernight,
    femaleYouth,
    femaleAdultOvernight,
    eScooterPlanned,
    advType,
    underwayPre2027,
  ]);

  const badgeStyles =
    verdict.level === 'PASS'
      ? 'bg-emerald-500/20 border-emerald-500/40 text-emerald-300'
      : verdict.level === 'CAUTION'
        ? 'bg-amber-500/20 border-amber-500/40 text-amber-300'
        : 'bg-rose-500/20 border-rose-500/40 text-rose-300';

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div>
        <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
          V4.3 • Interactive 2027 &ldquo;Can We Do This?&rdquo; Simulator
        </span>
        <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
          <Scale className="h-4 w-4 text-amber-400" />
          Early 2027 GTSS &amp; Jan 1 GTA Grandfathering Verdict Wizard
        </h3>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {(
          [
            ['tenting', 'Tenting & Age Gap'],
            ['leadership', 'Two-Deep / Overnight / E-Scooter'],
            ['grandfathering', 'Jan 1 GTA 7.0.4.3 Grandfathering'],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => setMode(id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              mode === id
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {mode === 'tenting' && (
        <div className="fieldhouse-subcard p-3.5 space-y-3 text-xs">
          <div className="flex flex-wrap gap-2">
            {(['Scouts BSA', 'Cub Scouts'] as const).map((p) => (
              <button
                key={p}
                type="button"
                onClick={() => setProgram(p)}
                className={`rounded-xl px-3 py-1.5 font-extrabold ${
                  program === p ? 'bg-emerald-500 text-slate-950' : 'bg-white/5 text-slate-200'
                }`}
              >
                {p}
              </button>
            ))}
            <button
              type="button"
              onClick={() => setSoloTent(!soloTent)}
              className={`rounded-xl px-3 py-1.5 font-extrabold ${
                soloTent ? 'bg-amber-500 text-slate-950' : 'bg-white/5 text-slate-200'
              }`}
            >
              {soloTent ? '✓ Solo Youth Tent' : 'Shared Tent'}
            </button>
            <button
              type="button"
              onClick={() => setAdultInTent(!adultInTent)}
              className={`rounded-xl px-3 py-1.5 font-extrabold ${
                adultInTent ? 'bg-rose-500 text-white' : 'bg-white/5 text-slate-200'
              }`}
            >
              {adultInTent ? 'Adult in Tent: YES' : 'Adult in Tent: NO'}
            </button>
          </div>

          {adultInTent ? (
            <button
              type="button"
              onClick={() => setAdultIsParent(!adultIsParent)}
              className="fh-btn-tonal px-3 py-1.5 text-xs font-bold"
            >
              Adult Relationship: {adultIsParent ? 'Parent / Legal Guardian' : 'Non-Parent Leader'}
            </button>
          ) : (
            !soloTent && (
              <div className="flex flex-wrap items-center gap-3">
                <button
                  type="button"
                  onClick={() => setSameGender(!sameGender)}
                  className="fh-btn-tonal px-3 py-1.5 text-xs font-bold"
                >
                  Youth Gender: {sameGender ? 'Same Gender' : 'Mixed Gender'}
                </button>
                <label className="inline-flex items-center gap-1.5">
                  <span>Older Age:</span>
                  <input
                    type="number"
                    min={5}
                    max={20}
                    value={olderAge}
                    onChange={(e) => setOlderAge(parseInt(e.target.value || '14', 10) || 14)}
                    className="w-14 rounded-lg border border-white/10 bg-black/30 px-2 py-1 font-bold"
                  />
                </label>
                <label className="inline-flex items-center gap-1.5">
                  <span>Younger Age:</span>
                  <input
                    type="number"
                    min={5}
                    max={20}
                    value={youngerAge}
                    onChange={(e) => setYoungerAge(parseInt(e.target.value || '13', 10) || 13)}
                    className="w-14 rounded-lg border border-white/10 bg-black/30 px-2 py-1 font-bold"
                  />
                </label>
              </div>
            )
          )}
        </div>
      )}

      {mode === 'leadership' && (
        <div className="fieldhouse-subcard p-3.5 space-y-3 text-xs">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <label className="flex items-center justify-between gap-2">
              <span>Registered Adults 21+ Attending:</span>
              <input
                type="number"
                min={0}
                max={30}
                value={reg21Total}
                onChange={(e) => setReg21Total(Math.max(0, parseInt(e.target.value || '0', 10) || 0))}
                className="w-16 rounded-lg border border-white/10 bg-black/30 px-2 py-1 font-bold"
              />
            </label>
            <label className="flex items-center justify-between gap-2">
              <span>Of those, MBC-Only Registration:</span>
              <input
                type="number"
                min={0}
                max={30}
                value={mbcOnlyCount}
                onChange={(e) =>
                  setMbcOnlyCount(Math.max(0, parseInt(e.target.value || '0', 10) || 0))
                }
                className="w-16 rounded-lg border border-white/10 bg-black/30 px-2 py-1 font-bold"
              />
            </label>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setIsOvernight(!isOvernight)}
              className="fh-btn-tonal px-3 py-1.5 font-bold"
            >
              Activity Type: {isOvernight ? 'Overnight Campout' : 'Daytime-Only Activity'}
            </button>
            <button
              type="button"
              onClick={() => setFemaleYouth(!femaleYouth)}
              className="fh-btn-tonal px-3 py-1.5 font-bold"
            >
              Female Youth Present: {femaleYouth ? 'YES' : 'NO'}
            </button>
            {femaleYouth && (
              <button
                type="button"
                onClick={() => setFemaleAdultOvernight(!femaleAdultOvernight)}
                className="fh-btn-tonal px-3 py-1.5 font-bold"
              >
                Reg. Female Leader 21+: {femaleAdultOvernight ? 'Present' : 'Not Present'}
              </button>
            )}
            <button
              type="button"
              onClick={() => setEScooterPlanned(!eScooterPlanned)}
              className={`rounded-xl px-3 py-1.5 font-extrabold ${
                eScooterPlanned ? 'bg-rose-500 text-white' : 'bg-white/5 text-slate-200'
              }`}
            >
              {eScooterPlanned ? '⚠ E-Scooter / E-Bike Included' : 'No E-Scooters / E-Bikes'}
            </button>
          </div>
        </div>
      )}

      {mode === 'grandfathering' && (
        <div className="fieldhouse-subcard p-3.5 flex flex-wrap items-center gap-2 text-xs">
          {(['Rank', 'Merit Badge'] as const).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => setAdvType(t)}
              className={`rounded-xl px-3 py-1.5 font-extrabold ${
                advType === t ? 'bg-emerald-500 text-slate-950' : 'bg-white/5 text-slate-200'
              }`}
            >
              {t}
            </button>
          ))}
          <button
            type="button"
            onClick={() => setUnderwayPre2027(!underwayPre2027)}
            className="fh-btn-tonal px-3 py-1.5 font-bold"
          >
            {underwayPre2027
              ? '✓ Officially Underway Before Jan 1, 2027'
              : 'Started On or After Jan 1, 2027'}
          </button>
        </div>
      )}

      <div className={`rounded-2xl border p-4 space-y-2 ${badgeStyles}`}>
        <div className="flex items-center justify-between gap-2">
          <div className="text-sm font-extrabold flex items-center gap-1.5">
            {verdict.level === 'PASS' ? (
              <CheckCircle2 className="h-4 w-4 shrink-0" />
            ) : (
              <AlertTriangle className="h-4 w-4 shrink-0" />
            )}
            {verdict.headline}
          </div>
          <span className="rounded-full bg-black/30 px-2.5 py-0.5 text-[10px] font-extrabold">
            {verdict.level}
          </span>
        </div>
        <p className="text-xs leading-relaxed opacity-95">{verdict.explanation}</p>
        <div className="text-[11px] opacity-80 font-semibold">Citation: {verdict.citation}</div>
        <button
          type="button"
          onClick={() => copyTextHelper(verdict.copyableReply, '2027 Cited Verdict', onToast)}
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold text-white"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Cited Answer for Unit Leader
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 5. HMSR / OLEY OFFLINE DAYLIGHT ALMANAC & POCKET EAP CARD
// ============================================================================

export const OfflineDaylightAlmanacAndEapCard: React.FC<{
  state: FieldhouseState;
  onUpdateV430: (updated: FieldOpsV430State) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateV430, onToast }) => {
  const v430 = resolveFieldOpsV430(state);
  const almanac = useMemo(
    () => computeOfflineDaylightAlmanac(v430.selectedAlmanacVenueId, v430.almanacDateIso),
    [v430.selectedAlmanacVenueId, v430.almanacDateIso]
  );

  const toggleEap = (id: string) => {
    onUpdateV430({
      ...v430,
      eapIncidentChecks: {
        ...v430.eapIncidentChecks,
        [id]: !v430.eapIncidentChecks[id],
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            V4.3 • Offline Astronomical Daylight Almanac &amp; Pocket EAP
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Sun className="h-4 w-4 text-amber-400" />
            HMSR, Oley &amp; Fleetwood Solar Clock + Emergency Action Plan
          </h3>
        </div>

        <input
          type="date"
          aria-label="Almanac Date"
          value={v430.almanacDateIso}
          onChange={(e) => onUpdateV430({ ...v430, almanacDateIso: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/30 px-3 py-1.5 text-xs font-bold"
        />
      </div>

      <div className="flex flex-wrap gap-1.5">
        {FRONTIER_VENUE_ALMANAC_SPECS.map((v) => (
          <button
            key={v.id}
            type="button"
            onClick={() =>
              onUpdateV430({ ...v430, selectedAlmanacVenueId: v.id as FieldVenueAlmanacId })
            }
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              v430.selectedAlmanacVenueId === v.id
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {v.name}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 text-center">
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
            First Light
          </div>
          <div className="text-sm font-extrabold text-sky-300">{almanac.civilDawnHHMM}</div>
        </div>
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Sunrise
          </div>
          <div className="text-sm font-extrabold text-amber-300">{almanac.sunriseHHMM}</div>
        </div>
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Flag Retreat
          </div>
          <div className="text-sm font-extrabold text-amber-400">{almanac.goldenHourStartHHMM}</div>
        </div>
        <div className="fieldhouse-subcard p-2.5">
          <div className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Sunset
          </div>
          <div className="text-sm font-extrabold text-orange-400">{almanac.sunsetHHMM}</div>
        </div>
        <div className="fieldhouse-subcard p-2.5 col-span-2 sm:col-span-1">
          <div className="text-[10px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Headlamps ({almanac.daylightDurationLabel})
          </div>
          <div className="text-sm font-extrabold text-rose-300">{almanac.civilDuskHHMM}</div>
        </div>
      </div>

      <div className="fieldhouse-subcard p-3.5 space-y-2.5">
        <div className="flex items-center gap-2 text-xs font-extrabold text-emerald-300">
          <ShieldAlert className="h-4 w-4 text-amber-400" />
          Pocket Emergency Action Plan (EAP) — {almanac.venue.name}
        </div>
        <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          <strong>Address &amp; GPS:</strong> {almanac.venue.address} ({almanac.venue.lat.toFixed(4)},{' '}
          {almanac.venue.lon.toFixed(4)})
        </div>
        <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          <strong>EMS / Hospital Corridor:</strong> {almanac.venue.medicalRoutingNote}
        </div>

        <div className="grid gap-2 sm:grid-cols-2">
          <input
            type="text"
            value={v430.eapRangerOrVenueContact}
            onChange={(e) => onUpdateV430({ ...v430, eapRangerOrVenueContact: e.target.value })}
            placeholder="Campmaster / Ranger / Venue Contact"
            className="rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
          />
          <input
            type="text"
            value={v430.eapRallyPointNote}
            onChange={(e) => onUpdateV430({ ...v430, eapRallyPointNote: e.target.value })}
            placeholder="Primary & Severe-Weather Rally Point"
            className="rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
          />
        </div>

        <div className="space-y-1.5 pt-1">
          {EAP_INCIDENT_CHECKLIST_ITEMS.map((item) => {
            const checked = Boolean(v430.eapIncidentChecks[item.id]);
            return (
              <label
                key={item.id}
                className="flex items-center gap-2 text-xs cursor-pointer select-none"
              >
                <input
                  type="checkbox"
                  checked={checked}
                  onChange={() => toggleEap(item.id)}
                  className="rounded accent-amber-500"
                />
                <span className={checked ? 'line-through opacity-65' : ''}>{item.label}</span>
              </label>
            );
          })}
        </div>

        <button
          type="button"
          onClick={() => {
            const summary = [
              `FRONTIER FIELDHOUSE EAP & SOLAR BRIEF — ${almanac.venue.name}`,
              `Date: ${almanac.dateIso} | Sunrise ${almanac.sunriseHHMM} • Sunset ${almanac.sunsetHHMM} • Civil Dusk ${almanac.civilDuskHHMM}`,
              `Venue: ${almanac.venue.address} (${almanac.venue.lat}, ${almanac.venue.lon})`,
              `EMS Corridor: ${almanac.venue.medicalRoutingNote}`,
              `Duty Contact: ${v430.eapRangerOrVenueContact}`,
              `Rally Points: ${v430.eapRallyPointNote}`,
            ].join('\n');
            copyTextHelper(summary, 'EAP & Daylight Brief', onToast);
          }}
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
        >
          <Compass className="h-3.5 w-3.5" />
          Copy EAP &amp; Sunset Brief for Adult Leaders
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 6. ROUNDTABLE LIVE "NEXT-MONTH TOPIC VOTE" & MANUAL .ICS CALENDAR EXPORTER
// ============================================================================

export const RtLiveTopicPollAndIcsCard: React.FC<{
  state: FieldhouseState;
  onUpdateV430: (updated: FieldOpsV430State) => void;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateV430, onUpdateV410, onToast }) => {
  const v430 = resolveFieldOpsV430(state);
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const [newTopic, setNewTopic] = useState('');

  const topOption = useMemo(() => {
    return [...v430.rtTopicPollOptions].sort((a, b) => b.votes - a.votes)[0];
  }, [v430.rtTopicPollOptions]);

  const adjustVote = (id: string, delta: number) => {
    onUpdateV430({
      ...v430,
      rtTopicPollOptions: v430.rtTopicPollOptions.map((o) =>
        o.id === id ? { ...o, votes: Math.max(0, o.votes + delta) } : o
      ),
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-400">
            V4.3 • Oley Roundtable Live Breakout Poll &amp; Manual .ICS Exporter
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Vote className="h-4 w-4 text-amber-400" />
            60-Second Show-of-Hands Topic Vote &amp; Clean .ICS Downloads
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Manual .ICS files download only when you tap — Frontier Fieldhouse never writes
            automatically to your Google Calendar.
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            onUpdateV430({
              ...v430,
              rtTopicPollOptions: v430.rtTopicPollOptions.map((o) => ({ ...o, votes: 0 })),
            })
          }
          className="fh-btn-tonal px-3 py-1.5 text-xs font-bold"
        >
          Reset Tallies
        </button>
      </div>

      <div className="space-y-2">
        {v430.rtTopicPollOptions.map((opt) => (
          <div
            key={opt.id}
            className="fieldhouse-subcard p-3 flex items-center justify-between gap-3"
          >
            <span className="text-xs font-bold flex-1">{opt.topicTitle}</span>
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => adjustVote(opt.id, -1)}
                className="fh-btn-tonal h-7 w-7 text-xs font-extrabold"
              >
                −
              </button>
              <span className="min-w-[26px] text-center text-sm font-extrabold text-amber-300">
                {opt.votes}
              </span>
              <button
                type="button"
                onClick={() => adjustVote(opt.id, 1)}
                className="fh-btn-primary h-7 w-7 text-xs font-extrabold"
              >
                +
              </button>
            </div>
          </div>
        ))}
      </div>

      <div className="flex gap-2">
        <input
          type="text"
          placeholder="Add floor-nominated breakout topic..."
          value={newTopic}
          onChange={(e) => setNewTopic(e.target.value)}
          className="flex-1 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <button
          type="button"
          onClick={() => {
            const clean = newTopic.trim();
            if (!clean) return;
            onUpdateV430({
              ...v430,
              rtTopicPollOptions: [
                ...v430.rtTopicPollOptions,
                { id: `poll-${Date.now()}`, topicTitle: clean, votes: 1 },
              ],
            });
            setNewTopic('');
          }}
          className="fh-btn-tonal px-3 py-2 text-xs font-extrabold"
        >
          + Add
        </button>
      </div>

      {topOption && topOption.votes > 0 && (
        <button
          type="button"
          onClick={() => {
            const slots = [...v410.rtPresenterPipeline];
            const openIdx = slots.findIndex((s) => s.status === 'Needs Lead');
            const targetIdx = openIdx >= 0 ? openIdx : slots.length - 1;
            if (targetIdx >= 0) {
              slots[targetIdx] = {
                ...slots[targetIdx],
                topicTitle: topOption.topicTitle,
              };
              onUpdateV410({ ...v410, rtPresenterPipeline: slots });
              onToast(`Promoted "${topOption.topicTitle}" to ${slots[targetIdx].monthLabel}`);
            }
          }}
          className="fh-btn-primary inline-flex w-full min-h-[40px] items-center justify-center gap-1.5 px-4 text-xs font-extrabold"
        >
          <Sparkles className="h-3.5 w-3.5" />
          Promote Top Vote (&ldquo;{topOption.topicTitle}&rdquo;) to RT Presenter Pipeline
        </button>
      )}

      <div className="fieldhouse-subcard p-3.5 space-y-2">
        <div className="text-xs font-extrabold flex items-center gap-1.5">
          <Calendar className="h-3.5 w-3.5 text-amber-400" />
          Manual Single-Event .ICS File Export
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => {
              const ics = buildManualSingleEventIcs({
                uidSuffix: 'oley-rt',
                title: 'Frontier District Commissioner Staff & Roundtable',
                dateIso: state.roundtable.nextMeetingDate || '2027-01-13',
                startHHMM: '18:15',
                endHHMM: '20:30',
                location: state.roundtable.location,
                description: `6:15 PM DC Meeting (Andy Rimby & Abby Wertman) • 7:00 PM Frontier RT (${state.roundtable.workshopBreakoutTopic})`,
              });
              downloadFileHelper('Frontier-District-Roundtable.ics', 'text/calendar', ics, onToast);
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
          >
            <Download className="h-3.5 w-3.5" />
            Next Oley RT (.ICS)
          </button>

          <button
            type="button"
            onClick={() => {
              const ics = buildManualSingleEventIcs({
                uidSuffix: 't377-feb8-delivery',
                title: 'Troop 377F Krispy Kreme & Giving Bean Delivery Day',
                dateIso: '2027-02-08',
                startHHMM: '06:30',
                endHHMM: '11:30',
                location: 'Troop 377F Pickup Staging Area',
                description:
                  'Unload truck, verify master case count, and load out Patrol/Family Pickup Bays A–E.',
              });
              downloadFileHelper('Troop377F-Feb8-Delivery-Day.ics', 'text/calendar', ics, onToast);
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
          >
            <Download className="h-3.5 w-3.5" />
            Feb 8 Delivery Day (.ICS)
          </button>
        </div>
      </div>
    </section>
  );
};
