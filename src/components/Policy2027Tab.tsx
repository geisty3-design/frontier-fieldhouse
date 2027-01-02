import React, { useMemo, useState } from 'react';
import {
  Bookmark,
  ClipboardCopy,
  Compass,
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
import {
  ActionOverflowMenu,
  PhotoBannerStrip,
  PhotoStageHero,
  SegmentedSubNav,
} from './ProUiPrimitives';
import { Interactive2027ScenarioWizard } from './FieldhouseV310Widgets';
import { AsmConferenceAndBorDeckCard } from './FieldhouseV360Widgets';
import {
  defaultPolicyPhotoPresetId,
  resolveStoredCoverToSrc,
} from '../utils/outdoorPhotoGallery';
import {
  ChangeCoverGlassPill,
  CoverPhotoPickerTarget,
} from './CoverPhotoPickerModal';

interface Policy2027TabProps {
  policies: PolicyReferenceCard[];
  customCoverPhotos?: Record<string, string>;
  onOpenCoverPicker?: (target: CoverPhotoPickerTarget) => void;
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

type PolicyViewId = 'cards' | 'wizard' | 'conferences';

export const Policy2027Tab: React.FC<Policy2027TabProps> = ({
  policies,
  customCoverPhotos,
  onOpenCoverPicker,
  onTogglePin,
  onToast,
}) => {
  const [policyView, setPolicyView] = useState<PolicyViewId>('cards');
  const [queryText, setQueryText] = useState('');
  const [activeCategory, setActiveCategory] = useState<'All' | 'Pinned' | PolicyCategory>('All');
  const [selectedId, setSelectedId] = useState<string>(policies[0]?.id || '');
  const [mobileSheetCard, setMobileSheetCard] = useState<PolicyReferenceCard | null>(null);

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
    const fallbackPreset = defaultPolicyPhotoPresetId(card.category);
    const cardPhotoSrc = resolveStoredCoverToSrc(
      customCoverPhotos?.[`policy:${card.id}`],
      fallbackPreset
    );
    return (
      <div>
        <PhotoBannerStrip
          imageSrc={cardPhotoSrc}
          imageAlt={card.title}
          badge={card.effectiveBadge}
          title={card.title}
          subtitle={card.category}
          heightClass="h-40 sm:h-44"
          rightSlot={
            <div className="flex items-center gap-2">
              {onOpenCoverPicker && (
                <ChangeCoverGlassPill
                  onClick={() =>
                    onOpenCoverPicker({
                      coverKey: `policy:${card.id}`,
                      title: card.title,
                      fallbackPresetId: fallbackPreset,
                    })
                  }
                />
              )}
              <button
                type="button"
                onClick={async () => {
                  triggerHaptic(10);
                  await generateAndShareRumorBusterPng(card, onToast);
                }}
                className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs shadow"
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
                    label: card.pinned ? 'Unpin Rule' : 'Pin Rule',
                    icon: <Bookmark className="h-3.5 w-3.5" />,
                    onSelect: () => onTogglePin(card.id),
                  },
                  {
                    id: 'share',
                    label: 'Share Text',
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
          }
        />

        <div className="p-6 sm:p-7 space-y-5">
          {/* Visual Rumor vs. 2027 Comparison */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 text-xs">
            <div className="fieldhouse-subcard p-4 space-y-1.5">
              <span className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
                Before / Rumor
              </span>
              <p className="leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                {cmp.before2027}
              </p>
            </div>
            <div className="fieldhouse-subcard p-4 space-y-1.5 ring-1 ring-emerald-400/30">
              <span className="text-[10px] font-extrabold uppercase tracking-wider text-emerald-400">
                2027 Official Rule
              </span>
              <p className="leading-relaxed font-semibold">{cmp.starting2027}</p>
            </div>
          </div>

          <ul className="fieldhouse-subcard p-5 space-y-3 text-xs">
            {card.bullets.map((b, i) => (
              <li key={i} className="flex gap-2.5 leading-relaxed">
                <span style={{ color: 'var(--fh-primary)' }}>•</span>
                <span>{b}</span>
              </li>
            ))}
          </ul>

          <p className="font-mono text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            {card.citation}
          </p>
        </div>
      </div>
    );
  };

  return (
    <div className="space-y-7">
      {/* Full-Bleed Compass & Topo Map Photographic Stage */}
      <PhotoStageHero
        imageSrc={resolveStoredCoverToSrc(
          customCoverPhotos?.['tab:policy2027'],
          'compass-topo'
        )}
        imageAlt="Brass baseplate compass resting on topographic contour trail map"
        eyebrow="Scouting America · 2027 Field Reference"
        title="2027 Field Rules"
        subtitle="Safety, Tenting, Advancement Grandfathering & Renewals"
        primaryAction={{
          label: policyView === 'wizard' ? 'Browse Rules' : '2027 Wizard',
          icon: <Compass className="h-3.5 w-3.5" />,
          onClick: () => setPolicyView((v) => (v === 'wizard' ? 'cards' : 'wizard')),
        }}
        secondarySlot={
          onOpenCoverPicker ? (
            <ChangeCoverGlassPill
              onClick={() =>
                onOpenCoverPicker({
                  coverKey: 'tab:policy2027',
                  title: '2027 Field Rules',
                  fallbackPresetId: 'compass-topo',
                })
              }
            />
          ) : undefined
        }
      />

      <SegmentedSubNav<PolicyViewId>
        active={policyView}
        onSelect={setPolicyView}
        items={[
          { id: 'cards', label: '2027 Redlines', badge: policies.length },
          { id: 'wizard', label: 'Interactive 2027 Wizard' },
          { id: 'conferences', label: 'ASM & BOR Deck' },
        ]}
      />

      {policyView === 'wizard' ? (
        <Interactive2027ScenarioWizard onToast={onToast} />
      ) : policyView === 'conferences' ? (
        <AsmConferenceAndBorDeckCard onToast={onToast} />
      ) : (
        <>
          {/* Clean Search & Category Filter */}
          <div className="space-y-3.5">
            <div className="relative">
              <Search className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 opacity-60" />
              <input
                type="text"
                value={queryText}
                onChange={(e) => setQueryText(e.target.value)}
                placeholder="Search e-scooter, two-deep, truddy, 7.0.4.3..."
                className="fh-input w-full pl-11 pr-9 text-xs"
              />
              {queryText && (
                <button
                  type="button"
                  onClick={() => setQueryText('')}
                  className="absolute right-3.5 top-1/2 -translate-y-1/2 opacity-70 hover:opacity-100"
                  aria-label="Clear search"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
              {CATEGORIES.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setActiveCategory(cat)}
                  className={`rounded-full px-4 py-2 text-xs font-bold whitespace-nowrap transition ${
                    activeCategory === cat ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          {/* Master-Detail Rule Cards */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-7 items-start">
            <div className="lg:col-span-5 space-y-3">
              {filteredPolicies.map((card) => {
                const isSelected = activeCard?.id === card.id;
                return (
                  <button
                    key={card.id}
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      setSelectedId(card.id);
                      setMobileSheetCard(card);
                    }}
                    className="w-full rounded-2xl p-4 sm:p-4.5 text-left transition flex items-start justify-between gap-3.5"
                    style={{
                      backgroundColor: isSelected
                        ? 'var(--fh-surface-high)'
                        : 'var(--fh-surface)',
                      border: isSelected
                        ? '1.5px solid var(--fh-primary)'
                        : '1.5px solid transparent',
                    }}
                  >
                    <div className="min-w-0">
                      <span
                        className="font-mono text-[10px] font-extrabold uppercase tracking-wider"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        {card.effectiveBadge}
                      </span>
                      <h4 className="mt-1 text-sm font-extrabold leading-snug">
                        {card.title}
                      </h4>
                      <p
                        className="mt-1.5 text-xs line-clamp-1"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        {card.summary}
                      </p>
                    </div>
                    {card.pinned && (
                      <Bookmark
                        className="h-4 w-4 shrink-0 fill-current"
                        style={{ color: 'var(--fh-primary)' }}
                      />
                    )}
                  </button>
                );
              })}
            </div>

            {activeCard && (
              <aside className="hidden lg:block lg:col-span-7 sticky top-24 fieldhouse-card">
                {renderInspector(activeCard)}
              </aside>
            )}
          </div>

          {/* Mobile Slide-Up Rule Sheet — Dedicated top header prevents X overlap */}
          {mobileSheetCard && (
            <div
              className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 backdrop-blur-sm lg:hidden"
              onClick={() => setMobileSheetCard(null)}
              role="dialog"
              aria-modal="true"
            >
              <div
                onClick={(e) => e.stopPropagation()}
                className="fieldhouse-card relative max-h-[90vh] w-full overflow-y-auto rounded-b-none pb-12"
              >
                <div
                  className="sticky top-0 z-20 flex items-center justify-between px-5 py-3 backdrop-blur-xl"
                  style={{
                    backgroundColor: 'color-mix(in srgb, var(--fh-surface-low) 90%, transparent)',
                    borderBottom: '1px solid var(--fh-outline)',
                  }}
                >
                  <span className="text-xs font-extrabold uppercase tracking-wider opacity-70">
                    2027 Rule Reference
                  </span>
                  <button
                    type="button"
                    onClick={() => setMobileSheetCard(null)}
                    className="fh-btn-tonal inline-flex h-8 items-center gap-1 px-3 text-xs"
                    aria-label="Close rule"
                  >
                    <X className="h-3.5 w-3.5" />
                    Close
                  </button>
                </div>
                {renderInspector(mobileSheetCard)}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
};
