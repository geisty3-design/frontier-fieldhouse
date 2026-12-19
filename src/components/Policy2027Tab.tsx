import React, { useMemo, useState } from 'react';
import {
  Bookmark,
  ChevronDown,
  ChevronUp,
  ClipboardCopy,
  ImageDown,
  Search,
  Share2,
  X,
} from 'lucide-react';
import { PolicyCategory, PolicyReferenceCard } from '../types';
import { triggerHaptic } from './HeaderMilestones';
import {
  generateAndShareRumorBusterPng,
  getPolicyRedlineComparison,
} from '../utils/v220DefaultsAndHelpers';
import { ActionOverflowMenu, SegmentedSubNav } from './ProUiPrimitives';
import { Interactive2027ScenarioWizard } from './FieldhouseV310Widgets';

interface Policy2027TabProps {
  policies: PolicyReferenceCard[];
  onTogglePin: (policyId: string) => void;
  onToast: (msg: string) => void;
}

const CATEGORIES: ('All' | 'Pinned' | PolicyCategory)[] = [
  'All',
  'Pinned',
  'Early 2027 GTSS',
  'Jan 1, 2027 Advancement',
  'Membership & Renewal',
  'SAFEguarding & Tenting',
];

const QUICK_SCENARIOS = [
  {
    id: 'qa-gta',
    question: 'Started a Rank or Merit Badge in 2026 — which rules apply after Jan 1, 2027?',
    verdict: 'Grandfathered on Current Rank/Badge',
    answer:
      'Under GTA 4.0.0.1 & 7.0.4.3, Scouts already underway before Jan 1, 2027 may finish that specific rank or badge under prior requirements. Advancing to the next rank or starting a new badge on/after Jan 1 uses 2027 requirements.',
  },
  {
    id: 'qa-female-day',
    question: 'Day hike vs. overnight campout with female Scouts and two male 21+ ASMs?',
    verdict: 'Daytime Yes · Overnight No',
    answer:
      'Early 2027 GTSS updated the registered female 21+ leader requirement to apply specifically to overnight activities involving female youth. Daytime-only activities require two registered 21+ leaders and strict no-1-on-1 barriers.',
  },
  {
    id: 'qa-mbc-42',
    question: 'Does a Merit Badge Counselor-only (Code 42) adult count toward two-deep?',
    verdict: 'No — Unit/District Role Required',
    answer:
      'Position Code 42 (MBC-only) does not satisfy unit two-deep leadership. Both required 21+ leaders must hold an eligible registered unit/district role with current SAFEguarding/YPT.',
  },
  {
    id: 'qa-grace',
    question: 'Registration expired Dec 31, 2026 — covered on a Jan 10 outing?',
    verdict: 'No — Grace Sunset Dec 31, 2026',
    answer:
      'Legacy 60-day grace periods ended Dec 31, 2026. Active unexpired registration is required starting Jan 1, 2027.',
  },
];

type PolicyViewId = 'cards' | 'wizard';

