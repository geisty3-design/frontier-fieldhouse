import React, { useState } from 'react';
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

export const CollapsibleToolsSection: React.FC<{
  title: string;
  subtitle?: string;
  toolCount?: number;
  defaultOpen?: boolean;
  categories?: DrawerCategoryGroup[];
  children: React.ReactNode;
}> = ({
  title,
  subtitle,
  toolCount,
  defaultOpen = false,
  categories,
  children,
}) => {
  const [open, setOpen] = useState(defaultOpen);
  const [activeCatId, setActiveCatId] = useState<string>(
    categories && categories.length > 0 ? categories[0].id : 'all'
  );

  const childArray = React.Children.toArray(children);
  const hasCategories = Boolean(
    categories && categories.length > 0 && childArray.length > 0
  );

  const visibleChildren = (() => {
    if (!hasCategories || activeCatId === 'all') return childArray;
    const found = categories!.find((c) => c.id === activeCatId);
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
        className="fieldhouse-card flex w-full items-center justify-between gap-3 px-5 py-4 text-left transition hover:border-amber-400/35"
      >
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
              {categories!.map((cat) => {
                const isActive = activeCatId === cat.id;
                const count = cat.childIndices.filter(
                  (idx) => idx >= 0 && idx < childArray.length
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
