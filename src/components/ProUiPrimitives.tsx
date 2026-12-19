import React, { useEffect, useRef, useState } from 'react';
import { MoreHorizontal, Navigation, Plus, X } from 'lucide-react';
import { HealthPulse } from '../types';
import { triggerHaptic } from './HeaderMilestones';

// ============================================================================
// 1. COMPACT RADIAL HEALTH RING (FOR SCANNABLE SINGLE-SCREEN UNIT ROWS)
// ============================================================================
export const HealthRing: React.FC<{ health: HealthPulse; size?: number }> = ({
  health,
  size = 42,
}) => {
  const avg =
    (health.membership +
      health.leadership +
      health.program +
      health.advancement +
      health.renewalReadiness) /
    5;
  const pct = Math.max(0.15, Math.min(1, avg / 5));
  const stroke = 3.5;
  const r = (size - stroke * 2) / 2;
  const circ = 2 * Math.PI * r;
  const dash = circ * pct;

  const color =
    avg >= 4 ? '#34d399' : avg >= 3.2 ? 'var(--fh-primary)' : '#fb7185';

  return (
    <div
      className="relative inline-flex shrink-0 items-center justify-center tabular-nums"
      style={{ width: size, height: size }}
      title={`Unit Health: ${avg.toFixed(1)} / 5.0`}
    >
      <svg width={size} height={size} className="-rotate-90">
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke="var(--fh-surface-highest)"
          strokeWidth={stroke}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={color}
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={`${dash} ${circ}`}
        />
      </svg>
      <span className="absolute text-[11px] font-extrabold tracking-tight">
        {avg.toFixed(1)}
      </span>
    </div>
  );
};

// ============================================================================
// 1B. 90-DAY INLINE HEALTH TREND SPARKLINE & MOMENTUM DELTA BADGE
// ============================================================================
export const HealthTrendSparkline: React.FC<{
  averages: number[];
  delta: number;
  width?: number;
  height?: number;
}> = ({ averages, delta, width = 54, height = 20 }) => {
  const pts = averages.length >= 2 ? averages : [3.8, 4.0];
  const minVal = Math.min(1, ...pts);
  const maxVal = Math.max(5, ...pts);
  const span = Math.max(0.5, maxVal - minVal);
  const padX = 3;
  const padY = 3;

  const coords = pts.map((val, idx) => {
    const x = padX + (idx / (pts.length - 1)) * (width - padX * 2);
    const y = height - padY - ((val - minVal) / span) * (height - padY * 2);
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  });

  const strokeColor =
    delta > 0.05 ? '#34d399' : delta < -0.05 ? '#fb7185' : 'var(--fh-primary)';
  const badgeText =
    delta > 0.05
      ? `▲ +${delta.toFixed(1)}`
      : delta < -0.05
        ? `▼ ${delta.toFixed(1)}`
        : '● 0.0';

  return (
    <span
      className="inline-flex items-center gap-1.5 tabular-nums"
      title={`90-day health momentum: ${badgeText}`}
    >
      <svg width={width} height={height} className="shrink-0 overflow-visible">
        <polyline
          fill="none"
          stroke={strokeColor}
          strokeWidth={1.8}
          strokeLinecap="round"
          strokeLinejoin="round"
          points={coords.join(' ')}
        />
      </svg>
      <span
        className={`rounded-full px-1.5 py-0.5 font-mono text-[10px] font-extrabold ${
          delta > 0.05
            ? 'bg-emerald-500/15 text-emerald-300'
            : delta < -0.05
              ? 'bg-rose-500/15 text-rose-300'
              : 'bg-white/10 opacity-75'
        }`}
      >
        {badgeText}
      </span>
    </span>
  );
};

// ============================================================================
// 2. 5-SPOKE INSTRUMENT SVG RADAR CHART (INSIDE UNIT DOSSIER)
// ============================================================================
const AXES: { key: keyof HealthPulse; short: string; full: string }[] = [
  { key: 'membership', short: 'Member', full: 'Membership' },
  { key: 'leadership', short: 'Leaders', full: 'Leadership' },
  { key: 'program', short: 'Program', full: 'Program' },
  { key: 'advancement', short: 'Advance', full: 'Advancement' },
  { key: 'renewalReadiness', short: 'Renewal', full: 'Renewal' },
];

