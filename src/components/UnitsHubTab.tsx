import React, { useMemo, useState } from 'react';
import {
  Award,
  BookOpen,
  CalendarPlus,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ClipboardCopy,
  Compass,
  Edit3,
  FileText,
  HeartPulse,
  Layers,
  MapPin,
  Minus,
  Navigation,
  Plus,
  Share2,
  ShieldAlert,
  Sparkles,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import {
  ChecklistItem,
  CommissionerRecognitionState,
  DroppedYouthOutreachState,
  FrontierUnit,
  HealthPulse,
  ScouterProfileOverride,
  UnitContactEntry,
  UnitLeader,
} from '../types';
import {
  ContactLoggerPrefill,
  formatContactForCommissionerTools,
} from './ContactLoggerModal';
import { buildIcsAndDownload, getDaysUntil, triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import {
  buildGoogleMapsSearchUrl,
  COLLABORATIVE_COACHING_PLAYBOOKS,
  computeUnitScheduleInsights,
  DEFAULT_COMMISSIONER_RECOGNITION,
} from '../utils/coachingAndSchedule';
import { buildDetailedUnitAssessmentText } from '../utils/v220DefaultsAndHelpers';
import { USER_PROFILE } from '../seedData';

interface UnitsHubTabProps {
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  recognition?: CommissionerRecognitionState;
  profileOverride?: ScouterProfileOverride;
  outreach: DroppedYouthOutreachState;
  renewalChecklist: ChecklistItem[];
  onOpenContactLogger: (unitTarget: string, prefill?: ContactLoggerPrefill) => void;
  onUpdateUnit: (updated: FrontierUnit) => void;
  onUpdateRecognition: (updated: CommissionerRecognitionState) => void;
  onToggleContactSynced: (contactId: string) => void;
  onMarkAllContactsSynced: () => void;
  onUpdateOutreach: (updated: DroppedYouthOutreachState) => void;
  onToggleRenewalItem: (itemId: string) => void;
  onAddRenewalItem: (label: string, dueDate: string) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenMonthlyReport: () => void;
  onToast: (msg: string) => void;
}

type PortfolioFilter = 'all' | 'packs' | 'troops' | 'needs-visit';

export function computeDaysSince(dateStr: string | null): number | null {
  if (!dateStr) return null;
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const contactUtc = Date.UTC(y, (m || 1) - 1, d || 1);
  return Math.max(0, Math.round((todayUtc - contactUtc) / 86400000));
}

const HEALTH_KEYS: { key: keyof HealthPulse; label: string }[] = [
  { key: 'membership', label: 'Membership' },
  { key: 'leadership', label: 'Leadership' },
  { key: 'program', label: 'Program' },
  { key: 'advancement', label: 'Advancement' },
  { key: 'renewalReadiness', label: 'Renewal' },
];

export const UnitsHubTab: React.FC<UnitsHubTabProps> = ({
  units,
  contacts,
  recognition,
  profileOverride,
  outreach,
  renewalChecklist,
  onOpenContactLogger,
  onUpdateUnit,
  onUpdateRecognition,
  onToggleContactSynced,
  onMarkAllContactsSynced,
  onUpdateOutreach,
  onToggleRenewalItem,
  onAddRenewalItem,
  onOpenQrSheet,
  onOpenMonthlyReport,
  onToast,
}) => {
  const [filter, setFilter] = useState<PortfolioFilter>('all');
  const [editingUnitId, setEditingUnitId] = useState<string | null>(null);
  const [expandedHistoryUnitId, setExpandedHistoryUnitId] = useState<string | null>(null);
  const [expandedPlaybookUnitId, setExpandedPlaybookUnitId] = useState<string | null>(null);
  const [recognitionExpanded, setRecognitionExpanded] = useState<boolean>(false);
  const [newRenewalText, setNewRenewalText] = useState('');
  const [newRenewalDate, setNewRenewalDate] = useState('');

  const recState = recognition || DEFAULT_COMMISSIONER_RECOGNITION;
  const scheduleInsights = useMemo(
    () => computeUnitScheduleInsights(units, contacts),
    [units, contacts]
  );
  const recommendedNextVisit = useMemo(
    () => [...scheduleInsights].sort((a, b) => b.priorityScore - a.priorityScore)[0] ?? null,
    [scheduleInsights]
  );
  const soonUnits = useMemo(
    () =>
      scheduleInsights
        .filter((i) => i.daysUntilMeeting !== null && i.daysUntilMeeting <= 2)
        .sort((a, b) => (a.daysUntilMeeting ?? 9) - (b.daysUntilMeeting ?? 9)),
    [scheduleInsights]
  );

  const currentYearPrefix = String(new Date().getFullYear());

  const enrichedUnits = useMemo(() => {
    return units.map((unit) => {
      const unitContacts = contacts
        .filter((c) => c.unitId === unit.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
      const latestDate = unitContacts[0]?.contactDate ?? null;
      const daysSince = computeDaysSince(latestDate);
      const annualContacts = unitContacts.filter((c) =>
        c.contactDate.startsWith(currentYearPrefix)
      ).length;
      const totalLoggedContacts = Math.max(annualContacts, unitContacts.length);
      const unsyncedCount = unitContacts.filter((c) => !c.syncedToMyScouting).length;
      return {
        unit,
        unitContacts,
        latestDate,
        daysSince,
        annualCount: totalLoggedContacts,
        unsyncedCount,
      };
    });
  }, [units, contacts, currentYearPrefix]);

  const currentUnder25Count = useMemo(
    () => enrichedUnits.filter((i) => i.daysSince !== null && i.daysSince < 25).length,
    [enrichedUnits]
  );

  const needsVisitCount = useMemo(
    () => enrichedUnits.filter((item) => item.daysSince === null || item.daysSince >= 25).length,
    [enrichedUnits]
  );

  const unitsAtFivePlus = useMemo(
    () => enrichedUnits.filter((i) => i.annualCount >= i.unit.annualTargetContacts).length,
    [enrichedUnits]
  );

  const portfolioAvgPulse = useMemo(() => {
    if (units.length === 0) return '0.0';
    const total = units.reduce(
      (acc, u) =>
        acc +
        (u.health.membership +
          u.health.leadership +
          u.health.program +
          u.health.advancement +
          u.health.renewalReadiness) /
          5,
      0
    );
    return (total / units.length).toFixed(1);
  }, [units]);

  const unsyncedContacts = useMemo(
    () =>
      contacts
        .filter((c) => !c.syncedToMyScouting)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate)),
    [contacts]
  );

  const filteredUnits = useMemo(() => {
    return enrichedUnits.filter((item) => {
      if (filter === 'packs') return item.unit.unitType === 'Pack';
      if (filter === 'troops') return item.unit.unitType === 'Troop';
      if (filter === 'needs-visit') return item.daysSince === null || item.daysSince >= 25;
      return true;
    });
  }, [enrichedUnits, filter]);

  const totalOutreachFamilies =
    outreach.activePaidRenewalNeedsSync +
    outreach.confirmedSteppingBackOrMoved +
    outreach.bouncedEmailsForPhoneText +
    outreach.awaitingReply;

  const adjustOutreachBucket = (
    field: keyof Pick<
      DroppedYouthOutreachState,
      | 'activePaidRenewalNeedsSync'
      | 'confirmedSteppingBackOrMoved'
      | 'bouncedEmailsForPhoneText'
      | 'awaitingReply'
    >,
    delta: number
  ) => {
    triggerHaptic(6);
    const nextVal = Math.max(0, outreach[field] + delta);
    onUpdateOutreach({
      ...outreach,
      [field]: nextVal,
      lastUpdated: new Date().toISOString().slice(0, 10),
    });
  };

  const buildOutreachSummaryText = () =>
    [
      `FRONTIER DROPPED-YOUTH OUTREACH SUMMARY (${outreach.lastUpdated})`,
      `From: Chad D. Geist, Unit Commissioner (Packs 307, 333, 358, 585)`,
      `To: Andy Rimby (Frontier DC/RTC) & Abby Wertman (Frontier DE)`,
      `--------------------------------------------------`,
      `Total Families Contacted Across 4 Packs: ${totalOutreachFamilies}`,
      `• Active Paid Renewal Needing Council Roster Sync: ${outreach.activePaidRenewalNeedsSync}`,
      `• Confirmed Stepping Back or Moved Out of State: ${outreach.confirmedSteppingBackOrMoved}`,
      `• Bounced Emails Queued for Phone/Text Follow-Up: ${outreach.bouncedEmailsForPhoneText}`,
      `• Awaiting Family Reply: ${outreach.awaitingReply}`,
      ``,
      `Field Notes (Aggregate Only — No Youth PII):`,
      outreach.initialsAndUnitNotes,
    ].join('\n');

  const handleCopyOutreachForAndyAndAbby = async () => {
    triggerHaptic(8);
    try {
      await navigator.clipboard.writeText(buildOutreachSummaryText());
      onToast('Copied outreach summary for Andy Rimby & Abby Wertman');
    } catch {
      onToast('Unable to access clipboard directly.');
    }
  };

  const handleShareOutreach = async () => {
    triggerHaptic(8);
    const text = buildOutreachSummaryText();
    if (navigator.share) {
      try {
        await navigator.share({
          title: 'Frontier Dropped-Youth Outreach Summary',
          text,
        });
        return;
      } catch {
        // user cancelled
      }
    }
    await handleCopyOutreachForAndyAndAbby();
  };

  const handleBatchCopyUnsynced = async () => {
    triggerHaptic(10);
    const batch = unsyncedContacts
      .map((c) => formatContactForCommissionerTools(c))
      .join('\n\n========================================\n\n');
    try {
      await navigator.clipboard.writeText(batch);
      onToast(`Copied ${unsyncedContacts.length} unsynced contact log(s) for my.scouting!`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const handlePulseChange = (unit: FrontierUnit, key: keyof HealthPulse, score: number) => {
    triggerHaptic(6);
    onUpdateUnit({
      ...unit,
      health: {
        ...unit.health,
        [key]: score,
      },
    });
  };

  const handleLeaderFieldChange = (
    unit: FrontierUnit,
    leaderId: string,
    field: keyof UnitLeader,
    val: string
  ) => {
    onUpdateUnit({
      ...unit,
      leaders: unit.leaders.map((l) => (l.id === leaderId ? { ...l, [field]: val } : l)),
    });
  };

  const handleAddLeaderSlot = (unit: FrontierUnit) => {
    onUpdateUnit({
      ...unit,
      leaders: [
        ...unit.leaders,
        { id: `ldr-${Date.now()}`, role: 'Unit Leader', name: '', contactNote: '' },
      ],
    });
  };

  const handleDeleteLeaderSlot = (unit: FrontierUnit, leaderId: string) => {
    onUpdateUnit({
      ...unit,
      leaders: unit.leaders.filter((l) => l.id !== leaderId),
    });
  };

  const handleCopyHistoricalContact = async (c: UnitContactEntry) => {
    triggerHaptic(8);
    try {
      await navigator.clipboard.writeText(formatContactForCommissionerTools(c));
      onToast(`Copied ${c.unitName} (${c.contactDate}) entry for my.scouting`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  return (
    <div className="space-y-6">
      {/* Android 18 Expressive Hero Card — Portfolio Pulse & Commissioner Excellence Scorecard */}
      <section aria-label="Unit Commissioner Portfolio Hero" className="fieldhouse-hero p-5 sm:p-7">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="space-y-1.5">
            <span className="inline-block rounded-full bg-white/12 px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider text-emerald-200">
              Unit Commissioner · Frontier District
            </span>
            <h2 className="text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
              My 6 Frontier Units
            </h2>
            <p className="text-xs sm:text-sm text-emerald-100/80 max-w-xl">
              Collaborative coaching across Packs 307, 333, 358, 585 &amp; Troops 358, 585.
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              id="quick-paired-358-btn"
              type="button"
              onClick={() => onOpenContactLogger('paired-358')}
              className="rounded-full bg-white/14 px-4 py-2 text-xs font-bold text-white backdrop-blur-xs transition hover:bg-white/22 active:scale-97"
            >
              + Paired 358 Visit
            </button>
            <button
              id="quick-paired-585-btn"
              type="button"
              onClick={() => onOpenContactLogger('paired-585')}
              className="rounded-full bg-white/14 px-4 py-2 text-xs font-bold text-white backdrop-blur-xs transition hover:bg-white/22 active:scale-97"
            >
              + Paired 585 Visit
            </button>
          </div>
        </div>

        {/* Spacious 3-Column Scorecard Metrics */}
        <div className="mt-5 grid grid-cols-3 gap-3">
          <div className="rounded-[22px] bg-black/22 px-3.5 py-3 backdrop-blur-xs">
            <p className="text-[11px] font-semibold text-emerald-100/75">Current (&lt;25d)</p>
            <p className="mt-1 font-mono text-xl font-extrabold text-[#f3be58] sm:text-2xl">
              {currentUnder25Count}/6
            </p>
          </div>
          <div className="rounded-[22px] bg-black/22 px-3.5 py-3 backdrop-blur-xs">
            <p className="text-[11px] font-semibold text-emerald-100/75">Avg Health</p>
            <p className="mt-1 font-mono text-xl font-extrabold text-emerald-300 sm:text-2xl">
              {portfolioAvgPulse}
              <span className="text-xs font-normal text-emerald-100/65">/5</span>
            </p>
          </div>
          <div className="rounded-[22px] bg-black/22 px-3.5 py-3 backdrop-blur-xs">
            <p className="text-[11px] font-semibold text-emerald-100/75">5+ Goal Met</p>
            <p className="mt-1 font-mono text-xl font-extrabold text-white sm:text-2xl">
              {unitsAtFivePlus}/6
            </p>
          </div>
        </div>

        {/* Android 18 Segmented Pill Filter Row */}
        <div className="mt-5 flex gap-2 overflow-x-auto no-scrollbar rounded-full bg-black/25 p-1.5">
          {[
            { id: 'all', label: `All (${units.length})` },
            { id: 'packs', label: `Packs (${units.filter((u) => u.unitType === 'Pack').length})` },
            { id: 'troops', label: `Troops (${units.filter((u) => u.unitType === 'Troop').length})` },
            { id: 'needs-visit', label: `Needs Visit 25+d (${needsVisitCount})` },
          ].map((pill) => {
            const active = filter === pill.id;
            return (
              <button
                key={pill.id}
                id={`unit-filter-${pill.id}`}
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  setFilter(pill.id as PortfolioFilter);
                }}
                className={`flex-1 shrink-0 rounded-full px-4 py-2 text-xs font-extrabold transition ${
                  active
                    ? 'bg-[#f3be58] text-[#0b1b14] shadow-sm'
                    : 'text-emerald-100/80 hover:text-white'
                }`}
              >
                {pill.label}
              </button>
            );
          })}
        </div>
      </section>

      {/* Unsynced my.scouting Batch Queue Tray (Power Tool) */}
      {unsyncedContacts.length > 0 && (
        <section
          aria-label="Unsynced my.scouting Commissioner Tools Queue"
          className="fieldhouse-card flex flex-wrap items-center justify-between gap-3 px-5 py-4"
        >
          <div className="flex items-center gap-3">
            <span
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              <Layers className="h-5 w-5" />
            </span>
            <div>
              <h3 className="text-sm font-extrabold">
                {unsyncedContacts.length} Contact Log{unsyncedContacts.length > 1 ? 's' : ''} Ready
                for my.scouting
              </h3>
              <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                Batch-copy formatted notes to paste at your computer in one pass.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={handleBatchCopyUnsynced}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-2 text-xs"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy All ({unsyncedContacts.length})
            </button>
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                onMarkAllContactsSynced();
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-2 text-xs"
            >
              <Check className="h-3.5 w-3.5" />
              Mark All Synced
            </button>
          </div>
        </section>
      )}

      {/* Meeting Night Radar & Smart Visit Recommender */}
      <section
        aria-label="Meeting Night Radar and Smart Visit Recommender"
        className="fieldhouse-card p-5 sm:p-6 space-y-4"
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2.5">
            <span
              className="flex h-10 w-10 items-center justify-center rounded-full"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              <Compass className="h-5 w-5" />
            </span>
            <div>
              <h3 className="text-sm sm:text-base font-extrabold">
                Meeting Night Radar &amp; Smart Visit Recommender
              </h3>
              <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                Auto-prioritized by days since last touchpoint &amp; upcoming meeting nights
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              triggerHaptic(8);
              onOpenMonthlyReport();
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-2 text-xs"
          >
            <FileText className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
            Monthly Report
          </button>
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          {/* Smart Next Visit Recommendation */}
          {recommendedNextVisit && (
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <span className="rounded-full bg-amber-500/20 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
                  Recommended Next Visit
                </span>
                <span className="font-mono text-xs font-bold" style={{ color: 'var(--fh-primary)' }}>
                  {recommendedNextVisit.daysSinceContact !== null
                    ? `${recommendedNextVisit.daysSinceContact}d ago`
                    : 'No log'}
                </span>
              </div>
              <p className="text-sm font-extrabold">
                {recommendedNextVisit.unit.name}{' '}
                <span className="text-xs font-medium" style={{ color: 'var(--fh-ink-muted)' }}>
                  · {recommendedNextVisit.unit.meetingNight}
                </span>
              </p>
              <div className="flex flex-wrap gap-2 pt-1">
                <a
                  href={buildGoogleMapsSearchUrl(
                    recommendedNextVisit.unit.meetingAddress ||
                      recommendedNextVisit.unit.meetingLocation
                  )}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                >
                  <Navigation className="h-3.5 w-3.5" style={{ color: 'var(--fh-secondary)' }} />
                  Navigate
                </a>
                <button
                  type="button"
                  onClick={() => onOpenContactLogger(recommendedNextVisit.unit.id)}
                  className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Log Visit
                </button>
              </div>
            </div>
          )}

          {/* Tonight / Next 48h Meeting Radar */}
          <div className="fieldhouse-subcard p-4 space-y-2">
            <span
              className="inline-block rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wider"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              48-Hour Meeting Window
            </span>
            {soonUnits.length === 0 ? (
              <p className="text-xs leading-relaxed pt-1" style={{ color: 'var(--fh-ink-muted)' }}>
                No Frontier units scheduled tonight or tomorrow — great window for a quick Key 3
                check-in text or `my.scouting` paste.
              </p>
            ) : (
              <div className="space-y-2 pt-0.5">
                {soonUnits.slice(0, 3).map((ins) => (
                  <div
                    key={ins.unit.id}
                    className="flex items-center justify-between gap-2 text-xs"
                  >
                    <div className="min-w-0">
                      <span className="font-extrabold">{ins.unit.name}</span>{' '}
                      <span
                        className="rounded-full bg-emerald-500/20 px-2 py-0.5 text-[10px] font-bold text-emerald-300"
                      >
                        {ins.daysUntilMeeting === 0
                          ? 'Tonight'
                          : ins.daysUntilMeeting === 1
                            ? 'Tomorrow'
                            : `In 2d`}
                      </span>
                    </div>
                    <a
                      href={buildGoogleMapsSearchUrl(
                        ins.unit.meetingAddress || ins.unit.meetingLocation
                      )}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex shrink-0 items-center gap-1 font-bold hover:underline"
                      style={{ color: 'var(--fh-primary)' }}
                    >
                      <Navigation className="h-3 w-3" />
                      Maps
                    </a>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </section>

      {/* Collapsible Commissioner Award of Excellence & Arrowhead Honor Tracker */}
      {(() => {
        const yptDaysLeft = getDaysUntil(recState.yptExpirationDate);
        const yptCurrent = yptDaysLeft > 0;
        const uspTotalCompleted = units.reduce(
          (sum, u) => sum + Math.min(2, Math.max(0, recState.unitServicePlanCheckins?.[u.id] ?? 0)),
          0
        );
        const uspTargetTotal = units.length * 2;
        const pillarsMet =
          (yptCurrent ? 1 : 0) +
          (Boolean(recState.basicTrainingCompletedDate) ? 1 : 0) +
          (Boolean(recState.continuingEdDate) ? 1 : 0) +
          (recState.roundtablesAttendedThisYear >= 9 ? 1 : 0) +
          (unitsAtFivePlus === units.length && uspTotalCompleted >= units.length ? 1 : 0);

        const handleCopyRecognitionSummary = async () => {
          triggerHaptic(8);
          const summary = [
            `COMMISSIONER EXCELLENCE & ARROWHEAD PROGRESS — CHAD D. GEIST (#14690091)`,
            `Frontier District • Hawk Mountain Council`,
            `• SAFEguarding / YPT Valid Through: ${recState.yptExpirationDate} (${yptDaysLeft}d remaining)`,
            `• Commissioner Basic Training: ${recState.basicTrainingCompletedDate} | Latest Annual CED: ${recState.continuingEdDate}`,
            `• Roundtables Attended / Contributed: ${recState.roundtablesAttendedThisYear} / 9+ target`,
            `• Units at 5+ Annual Logged Contacts: ${unitsAtFivePlus} / ${units.length}`,
            `• Collaborative Unit Service Plan (USP) Goal Check-ins: ${uspTotalCompleted} / ${uspTargetTotal} semi-annual reviews`,
          ].join('\n');
          try {
            await navigator.clipboard.writeText(summary);
            onToast('Copied Commissioner Award of Excellence progress for Andy Rimby!');
          } catch {
            onToast('Clipboard unavailable.');
          }
        };

        return (
          <section
            aria-label="Commissioner Award of Excellence and Arrowhead Honor Tracker"
            className="fieldhouse-card p-5 sm:p-6 space-y-4"
          >
            <div className="flex flex-wrap items-center justify-between gap-3">
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  setRecognitionExpanded((prev) => !prev);
                }}
                className="flex flex-1 items-center justify-between gap-3 text-left"
              >
                <div className="flex items-center gap-2.5">
                  <span
                    className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full"
                    style={{
                      backgroundColor: 'var(--fh-secondary-container)',
                      color: 'var(--fh-primary)',
                    }}
                  >
                    <Award className="h-5 w-5" />
                  </span>
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-sm sm:text-base font-extrabold">
                        Award of Excellence &amp; Arrowhead Honor
                      </h3>
                      <span className="rounded-full bg-emerald-500/20 px-2.5 py-0.5 font-mono text-[11px] font-bold text-emerald-300">
                        {pillarsMet}/5 Pillars · USP {uspTotalCompleted}/{uspTargetTotal}
                      </span>
                    </div>
                    <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                      RT {recState.roundtablesAttendedThisYear}/9+ · YPT{' '}
                      {yptCurrent ? `${yptDaysLeft}d valid` : 'Check date'} · Tap to update USP &amp;
                      CED
                    </p>
                  </div>
                </div>
                {recognitionExpanded ? (
                  <ChevronUp className="h-5 w-5 shrink-0 opacity-75" />
                ) : (
                  <ChevronDown className="h-5 w-5 shrink-0 opacity-75" />
                )}
              </button>
            </div>

            {recognitionExpanded && (
              <div className="space-y-4 pt-2" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <div className="fieldhouse-subcard p-3.5 space-y-1.5">
                    <label
                      className="block text-[11px] font-bold"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      SAFEguarding / YPT Expires
                    </label>
                    <input
                      type="date"
                      value={recState.yptExpirationDate}
                      onChange={(e) =>
                        onUpdateRecognition({ ...recState, yptExpirationDate: e.target.value })
                      }
                      className="fh-input w-full font-mono text-xs"
                    />
                  </div>
                  <div className="fieldhouse-subcard p-3.5 space-y-1.5">
                    <label
                      className="block text-[11px] font-bold"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      Annual Continuing Ed (CED/CCS)
                    </label>
                    <input
                      type="date"
                      value={recState.continuingEdDate}
                      onChange={(e) =>
                        onUpdateRecognition({ ...recState, continuingEdDate: e.target.value })
                      }
                      className="fh-input w-full font-mono text-xs"
                    />
                  </div>
                  <div className="fieldhouse-subcard p-3.5 flex flex-col justify-between">
                    <span
                      className="text-[11px] font-bold"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      Roundtables Attended (9+ Goal)
                    </span>
                    <div className="mt-1.5 flex items-center justify-between">
                      <button
                        type="button"
                        onClick={() => {
                          triggerHaptic(6);
                          onUpdateRecognition({
                            ...recState,
                            roundtablesAttendedThisYear: Math.max(
                              0,
                              recState.roundtablesAttendedThisYear - 1
                            ),
                          });
                        }}
                        className="fh-btn-tonal h-8 w-8 flex items-center justify-center"
                      >
                        <Minus className="h-3.5 w-3.5" />
                      </button>
                      <span className="font-mono text-base font-extrabold">
                        {recState.roundtablesAttendedThisYear} / 9+
                      </span>
                      <button
                        type="button"
                        onClick={() => {
                          triggerHaptic(6);
                          onUpdateRecognition({
                            ...recState,
                            roundtablesAttendedThisYear: Math.min(
                              12,
                              recState.roundtablesAttendedThisYear + 1
                            ),
                          });
                        }}
                        className="fh-btn-tonal h-8 w-8 flex items-center justify-center"
                      >
                        <Plus className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                </div>

                {/* Semi-Annual Unit Service Plan (USP) Goal Check-ins */}
                <div className="fieldhouse-subcard p-4 space-y-2.5">
                  <span className="text-xs font-extrabold">
                    Bi-Annual Unit Service Plan (USP) Collaborative Reviews (2x/yr per unit)
                  </span>
                  <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                    {units.map((u) => {
                      const count = recState.unitServicePlanCheckins?.[u.id] ?? 0;
                      return (
                        <button
                          key={u.id}
                          type="button"
                          onClick={() => {
                            triggerHaptic(6);
                            const nextVal = (count + 1) % 3;
                            onUpdateRecognition({
                              ...recState,
                              unitServicePlanCheckins: {
                                ...(recState.unitServicePlanCheckins || {}),
                                [u.id]: nextVal,
                              },
                            });
                          }}
                          className="fieldhouse-tile-high flex items-center justify-between rounded-2xl px-3 py-2 text-xs font-bold"
                        >
                          <span>{u.name}</span>
                          <span
                            className={`rounded-full px-2 py-0.5 font-mono text-[11px] ${
                              count >= 2
                                ? 'bg-emerald-500/25 text-emerald-300'
                                : count === 1
                                  ? 'bg-amber-500/25 text-amber-300'
                                  : 'bg-white/10 opacity-75'
                            }`}
                          >
                            {count}/2
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="flex flex-wrap justify-end gap-2">
                  <button
                    type="button"
                    onClick={handleCopyRecognitionSummary}
                    className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-2 text-xs"
                  >
                    <ClipboardCopy className="h-3.5 w-3.5" />
                    Copy Progress for Andy Rimby
                  </button>
                </div>
              </div>
            )}
          </section>
        );
      })()}

      {/* 6 Spacious Android 18 Unit Health Cards */}
      <section aria-label="Unit Health Cards" className="space-y-5">
        {filteredUnits.map(({ unit, unitContacts, latestDate, daysSince, annualCount, unsyncedCount }) => {
          const isEditing = editingUnitId === unit.id;
          const isHistoryOpen = expandedHistoryUnitId === unit.id;

          let statusPillStyle = 'bg-emerald-500/18 text-emerald-400';
          let statusLabel = daysSince !== null ? `${daysSince}d · Current` : 'No logs yet';
          if (daysSince === null || daysSince >= 35) {
            statusPillStyle = 'bg-rose-500/20 text-rose-400';
            statusLabel = daysSince !== null ? `${daysSince}d · Overdue (35+d)` : 'Needs Initial Log';
          } else if (daysSince >= 25) {
            statusPillStyle = 'bg-amber-500/20 text-amber-400';
            statusLabel = `${daysSince}d · Due Soon (25–34d)`;
          }

          const progressPct = Math.min(100, Math.round((annualCount / unit.annualTargetContacts) * 100));
          const avgPulse = (
            (unit.health.membership +
              unit.health.leadership +
              unit.health.program +
              unit.health.advancement +
              unit.health.renewalReadiness) /
            5
          ).toFixed(1);

          return (
            <article key={unit.id} className="fieldhouse-card p-5 sm:p-6 space-y-5">
              {/* Header Row */}
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className="rounded-full px-3 py-1 text-[10px] font-extrabold uppercase tracking-wider"
                      style={{
                        backgroundColor: 'var(--fh-secondary-container)',
                        color: 'var(--fh-on-secondary-container)',
                      }}
                    >
                      {unit.unitType}
                    </span>
                    <h3 className="text-xl font-extrabold tracking-tight">{unit.name}</h3>
                    <span className={`rounded-full px-3 py-1 font-mono text-[11px] font-bold ${statusPillStyle}`}>
                      {statusLabel}
                    </span>
                  </div>
                  <p
                    className="flex flex-wrap items-center gap-1.5 text-xs font-medium"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    <MapPin className="h-3.5 w-3.5 shrink-0" style={{ color: 'var(--fh-secondary)' }} />
                    <span>
                      {unit.meetingNight} · {unit.meetingLocation}
                    </span>
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <a
                    href={buildGoogleMapsSearchUrl(unit.meetingAddress || unit.meetingLocation)}
                    target="_blank"
                    rel="noopener noreferrer"
                    title="Navigate to Unit Meeting Location in Google Maps"
                    className="fh-btn-tonal inline-flex h-10 items-center gap-1.5 px-3.5 text-xs"
                  >
                    <Navigation className="h-3.5 w-3.5" style={{ color: 'var(--fh-secondary)' }} />
                    Maps
                  </a>
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      setEditingUnitId(isEditing ? null : unit.id);
                    }}
                    className="fh-btn-tonal inline-flex h-10 items-center gap-1.5 px-4 text-xs"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    {isEditing ? 'Done' : 'Roster'}
                  </button>
                  <button
                    type="button"
                    onClick={() => onOpenContactLogger(unit.id)}
                    className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs shadow-sm"
                  >
                    <Plus className="h-4 w-4 stroke-[2.5]" />
                    Log Visit
                  </button>
                </div>
              </div>

              {/* Annual Contact Progress Tile */}
              <div className="fieldhouse-subcard p-4 space-y-2.5">
                <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                  <span className="inline-flex items-center gap-2 font-bold">
                    <Award className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
                    Annual Contacts (5+ Excellence / Arrowhead Target)
                  </span>
                  <span className="font-mono font-extrabold" style={{ color: 'var(--fh-primary)' }}>
                    {annualCount} / {unit.annualTargetContacts}+
                    {unsyncedCount > 0 ? (
                      <span className="ml-2 rounded-full bg-amber-500/20 px-2.5 py-0.5 text-[10px] text-amber-400">
                        {unsyncedCount} unsynced
                      </span>
                    ) : null}
                  </span>
                </div>
                <div
                  className="h-2.5 w-full overflow-hidden rounded-full"
                  style={{ backgroundColor: 'var(--fh-canvas)' }}
                >
                  <div
                    className="h-full rounded-full transition-all duration-300"
                    style={{
                      width: `${progressPct}%`,
                      backgroundColor:
                        annualCount >= unit.annualTargetContacts
                          ? '#22c55e'
                          : 'var(--fh-primary)',
                    }}
                  />
                </div>
                <div
                  className="flex flex-wrap items-center justify-between gap-2 text-[11px]"
                  style={{ color: 'var(--fh-ink-muted)' }}
                >
                  <span>
                    Last logged:{' '}
                    <strong className="font-mono" style={{ color: 'var(--fh-ink)' }}>
                      {latestDate || 'None'}
                    </strong>
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      const nextWeek = new Date(Date.now() + 7 * 86400000)
                        .toISOString()
                        .slice(0, 10);
                      buildIcsAndDownload(
                        `Unit Commissioner Visit — ${unit.name}`,
                        nextWeek,
                        `Meeting: ${unit.meetingNight}\nCoaching Focus: ${unit.confidentialCoachingNote}`,
                        unit.meetingLocation
                      );
                      onToast(`Downloaded ${unit.name} visit calendar invite (.ics)`);
                    }}
                    className="inline-flex items-center gap-1 font-bold hover:underline"
                    style={{ color: 'var(--fh-primary)' }}
                  >
                    <CalendarPlus className="h-3.5 w-3.5" />
                    Schedule Visit (.ics)
                  </button>
                </div>
              </div>

              {/* Spacious 1-5 Unit Health Pulse */}
              <div className="space-y-2.5">
                <div className="flex items-center justify-between">
                  <span
                    className="inline-flex items-center gap-1.5 text-xs font-bold"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    <HeartPulse className="h-4 w-4" style={{ color: 'var(--fh-secondary)' }} />
                    Unit Health Pulse (Tap 1–5)
                  </span>
                  <span
                    className="rounded-full px-3 py-0.5 font-mono text-xs font-extrabold"
                    style={{
                      backgroundColor: 'var(--fh-secondary-container)',
                      color: 'var(--fh-on-secondary-container)',
                    }}
                  >
                    Avg {avgPulse} / 5.0
                  </span>
                </div>
                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-5">
                  {HEALTH_KEYS.map(({ key, label }) => {
                    const val = unit.health[key];
                    return (
                      <div key={key} className="fieldhouse-subcard px-3.5 py-2.5">
                        <div className="flex items-center justify-between">
                          <span
                            className="text-[11px] font-bold"
                            style={{ color: 'var(--fh-ink-muted)' }}
                          >
                            {label}
                          </span>
                          <span className="font-mono text-xs font-extrabold">{val}/5</span>
                        </div>
                        <div className="mt-2 flex gap-1">
                          {[1, 2, 3, 4, 5].map((n) => {
                            const active = n <= val;
                            return (
                              <button
                                key={n}
                                type="button"
                                aria-label={`${unit.name} ${label} score ${n}`}
                                onClick={() => handlePulseChange(unit, key, n)}
                                className="h-6 flex-1 rounded-full text-[10px] font-extrabold transition"
                                style={{
                                  backgroundColor: active
                                    ? val >= 4
                                      ? '#22c55e'
                                      : val === 3
                                        ? 'var(--fh-primary)'
                                        : '#ef4444'
                                    : 'var(--fh-surface-high)',
                                  color: active
                                    ? val >= 3
                                      ? '#0b1b14'
                                      : '#ffffff'
                                    : 'var(--fh-ink-muted)',
                                }}
                              >
                                {n}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* Key Leaders Capsules or Inline Editor */}
              {!isEditing ? (
                <div className="space-y-3">
                  <div className="flex flex-wrap gap-2">
                    {unit.leaders.map((ldr) => (
                      <span
                        key={ldr.id}
                        className="fieldhouse-subcard inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs"
                      >
                        <Users className="h-3.5 w-3.5" style={{ color: 'var(--fh-secondary)' }} />
                        <strong style={{ color: 'var(--fh-primary)' }}>{ldr.role}:</strong>{' '}
                        <span className="font-medium">{ldr.name}</span>
                      </span>
                    ))}
                  </div>
                  {unit.confidentialCoachingNote && (
                    <div className="fieldhouse-subcard px-4 py-3 text-xs leading-relaxed">
                      <span className="font-extrabold" style={{ color: 'var(--fh-secondary)' }}>
                        Coaching Focus:{' '}
                      </span>
                      <span style={{ color: 'var(--fh-ink-muted)' }}>
                        {unit.confidentialCoachingNote}
                      </span>
                    </div>
                  )}
                </div>
              ) : (
                <div className="fieldhouse-subcard space-y-4 p-4 sm:p-5">
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <label
                        className="block text-[11px] font-bold mb-1"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        Meeting Night &amp; Time
                      </label>
                      <input
                        type="text"
                        value={unit.meetingNight}
                        onChange={(e) => onUpdateUnit({ ...unit, meetingNight: e.target.value })}
                        className="fh-input w-full"
                      />
                    </div>
                    <div>
                      <label
                        className="block text-[11px] font-bold mb-1"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        Meeting Location / Charter Hall
                      </label>
                      <input
                        type="text"
                        value={unit.meetingLocation}
                        onChange={(e) => onUpdateUnit({ ...unit, meetingLocation: e.target.value })}
                        className="fh-input w-full"
                      />
                    </div>
                  </div>

                  <div>
                    <label
                      className="block text-[11px] font-bold mb-1"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      Street Address / Google Maps Search Query (for 1-Tap Navigation)
                    </label>
                    <input
                      type="text"
                      placeholder="e.g. 123 Main St, Birdsboro, PA"
                      value={unit.meetingAddress || ''}
                      onChange={(e) => onUpdateUnit({ ...unit, meetingAddress: e.target.value })}
                      className="fh-input w-full"
                    />
                  </div>

                  {/* Charter Partner (COR) Relationship Fields */}
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <label
                        className="block text-[11px] font-bold mb-1"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        Chartered Org Rep (COR) / Partner Contact
                      </label>
                      <input
                        type="text"
                        placeholder="COR Name"
                        value={unit.corName || ''}
                        onChange={(e) => onUpdateUnit({ ...unit, corName: e.target.value })}
                        className="fh-input w-full"
                      />
                    </div>
                    <div>
                      <label
                        className="block text-[11px] font-bold mb-1"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        Last Charter Partner Check-In Date
                      </label>
                      <input
                        type="date"
                        value={unit.lastCorCheckIn || ''}
                        onChange={(e) => onUpdateUnit({ ...unit, lastCorCheckIn: e.target.value })}
                        className="fh-input w-full font-mono text-xs"
                      />
                    </div>
                  </div>

                  <div>
                    <label
                      className="block text-[11px] font-bold mb-1"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      Confidential Collaborative Coaching Note (Private)
                    </label>
                    <textarea
                      rows={2}
                      value={unit.confidentialCoachingNote}
                      onChange={(e) =>
                        onUpdateUnit({ ...unit, confidentialCoachingNote: e.target.value })
                      }
                      className="fh-input w-full"
                    />
                  </div>

                  <div className="space-y-2.5">
                    <div className="flex items-center justify-between">
                      <span
                        className="text-xs font-extrabold uppercase tracking-wider"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        Editable Key Leader Roster
                      </span>
                      <button
                        type="button"
                        onClick={() => handleAddLeaderSlot(unit)}
                        className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                      >
                        <UserPlus className="h-3.5 w-3.5" />
                        Add Leader
                      </button>
                    </div>
                    {unit.leaders.map((ldr) => (
                      <div key={ldr.id} className="grid grid-cols-1 gap-2 sm:grid-cols-12 items-center">
                        <input
                          type="text"
                          placeholder="Role (e.g. Cubmaster)"
                          value={ldr.role}
                          onChange={(e) =>
                            handleLeaderFieldChange(unit, ldr.id, 'role', e.target.value)
                          }
                          className="fh-input sm:col-span-4 font-bold"
                        />
                        <input
                          type="text"
                          placeholder="Leader Name"
                          value={ldr.name}
                          onChange={(e) =>
                            handleLeaderFieldChange(unit, ldr.id, 'name', e.target.value)
                          }
                          className="fh-input sm:col-span-4"
                        />
                        <div className="sm:col-span-4 flex items-center gap-1.5">
                          <input
                            type="text"
                            placeholder="Note / Phone"
                            value={ldr.contactNote}
                            onChange={(e) =>
                              handleLeaderFieldChange(unit, ldr.id, 'contactNote', e.target.value)
                            }
                            className="fh-input w-full"
                          />
                          <button
                            type="button"
                            onClick={() => handleDeleteLeaderSlot(unit, ldr.id)}
                            aria-label="Remove leader slot"
                            className="fh-btn-tonal p-2.5 text-rose-400"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {/* Charter Partner (COR) Readiness & 1-Tap my.scouting Detailed Unit Assessment */}
              <div className="fieldhouse-subcard p-3.5 flex flex-wrap items-center justify-between gap-2.5">
                <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                  <span className="font-extrabold" style={{ color: 'var(--fh-primary)' }}>
                    Charter Partner:
                  </span>
                  <span style={{ color: 'var(--fh-ink-muted)' }}>
                    {unit.corName?.trim() || 'COR (Edit in Roster)'}
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      onUpdateUnit({
                        ...unit,
                        calendarShared: unit.calendarShared === false,
                      });
                    }}
                    className={`rounded-full px-2.5 py-0.5 font-bold ${
                      unit.calendarShared !== false
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'bg-amber-500/20 text-amber-300'
                    }`}
                  >
                    {unit.calendarShared !== false ? 'Calendar ✓' : 'Calendar Draft'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      onUpdateUnit({
                        ...unit,
                        budgetPlanReady: unit.budgetPlanReady === false,
                      });
                    }}
                    className={`rounded-full px-2.5 py-0.5 font-bold ${
                      unit.budgetPlanReady !== false
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'bg-amber-500/20 text-amber-300'
                    }`}
                  >
                    {unit.budgetPlanReady !== false ? 'Budget ✓' : 'Budget Review'}
                  </button>
                </div>

                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(8);
                    const activeProf = profileOverride || {
                      name: USER_PROFILE.name,
                      bsaId: USER_PROFILE.bsaId,
                      district: USER_PROFILE.district,
                      council: USER_PROFILE.council,
                    };
                    const narrative = buildDetailedUnitAssessmentText(
                      unit,
                      annualCount,
                      activeProf
                    );
                    onOpenQrSheet({
                      mode: 'report',
                      title: `${unit.name} — Detailed Assessment & 30/60/90 Plan`,
                      subtitle: `Ready to paste into my.scouting Commissioner Tools or share with Key 3`,
                      qrText: `${unit.name} Collaborative 30/60/90 Plan (${new Date().toISOString().slice(0, 10)})`,
                      fullText: narrative,
                    });
                  }}
                  className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                >
                  <Sparkles className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
                  Detailed Assessment &amp; 30/60/90 Plan
                </button>
              </div>

              {/* 1-Tap Collaborative Unit Service Plan (USP) Coaching Playbooks */}
              <div className="pt-1" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(6);
                    setExpandedPlaybookUnitId(expandedPlaybookUnitId === unit.id ? null : unit.id);
                  }}
                  className="flex w-full items-center justify-between pt-2 text-xs font-bold"
                  style={{ color: 'var(--fh-secondary)' }}
                >
                  <span className="inline-flex items-center gap-1.5">
                    <BookOpen className="h-3.5 w-3.5" />
                    1-Tap Collaborative USP Coaching Playbooks (4)
                  </span>
                  {expandedPlaybookUnitId === unit.id ? (
                    <ChevronUp className="h-4 w-4" />
                  ) : (
                    <ChevronDown className="h-4 w-4" />
                  )}
                </button>

                {expandedPlaybookUnitId === unit.id && (
                  <div className="mt-3 grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    {COLLABORATIVE_COACHING_PLAYBOOKS.map((pb) => (
                      <div key={pb.id} className="fieldhouse-subcard p-3.5 space-y-2">
                        <div className="flex items-center justify-between gap-2">
                          <span className="rounded-full bg-emerald-500/18 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wider text-emerald-300">
                            {pb.badge}
                          </span>
                        </div>
                        <p className="text-xs font-extrabold">{pb.title}</p>
                        <p className="text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                          {pb.collaborativeGoalPrompt}
                        </p>
                        <div className="flex flex-wrap gap-1.5 pt-1">
                          <button
                            type="button"
                            onClick={() =>
                              onOpenContactLogger(unit.id, {
                                strengths: pb.strengthsPrompt,
                                goals: pb.collaborativeGoalPrompt,
                                followUp: pb.followUpPrompt,
                              })
                            }
                            className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-[11px]"
                          >
                            <Plus className="h-3 w-3" />
                            Log Goal
                          </button>
                          <button
                            type="button"
                            onClick={async () => {
                              triggerHaptic(8);
                              const note = pb.buildLeaderNote(unit);
                              if (navigator.share) {
                                try {
                                  await navigator.share({
                                    title: `${unit.name} — ${pb.title}`,
                                    text: note,
                                  });
                                  return;
                                } catch {
                                  // cancelled
                                }
                              }
                              try {
                                await navigator.clipboard.writeText(note);
                                onToast(`Copied supportive follow-up note for ${unit.name}!`);
                              } catch {
                                onToast('Clipboard unavailable.');
                              }
                            }}
                            className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1.5 text-[11px]"
                          >
                            <Share2 className="h-3 w-3" />
                            Send Note
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Expandable Recent Contact Logs */}
              <div className="pt-1" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                <button
                  type="button"
                  onClick={() => setExpandedHistoryUnitId(isHistoryOpen ? null : unit.id)}
                  className="flex w-full items-center justify-between pt-2 text-xs font-bold"
                  style={{ color: 'var(--fh-ink-muted)' }}
                >
                  <span>Logged Commissioner Contacts ({unitContacts.length})</span>
                  {isHistoryOpen ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
                </button>

                {isHistoryOpen && (
                  <div className="mt-3 space-y-3">
                    {unitContacts.length === 0 ? (
                      <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                        No contacts logged yet for {unit.name}.
                      </p>
                    ) : (
                      unitContacts.map((c) => (
                        <div key={c.id} className="fieldhouse-subcard p-4 text-xs space-y-1.5">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-mono font-extrabold" style={{ color: 'var(--fh-primary)' }}>
                              {c.contactDate} · {c.contactFormat}
                            </span>
                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                onClick={() => onToggleContactSynced(c.id)}
                                className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-bold ${
                                  c.syncedToMyScouting
                                    ? 'bg-emerald-500/20 text-emerald-400'
                                    : 'bg-amber-500/20 text-amber-400'
                                }`}
                              >
                                <Check className="h-3 w-3" />
                                {c.syncedToMyScouting ? 'Synced' : 'Mark Synced'}
                              </button>
                              <button
                                type="button"
                                onClick={() => handleCopyHistoricalContact(c)}
                                className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1 text-[11px]"
                              >
                                <ClipboardCopy className="h-3 w-3" />
                                Copy
                              </button>
                            </div>
                          </div>
                          <p>
                            <strong>With:</strong> {c.leadersSpokenWith}
                          </p>
                          <p style={{ color: 'var(--fh-ink-muted)' }}>
                            <strong>Strengths:</strong> {c.strengthsObserved}
                          </p>
                          <p style={{ color: 'var(--fh-ink-muted)' }}>
                            <strong>Goals:</strong> {c.collaborativeGoals}
                          </p>
                          {c.followUpAction && (
                            <p style={{ color: 'var(--fh-secondary)' }}>
                              <strong>Follow-Up:</strong> {c.followUpAction}
                              {c.followUpDueDate ? ` (Due ${c.followUpDueDate})` : ''}
                            </p>
                          )}
                        </div>
                      ))
                    )}
                  </div>
                )}
              </div>
            </article>
          );
        })}
      </section>

      {/* Renewal, Bridging & Dropped-Youth Outreach Tracker (No Youth PII) */}
      <section
        aria-label="Frontier Dropped-Youth Outreach Tracker"
        className="fieldhouse-card p-5 sm:p-6 space-y-5"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/18 px-3 py-1 text-[10px] font-extrabold uppercase tracking-wider text-emerald-400">
                <ShieldAlert className="h-3 w-3" />
                No Youth PII · Aggregate Only
              </span>
              <span className="font-mono text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                Updated {outreach.lastUpdated}
              </span>
            </div>
            <h2 className="text-lg font-extrabold tracking-tight sm:text-xl">
              Frontier Dropped-Youth Outreach (Packs 307, 333, 358 &amp; 585)
            </h2>
            <p className="text-xs sm:text-sm" style={{ color: 'var(--fh-ink-muted)' }}>
              Total Families Contacted:{' '}
              <strong className="font-mono text-base" style={{ color: 'var(--fh-primary)' }}>
                {totalOutreachFamilies}
              </strong>
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              id="copy-andy-abby-summary-btn"
              type="button"
              onClick={handleCopyOutreachForAndyAndAbby}
              className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy for Andy &amp; Abby
            </button>
            <button
              type="button"
              onClick={handleShareOutreach}
              className="fh-btn-tonal inline-flex h-10 items-center gap-1.5 px-4 text-xs"
            >
              <Share2 className="h-3.5 w-3.5" />
              Share
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
          {[
            {
              field: 'activePaidRenewalNeedsSync' as const,
              label: 'Active Paid Renewal Needing Council Roster Sync',
              value: outreach.activePaidRenewalNeedsSync,
            },
            {
              field: 'bouncedEmailsForPhoneText' as const,
              label: 'Bounced Emails Queued for Phone/Text Follow-Up',
              value: outreach.bouncedEmailsForPhoneText,
            },
            {
              field: 'confirmedSteppingBackOrMoved' as const,
              label: 'Confirmed Stepping Back or Moved Out of State',
              value: outreach.confirmedSteppingBackOrMoved,
            },
            {
              field: 'awaitingReply' as const,
              label: 'Awaiting Family Reply',
              value: outreach.awaitingReply,
            },
          ].map((bucket) => (
            <div
              key={bucket.field}
              className="fieldhouse-subcard flex items-center justify-between gap-3 p-4"
            >
              <div className="min-w-0">
                <p className="text-xs font-bold leading-snug">{bucket.label}</p>
                <p
                  className="mt-1.5 font-mono text-2xl font-extrabold"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  {bucket.value}
                </p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <button
                  type="button"
                  aria-label={`Decrease ${bucket.label}`}
                  onClick={() => adjustOutreachBucket(bucket.field, -1)}
                  className="fh-btn-tonal flex h-10 w-10 items-center justify-center"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  aria-label={`Increase ${bucket.label}`}
                  onClick={() => adjustOutreachBucket(bucket.field, 1)}
                  className="fh-btn-primary flex h-10 w-10 items-center justify-center"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        <div>
          <label
            htmlFor="outreach-aggregate-notes"
            className="block text-xs font-bold mb-1.5"
            style={{ color: 'var(--fh-ink-muted)' }}
          >
            Aggregate &amp; Unit Notes (Strictly No Youth Names or Youth PII)
          </label>
          <textarea
            id="outreach-aggregate-notes"
            rows={2}
            value={outreach.initialsAndUnitNotes}
            onChange={(e) =>
              onUpdateOutreach({
                ...outreach,
                initialsAndUnitNotes: e.target.value,
                lastUpdated: new Date().toISOString().slice(0, 10),
              })
            }
            className="fh-input w-full"
          />
        </div>
      </section>

      {/* Renewal & Bridging Checklist */}
      <section
        aria-label="2027 Renewal and Bridging Checklist"
        className="fieldhouse-card p-5 sm:p-6 space-y-4"
      >
        <div>
          <div className="flex items-center gap-2">
            <Sparkles className="h-5 w-5" style={{ color: 'var(--fh-primary)' }} />
            <h2 className="text-lg font-extrabold tracking-tight">
              2027 Renewal, AOL Bridging &amp; SAFEguarding Checklist
            </h2>
          </div>
          <p className="mt-1 text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Dec 31, 2026 grace-period sunset · Common Feb 2028 cycle roadmap · Active AOL bridging fit options
          </p>
        </div>

        <div className="space-y-3">
          {renewalChecklist.map((item) => (
            <label
              key={item.id}
              className={`fieldhouse-subcard flex cursor-pointer items-start gap-3.5 p-4 transition ${
                item.completed ? 'opacity-65' : ''
              }`}
            >
              <input
                type="checkbox"
                checked={item.completed}
                onChange={() => {
                  triggerHaptic(6);
                  onToggleRenewalItem(item.id);
                }}
                className="mt-1 h-5 w-5 shrink-0 accent-[#d97706]"
              />
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className={`text-sm font-bold ${item.completed ? 'line-through' : ''}`}>
                    {item.label}
                  </span>
                  {item.dueDate && (
                    <span
                      className="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 font-mono text-[11px] font-bold"
                      style={{
                        backgroundColor: 'var(--fh-secondary-container)',
                        color: 'var(--fh-on-secondary-container)',
                      }}
                    >
                      {item.completed && <CheckCircle2 className="h-3 w-3" />}
                      {item.dueDate}
                    </span>
                  )}
                </div>
                {item.detail && (
                  <p className="mt-1 text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                    {item.detail}
                  </p>
                )}
              </div>
            </label>
          ))}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!newRenewalText.trim()) return;
            onAddRenewalItem(newRenewalText.trim(), newRenewalDate);
            setNewRenewalText('');
            setNewRenewalDate('');
          }}
          className="flex flex-col gap-2.5 pt-1 sm:flex-row"
        >
          <input
            type="text"
            placeholder="Add renewal or AOL bridging follow-up item..."
            value={newRenewalText}
            onChange={(e) => setNewRenewalText(e.target.value)}
            className="fh-input flex-1"
          />
          <input
            type="date"
            value={newRenewalDate}
            onChange={(e) => setNewRenewalDate(e.target.value)}
            className="fh-input font-mono"
          />
          <button type="submit" className="fh-btn-tonal px-5 py-2.5 text-xs">
            + Add Item
          </button>
        </form>
      </section>
    </div>
  );
};
