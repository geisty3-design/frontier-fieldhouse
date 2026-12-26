import React, { useMemo, useState } from 'react';
import {
  Camera,
  ClipboardCopy,
  ClipboardPaste,
  History,
  Info,
  RotateCcw,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  FrontierUnit,
  OfficialUnitMetrics,
  OfficialUnitMetricsSnapshot,
} from '../types';
import {
  computeUnitMetricDeltas,
  countEnteredUnitMetrics,
  EMPTY_OFFICIAL_UNIT_METRICS,
  formatMetricCell,
  formatUnitMetricsBulletLines,
  OFFICIAL_UNIT_METRIC_SPECS,
  OfficialUnitMetricKey,
  parsePastedMyScoutingMetrics,
  resolveUnitMetrics,
  stampUnitMetricsSnapshot,
} from '../utils/officialUnitMetrics';

export const UnitMetricsCompletionBadge: React.FC<{
  unit: FrontierUnit;
}> = ({ unit }) => {
  const m = resolveUnitMetrics(unit);
  const entered = countEnteredUnitMetrics(m);

  if (entered === 0) {
    return (
      <span
        className="inline-flex items-center gap-1 rounded-full border border-white/10 bg-white/5 px-2.5 py-1 font-mono text-[11px] font-bold opacity-75"
        title="No my.scouting Unit Metrics entered yet (0/6)"
      >
        Metrics —
      </span>
    );
  }

  const primaryTag = m.retention
    ? `Ret ${m.retention}`
    : m.size
      ? `Sz ${m.size}`
      : `${entered}/6`;

  return (
    <span
      className="inline-flex items-center gap-1.5 rounded-full border border-sky-400/35 bg-sky-500/15 px-2.5 py-1 font-mono text-[11px] font-extrabold text-sky-200"
      title={`my.scouting Unit Metrics: ${entered}/6 entered`}
    >
      <span>{primaryTag}</span>
      <span className="text-[10px] opacity-75">({entered}/6)</span>
    </span>
  );
};

interface OfficialUnitMetricsPanelProps {
  unit: FrontierUnit;
  onUpdateMetrics: (
    nextMetrics: OfficialUnitMetrics,
    parsedYouthCount?: number,
    nextSnapshots?: OfficialUnitMetricsSnapshot[]
  ) => void;
  onOpenQuickSetup?: () => void;
  onToast?: (msg: string) => void;
}