export const HealthRadarChart: React.FC<{
  health: HealthPulse;
  onChange?: (next: HealthPulse) => void;
}> = ({ health, onChange }) => {
  const cx = 110;
  const cy = 104;
  const maxR = 68;

  const pointFor = (idx: number, val1to5: number) => {
    const angle = -Math.PI / 2 + (idx * 2 * Math.PI) / 5;
    const r = (Math.max(1, Math.min(5, val1to5)) / 5) * maxR;
    return {
      x: cx + r * Math.cos(angle),
      y: cy + r * Math.sin(angle),
    };
  };

  const rings = [1, 2, 3, 4, 5];
  const dataPoints = AXES.map((a, idx) => pointFor(idx, health[a.key]));
  const polyStr = dataPoints.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' ');

  return (
    <div className="grid grid-cols-1 sm:grid-cols-12 gap-4 items-center">
      <div className="sm:col-span-5 flex justify-center">
        <svg viewBox="0 0 220 212" className="w-48 h-46 select-none">
          {rings.map((lvl) => {
            const pts = AXES.map((_, idx) => pointFor(idx, lvl))
              .map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`)
              .join(' ');
            return (
              <polygon
                key={lvl}
                points={pts}
                fill="none"
                stroke="var(--fh-outline)"
                strokeWidth={lvl === 5 ? 1.4 : 0.9}
              />
            );
          })}
          {AXES.map((axis, idx) => {
            const outer = pointFor(idx, 5);
            const labelPt = pointFor(idx, 6.25);
            return (
              <g key={axis.key}>
                <line
                  x1={cx}
                  y1={cy}
                  x2={outer.x}
                  y2={outer.y}
                  stroke="var(--fh-outline)"
                  strokeWidth={0.9}
                />
                <text
                  x={labelPt.x}
                  y={labelPt.y + 3}
                  textAnchor="middle"
                  fill="var(--fh-ink-muted)"
                  fontSize="10"
                  fontWeight="700"
                >
                  {axis.short}
                </text>
              </g>
            );
          })}
          <polygon
            points={polyStr}
            fill="color-mix(in srgb, var(--fh-primary) 28%, transparent)"
            stroke="var(--fh-primary)"
            strokeWidth={2.2}
          />
          {dataPoints.map((pt, idx) => (
            <circle
              key={AXES[idx].key}
              cx={pt.x}
              cy={pt.y}
              r={3.8}
              fill="var(--fh-primary)"
            />
          ))}
        </svg>
      </div>

      {onChange && (
        <div className="sm:col-span-7 space-y-2">
          {AXES.map((axis) => {
            const val = health[axis.key];
            return (
              <div key={axis.key} className="flex items-center justify-between gap-2.5">
                <span className="text-xs font-semibold w-24 truncate">{axis.full}</span>
                <div className="flex-1 flex items-center gap-2">
                  <input
                    type="range"
                    min={1}
                    max={5}
                    step={1}
                    value={val}
                    onChange={(e) => {
                      triggerHaptic(5);
                      onChange({ ...health, [axis.key]: Number(e.target.value) });
                    }}
                    className="w-full accent-amber-400 cursor-pointer"
                    aria-label={`${axis.full} score`}
                  />
                  <span
                    className="w-6 text-right font-mono text-xs font-extrabold tabular-nums"
                    style={{ color: 'var(--fh-primary)' }}
                  >
                    {val}
                  </span>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

// ============================================================================
// 3. REUSABLE `⋯` OVERFLOW ACTION MENU / SHEET (BUTTON & BADGE DIET)
// ============================================================================
export interface OverflowActionItem {
  id: string;
  label: string;
  icon?: React.ReactNode;
  danger?: boolean;
  onSelect: () => void;
}

export const ActionOverflowMenu: React.FC<{
  items: OverflowActionItem[];
  ariaLabel?: string;
}> = ({ items, ariaLabel = 'More actions' }) => {
  const [open, setOpen] = useState(false);
  const wrapRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!open) return;
    const onDocClick = (e: MouseEvent) => {
      if (wrapRef.current && !wrapRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false);
    };
    document.addEventListener('mousedown', onDocClick);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', onDocClick);
      document.removeEventListener('keydown', onKey);
    };
  }, [open]);

  if (items.length === 0) return null;

  return (
    <div ref={wrapRef} className="relative inline-block">
      <button
        type="button"
        onClick={(e) => {
          e.stopPropagation();
          triggerHaptic(6);
          setOpen((p) => !p);
        }}
        aria-label={ariaLabel}
        aria-expanded={open}
        className="fh-btn-tonal inline-flex h-9 w-9 items-center justify-center"
      >
        <MoreHorizontal className="h-4 w-4" />
      </button>

      {open && (
        <>
          {/* Mobile backdrop for clean sheet dismissal */}
          <div
            className="fixed inset-0 z-40 bg-black/40 sm:hidden"
            onClick={(e) => {
              e.stopPropagation();
              setOpen(false);
            }}
          />
          <div
            role="menu"
            onClick={(e) => e.stopPropagation()}
            className="fixed inset-x-4 bottom-24 z-50 rounded-3xl p-2 shadow-2xl sm:absolute sm:inset-auto sm:right-0 sm:top-11 sm:w-56 sm:rounded-2xl"
            style={{
              backgroundColor: 'var(--fh-surface-high)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            <div className="flex items-center justify-between px-3 py-1.5 sm:hidden">
              <span className="text-[11px] font-bold uppercase tracking-wider opacity-60">
                Actions
              </span>
              <button
                type="button"
                onClick={() => setOpen(false)}
                className="p-1 opacity-70"
                aria-label="Close menu"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            {items.map((item) => (
              <button
                key={item.id}
                type="button"
                role="menuitem"
                onClick={() => {
                  triggerHaptic(8);
                  setOpen(false);
                  item.onSelect();
                }}
                className={`flex w-full items-center gap-2.5 rounded-xl px-3 py-2.5 text-left text-xs font-bold transition hover:bg-black/15 ${
                  item.danger ? 'text-rose-400' : ''
                }`}
              >
                {item.icon && <span className="shrink-0 opacity-85">{item.icon}</span>}
                <span className="truncate">{item.label}</span>
              </button>
            ))}
          </div>
        </>
      )}
    </div>
  );
};

// ============================================================================
// 4. SEGMENTED SUB-VIEW BAR (PROGRESSIVE DISCLOSURE WITHIN TABS)
// ============================================================================
export function SegmentedSubNav<T extends string>({
  items,
  active,
  onSelect,
}: {
  items: { id: T; label: string; badge?: string | number }[];
  active: T;
  onSelect: (id: T) => void;
}) {
  return (
    <div className="fh-seg-bar flex items-center gap-1.5 overflow-x-auto no-scrollbar">
      {items.map((item) => {
        const isSelected = item.id === active;
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => {
              triggerHaptic(6);
              onSelect(item.id);
            }}
            className={`flex-1 min-w-fit inline-flex items-center justify-center gap-2 rounded-full px-4 py-2.5 text-xs font-bold whitespace-nowrap transition ${
              isSelected ? 'fh-btn-primary shadow-sm' : 'opacity-75 hover:opacity-100'
            }`}
          >
            <span>{item.label}</span>
            {item.badge !== undefined && (
              <span
                className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold tabular-nums ${
                  isSelected ? 'bg-black/20' : 'bg-black/15'
                }`}
              >
                {item.badge}
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
}

// ============================================================================
// 5. TOUCH SWIPEABLE UNIT ROW (SWIPE RIGHT -> LOG VISIT, SWIPE LEFT -> MAPS)
// ============================================================================
export const SwipeableUnitRow: React.FC<{
  selected: boolean;
  onSelect: () => void;
  onSwipeRightLog: () => void;
  onSwipeLeftMaps: () => void;
  children: React.ReactNode;
}> = ({ selected, onSelect, onSwipeRightLog, onSwipeLeftMaps, children }) => {
  const startXRef = useRef<number | null>(null);
  const startYRef = useRef<number | null>(null);
  const [dx, setDx] = useState(0);

  const handleTouchStart = (e: React.TouchEvent) => {
    startXRef.current = e.touches[0].clientX;
    startYRef.current = e.touches[0].clientY;
  };

  const handleTouchMove = (e: React.TouchEvent) => {
    if (startXRef.current === null || startYRef.current === null) return;
    const deltaX = e.touches[0].clientX - startXRef.current;
    const deltaY = e.touches[0].clientY - startYRef.current;
    if (Math.abs(deltaY) > Math.abs(deltaX)) return;
    setDx(Math.max(-88, Math.min(88, deltaX)));
  };

  const handleTouchEnd = () => {
    if (dx >= 64) {
      triggerHaptic(12);
      onSwipeRightLog();
    } else if (dx <= -64) {
      triggerHaptic(12);
      onSwipeLeftMaps();
    }
    startXRef.current = null;
    startYRef.current = null;
    setDx(0);
  };

  return (
    <div className="relative overflow-hidden rounded-2xl">
      {/* Underlying swipe reveal actions */}
      {dx !== 0 && (
        <div
          className={`absolute inset-0 flex items-center justify-between px-5 text-xs font-extrabold ${
            dx > 0 ? 'bg-emerald-700/80 text-emerald-100' : 'bg-amber-600/80 text-amber-50'
          }`}
        >
          <span className="inline-flex items-center gap-1.5">
            <Plus className="h-4 w-4" /> Log Visit
          </span>
          <span className="inline-flex items-center gap-1.5">
            Maps <Navigation className="h-3.5 w-3.5" />
          </span>
        </div>
      )}

      <div
        role="button"
        tabIndex={0}
        onClick={onSelect}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onSelect();
          }
        }}
        onTouchStart={handleTouchStart}
        onTouchMove={handleTouchMove}
        onTouchEnd={handleTouchEnd}
        className="relative cursor-pointer rounded-2xl px-4.5 py-4 transition"
        style={{
          transform: dx ? `translateX(${dx}px)` : undefined,
          backgroundColor: selected ? 'var(--fh-surface-high)' : 'var(--fh-surface)',
          border: selected
            ? '1.5px solid var(--fh-primary)'
            : '1.5px solid transparent',
        }}
      >
        {children}
      </div>
    </div>
  );
};