export const Policy2027Tab: React.FC<Policy2027TabProps> = ({
  policies,
  onTogglePin,
  onToast,
}) => {
  const [policyView, setPolicyView] = useState<PolicyViewId>('cards');
  const [queryText, setQueryText] = useState('');
  const [activeCategory, setActiveCategory] = useState<'All' | 'Pinned' | PolicyCategory>('All');
  const [selectedId, setSelectedId] = useState<string>(policies[0]?.id || '');
  const [openScenarioId, setOpenScenarioId] = useState<string | null>(null);

  const filteredPolicies = useMemo(() => {
    const q = queryText.trim().toLowerCase();
    return policies.filter((card) => {
      if (activeCategory === 'Pinned' && !card.pinned) return false;
      if (
        activeCategory !== 'All' &&
        activeCategory !== 'Pinned' &&
        card.category !== activeCategory
      ) {
        return false;
      }
      if (!q) return true;
      const haystack = [
        card.title,
        card.category,
        card.effectiveBadge,
        card.summary,
        card.citation,
        ...card.bullets,
      ]
        .join(' ')
        .toLowerCase();
      return haystack.includes(q);
    });
  }, [policies, queryText, activeCategory]);

  const activeCard =
    filteredPolicies.find((p) => p.id === selectedId) || filteredPolicies[0] || null;

  const handleCopyPolicyCard = async (card: PolicyReferenceCard) => {
    const redline = getPolicyRedlineComparison(card);
    const formatted = [
      `${card.title} [${card.effectiveBadge}]`,
      `Prior: ${redline.before2027}`,
      `2027 Official: ${redline.starting2027}`,
      ``,
      ...card.bullets.map((b) => `• ${b}`),
      `Citation: ${card.citation}`,
    ].join('\n');
    await navigator.clipboard?.writeText(formatted);
    onToast(`Copied "${card.title}"`);
  };

  const renderInspector = (card: PolicyReferenceCard) => {
    const cmp = getPolicyRedlineComparison(card);
    return (
      <div className="space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <span
              className="text-[11px] font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-primary)' }}
            >
              {card.effectiveBadge}
            </span>
            <h3 className="mt-0.5 text-lg font-extrabold leading-snug">{card.title}</h3>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={async () => {
                triggerHaptic(10);
                await generateAndShareRumorBusterPng(card, onToast);
              }}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <ImageDown className="h-3.5 w-3.5" />
              PNG Card
            </button>
            <ActionOverflowMenu
              ariaLabel={`${card.title} actions`}
              items={[
                {
                  id: 'copy',
                  label: 'Copy Citation & Redline',
                  icon: <ClipboardCopy className="h-3.5 w-3.5" />,
                  onSelect: () => void handleCopyPolicyCard(card),
                },
                {
                  id: 'pin',
                  label: card.pinned ? 'Unpin from Campout Lens' : 'Pin to Campout Lens',
                  icon: <Bookmark className="h-3.5 w-3.5" />,
                  onSelect: () => onTogglePin(card.id),
                },
                {
                  id: 'share',
                  label: 'Share Plain Text',
                  icon: <Share2 className="h-3.5 w-3.5" />,
                  onSelect: () => {
                    if (navigator.share) {
                      navigator
                        .share({ title: card.title, text: `${card.summary}\n${card.citation}` })
                        .catch(() => {});
                    } else {
                      void handleCopyPolicyCard(card);
                    }
                  },
                },
              ]}
            />
          </div>
        </div>

        <p className="text-xs sm:text-sm leading-relaxed font-medium">{card.summary}</p>

        {/* Clean Before vs. 2027 Comparison */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-xs">
          <div className="fieldhouse-subcard p-3.5 space-y-1">
            <span className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
              Prior Rule / Common Rumor
            </span>
            <p className="leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
              {cmp.before2027}
            </p>
          </div>
          <div className="fieldhouse-subcard p-3.5 space-y-1 border border-emerald-500/25">
            <span className="text-[10px] font-extrabold uppercase tracking-wider text-emerald-400">
              2027 Official Rule
            </span>
            <p className="leading-relaxed font-semibold">{cmp.starting2027}</p>
          </div>
        </div>

        <ul className="fieldhouse-subcard p-4 space-y-2 text-xs">
          {card.bullets.map((b, i) => (
            <li key={i} className="flex gap-2 leading-relaxed">
              <span style={{ color: 'var(--fh-primary)' }}>•</span>
              <span>{b}</span>
            </li>
          ))}
        </ul>

        <p className="font-mono text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          {card.citation}
        </p>
      </div>
    );
  };

  return (
    <div className="space-y-4">
      <SegmentedSubNav<PolicyViewId>
        active={policyView}
        onSelect={setPolicyView}
        items={[
          { id: 'cards', label: '2027 Rules & Redlines', badge: policies.length },
          { id: 'wizard', label: 'Interactive 2027 Wizard' },
        ]}
      />

      {policyView === 'wizard' ? (
        <Interactive2027ScenarioWizard onToast={onToast} />
      ) : (
        <>
          {/* Compact Search & Category Strip */}
          <div className="fieldhouse-card p-4 space-y-3">
            <div className="relative">
          <Search
            className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 opacity-60"
          />
          <input
            id="policy-search-input"
            type="search"
            placeholder="Search e-scooter, two-deep, overnight female, truddy, 7.0.4.3..."
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            className="fh-input w-full pl-10 pr-9 text-xs sm:text-sm"
          />
          {queryText && (
            <button
              type="button"
              onClick={() => setQueryText('')}
              aria-label="Clear search"
              className="absolute right-3 top-1/2 -translate-y-1/2 opacity-65 hover:opacity-100"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        <div className="flex gap-1.5 overflow-x-auto no-scrollbar">
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setActiveCategory(cat)}
              className={`shrink-0 rounded-full px-3 py-1.5 text-xs font-bold transition ${
                activeCategory === cat ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      {/* 2-Pane Master-Detail Layout on Desktop */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
        <div className="lg:col-span-5 space-y-2.5">
          {filteredPolicies.map((card) => {
            const isSelected = activeCard?.id === card.id;
            return (
              <div key={card.id} className="space-y-2">
                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(6);
                    setSelectedId(card.id);
                  }}
                  className="w-full rounded-2xl p-4 text-left transition"
                  style={{
                    backgroundColor: isSelected
                      ? 'var(--fh-surface-high)'
                      : 'var(--fh-surface-low)',
                    border: isSelected
                      ? '1.5px solid var(--fh-primary)'
                      : '1px solid var(--fh-outline)',
                  }}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className="text-[10px] font-extrabold uppercase tracking-wider"
                      style={{ color: 'var(--fh-primary)' }}
                    >
                      {card.effectiveBadge}
                    </span>
                    {card.pinned && (
                      <Bookmark className="h-3.5 w-3.5 fill-current text-amber-400" />
                    )}
                  </div>
                  <p className="mt-1 text-sm font-extrabold leading-snug">{card.title}</p>
                  <p
                    className="mt-1 line-clamp-2 text-xs"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    {card.summary}
                  </p>
                </button>

                {/* Mobile inline detail expansion */}
                {isSelected && (
                  <div className="lg:hidden fieldhouse-card p-4">
                    {renderInspector(card)}
                  </div>
                )}
              </div>
            );
          })}

          {/* Compact Quick Verdicts Accordion */}
          {!queryText && activeCategory === 'All' && (
            <div className="fieldhouse-card p-4 space-y-2">
              <h3 className="text-xs font-extrabold uppercase tracking-wider opacity-70">
                Quick &ldquo;Can We...?&rdquo; Verdicts
              </h3>
              {QUICK_SCENARIOS.map((sc) => {
                const isOpen = openScenarioId === sc.id;
                return (
                  <div key={sc.id} className="fieldhouse-subcard p-3">
                    <button
                      type="button"
                      onClick={() => setOpenScenarioId(isOpen ? null : sc.id)}
                      className="flex w-full items-center justify-between gap-2 text-left text-xs font-bold"
                    >
                      <span>{sc.question}</span>
                      {isOpen ? (
                        <ChevronUp className="h-3.5 w-3.5 shrink-0" />
                      ) : (
                        <ChevronDown className="h-3.5 w-3.5 shrink-0" />
                      )}
                    </button>
                    {isOpen && (
                      <div className="mt-2 pt-2 text-xs space-y-1" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                        <strong className="block text-amber-300">{sc.verdict}</strong>
                        <p style={{ color: 'var(--fh-ink-muted)' }}>{sc.answer}</p>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Desktop Pinned Right Inspector */}
        {activeCard && (
          <aside className="hidden lg:block lg:col-span-7 sticky top-20 fieldhouse-card p-6">
            {renderInspector(activeCard)}
          </aside>
        )}
      </div>
        </>
      )}
    </div>
  );
};
