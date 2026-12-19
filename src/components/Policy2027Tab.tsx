import React, { useMemo, useState } from 'react';
import {
  Bookmark,
  BookOpen,
  ChevronDown,
  ChevronUp,
  ClipboardCopy,
  HelpCircle,
  ImageDown,
  Search,
  ShieldCheck,
  X,
} from 'lucide-react';
import { PolicyCategory, PolicyReferenceCard } from '../types';
import { triggerHaptic } from './HeaderMilestones';
import {
  generateAndShareRumorBusterPng,
  getPolicyRedlineComparison,
} from '../utils/v220DefaultsAndHelpers';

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
    question: 'Scout started a Rank or Merit Badge in late 2026 — which rules apply after Jan 1, 2027?',
    verdict: 'GRANDFATHERED ON CURRENT RANK/BADGE ONLY',
    answer:
      'Under GTA 4.0.0.1 & 7.0.4.3, if the Scout genuinely began requirement work before Jan 1, 2027, they may finish that specific rank or merit badge under the prior requirements. Once they advance to the NEXT rank (or start a new badge on/after Jan 1, 2027), the 2027 requirements apply.',
  },
  {
    id: 'qa-female-day',
    question: 'Day hike vs. overnight campout with female Scouts and two male 21+ ASMs — allowed in 2027?',
    verdict: 'DAYTIME YES · OVERNIGHT NO',
    answer:
      'Early 2027 GTSS updated the registered female 21+ leader requirement to apply specifically to OVERNIGHT activities involving female youth. A daytime-only hike/service project is permitted with two registered 21+ male leaders (with strict no-1-on-1 barriers), whereas any overnight stay requires 1+ registered female adult leader 21+.',
  },
  {
    id: 'qa-mbc-42',
    question: 'Can a registered Merit Badge Counselor (Code 42) count as our 2nd 21+ leader on an outing?',
    verdict: 'NO — UNIT/DISTRICT LEADERSHIP REQ.',
    answer:
      'Merit Badge Counselor-only registration (Position Code 42) does NOT satisfy unit two-deep leadership. Both required 21+ leaders must hold an eligible registered unit/district leadership role with current SAFEguarding/YPT.',
  },
  {
    id: 'qa-grace',
    question: 'Registration expired Dec 31, 2026 — is the Scout or adult covered on a Jan 10 outing?',
    verdict: 'NO — GRACE PERIODS ENDED DEC 31, 2026',
    answer:
      'Legacy 60-day post-expiration grace periods sunset on Dec 31, 2026. Effective Jan 1, 2027, active unexpired paid registration is required for youth and adults to participate in outings, leadership, or advancement.',
  },
];