export const OfficialUnitMetricsPanel: React.FC<OfficialUnitMetricsPanelProps> = ({
  unit,
  onUpdateMetrics,
  onOpenQuickSetup,
  onToast,
}) => {
  const metrics = resolveUnitMetrics(unit);
  const enteredCount = countEnteredUnitMetrics(metrics);
  const snapshots = unit.unitMetricsHistory || [];
  const deltas = useMemo(() => computeUnitMetricDeltas(unit), [unit]);

  const [activeInfoKey, setActiveInfoKey] = useState<OfficialUnitMetricKey | null>(null);
  const [showPasteBox, setShowPasteBox] = useState(false);
  const [pasteDraft, setPasteDraft] = useState('');
  const [showHistory, setShowHistory] = useState(false);
  const [snapshotDateDraft, setSnapshotDateDraft] = useState(() =>
    new Date().toISOString().slice(0, 10)
  );

  const pastePreview = useMemo(
    () => parsePastedMyScoutingMetrics(pasteDraft),
    [pasteDraft]
  );

  const computeParsedSize = (rawSize: string): number | undefined => {
    const digits = rawSize.trim().match(/^\d+$/);
    if (digits) return parseInt(digits[0], 10);
    if (!rawSize.trim()) return 0;
    return undefined;
  };

  const handleFieldChange = (key: OfficialUnitMetricKey, rawValue: string) => {
    const next: OfficialUnitMetrics = {
      ...metrics,
      [key]: rawValue,
    };
    const parsedYouthCount = key === 'size' ? computeParsedSize(rawValue) : undefined;
    onUpdateMetrics(next, parsedYouthCount);
  };

  const handleApplyPastedMetrics = () => {
    if (pastePreview.matchedCount === 0) return;
    const merged: OfficialUnitMetrics = {
      training: pastePreview.parsed.training || metrics.training,
      size: pastePreview.parsed.size || metrics.size,
      growth: pastePreview.parsed.growth || metrics.growth,
      advancementsLeadership:
        pastePreview.parsed.advancementsLeadership || metrics.advancementsLeadership,
      outdoorSuperActivity:
        pastePreview.parsed.outdoorSuperActivity || metrics.outdoorSuperActivity,
      retention: pastePreview.parsed.retention || metrics.retention,
    };
    const youthCount = pastePreview.parsed.size
      ? computeParsedSize(pastePreview.parsed.size)
      : undefined;
    onUpdateMetrics(merged, youthCount);
    setPasteDraft('');
    setShowPasteBox(false);
    onToast?.(
      `Applied ${pastePreview.matchedCount}/6 my.scouting metrics to ${unit.name}`
    );
  };

  const handleStampSnapshot = () => {
    if (enteredCount === 0) {
      onToast?.('Enter at least 1 real my.scouting metric before stamping a snapshot');
      return;
    }
    const nextHistory = stampUnitMetricsSnapshot(unit, snapshotDateDraft);
    onUpdateMetrics(metrics, undefined, nextHistory);
    setShowHistory(true);
    onToast?.(`Stamped ${snapshotDateDraft} my.scouting snapshot for ${unit.name}`);
  };

  const handleDeleteSnapshot = (snapId: string) => {
    const nextHistory = snapshots.filter((s) => s.id !== snapId);
    onUpdateMetrics(metrics, undefined, nextHistory);
    onToast?.('Removed metrics snapshot');
  };

  const activeSpec = activeInfoKey
    ? OFFICIAL_UNIT_METRIC_SPECS.find((s) => s.key === activeInfoKey) || null
    : null;

  return (
    <div className="space-y-3.5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <span className="text-[10px] font-extrabold uppercase tracking-wider text-sky-300">
            my.scouting Commissioner Tools • Official 6-Column Unit Metrics
          </span>
          <h4 className="text-sm font-extrabold mt-0.5">
            {unit.name} Unit Metrics ({enteredCount}/6 Entered)
          </h4>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {onOpenQuickSetup && (
            <button
              type="button"
              onClick={onOpenQuickSetup}
              className="inline-flex items-center gap-1 rounded-full bg-amber-500 px-2.5 py-1 text-[11px] font-extrabold text-slate-950 shadow-sm hover:bg-amber-400 transition"
            >
              <Sparkles className="h-3 w-3" />
              60s Setup
            </button>
          )}

          <button
            type="button"
            onClick={() => setShowPasteBox((v) => !v)}
            className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
              showPasteBox
                ? 'bg-sky-400 text-slate-950'
                : 'fh-btn-tonal text-sky-200'
            }`}
          >
            <ClipboardPaste className="h-3 w-3" />
            1-Paste Row
          </button>

          <button
            type="button"
            onClick={handleStampSnapshot}
            disabled={enteredCount === 0}
            title="Stamp a dated snapshot of current entered my.scouting metrics"
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-extrabold disabled:opacity-40"
          >
            <Camera className="h-3 w-3 text-emerald-300" />
            Stamp
          </button>

          {snapshots.length > 0 && (
            <button
              type="button"
              onClick={() => setShowHistory((v) => !v)}
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
                showHistory ? 'bg-emerald-400 text-slate-950' : 'fh-btn-tonal'
              }`}
            >
              <History className="h-3 w-3" />
              History ({snapshots.length})
            </button>
          )}

          <button
            type="button"
            onClick={() => {
              const summary = [
                `${unit.name.toUpperCase()} — MY.SCOUTING UNIT METRICS`,
                ...formatUnitMetricsBulletLines(unit, '• '),
              ].join('\n');
              navigator.clipboard?.writeText(summary).catch(() => {});
              onToast?.(`Copied ${unit.name} my.scouting Unit Metrics`);
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-extrabold"
          >
            <ClipboardCopy className="h-3 w-3" />
            Copy
          </button>

          {enteredCount > 0 && (
            <button
              type="button"
              onClick={() => {
                onUpdateMetrics({ ...EMPTY_OFFICIAL_UNIT_METRICS }, 0);
                onToast?.(`Cleared ${unit.name} Unit Metrics`);
              }}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold text-rose-300"
            >
              <RotateCcw className="h-3 w-3" />
              Clear
            </button>
          )}
        </div>
      </div>

      {/* Wave 1 Item 1: 1-Paste my.scouting Unit Metrics Parser Drawer */}
      {showPasteBox && (
        <div className="fieldhouse-subcard p-3.5 space-y-2.5 border border-sky-400/35">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="text-xs font-extrabold text-sky-200">
                1-Paste from my.scouting Commissioner Tools
              </p>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Paste a copied row, header+row, stacked lines, or &ldquo;Training: 85%&rdquo; text — zero manual retyping.
              </p>
            </div>
            <button
              type="button"
              onClick={async () => {
                try {
                  const clip = await navigator.clipboard.readText();
                  if (clip) setPasteDraft(clip);
                } catch {
                  onToast?.('Paste directly into the box below (Ctrl+V / Long-Press Paste)');
                }
              }}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-extrabold text-sky-200"
            >
              <ClipboardPaste className="h-3 w-3" />
              Read Clipboard
            </button>
          </div>

          <textarea
            rows={3}
            value={pasteDraft}
            onChange={(e) => setPasteDraft(e.target.value)}
            placeholder={'Example paste:\nTraining\tSize\tGrowth\tAdvancements / Leadership\tOutdoor / Super Activity\tRetention\n85%\t24\t+12%\t74%\tYes\t88%'}
            className="w-full rounded-xl border border-white/15 bg-black/35 p-2.5 font-mono text-xs"
          />

          {pastePreview.matchedCount > 0 && (
            <div className="rounded-xl bg-sky-500/10 border border-sky-400/25 p-2.5 space-y-2">
              <div className="text-[11px] font-extrabold text-sky-200">
                Detected {pastePreview.matchedCount}/6 Official Columns:
              </div>
              <div className="grid grid-cols-3 sm:grid-cols-6 gap-1.5 text-[11px] font-mono">
                {OFFICIAL_UNIT_METRIC_SPECS.map((s) => (
                  <div key={s.key} className="rounded-lg bg-black/30 px-2 py-1">
                    <div className="text-[10px] opacity-70 truncate">{s.shortLabel}</div>
                    <div className="font-extrabold text-amber-300">
                      {formatMetricCell(pastePreview.parsed[s.key])}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={() => {
                setPasteDraft('');
                setShowPasteBox(false);
              }}
              className="fh-btn-tonal px-3 py-1.5 text-xs font-bold"
            >
              Cancel
            </button>
            <button
              type="button"
              disabled={pastePreview.matchedCount === 0}
              onClick={handleApplyPastedMetrics}
              className="fh-btn-primary px-3.5 py-1.5 text-xs font-extrabold disabled:opacity-40"
            >
              Apply {pastePreview.matchedCount}/6 Parsed Metrics
            </button>
          </div>
        </div>
      )}

      {/* Authentic 6-Column my.scouting Unit Metrics Bar (White 5-Col Strip + Royal-Blue Retention Column + Real Delta Badges) */}
      <div className="overflow-hidden rounded-2xl border border-[#004b9b]/60 bg-[#003f87] p-1.5 shadow-md">
        <div className="grid grid-cols-2 sm:grid-cols-6 gap-1">
          {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => {
            const val = metrics[spec.key];
            const isRet = Boolean(spec.isRetentionColumn);
            const isInfoActive = activeInfoKey === spec.key;
            const delta = deltas[spec.key];

            const deltaBadgeClass =
              delta?.direction === 'up'
                ? isRet
                  ? 'bg-emerald-400/25 text-emerald-200'
                  : 'bg-emerald-100 text-emerald-800'
                : delta?.direction === 'down'
                  ? isRet
                    ? 'bg-rose-400/30 text-rose-100'
                    : 'bg-rose-100 text-rose-800'
                  : isRet
                    ? 'bg-white/15 text-sky-100'
                    : 'bg-slate-100 text-slate-600';

            return (
              <div
                key={spec.key}
                className={`flex flex-col justify-between rounded-xl px-2.5 py-2 transition ${
                  isRet
                    ? 'bg-[#003f87] text-white'
                    : 'bg-white text-slate-900 border-r border-slate-200/80 last:border-r-0'
                }`}
              >
                <div className="flex items-start justify-between gap-1">
                  <span
                    className={`text-[11px] font-extrabold leading-tight ${
                      isRet ? 'text-white' : 'text-slate-900'
                    }`}
                  >
                    {spec.label}
                  </span>
                  {!isRet && (
                    <button
                      type="button"
                      onClick={() =>
                        setActiveInfoKey((prev) => (prev === spec.key ? null : spec.key))
                      }
                      aria-label={`About ${spec.label}`}
                      title={spec.tooltip}
                      className={`inline-flex h-4 w-4 shrink-0 items-center justify-center rounded-full text-[10px] font-black transition ${
                        isInfoActive
                          ? 'bg-[#004b9b] text-white'
                          : 'bg-[#4da3ff] text-white hover:bg-[#1d82f5]'
                      }`}
                    >
                      i
                    </button>
                  )}
                </div>

                <div className="mt-1.5 flex flex-wrap items-baseline justify-between gap-1">
                  <span
                    className={`font-mono text-sm font-black tabular-nums ${
                      val
                        ? isRet
                          ? 'text-amber-300'
                          : 'text-[#003f87]'
                        : isRet
                          ? 'text-white/45'
                          : 'text-slate-400'
                    }`}
                  >
                    {formatMetricCell(val)}
                  </span>

                  {delta && (
                    <span
                      title={`Compared to ${delta.previousDate} snapshot (${delta.previousValue})`}
                      className={`rounded-md px-1.5 py-0.5 font-mono text-[10px] font-extrabold ${deltaBadgeClass}`}
                    >
                      {delta.deltaLabel}
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {activeSpec && (
        <div className="flex items-start gap-2 rounded-xl border border-sky-400/30 bg-sky-500/10 px-3 py-2 text-xs text-sky-100">
          <Info className="h-4 w-4 shrink-0 text-sky-300 mt-0.5" />
          <div>
            <strong className="font-extrabold">{activeSpec.label}:</strong> {activeSpec.tooltip}
          </div>
        </div>
      )}

      {/* Wave 1 Item 2: Dated my.scouting Metrics Snapshots Drawer */}
      {showHistory && (
        <div className="fieldhouse-subcard p-3 space-y-2.5 border border-emerald-400/25">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-extrabold text-emerald-300">
              Dated my.scouting Snapshots ({snapshots.length})
            </span>
            <div className="flex items-center gap-1.5">
              <input
                type="date"
                value={snapshotDateDraft}
                onChange={(e) => setSnapshotDateDraft(e.target.value)}
                className="rounded-lg border border-white/15 bg-black/30 px-2 py-1 font-mono text-[11px]"
              />
              <button
                type="button"
                disabled={enteredCount === 0}
                onClick={handleStampSnapshot}
                className="fh-btn-tonal px-2.5 py-1 text-[11px] font-extrabold text-emerald-200 disabled:opacity-40"
              >
                + Save Date
              </button>
            </div>
          </div>

          {snapshots.length === 0 ? (
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              No snapshots stamped yet. Enter your real my.scouting numbers and tap Stamp to track real movement month-over-month.
            </p>
          ) : (
            <div className="space-y-1.5">
              {snapshots.map((snap) => (
                <div
                  key={snap.id}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-black/25 px-3 py-2 text-xs"
                >
                  <div className="space-y-0.5">
                    <span className="font-mono font-extrabold text-amber-300">
                      {snap.recordedDate}
                    </span>
                    <div className="font-mono text-[11px] opacity-85">
                      Trn {formatMetricCell(snap.metrics.training)} · Sz {formatMetricCell(snap.metrics.size)} · Grw {formatMetricCell(snap.metrics.growth)} · Adv {formatMetricCell(snap.metrics.advancementsLeadership)} · Out {formatMetricCell(snap.metrics.outdoorSuperActivity)} · Ret {formatMetricCell(snap.metrics.retention)}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleDeleteSnapshot(snap.id)}
                    aria-label={`Delete snapshot ${snap.recordedDate}`}
                    className="rounded-lg p-1 text-rose-300 hover:bg-rose-500/20"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Clean 6-Field Inline Inputs (Starts Blank — Only Real User Numbers Stored) */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
        {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => (
          <label key={spec.key} className="fieldhouse-subcard p-2.5 flex flex-col gap-1">
            <span
              className={`text-[10px] font-extrabold uppercase tracking-wider ${
                spec.isRetentionColumn ? 'text-sky-300' : ''
              }`}
              style={!spec.isRetentionColumn ? { color: 'var(--fh-ink-muted)' } : undefined}
            >
              {spec.label}
            </span>
            <input
              type="text"
              value={metrics[spec.key]}
              onChange={(e) => handleFieldChange(spec.key, e.target.value)}
              placeholder={spec.placeholder}
              aria-label={`${unit.name} ${spec.label}`}
              className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 font-mono text-xs font-bold placeholder:opacity-40"
            />
          </label>
        ))}
      </div>
    </div>
  );
};
