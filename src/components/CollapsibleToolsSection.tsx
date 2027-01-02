import React, { useEffect, useMemo, useState } from 'react';
import { ChevronDown, ChevronUp, Layers } from 'lucide-react';
import { triggerHaptic } from './HeaderMilestones';

export interface RoleSubTabItem<T extends string> {
  id: T;
  label: string;
  badge?: string | number;
}

export function RoleSubTabBar<T extends string>({
  items,
  activeId,
  onSelect,
  ariaLabel = 'Workspace views',
}: {
  items: RoleSubTabItem<T>[];
  activeId: T;
  onSelect: (id: T) => void;
  ariaLabel?: string;
}) {
  return (
    <nav
      aria-label={ariaLabel}
      className="flex items-center gap-1.5 overflow-x-auto no-scrollbar rounded-2xl p-1.5"
      style={{
        backgroundColor: 'var(--fh-surface-low)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      {items.map((item) => {
        const active = item.id === activeId;
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => {
              triggerHaptic(6);
              onSelect(item.id);
            }}
            className={`inline-flex items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-xs font-extrabold whitespace-nowrap transition flex-1 sm:flex-initial ${
              active ? 'fh-btn-primary shadow-sm' : 'opacity-75 hover:opacity-100'
            }`}
          >
            <span>{item.label}</span>
            {item.badge !== undefined && item.badge !== '' && (
              <span
                className={`rounded-full px-1.5 py-0.5 font-mono text-[10px] font-black ${
                  active ? 'bg-black/25 text-current' : 'bg-white/10 text-amber-200'
                }`}
              >
                {item.badge}
              </span>
            )}
          </button>
        );
      })}
    </nav>
  );
}

export interface DrawerCategoryGroup {
  id: string;
  label: string;
  childIndices: number[];
}

export interface DrawerSummaryPill {
  label: string;
  tone?: 'emerald' | 'amber' | 'rose' | 'slate';
}

const PILL_TONE_CLASSES: Record<NonNullable<DrawerSummaryPill['tone']>, string> = {
  emerald: 'bg-emerald-500/15 text-emerald-200 border-emerald-400/35',
  amber: 'bg-amber-500/15 text-amber-200 border-amber-400/35',
  rose: 'bg-rose-500/15 text-rose-200 border-rose-400/35',
  slate: 'bg-white/8 text-slate-200 border-white/15',
};