export const Policy2027Tab: React.FC<Policy2027TabProps> = ({
  policies,
  onTogglePin,
  onToast,
}) => {
  const [queryText, setQueryText] = useState('');
  const [activeCategory, setActiveCategory] = useState<'All' | 'Pinned' | PolicyCategory>('All');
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

  const handleCopyPolicyCard = async (card: PolicyReferenceCard) => {
    triggerHaptic(8);
    const redline = getPolicyRedlineComparison(card);
    const formatted = [
      `2027 SCOUTING AMERICA RUMOR-BUSTER — ${card.title.toUpperCase()} [${card.effectiveBadge}]`,
      `Prior Rule / Rumor: ${redline.before2027}`,
      `Official 2027 Rule: ${redline.starting2027}`,
      ``,
      ...card.bullets.map((b) => `• ${b}`),
      ``,
      `Official Citation: ${card.citation}`,
    ].join('\n');

    try {
      await navigator.clipboard.writeText(formatted);
      onToast(`Copied "${card.title}" Rumor-Buster reference!`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  return (
    <div className="space-y-6">
      {/* Android 18 Expressive Hero Card — Pocket Policy & Search */}
      <section aria-label="2027 Policy Search and Filter" className="fieldhouse-hero p-5 sm:p-7">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1.5">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/12 px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider text-emerald-200">
              <ShieldCheck className="h-3.5 w-3.5" />
              100% Offline Ready · Scouting America
            </span>
            <h2 className="text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
              Pocket Policy &amp; 2027 Redlines
            </h2>
            <p className="text-xs sm:text-sm text-emerald-100/80">
              Instant field reference + shareable 2026 → 2027 Rumor-Buster graphic cards.
            </p>
          </div>
        </div>

        <div className="relative mt-5">
          <Search className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-emerald-200/75" />
          <input
            id="policy-search-input"
            type="search"
            placeholder="Search e-scooter, two-deep, overnight female, truddy, 7.0.4.3, grace period..."
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            className="w-full rounded-full bg-black/28 py-3 pl-11 pr-10 text-xs sm:text-sm font-medium text-white placeholder-emerald-100/55 focus:bg-black/38 focus:outline-none focus:ring-2 focus:ring-[#f3be58]"
          />
          {queryText && (
            <button
              type="button"
              onClick={() => setQueryText('')}
              aria-label="Clear policy search"
              className="absolute right-3.5 top-1/2 -translate-y-1/2 rounded-full p-1 text-emerald-100/75 hover:text-white"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        <div className="mt-4 flex gap-2 overflow-x-auto no-scrollbar pb-0.5">
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setActiveCategory(cat);
              }}
              className={`shrink-0 rounded-full px-4 py-2 text-xs font-extrabold transition ${
                activeCategory === cat
                  ? 'bg-[#f3be58] text-[#0b1b14]'
                  : 'bg-black/25 text-emerald-100/85 hover:text-white'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </section>

      {/* Interactive 2027 Quick Field Verdict Q&A */}
      {!queryText && activeCategory === 'All' && (
        <section
          aria-label="2027 Quick Field Verdicts"
          className="fieldhouse-card p-5 sm:p-6 space-y-3.5"
        >
          <div className="flex items-center gap-2">
            <HelpCircle className="h-5 w-5" style={{ color: 'var(--fh-primary)' }} />
            <h3 className="text-base font-extrabold tracking-tight sm:text-lg">
              Rapid Roundtable &ldquo;Can We...?&rdquo; Verdicts
            </h3>
          </div>
          <div className="space-y-2.5">
            {QUICK_SCENARIOS.map((sc) => {
              const isOpen = openScenarioId === sc.id;
              return (
                <div key={sc.id} className="fieldhouse-subcard p-4">
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      setOpenScenarioId(isOpen ? null : sc.id);
                    }}
                    className="flex w-full items-center justify-between gap-3 text-left"
                  >
                    <span className="text-xs sm:text-sm font-bold leading-snug">{sc.question}</span>
                    {isOpen ? (
                      <ChevronUp className="h-4 w-4 shrink-0" />
                    ) : (
                      <ChevronDown className="h-4 w-4 shrink-0" />
                    )}
                  </button>
                  {isOpen && (
                    <div className="mt-3 space-y-2 pt-3" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <span
                          className="rounded-full px-3 py-1 font-mono text-[10px] font-extrabold"
                          style={{
                            backgroundColor: 'var(--fh-secondary-container)',
                            color: 'var(--fh-on-secondary-container)',
                          }}
                        >
                          {sc.verdict}
                        </span>
                        <button
                          type="button"
                          onClick={async () => {
                            try {
                              await navigator.clipboard.writeText(
                                `Q: ${sc.question}\nVerdict: ${sc.verdict}\n${sc.answer}`
                              );
                              onToast('Copied 2027 quick verdict!');
                            } catch {
                              // ignore
                            }
                          }}
                          className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1 text-[11px]"
                        >
                          <ClipboardCopy className="h-3 w-3" />
                          Copy Answer
                        </button>
                      </div>
                      <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                        {sc.answer}
                      </p>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Policy Reference Cards with 2026 -> 2027 Redlines & Rumor-Buster PNG Export */}
      <section className="space-y-5">
        {filteredPolicies.length === 0 ? (
          <div className="fieldhouse-card p-8 text-center">
            <BookOpen className="mx-auto h-8 w-8" style={{ color: 'var(--fh-secondary)' }} />
            <p className="mt-3 text-base font-extrabold">No matching 2027 policy cards</p>
            <p className="mt-1 text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Try clearing your search filter or switching back to &ldquo;All&rdquo;.
            </p>
          </div>
        ) : (
          filteredPolicies.map((card) => {
            const redline = getPolicyRedlineComparison(card);
            return (
              <article key={card.id} className="fieldhouse-card p-5 sm:p-6 space-y-3.5">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className="rounded-full px-3 py-1 text-[10px] font-extrabold uppercase tracking-wide"
                      style={{
                        backgroundColor: 'var(--fh-secondary-container)',
                        color: 'var(--fh-on-secondary-container)',
                      }}
                    >
                      {card.category}
                    </span>
                    <span className="rounded-full bg-amber-500/20 px-3 py-1 font-mono text-[10px] font-bold text-amber-400">
                      {card.effectiveBadge}
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        triggerHaptic(6);
                        onTogglePin(card.id);
                      }}
                      aria-label={card.pinned ? 'Unpin policy card' : 'Pin policy card'}
                      className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                      style={card.pinned ? { color: 'var(--fh-primary)' } : undefined}
                    >
                      <Bookmark className="h-4 w-4" fill={card.pinned ? 'currentColor' : 'none'} />
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        triggerHaptic(8);
                        void generateAndShareRumorBusterPng(card, onToast);
                      }}
                      className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                      title="Download or share a branded 1080x1080 Rumor-Buster PNG graphic card"
                    >
                      <ImageDown className="h-3.5 w-3.5" />
                      PNG Card
                    </button>
                    <button
                      type="button"
                      onClick={() => handleCopyPolicyCard(card)}
                      className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                    >
                      <ClipboardCopy className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
                      Cite
                    </button>
                  </div>
                </div>

                <h3 className="text-lg font-extrabold tracking-tight">{card.title}</h3>
                <p className="text-xs sm:text-sm font-semibold leading-relaxed">{card.summary}</p>

                {/* Before vs. 2027 Redline Comparison Strip */}
                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                  <div className="rounded-2xl bg-rose-500/10 border border-rose-500/20 p-3.5 text-xs space-y-1">
                    <span className="block text-[10px] font-extrabold uppercase tracking-wider text-rose-300">
                      Prior Rule / Common Rumor
                    </span>
                    <p className="leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                      {redline.before2027}
                    </p>
                  </div>
                  <div className="rounded-2xl bg-emerald-500/12 border border-emerald-500/25 p-3.5 text-xs space-y-1">
                    <span className="block text-[10px] font-extrabold uppercase tracking-wider text-emerald-300">
                      2027 Official Redline
                    </span>
                    <p className="font-semibold leading-relaxed">{redline.starting2027}</p>
                  </div>
                </div>

                <ul className="fieldhouse-subcard space-y-2.5 p-4 text-xs leading-relaxed">
                  {card.bullets.map((bullet, idx) => (
                    <li
                      key={idx}
                      className="flex items-start gap-2.5"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      <span
                        className="mt-1.5 h-2 w-2 shrink-0 rounded-full"
                        style={{ backgroundColor: 'var(--fh-primary)' }}
                      />
                      <span>{bullet}</span>
                    </li>
                  ))}
                </ul>

                <p className="font-mono text-[11px]" style={{ color: 'var(--fh-secondary)' }}>
                  {card.citation}
                </p>
              </article>
            );
          })
        )}
      </section>
    </div>
  );
};

