import React, { useState } from 'react';
import { ClipboardCopy, Info, RotateCcw } from 'lucide-react';
import { FrontierUnit, OfficialUnitMetrics } from '../types';
import {
  countEnteredUnitMetrics,
  EMPTY_OFFICIAL_UNIT_METRICS,
  formatMetricCell,
  formatUnitMetricsBulletLines,
  OFFICIAL_UNIT_METRIC_SPECS,
  OfficialUnitMetricKey,
  resolveUnitMetrics,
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
  onUpdateMetrics: (nextMetrics: OfficialUnitMetrics, parsedYouthCount?: number) => void;
  onToast?: (msg: string) => void;
}

export const OfficialUnitMetricsPanel: React.FC<OfficialUnitMetricsPanelProps> = ({
  unit,
  onUpdateMetrics,
  onToast,
}) => {
  const metrics = resolveUnitMetrics(unit);
  const enteredCount = countEnteredUnitMetrics(metrics);
  const [activeInfoKey, setActiveInfoKey] = useState<OfficialUnitMetricKey | null>(null);

  const handleFieldChange = (key: OfficialUnitMetricKey, rawValue: string) => {
    const next: OfficialUnitMetrics = {
      ...metrics,
      [key]: rawValue,
    };
    let parsedYouthCount: number | undefined;
    if (key === 'size') {
      const digits = rawValue.trim().match(/^\d+$/);
      if (digits) {
        parsedYouthCount = parseInt(digits[0], 10);
      } else if (!rawValue.trim()) {
        parsedYouthCount = 0;
      }
    }
    onUpdateMetrics(next, parsedYouthCount);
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

        <div className="flex items-center gap-1.5">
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

      {/* Authentic 6-Column my.scouting Unit Metrics Bar (White 5-Col Strip + Royal-Blue Retention Column) */}
      <div className="overflow-hidden rounded-2xl border border-[#004b9b]/60 bg-[#003f87] p-1.5 shadow-md">
        <div className="grid grid-cols-2 sm:grid-cols-6 gap-1">
          {OFFICIAL_UNIT_METRIC_SPECS.map((spec) => {
            const val = metrics[spec.key];
            const isRet = Boolean(spec.isRetentionColumn);
            const isInfoActive = activeInfoKey === spec.key;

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

                <div
                  className={`mt-1.5 font-mono text-sm font-black tabular-nums ${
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
