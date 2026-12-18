import React, { useMemo, useState } from 'react';
import { Bookmark, BookOpen, ClipboardCopy, Search, ShieldCheck, X } from 'lucide-react';
import { PolicyCategory, PolicyReferenceCard } from '../types';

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

export const Policy2027Tab: React.FC<Policy2027TabProps> = ({
  policies,
  onTogglePin,
  onToast,
}) => {
  const [queryText, setQueryText] = useState('');
  const [activeCategory, setActiveCategory] = useState<'All' | 'Pinned' | PolicyCategory>('All');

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
    const formatted = [
      `${card.title} [${card.effectiveBadge}]`,
      `${card.summary}`,
      ``,
      ...card.bullets.map((b) => `• ${b}`),
      ``,
      `Reference: ${card.citation}`,
    ].join('\n');

    try {
      await navigator.clipboard.writeText(formatted);
      onToast(`Copied "${card.title}" reference to clipboard`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  return (
    <div className="space-y-4">
      {/* Offline Search & Category Pills */}
      <section aria-label="2027 Policy Search and Filter" className="fieldhouse-card rounded-2xl p-3.5">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#f59e0b]">
              Pocket Policy &amp; 2027 Redlines
            </h2>
            <p className="text-xs text-[#9cb3a5]">
              100% offline quick-reference for campfires, Roundtables &amp; committee meetings
            </p>
          </div>
          <span className="inline-flex items-center gap-1 rounded-lg border border-emerald-500/35 bg-emerald-950/75 px-2 py-1 text-[10px] font-bold text-emerald-300">
            <ShieldCheck className="h-3.5 w-3.5" />
            Offline Ready
          </span>
        </div>

        <div className="relative mt-3">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#84a98c]" />
          <input
            id="policy-search-input"
            type="search"
            placeholder="Search e-scooter, two-deep, overnight female, truddy, 7.0.4.3, grace period..."
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            className="w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] py-2.5 pl-9 pr-9 text-xs font-medium text-[#f3f6f1] placeholder-[#6b8577] focus:border-[#d97706] focus:outline-none"
          />
          {queryText && (
            <button
              type="button"
              onClick={() => setQueryText('')}
              aria-label="Clear policy search"
              className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded p-1 text-[#9cb3a5] hover:text-white"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
        </div>

        <div className="mt-2.5 flex gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setActiveCategory(cat)}
              className={`shrink-0 rounded-xl px-3 py-1.5 text-xs font-bold transition ${
                activeCategory === cat
                  ? 'bg-[#d97706] text-[#0f1f18]'
                  : 'border border-[#2a473a] bg-[#0f1f18] text-[#b7c7bd] hover:border-[#84a98c]/45'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </section>

      {/* Policy Reference Cards */}
      <section className="space-y-3.5">
        {filteredPolicies.length === 0 ? (
          <div className="fieldhouse-card rounded-2xl p-6 text-center">
            <BookOpen className="mx-auto h-7 w-7 text-[#84a98c]" />
            <p className="mt-2 text-sm font-bold text-[#f3f6f1]">No matching 2027 policy cards</p>
            <p className="mt-1 text-xs text-[#9cb3a5]">
              Try clearing your search filter or switching back to &ldquo;All&rdquo;.
            </p>
          </div>
        ) : (
          filteredPolicies.map((card) => (
            <article key={card.id} className="fieldhouse-card rounded-2xl p-4">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div className="flex flex-wrap items-center gap-1.5">
                  <span className="rounded-md bg-[#234235] border border-[#84a98c]/40 px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-[#d8f3dc]">
                    {card.category}
                  </span>
                  <span className="rounded-md bg-amber-500/20 border border-amber-500/35 px-2 py-0.5 font-mono text-[10px] font-bold text-amber-200">
                    {card.effectiveBadge}
                  </span>
                </div>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => onTogglePin(card.id)}
                    aria-label={card.pinned ? 'Unpin policy card' : 'Pin policy card'}
                    className={`rounded-lg border p-1.5 transition ${
                      card.pinned
                        ? 'border-[#d97706] bg-[#d97706]/20 text-[#f59e0b]'
                        : 'border-[#2a473a] bg-[#0f1f18] text-[#9cb3a5]'
                    }`}
                  >
                    <Bookmark className="h-3.5 w-3.5" fill={card.pinned ? 'currentColor' : 'none'} />
                  </button>
                  <button
                    type="button"
                    onClick={() => handleCopyPolicyCard(card)}
                    className="inline-flex items-center gap-1 rounded-lg border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1 text-[11px] font-bold text-[#dce6df] hover:border-[#84a98c]"
                  >
                    <ClipboardCopy className="h-3 w-3 text-[#f59e0b]" />
                    Cite
                  </button>
                </div>
              </div>

              <h3 className="mt-2 text-base font-extrabold text-[#f3f6f1]">{card.title}</h3>
              <p className="mt-1 text-xs font-semibold leading-relaxed text-[#dce6df]">
                {card.summary}
              </p>

              <ul className="mt-2.5 space-y-1.5 rounded-xl border border-[#2a473a]/80 bg-[#0f1f18]/80 p-3 text-xs text-[#b7c7bd]">
                {card.bullets.map((bullet, idx) => (
                  <li key={idx} className="flex items-start gap-2 leading-relaxed">
                    <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-[#d97706]" />
                    <span>{bullet}</span>
                  </li>
                ))}
              </ul>

              <p className="mt-2 font-mono text-[10px] text-[#84a98c]">{card.citation}</p>
            </article>
          ))
        )}
      </section>
    </div>
  );
};