// ============================================================================
// 6. FULL-BLEED EDITORIAL PHOTOGRAPHIC STAGE HERO
// ============================================================================
export interface HeroStatChip {
  label: string;
  value: string;
  accent?: 'emerald' | 'amber' | 'rose' | 'default';
}

export const PhotoStageHero: React.FC<{
  imageSrc: string;
  imageAlt: string;
  eyebrow: string;
  title: string;
  subtitle?: string;
  stats?: HeroStatChip[];
  primaryAction?: {
    label: string;
    icon?: React.ReactNode;
    onClick: () => void;
  };
  secondarySlot?: React.ReactNode;
}> = ({
  imageSrc,
  imageAlt,
  eyebrow,
  title,
  subtitle,
  stats = [],
  primaryAction,
  secondarySlot,
}) => {
  return (
    <section className="fh-photo-stage relative min-h-[244px] sm:min-h-[278px] flex flex-col justify-between p-6 sm:p-8">
      <img
        src={imageSrc}
        alt={imageAlt}
        loading="eager"
        className="pointer-events-none absolute inset-0 h-full w-full object-cover object-center"
      />
      <div className="fh-photo-scrim pointer-events-none absolute inset-0" />

      {/* Top Row: Eyebrow + Optional Action */}
      <div className="relative z-10 flex items-center justify-between gap-3">
        <span className="fh-glass-pill inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-[10px] font-extrabold uppercase tracking-[0.14em] text-amber-200">
          {eyebrow}
        </span>
        <div className="flex items-center gap-2.5">
          {secondarySlot}
          {primaryAction && (
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                primaryAction.onClick();
              }}
              className="fh-btn-primary inline-flex h-10 items-center gap-2 px-4.5 text-xs shadow-lg"
            >
              {primaryAction.icon}
              {primaryAction.label}
            </button>
          )}
        </div>
      </div>

      {/* Bottom Row: Editorial Title + Frosted Telemetry Strip */}
      <div className="relative z-10 mt-12 flex flex-col sm:flex-row sm:items-end justify-between gap-5">
        <div className="max-w-xl">
          <h2 className="font-display text-2xl sm:text-3xl font-bold text-white leading-tight drop-shadow-sm">
            {title}
          </h2>
          {subtitle && (
            <p className="mt-1.5 text-xs sm:text-sm font-medium text-emerald-50/85 line-clamp-1">
              {subtitle}
            </p>
          )}
        </div>

        {stats.length > 0 && (
          <div className="flex items-center gap-2.5 sm:gap-3 overflow-x-auto no-scrollbar shrink-0">
            {stats.map((st, idx) => {
              const valColor =
                st.accent === 'emerald'
                  ? 'text-emerald-300'
                  : st.accent === 'amber'
                    ? 'text-amber-300'
                    : st.accent === 'rose'
                      ? 'text-rose-300'
                      : 'text-white';
              return (
                <div
                  key={idx}
                  className="fh-glass-pill rounded-2xl px-4 py-2.5 min-w-[88px] tabular-nums"
                >
                  <span className="block text-[10px] font-semibold uppercase tracking-wider text-white/70">
                    {st.label}
                  </span>
                  <strong className={`mt-0.5 block font-mono text-sm sm:text-base font-extrabold ${valColor}`}>
                    {st.value}
                  </strong>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </section>
  );
};

// ============================================================================
// 7. PHOTOGRAPHIC CARD COVER HEADER (FOR DOSSIERS, EVENTS & CAMPAIGNS)
// ============================================================================
export const PhotoBannerStrip: React.FC<{
  imageSrc: string;
  imageAlt: string;
  badge?: string;
  title: string;
  subtitle?: string;
  rightSlot?: React.ReactNode;
  heightClass?: string;
}> = ({
  imageSrc,
  imageAlt,
  badge,
  title,
  subtitle,
  rightSlot,
  heightClass = 'h-40 sm:h-44',
}) => {
  return (
    <div className={`relative w-full overflow-hidden ${heightClass}`}>
      <img
        src={imageSrc}
        alt={imageAlt}
        loading="lazy"
        className="pointer-events-none absolute inset-0 h-full w-full object-cover object-center"
      />
      <div className="fh-photo-scrim pointer-events-none absolute inset-0" />
      <div className="relative z-10 flex h-full flex-col justify-between p-5 sm:p-6">
        <div className="flex items-start justify-between gap-3">
          {badge ? (
            <span className="fh-glass-pill rounded-full px-3 py-1 text-[10px] font-extrabold uppercase tracking-wider text-amber-200">
              {badge}
            </span>
          ) : (
            <span />
          )}
          {rightSlot}
        </div>
        <div>
          <h3 className="font-display text-xl sm:text-2xl font-bold text-white leading-snug drop-shadow-sm">
            {title}
          </h3>
          {subtitle && (
            <p className="mt-1 text-xs sm:text-sm text-white/85 truncate">{subtitle}</p>
          )}
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 8. VISUAL CIRCULAR RING METRIC WITH STEPPERS
// ============================================================================
export const VisualRingMetric: React.FC<{
  label: string;
  value: number;
  target: number;
  onDecrement: () => void;
  onIncrement: () => void;
}> = ({ label, value, target, onDecrement, onIncrement }) => {
  const pct = target > 0 ? Math.min(1, Math.max(0, value / target)) : 0;
  const size = 68;
  const stroke = 4.8;
  const r = (size - stroke * 2) / 2;
  const circ = 2 * Math.PI * r;
  const dash = circ * pct;
  const strokeColor = pct >= 1 ? '#34d399' : pct >= 0.5 ? 'var(--fh-primary)' : '#fbbf24';

  return (
    <div className="fieldhouse-subcard p-4 sm:p-5 flex flex-col items-center text-center gap-2.5 tabular-nums">
      <div className="relative inline-flex items-center justify-center" style={{ width: size, height: size }}>
        <svg width={size} height={size} className="-rotate-90">
          <circle
            cx={size / 2}
            cy={size / 2}
            r={r}
            fill="none"
            stroke="var(--fh-surface-highest)"
            strokeWidth={stroke}
          />
          <circle
            cx={size / 2}
            cy={size / 2}
            r={r}
            fill="none"
            stroke={strokeColor}
            strokeWidth={stroke}
            strokeLinecap="round"
            strokeDasharray={`${dash} ${circ}`}
          />
        </svg>
        <span className="absolute font-mono text-xs font-extrabold">
          {value}/{target}
        </span>
      </div>
      <span className="text-xs font-bold leading-tight">{label}</span>
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onDecrement}
          className="fh-btn-tonal h-7 w-7 flex items-center justify-center text-xs"
          aria-label={`Decrease ${label}`}
        >
          −
        </button>
        <button
          type="button"
          onClick={onIncrement}
          className="fh-btn-primary h-7 w-7 flex items-center justify-center text-xs"
          aria-label={`Increase ${label}`}
        >
          +
        </button>
      </div>
    </div>
  );
};