export const CollapsibleToolsSection: React.FC<{
  title: string;
  subtitle?: string;
  toolCount?: number;
  defaultOpen?: boolean;
  categories?: DrawerCategoryGroup[];
  preferredCategoryId?: string;
  summaryPills?: DrawerSummaryPill[];
  children: React.ReactNode;
}> = ({
  title,
  subtitle,
  toolCount,
  defaultOpen = false,
  categories,
  preferredCategoryId,
  summaryPills,
  children,
}) => {
  const [open, setOpen] = useState(defaultOpen);

  const orderedCategories = useMemo(() => {
    if (!categories || categories.length === 0) return [];
    if (!preferredCategoryId) return categories;
    const preferred = categories.find((c) => c.id === preferredCategoryId);
    if (!preferred) return categories;
    return [preferred, ...categories.filter((c) => c.id !== preferredCategoryId)];
  }, [categories, preferredCategoryId]);

  const [activeCatId, setActiveCatId] = useState<string>(
    orderedCategories.length > 0 ? orderedCategories[0].id : 'all'
  );
  const prevPreferredRef = React.useRef<string | undefined>(preferredCategoryId);

  useEffect(() => {
    if (
      preferredCategoryId &&
      preferredCategoryId !== prevPreferredRef.current &&
      orderedCategories.some((c) => c.id === preferredCategoryId)
    ) {
      prevPreferredRef.current = preferredCategoryId;
      setActiveCatId(preferredCategoryId);
    }
  }, [preferredCategoryId, orderedCategories]);

  const childArray = React.Children.toArray(children);
  const hasCategories = Boolean(
    orderedCategories.length > 0 && childArray.length > 0
  );

  const visibleChildren = (() => {
    if (!hasCategories || activeCatId === 'all') return childArray;
    const found = orderedCategories.find((c) => c.id === activeCatId);
    if (!found) return childArray;
    return found.childIndices
      .filter((idx) => idx >= 0 && idx < childArray.length)
      .map((idx) => childArray[idx]);
  })();

  return (
    <section className="space-y-4">
      <button
        type="button"
        onClick={() => {
          triggerHaptic(6);
          setOpen((v) => !v);
        }}
        aria-expanded={open}
        className="fieldhouse-card flex w-full flex-col gap-2.5 px-5 py-4 text-left transition hover:border-amber-400/35"
      >
        <div className="flex w-full items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <div
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl"
              style={{
                backgroundColor: 'var(--fh-surface-high)',
                color: 'var(--fh-primary)',
              }}
            >
              <Layers className="h-4 w-4" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <span className="truncate text-xs sm:text-sm font-extrabold">{title}</span>
                {typeof toolCount === 'number' && toolCount > 0 && (
                  <span className="rounded-full bg-white/10 px-2 py-0.5 font-mono text-[10px] font-bold opacity-85">
                    {toolCount}
                  </span>
                )}
              </div>
              {subtitle && (
                <p className="truncate text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  {subtitle}
                </p>
              )}
            </div>
          </div>

          <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-white/5 px-3 py-1 text-[11px] font-bold">
            {open ? 'Hide' : 'Show'}
            {open ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
          </span>
        </div>

        {summaryPills && summaryPills.length > 0 && (
          <div className="flex flex-wrap items-center gap-1.5 pl-12">
            {summaryPills.map((pill, idx) => {
              const toneCls = PILL_TONE_CLASSES[pill.tone || 'slate'];
              return (
                <span
                  key={`${pill.label}-${idx}`}
                  className={`inline-flex items-center rounded-full border px-2.5 py-0.5 font-mono text-[10px] font-bold ${toneCls}`}
                >
                  {pill.label}
                </span>
              );
            })}
          </div>
        )}
      </button>

      {open && (
        <div className="space-y-5">
          {hasCategories && (
            <div
              role="tablist"
              aria-label={`${title} categories`}
              className="flex items-center gap-1.5 overflow-x-auto no-scrollbar rounded-2xl p-1.5"
              style={{
                backgroundColor: 'var(--fh-surface-low)',
                border: '1px solid var(--fh-outline)',
              }}
            >
              {orderedCategories.map((cat, idx) => {
                const isActive = activeCatId === cat.id;
                const count = cat.childIndices.filter(
                  (cIdx) => cIdx >= 0 && cIdx < childArray.length
                ).length;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    role="tab"
                    aria-selected={isActive}
                    onClick={() => {
                      triggerHaptic(6);
                      setActiveCatId(cat.id);
                    }}
                    className={`inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold whitespace-nowrap transition ${
                      isActive
                        ? 'fh-btn-primary shadow-sm'
                        : 'opacity-75 hover:opacity-100'
                    }`}
                  >
                    {idx === 0 && preferredCategoryId === cat.id && (
                      <span aria-hidden="true" className="text-[10px]">
                        ★
                      </span>
                    )}
                    <span>{cat.label}</span>
                    <span
                      className={`rounded-full px-1.5 py-0.5 font-mono text-[10px] font-black ${
                        isActive
                          ? 'bg-black/25 text-current'
                          : 'bg-white/10 text-amber-200'
                      }`}
                    >
                      {count}
                    </span>
                  </button>
                );
              })}
              <button
                type="button"
                role="tab"
                aria-selected={activeCatId === 'all'}
                onClick={() => {
                  triggerHaptic(6);
                  setActiveCatId('all');
                }}
                className={`inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold whitespace-nowrap transition ${
                  activeCatId === 'all'
                    ? 'fh-btn-primary shadow-sm'
                    : 'opacity-75 hover:opacity-100'
                }`}
              >
                <span>All Tools</span>
                <span
                  className={`rounded-full px-1.5 py-0.5 font-mono text-[10px] font-black ${
                    activeCatId === 'all'
                      ? 'bg-black/25 text-current'
                      : 'bg-white/10 text-amber-200'
                  }`}
                >
                  {childArray.length}
                </span>
              </button>
            </div>
          )}

          <div className="space-y-6">{visibleChildren}</div>
        </div>
      )}
    </section>
  );
};
