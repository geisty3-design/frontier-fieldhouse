import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  Building2,
  CheckCircle2,
  ClipboardCopy,
  Download,
  HeartHandshake,
  KeyRound,
  Lock,
  MapPin,
  Megaphone,
  Pause,
  Play,
  QrCode,
  RotateCcw,
  ShieldAlert,
  ShieldCheck,
  Tent,
  Trash2,
  Users,
  Wrench,
} from 'lucide-react';
import {
  FieldhouseState,
  HmsrPartialWeekAdultShift,
  Season2Wave6OperationsState,
  Season2Wave7OperationsState,
  Season2Wave8OperationsState,
  Season2Wave9OperationsState,
  UnitCharterAndVisibilityPlan,
  UnitSummerAndDayCampPlan,
} from '../types';
import { QrSheetPayload } from './QrAndReportModal';
import {
  buildCharterPartnerAndVisibilityBriefText,
  buildCommissionerDegreeSummaryText,
  buildDistrictAwardOfMeritWorksheetText,
  buildDistrictFlyerDistributionBriefText,
  buildFrontier44CoverageHeatmapText,
  buildMultiFrameOfflineQrRelay,
  buildSanitizedPeerUcHandoffBriefText,
  buildSelectiveRoleExportJson,
  buildSixUnitSummerCampBriefText,
  buildTroop377AdultRecognitionBriefText,
  buildTroop377HmsrWeeklongBriefText,
  buildTroop377ScoutSundayBriefText,
  evaluateCommissionerDegreeAndExcellence,
  evaluateDistrictFlyerDistribution,
  evaluateFrontier44CommissionerCoverage,
  evaluatePortfolioCharterAndVisibility,
  evaluateSixUnitSummerCampReadiness,
  evaluateStorageHealthAndIntegrity,
  evaluateTroop377AdultRecognition,
  evaluateTroop377HmsrWeeklongOps,
  evaluateTroop377ScoutSundayPlan,
  formatPolicy2027Waves6To9ShareText,
  GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS,
  HMSR_WEEK_DAYS,
  MY_SIX_PORTFOLIO_CODES,
  reassembleMultiFrameOfflineQrRelay,
  resolveSeason2Wave6Operations,
  resolveSeason2Wave7Operations,
  resolveSeason2Wave8Operations,
  resolveSeason2Wave9Operations,
  runAutomaticWorkspaceSelfHealer,
  runConfidentialityFirewallLiveAudit,
} from '../utils/season2Waves6To9Suite';
import { MY_SIX_PORTFOLIO_SPECS } from '../utils/wave5FieldSuite';
import { FRONTIER_44_UNIT_CODES } from '../utils/wave9FieldSuite';

function copyPlainText(text: string, onToast: (msg: string) => void, toastLabel: string) {
  if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
    void navigator.clipboard.writeText(text);
  }
  onToast(toastLabel);
}

// ============================================================================
// 1. CHARTERED PARTNER, FACILITY STEWARDSHIP & COMMUNITY VISIBILITY HUB
// ============================================================================

export const CharterPartnerAndVisibilityCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave6: (next: Season2Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave6, onToast }) => {
  const s2w6 = useMemo(() => resolveSeason2Wave6Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioCharterAndVisibility(state), [state]);
  const [selectedUnitId, setSelectedUnitId] = useState<string>('pack-307');
  const [subTab, setSubTab] = useState<'charter' | 'facility' | 'visibility'>('charter');

  const activeRow =
    summary.rows.find((r) => r.unitId === selectedUnitId) || summary.rows[0];
  const plan = activeRow.plan;

  const updateUnitPlan = (patch: Partial<UnitCharterAndVisibilityPlan>) => {
    onUpdateSeason2Wave6({
      ...s2w6,
      charterAndVisibilityByUnit: {
        ...s2w6.charterAndVisibilityByUnit,
        [activeRow.unitId]: {
          ...plan,
          ...patch,
        },
      },
    });
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400 flex items-center gap-1.5">
            <Building2 className="w-3.5 h-3.5" />
            Chartered Partner, Facility Stewardship & Local Visibility
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            IH/COR Annual Agreements, Hall Key Custody & BeAScout Audit
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Agreements: {summary.charterAgreementsSignedCount}/6 • Facility Ready:{' '}
            {summary.facilityReadyUnitsCount}/6 • Visibility Ready:{' '}
            {summary.visibilityReadyUnitsCount}/6
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            copyPlainText(
              buildCharterPartnerAndVisibilityBriefText(state),
              onToast,
              'Copied Chartered Partner & Visibility Brief'
            )
          }
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy Partner Brief
        </button>
      </div>

      {/* 6-Unit Selector Pills */}
      <div className="flex flex-wrap gap-1.5">
        {summary.rows.map((r) => {
          const active = r.unitId === activeRow.unitId;
          return (
            <button
              key={r.unitId}
              type="button"
              onClick={() => setSelectedUnitId(r.unitId)}
              className={`px-3 py-1.5 rounded-full text-xs font-extrabold border transition ${
                active
                  ? 'bg-amber-500 text-slate-950 border-amber-400'
                  : 'bg-emerald-950/60 text-slate-200 border-emerald-800/50 hover:border-amber-500/40'
              }`}
            >
              {r.badgeLabel} {r.isFullyPartnerReady ? '✓' : ''}
            </button>
          );
        })}
      </div>

      {/* 3 Internal Focus Tabs */}
      <div className="flex flex-wrap gap-1.5 border-b border-emerald-800/40 pb-2.5">
        {(
          [
            { id: 'charter', label: 'IH & COR Agreement', icon: <HeartHandshake className="w-3.5 h-3.5" /> },
            { id: 'facility', label: `Facility & Keys (${activeRow.facilityStewardshipScore}/4)`, icon: <KeyRound className="w-3.5 h-3.5" /> },
            { id: 'visibility', label: `BeAScout & Map (${activeRow.visibilityScore}/4)`, icon: <MapPin className="w-3.5 h-3.5" /> },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setSubTab(t.id)}
            className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-bold transition ${
              subTab === t.id
                ? 'bg-emerald-800/80 text-amber-300 border border-amber-500/40'
                : 'text-slate-300 hover:bg-emerald-950/60'
            }`}
          >
            {t.icon}
            {t.label}
          </button>
        ))}
      </div>

      {subTab === 'charter' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Institutional Head (IH / Pastor / Executive)
            </span>
            <input
              type="text"
              value={plan.institutionalHeadName}
              onChange={(e) => updateUnitPlan({ institutionalHeadName: e.target.value })}
              placeholder="e.g., Pastor / Civic President"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Annual Charter Agreement Signed Date
            </span>
            <input
              type="date"
              value={plan.charterAgreementSignedDate}
              onChange={(e) => updateUnitPlan({ charterAgreementSignedDate: e.target.value })}
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={plan.corContactVerified}
              onChange={(e) => updateUnitPlan({ corContactVerified: e.target.checked })}
              className="accent-amber-500 w-4 h-4"
            />
            COR Active & Adult Leader Approval Workflow Verified
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={plan.executiveVisitCompleted}
              onChange={(e) => updateUnitPlan({ executiveVisitCompleted: e.target.checked })}
              className="accent-amber-500 w-4 h-4"
            />
            Annual IH / Chartered Partner Relationship Visit Completed
          </label>
        </div>
      )}

      {subTab === 'facility' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">Primary Hall/Church Keyholder</span>
            <input
              type="text"
              value={plan.primaryKeyholderAdult}
              onChange={(e) => updateUnitPlan({ primaryKeyholderAdult: e.target.value })}
              placeholder="Primary key/fob custodian"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">Backup Keyholder Adult</span>
            <input
              type="text"
              value={plan.backupKeyholderAdult}
              onChange={(e) => updateUnitPlan({ backupKeyholderAdult: e.target.value })}
              placeholder="Backup adult keyholder"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={plan.postMeetingRoomResetStandard}
              onChange={(e) => updateUnitPlan({ postMeetingRoomResetStandard: e.target.checked })}
              className="accent-amber-500 w-4 h-4"
            />
            Post-Meeting Room Care Checklist Active (Chairs, Trash, Lights, Locks)
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={plan.annualFacilityWalkthroughDone}
              onChange={(e) => updateUnitPlan({ annualFacilityWalkthroughDone: e.target.checked })}
              className="accent-amber-500 w-4 h-4"
            />
            Annual Facility Stewardship & Storage Room Walk-Through Verified
          </label>
        </div>
      )}

      {subTab === 'visibility' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <label className="block space-y-1 sm:col-span-2">
            <span className="text-[11px] font-bold text-slate-300">
              48-Hour Online Inquiry / New-Family Welcome Owner
            </span>
            <input
              type="text"
              value={plan.leadResponseOwnerAdult}
              onChange={(e) => updateUnitPlan({ leadResponseOwnerAdult: e.target.value })}
              placeholder="Adult monitoring BeAScout & my.scouting leads"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={plan.beAScoutPinCoordinatesVerified}
              onChange={(e) =>
                updateUnitPlan({ beAScoutPinCoordinatesVerified: e.target.checked })
              }
              className="accent-amber-500 w-4 h-4"
            />
            BeAScout.org Pin Address, Meeting Night & Apply-Online Active
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={plan.googleMapsAndBulletinListed}
              onChange={(e) => updateUnitPlan({ googleMapsAndBulletinListed: e.target.checked })}
              className="accent-amber-500 w-4 h-4"
            />
            Chartered Partner Website / Bulletin & Google Map Venue Accurate
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer sm:col-span-2">
            <input
              type="checkbox"
              checked={plan.localSocialVisibilityActive}
              onChange={(e) => updateUnitPlan({ localSocialVisibilityActive: e.target.checked })}
              className="accent-amber-500 w-4 h-4"
            />
            Local Community Page / Seasonal Join-Scouting Announcement Current (Zero Youth Full-Name Tags)
          </label>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 2. FRONTIER DISTRICT COMMUNITY & SCHOOL-DISTRICT FLYER DISTRIBUTION MATRIX
// ============================================================================

export const DistrictCommunityFlyerMatrixCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave6: (next: Season2Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave6, onToast }) => {
  const s2w6 = useMemo(() => resolveSeason2Wave6Operations(state), [state]);
  const ev = useMemo(() => evaluateDistrictFlyerDistribution(state), [state]);

  const updateChannel = (
    id: string,
    patch: Partial<(typeof s2w6.districtFlyerChannels)[number]>
  ) => {
    const now = new Date().toISOString();
    onUpdateSeason2Wave6({
      ...s2w6,
      districtFlyerChannels: s2w6.districtFlyerChannels.map((c) =>
        c.id === id ? { ...c, ...patch, updatedAt: now } : c
      ),
    });
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400 flex items-center gap-1.5">
            <Megaphone className="w-3.5 h-3.5" />
            Frontier District School & Civic Flyer Matrix
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            School-District E-Flyer Approvals & Community Board Coverage
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Approved: {ev.approvedCount}/{ev.channels.length} • Sent: {ev.distributedCount}/
            {ev.channels.length} • Civic Boards: {ev.civicPostedCount}/{ev.channels.length}
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            copyPlainText(
              buildDistrictFlyerDistributionBriefText(state),
              onToast,
              'Copied Frontier Flyer Distribution Matrix'
            )
          }
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy for Abby & Andy
        </button>
      </div>

      <div className="space-y-2">
        {ev.channels.map((ch) => (
          <div
            key={ch.id}
            className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
          >
            <div className="space-y-1 flex-1">
              <p className="text-xs font-extrabold text-white">{ch.schoolOrCommunityName}</p>
              <input
                type="text"
                value={ch.leadVolunteer}
                onChange={(e) => updateChannel(ch.id, { leadVolunteer: e.target.value })}
                placeholder="Volunteer / Unit liaison..."
                className="fh-input w-full sm:max-w-xs rounded-lg px-2.5 py-1 text-[11px]"
              />
            </div>

            <div className="flex flex-wrap items-center gap-2 text-[11px] font-bold">
              <label className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-slate-900/60 cursor-pointer">
                <input
                  type="checkbox"
                  checked={ch.eflyerApproved}
                  onChange={(e) => updateChannel(ch.id, { eflyerApproved: e.target.checked })}
                  className="accent-amber-500"
                />
                Approved
              </label>
              <label className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-slate-900/60 cursor-pointer">
                <input
                  type="checkbox"
                  checked={ch.flyersDistributed}
                  onChange={(e) =>
                    updateChannel(ch.id, { flyersDistributed: e.target.checked })
                  }
                  className="accent-amber-500"
                />
                Sent
              </label>
              <label className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-slate-900/60 cursor-pointer">
                <input
                  type="checkbox"
                  checked={ch.civicBoardPosted}
                  onChange={(e) => updateChannel(ch.id, { civicBoardPosted: e.target.checked })}
                  className="accent-amber-500"
                />
                Civic Board
              </label>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 3. TROOP 377F CHARTERED ORG APPRECIATION & SCOUT SUNDAY COORDINATOR
// ============================================================================

export const Troop377CharterAppreciationAndScoutSundayCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave6: (next: Season2Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave6, onToast }) => {
  const s2w6 = useMemo(() => resolveSeason2Wave6Operations(state), [state]);
  const { plan, isProgramReady } = useMemo(
    () => evaluateTroop377ScoutSundayPlan(state),
    [state]
  );

  const updatePlan = (patch: Partial<typeof plan>) => {
    onUpdateSeason2Wave6({
      ...s2w6,
      troop377ScoutSundayPlan: {
        ...plan,
        ...patch,
      },
    });
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Chartered Partner Gratitude
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            Scout Sunday Service & Chartered Org Appreciation Coordinator
          </h3>
        </div>
        <div className="flex items-center gap-2">
          <span
            className={`px-2.5 py-1 rounded-full text-[11px] font-extrabold ${
              isProgramReady
                ? 'bg-emerald-900/80 text-emerald-200 border border-emerald-500/40'
                : 'bg-amber-950/80 text-amber-200 border border-amber-500/40'
            }`}
          >
            {isProgramReady ? 'Program Ready ✓' : 'In Planning'}
          </span>
          <button
            type="button"
            onClick={() =>
              copyPlainText(
                buildTroop377ScoutSundayBriefText(state),
                onToast,
                'Copied Troop 377F Scout Sunday / Appreciation Brief'
              )
            }
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Program
          </button>
        </div>
      </div>

      <div className="flex flex-wrap gap-2">
        {(
          ['Scout Sunday / Sabbath', 'Chartered Org Appreciation Dinner'] as const
        ).map((m) => (
          <button
            key={m}
            type="button"
            onClick={() => updatePlan({ eventMode: m })}
            className={`px-3 py-1.5 rounded-full text-xs font-extrabold border ${
              plan.eventMode === m
                ? 'bg-amber-500 text-slate-950 border-amber-400'
                : 'bg-emerald-950/60 text-slate-200 border-emerald-800/50'
            }`}
          >
            {m}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">Service / Dinner Date</span>
          <input
            type="date"
            value={plan.eventDate}
            onChange={(e) => updatePlan({ eventDate: e.target.value })}
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          />
        </label>
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">
            Color Guard & Youth Greeters
          </span>
          <input
            type="number"
            min={0}
            value={plan.youthColorGuardAndGreetersCount}
            onChange={(e) =>
              updatePlan({
                youthColorGuardAndGreetersCount: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          />
        </label>
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">Adult Lead Coordinator</span>
          <select
            value={plan.coordinatorAdult}
            onChange={(e) => updatePlan({ coordinatorAdult: e.target.value })}
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          >
            {['Chad Geist', 'Jenna Savitsky', 'Caryn', 'Lauren Brensinger', 'Ryan Parsons'].map(
              (p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              )
            )}
          </select>
        </label>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
          <input
            type="checkbox"
            checked={plan.youthImpactReportReady}
            onChange={(e) => updatePlan({ youthImpactReportReady: e.target.checked })}
            className="accent-amber-500 w-4 h-4"
          />
          SPL / Youth Service Hours & Impact Highlight Prepared
        </label>
        <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
          <input
            type="checkbox"
            checked={plan.pastorOrIhRecognitionReady}
            onChange={(e) => updatePlan({ pastorOrIhRecognitionReady: e.target.checked })}
            className="accent-amber-500 w-4 h-4"
          />
          IH / Pastor Thank-You Certificate or Appreciation Gift Ready
        </label>
      </div>
    </section>
  );
};

// ============================================================================
// 4. 6-UNIT SUMMER RESIDENT & CUB DAY CAMP ATTENDANCE VERIFICATION TRACKER
// ============================================================================

export const SixUnitSummerAndDayCampTrackerCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave7: (next: Season2Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave7, onToast }) => {
  const s2w7 = useMemo(() => resolveSeason2Wave7Operations(state), [state]);
  const ev = useMemo(() => evaluateSixUnitSummerCampReadiness(state), [state]);
  const [selectedUnitId, setSelectedUnitId] = useState<string>('pack-307');

  const activeRow = ev.rows.find((r) => r.unitId === selectedUnitId) || ev.rows[0];
  const plan = activeRow.plan;

  const updateCampPlan = (patch: Partial<UnitSummerAndDayCampPlan>) => {
    onUpdateSeason2Wave7({
      ...s2w7,
      unitSummerCampByUnit: {
        ...s2w7.unitSummerCampByUnit,
        [activeRow.unitId]: {
          ...plan,
          ...patch,
        },
      },
    });
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400 flex items-center gap-1.5">
            <Tent className="w-3.5 h-3.5" />
            6-Unit Summer Resident & Cub Day Camp Tracker
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            HMSR Summer Camp & Frontier Cub Day Camp Verification
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Booked w/ Deposit & Lead: {ev.bookedUnitsCount}/6 units • Aggregate Youth Planned:{' '}
            {ev.totalEstimatedYouthCount}
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            copyPlainText(
              buildSixUnitSummerCampBriefText(state),
              onToast,
              'Copied 6-Unit Summer & Day Camp Summary'
            )
          }
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy Camp Summary
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {ev.rows.map((r) => (
          <button
            key={r.unitId}
            type="button"
            onClick={() => setSelectedUnitId(r.unitId)}
            className={`px-3 py-1.5 rounded-full text-xs font-extrabold border ${
              r.unitId === activeRow.unitId
                ? 'bg-amber-500 text-slate-950 border-amber-400'
                : 'bg-emerald-950/60 text-slate-200 border-emerald-800/50'
            }`}
          >
            {r.badgeLabel} {r.isCampBooked ? '✓' : ''}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">
            {activeRow.program === 'Pack'
              ? 'Cub Day Camp / Family Resident Camp Venue'
              : 'Scouts BSA Summer Camp Reservation'}
          </span>
          <input
            type="text"
            value={plan.campDestination}
            onChange={(e) => updateCampPlan({ campDestination: e.target.value })}
            placeholder={
              activeRow.program === 'Pack'
                ? 'e.g., HMSR Cub Day Camp / Akelaland'
                : 'e.g., Hawk Mountain Scout Reservation'
            }
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          />
        </label>
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">Camp Week / Dates</span>
          <input
            type="text"
            value={plan.campWeekDates}
            onChange={(e) => updateCampPlan({ campWeekDates: e.target.value })}
            placeholder="e.g., Week 3 — July 11–17, 2027"
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          />
        </label>
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">
            Aggregate Estimated Youth (Count Only)
          </span>
          <input
            type="number"
            min={0}
            value={plan.estimatedYouthCount}
            onChange={(e) =>
              updateCampPlan({
                estimatedYouthCount: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          />
        </label>
        <label className="block space-y-1">
          <span className="text-[11px] font-bold text-slate-300">Unit Camp Coordinator Adult</span>
          <input
            type="text"
            value={plan.campLeaderAdult}
            onChange={(e) => updateCampPlan({ campLeaderAdult: e.target.value })}
            placeholder="Registered adult camp lead"
            className="fh-input w-full rounded-xl px-3 py-2 text-xs"
          />
        </label>
        <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
          <input
            type="checkbox"
            checked={plan.depositSubmitted}
            onChange={(e) => updateCampPlan({ depositSubmitted: e.target.checked })}
            className="accent-amber-500 w-4 h-4"
          />
          Council Camp Deposit Submitted
        </label>
        <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
          <input
            type="checkbox"
            checked={plan.campershipsReviewed}
            onChange={(e) => updateCampPlan({ campershipsReviewed: e.target.checked })}
            className="accent-amber-500 w-4 h-4"
          />
          Council Campership Deadlines Shared w/ Families
        </label>
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F HMSR WEEKLONG OPERATIONS & PARTIAL-WEEK ADULT ROTATION HUB
// ============================================================================

export const Troop377HmsrWeeklongOpsCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave7: (next: Season2Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave7, onToast }) => {
  const s2w7 = useMemo(() => resolveSeason2Wave7Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377HmsrWeeklongOps(state), [state]);
  const [subTab, setSubTab] = useState<'daily' | 'rotation' | 'medical' | 'cohorts'>('daily');
  const [newShiftAdult, setNewShiftAdult] = useState('');
  const [newShiftFemale, setNewShiftFemale] = useState(false);

  const med = s2w7.hmsrMedicalAndHeatAudit;

  const addAdultShift = () => {
    const clean = newShiftAdult.trim();
    if (!clean) return;
    const created: HmsrPartialWeekAdultShift = {
      id: `hmsr-rot-${Date.now()}`,
      adultName: clean,
      isRegistered21PlusYpt: true,
      isFemale21Plus: newShiftFemale,
      coveredDays: HMSR_WEEK_DAYS.map((d) => d.key),
      updatedAt: new Date().toISOString(),
    };
    onUpdateSeason2Wave7({
      ...s2w7,
      hmsrAdultRotationShifts: [...s2w7.hmsrAdultRotationShifts, created],
    });
    setNewShiftAdult('');
    setNewShiftFemale(false);
  };

  const toggleShiftDay = (shiftId: string, dayKey: string) => {
    const now = new Date().toISOString();
    onUpdateSeason2Wave7({
      ...s2w7,
      hmsrAdultRotationShifts: s2w7.hmsrAdultRotationShifts.map((s) => {
        if (s.id !== shiftId) return s;
        const has = s.coveredDays.includes(dayKey);
        return {
          ...s,
          coveredDays: has
            ? s.coveredDays.filter((k) => k !== dayKey)
            : [...s.coveredDays, dayKey],
          updatedAt: now,
        };
      }),
    });
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F HMSR Weeklong Camp Command
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            Sun–Sat Check-In Log, Partial-Week Adult Rotation, Med Lockbox & Cohorts
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Check-Ins: {ev.checkedInDaysCount}/7 • 7-Day Two-Deep:{' '}
            {ev.rotationFullyCompliant ? 'Unbroken ✓' : 'Needs Shifts'} • Med/Heat Safety:{' '}
            {ev.medicalAndHeatReady ? 'Verified ✓' : 'Pending'}
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            copyPlainText(
              buildTroop377HmsrWeeklongBriefText(state),
              onToast,
              'Copied Troop 377F HMSR Weeklong Leader Brief'
            )
          }
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy HMSR Brief
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5 border-b border-emerald-800/40 pb-2.5">
        {(
          [
            { id: 'daily', label: `Daily Log (${ev.checkedInDaysCount}/7)` },
            { id: 'rotation', label: `2-Deep Rotation (${ev.rotationFullyCompliant ? 'OK' : 'Gap'})` },
            { id: 'medical', label: 'Med Lockbox & Heat' },
            { id: 'cohorts', label: 'Trailblazer & High-Adv' },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setSubTab(t.id)}
            className={`px-3 py-1.5 rounded-xl text-xs font-bold transition ${
              subTab === t.id
                ? 'bg-emerald-800/80 text-amber-300 border border-amber-500/40'
                : 'text-slate-300 hover:bg-emerald-950/60'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {subTab === 'daily' && (
        <div className="space-y-2">
          {HMSR_WEEK_DAYS.map((d) => {
            const item = s2w7.hmsrDailyCheckIns[d.key];
            return (
              <div
                key={d.key}
                className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 flex flex-col sm:flex-row sm:items-center gap-2"
              >
                <label className="inline-flex items-center gap-2 text-xs font-bold text-white cursor-pointer sm:w-72 shrink-0">
                  <input
                    type="checkbox"
                    checked={Boolean(item?.checkedIn)}
                    onChange={(e) =>
                      onUpdateSeason2Wave7({
                        ...s2w7,
                        hmsrDailyCheckIns: {
                          ...s2w7.hmsrDailyCheckIns,
                          [d.key]: {
                            dayKey: d.key,
                            checkedIn: e.target.checked,
                            highlightOrActionNote: item?.highlightOrActionNote || '',
                          },
                        },
                      })
                    }
                    className="accent-amber-500 w-4 h-4"
                  />
                  {d.fullLabel}
                </label>
                <input
                  type="text"
                  value={item?.highlightOrActionNote || ''}
                  onChange={(e) =>
                    onUpdateSeason2Wave7({
                      ...s2w7,
                      hmsrDailyCheckIns: {
                        ...s2w7.hmsrDailyCheckIns,
                        [d.key]: {
                          dayKey: d.key,
                          checkedIn: Boolean(item?.checkedIn),
                          highlightOrActionNote: e.target.value,
                        },
                      },
                    })
                  }
                  placeholder="Leader RT note / patrol win..."
                  className="fh-input flex-1 rounded-lg px-2.5 py-1 text-xs"
                />
              </div>
            );
          })}
        </div>
      )}

      {subTab === 'rotation' && (
        <div className="space-y-3">
          <label className="flex items-center gap-2.5 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={med.femaleYouthOvernightAttending}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    femaleYouthOvernightAttending: e.target.checked,
                  },
                })
              }
              className="accent-amber-500 w-4 h-4"
            />
            Female Youth Attending Overnight (Requires ≥1 Registered Female 21+ Leader Every Night)
          </label>

          {/* 7-Day Coverage Bar */}
          <div className="grid grid-cols-7 gap-1.5">
            {ev.dayCoverage.map((d) => (
              <div
                key={d.dayKey}
                className={`rounded-xl p-2 text-center border text-[11px] font-extrabold ${
                  d.dayPass
                    ? 'bg-emerald-900/60 border-emerald-500/40 text-emerald-200'
                    : 'bg-rose-950/70 border-rose-500/40 text-rose-200'
                }`}
              >
                <div>{d.shortLabel}</div>
                <div className="text-[10px] opacity-90">{d.twoDeep21PlusCount} Ldr</div>
              </div>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <input
              type="text"
              value={newShiftAdult}
              onChange={(e) => setNewShiftAdult(e.target.value)}
              placeholder="Add registered 21+ adult leader..."
              className="fh-input flex-1 min-w-[180px] rounded-xl px-3 py-2 text-xs"
            />
            <label className="inline-flex items-center gap-1.5 text-xs font-bold text-slate-200 cursor-pointer">
              <input
                type="checkbox"
                checked={newShiftFemale}
                onChange={(e) => setNewShiftFemale(e.target.checked)}
                className="accent-amber-500"
              />
              Female 21+
            </label>
            <button
              type="button"
              onClick={addAdultShift}
              className="fh-btn-primary px-3.5 py-2 rounded-xl text-xs font-extrabold"
            >
              + Add Shift
            </button>
          </div>

          <div className="space-y-2">
            {s2w7.hmsrAdultRotationShifts.map((sh) => (
              <div
                key={sh.id}
                className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 space-y-2"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-extrabold text-white">
                    {sh.adultName}{' '}
                    {sh.isFemale21Plus && (
                      <span className="text-[10px] text-amber-300">(Female 21+)</span>
                    )}
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateSeason2Wave7({
                        ...s2w7,
                        hmsrAdultRotationShifts: s2w7.hmsrAdultRotationShifts.filter(
                          (x) => x.id !== sh.id
                        ),
                      })
                    }
                    className="text-rose-300 hover:text-rose-200 p-1"
                    aria-label="Remove adult shift"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
                <div className="flex flex-wrap gap-1">
                  {HMSR_WEEK_DAYS.map((d) => {
                    const on = sh.coveredDays.includes(d.key);
                    return (
                      <button
                        key={d.key}
                        type="button"
                        onClick={() => toggleShiftDay(sh.id, d.key)}
                        className={`px-2.5 py-1 rounded-lg text-[11px] font-extrabold ${
                          on
                            ? 'bg-amber-500 text-slate-950'
                            : 'bg-slate-900/70 text-slate-400'
                        }`}
                      >
                        {d.shortLabel}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {subTab === 'medical' && (
        <div className="space-y-3">
          <label className="block space-y-1 max-w-xs">
            <span className="text-[11px] font-bold text-slate-300">
              Sunday Health Lodge Re-Check Count (Aggregate Count Only — Zero PII)
            </span>
            <input
              type="number"
              min={0}
              value={med.sundayMedicalRecheckCount}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    sundayMedicalRecheckCount: Math.max(0, Number(e.target.value) || 0),
                  },
                })
              }
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
            <label className="flex items-center gap-2 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
              <input
                type="checkbox"
                checked={med.doubleLockedMedBoxVerified}
                onChange={(e) =>
                  onUpdateSeason2Wave7({
                    ...s2w7,
                    hmsrMedicalAndHeatAudit: {
                      ...med,
                      doubleLockedMedBoxVerified: e.target.checked,
                    },
                  })
                }
                className="accent-amber-500 w-4 h-4"
              />
              Medication Lockbox Verified (Rescue Meds Accessible)
            </label>
            <label className="flex items-center gap-2 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
              <input
                type="checkbox"
                checked={med.dailyHydrationAndHeatIndexChecked}
                onChange={(e) =>
                  onUpdateSeason2Wave7({
                    ...s2w7,
                    hmsrMedicalAndHeatAudit: {
                      ...med,
                      dailyHydrationAndHeatIndexChecked: e.target.checked,
                    },
                  })
                }
                className="accent-amber-500 w-4 h-4"
              />
              Campsite Water Igloos & Afternoon Heat-Index Checks Active
            </label>
            <label className="flex items-center gap-2 rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-2.5 text-xs font-semibold text-slate-200 cursor-pointer">
              <input
                type="checkbox"
                checked={med.buddyBoardAndSiteFirstAidVerified}
                onChange={(e) =>
                  onUpdateSeason2Wave7({
                    ...s2w7,
                    hmsrMedicalAndHeatAudit: {
                      ...med,
                      buddyBoardAndSiteFirstAidVerified: e.target.checked,
                    },
                  })
                }
                className="accent-amber-500 w-4 h-4"
              />
              Sign-Out Buddy Board & Troop First-Aid Kit Posted
            </label>
          </div>
        </div>
      )}

      {subTab === 'cohorts' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              First-Year Camper (Trailblazer) Count
            </span>
            <input
              type="number"
              min={0}
              value={med.trailblazerFirstYearCount}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    trailblazerFirstYearCount: Math.max(0, Number(e.target.value) || 0),
                  },
                })
              }
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Trailblazer Adult ASM Mentor
            </span>
            <input
              type="text"
              value={med.trailblazerMentorAdult}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    trailblazerMentorAdult: e.target.value,
                  },
                })
              }
              placeholder="e.g., Chad Geist / ASM"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Older-Scout High-Adventure / COPE Count
            </span>
            <input
              type="number"
              min={0}
              value={med.olderHighAdventureCount}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    olderHighAdventureCount: Math.max(0, Number(e.target.value) || 0),
                  },
                })
              }
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Older-Cohort Adult ASM Mentor
            </span>
            <input
              type="text"
              value={med.highAdventureMentorAdult}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    highAdventureMentorAdult: e.target.value,
                  },
                })
              }
              placeholder="e.g., Ryan Parsons / ASM"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1 sm:col-span-2">
            <span className="text-[11px] font-bold text-slate-300">
              Afternoon Campwide / Pioneering / Cobbler Patrol Project
            </span>
            <input
              type="text"
              value={med.afternoonPatrolProjectNote}
              onChange={(e) =>
                onUpdateSeason2Wave7({
                  ...s2w7,
                  hmsrMedicalAndHeatAudit: {
                    ...med,
                    afternoonPatrolProjectNote: e.target.value,
                  },
                })
              }
              placeholder="e.g., Gateway lashing & Thursday Dutch-oven cobbler"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 6. FRONTIER 44-UNIT COMMISSIONER COVERAGE HEATMAP & MERIT NOMINATION
// ============================================================================

export const DistrictCommissionerCoverageAndAwardsCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave8: (next: Season2Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave8, onToast }) => {
  const s2w8 = useMemo(() => resolveSeason2Wave8Operations(state), [state]);
  const cov = useMemo(() => evaluateFrontier44CommissionerCoverage(state), [state]);
  const [subTab, setSubTab] = useState<'heatmap' | 'nomination'>('heatmap');

  const mySixSet = useMemo(() => new Set(MY_SIX_PORTFOLIO_CODES), []);
  const peerSet = useMemo(
    () => new Set(s2w8.peerUcAssignedUnitCodes),
    [s2w8.peerUcAssignedUnitCodes]
  );

  const togglePeerUnit = (code: string) => {
    if (mySixSet.has(code)) return;
    const exists = peerSet.has(code);
    onUpdateSeason2Wave8({
      ...s2w8,
      peerUcAssignedUnitCodes: exists
        ? s2w8.peerUcAssignedUnitCodes.filter((c) => c !== code)
        : [...s2w8.peerUcAssignedUnitCodes, code],
    });
  };

  const nom = s2w8.districtMeritNomination;

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400 flex items-center gap-1.5">
            <Users className="w-3.5 h-3.5" />
            Commissioner Staff Coverage & District Volunteer Recognition
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            44-Unit Commissioner Coverage Heatmap & District Award of Merit Prep
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            District 05 Covered: {cov.coveredTotalCount}/44 ({cov.coveragePct}%) • Chad: 6 • Peer
            UCs: {cov.peerAssignedCodes.length} • Open: {cov.openUnassignedCodes.length}
          </p>
        </div>

        <div className="flex gap-1.5">
          <button
            type="button"
            onClick={() => setSubTab('heatmap')}
            className={`px-3 py-1.5 rounded-xl text-xs font-extrabold ${
              subTab === 'heatmap'
                ? 'bg-amber-500 text-slate-950'
                : 'bg-emerald-950/60 text-slate-200'
            }`}
          >
            44-Unit Heatmap
          </button>
          <button
            type="button"
            onClick={() => setSubTab('nomination')}
            className={`px-3 py-1.5 rounded-xl text-xs font-extrabold ${
              subTab === 'nomination'
                ? 'bg-amber-500 text-slate-950'
                : 'bg-emerald-950/60 text-slate-200'
            }`}
          >
            Award of Merit
          </button>
        </div>
      </div>

      {subTab === 'heatmap' ? (
        <div className="space-y-3">
          <p className="text-[11px] text-slate-300">
            Gold = Your 6 Portfolio Units • Emerald = Peer-UC Assigned (tap to toggle) • Slate =
            Open Unit Needing UC
          </p>
          <div className="grid grid-cols-4 sm:grid-cols-6 md:grid-cols-8 gap-1.5">
            {FRONTIER_44_UNIT_CODES.map((code) => {
              const isMine = mySixSet.has(code);
              const isPeer = peerSet.has(code);
              return (
                <button
                  key={code}
                  type="button"
                  onClick={() => togglePeerUnit(code)}
                  className={`px-2 py-1.5 rounded-lg text-[11px] font-extrabold border transition ${
                    isMine
                      ? 'bg-amber-500 text-slate-950 border-amber-300 cursor-default'
                      : isPeer
                      ? 'bg-emerald-800/80 text-emerald-100 border-emerald-400/50'
                      : 'bg-slate-900/70 text-slate-300 border-slate-700/60 hover:border-amber-400/40'
                  }`}
                >
                  {code}
                </button>
              );
            })}
          </div>
          <button
            type="button"
            onClick={() =>
              copyPlainText(
                buildFrontier44CoverageHeatmapText(state),
                onToast,
                'Copied 44-Unit Commissioner Coverage Heatmap for Andy Rimby'
              )
            }
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Coverage Report for Andy Rimby
          </button>
        </div>
      ) : (
        <div className="space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <label className="block space-y-1">
              <span className="text-[11px] font-bold text-slate-300">
                Adult Scouter Nominee (Zero Youth PII)
              </span>
              <input
                type="text"
                value={nom.nomineeAdultName}
                onChange={(e) =>
                  onUpdateSeason2Wave8({
                    ...s2w8,
                    districtMeritNomination: { ...nom, nomineeAdultName: e.target.value },
                  })
                }
                placeholder="Registered adult volunteer"
                className="fh-input w-full rounded-xl px-3 py-2 text-xs"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-[11px] font-bold text-slate-300">Role & Unit Code</span>
              <input
                type="text"
                value={nom.nomineeRoleAndUnitCode}
                onChange={(e) =>
                  onUpdateSeason2Wave8({
                    ...s2w8,
                    districtMeritNomination: { ...nom, nomineeRoleAndUnitCode: e.target.value },
                  })
                }
                placeholder="e.g., Cubmaster P-307F / RT Staff"
                className="fh-input w-full rounded-xl px-3 py-2 text-xs"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-[11px] font-bold text-slate-300">Scouting Tenure (Years)</span>
              <input
                type="number"
                min={0}
                value={nom.scoutingTenureYears}
                onChange={(e) =>
                  onUpdateSeason2Wave8({
                    ...s2w8,
                    districtMeritNomination: {
                      ...nom,
                      scoutingTenureYears: Math.max(0, Number(e.target.value) || 0),
                    },
                  })
                }
                className="fh-input w-full rounded-xl px-3 py-2 text-xs"
              />
            </label>
          </div>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Noteworthy Service to Frontier District Youth & Units
            </span>
            <input
              type="text"
              value={nom.noteworthyDistrictServiceNote}
              onChange={(e) =>
                onUpdateSeason2Wave8({
                  ...s2w8,
                  districtMeritNomination: {
                    ...nom,
                    noteworthyDistrictServiceNote: e.target.value,
                  },
                })
              }
              placeholder="Klondike, Roundtable clinics, unit turnaround coaching..."
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <label className="inline-flex items-center gap-2 text-xs font-semibold text-slate-200 cursor-pointer">
              <input
                type="checkbox"
                checked={nom.secondingEndorsementsReady}
                onChange={(e) =>
                  onUpdateSeason2Wave8({
                    ...s2w8,
                    districtMeritNomination: {
                      ...nom,
                      secondingEndorsementsReady: e.target.checked,
                    },
                  })
                }
                className="accent-amber-500 w-4 h-4"
              />
              Seconding Letters / District Recognition Check Complete
            </label>
            <button
              type="button"
              onClick={() =>
                copyPlainText(
                  buildDistrictAwardOfMeritWorksheetText(state),
                  onToast,
                  'Copied District Award of Merit Prep Worksheet'
                )
              }
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
            >
              <ClipboardCopy className="w-3.5 h-3.5" />
              Copy Nomination Draft
            </button>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 7. SANITIZED PEER-UC HANDOFF & COMMISSIONER DOCTORATE CALCULATOR
// ============================================================================

export const PeerUcHandoffAndDoctorateCalculatorCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave8: (next: Season2Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave8, onToast }) => {
  const s2w8 = useMemo(() => resolveSeason2Wave8Operations(state), [state]);
  const degEval = useMemo(() => evaluateCommissionerDegreeAndExcellence(state), [state]);
  const deg = s2w8.commissionerDegreePlan;

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400 flex items-center gap-1.5">
            <Award className="w-3.5 h-3.5" />
            Sanitized Peer-UC Co-Visit Handoff & Doctorate Track
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            Confidentiality-Safe Peer Briefing & Arrowhead / Excellence / Doctorate Audit
          </h3>
        </div>
      </div>

      {/* Sanitized Peer-UC Co-Visit Handoff */}
      <div className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold text-amber-300">
            1. Sanitized Peer-UC Co-Visit / Coverage Briefing (Strips Private Notes)
          </span>
          <button
            type="button"
            onClick={() =>
              copyPlainText(
                buildSanitizedPeerUcHandoffBriefText(state, s2w8.peerHandoffSelectedUnitId),
                onToast,
                'Copied Sanitized Peer-UC Co-Visit Brief (Zero Private Notes)'
              )
            }
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Co-Visit Brief
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          <select
            value={s2w8.peerHandoffSelectedUnitId}
            onChange={(e) =>
              onUpdateSeason2Wave8({
                ...s2w8,
                peerHandoffSelectedUnitId: e.target.value,
              })
            }
            className="fh-input rounded-xl px-3 py-2 text-xs"
          >
            {MY_SIX_PORTFOLIO_SPECS.map((s) => (
              <option key={s.unitId} value={s.unitId}>
                {s.badgeLabel} ({s.program})
              </option>
            ))}
          </select>
          <input
            type="text"
            value={s2w8.peerCoVisitCommissionerName}
            onChange={(e) =>
              onUpdateSeason2Wave8({
                ...s2w8,
                peerCoVisitCommissionerName: e.target.value,
              })
            }
            placeholder="Co-visiting UC colleague name..."
            className="fh-input rounded-xl px-3 py-2 text-xs"
          />
        </div>
      </div>

      {/* Commissioner Award & Doctorate Progress */}
      <div className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold text-white">
            2. Arrowhead ({degEval.arrowheadPct}%) • Excellence ({degEval.excellenceAwardPct}%) •
            Doctorate ({degEval.doctoratePct}%)
          </span>
          <button
            type="button"
            onClick={() =>
              copyPlainText(
                buildCommissionerDegreeSummaryText(state),
                onToast,
                'Copied Commissioner Recognition & Doctorate Summary'
              )
            }
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-[11px] font-extrabold"
          >
            <ClipboardCopy className="w-3 h-3" />
            Copy Milestone Audit
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Commissioner Tenure Start Date
            </span>
            <input
              type="date"
              value={deg.serviceStartDate}
              onChange={(e) =>
                onUpdateSeason2Wave8({
                  ...s2w8,
                  commissionerDegreePlan: { ...deg, serviceStartDate: e.target.value },
                })
              }
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-[11px] font-bold text-slate-300">
              Doctorate Project / Thesis Focus
            </span>
            <input
              type="text"
              value={deg.doctorateProjectOrThesisTopic}
              onChange={(e) =>
                onUpdateSeason2Wave8({
                  ...s2w8,
                  commissionerDegreePlan: {
                    ...deg,
                    doctorateProjectOrThesisTopic: e.target.value,
                  },
                })
              }
              placeholder="e.g., Frontier Dropped-Youth & AOL Bridging Retention"
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            />
          </label>
        </div>

        <label className="inline-flex items-center gap-2 text-xs font-semibold text-slate-200 cursor-pointer">
          <input
            type="checkbox"
            checked={deg.mastersTrackCompleted}
            onChange={(e) =>
              onUpdateSeason2Wave8({
                ...s2w8,
                commissionerDegreePlan: {
                  ...deg,
                  mastersTrackCompleted: e.target.checked,
                },
              })
            }
            className="accent-amber-500 w-4 h-4"
          />
          Bachelors & Masters of Commissioner Science Coursework Completed
        </label>
      </div>
    </section>
  );
};

// ============================================================================
// 8. TROOP 377F ADULT ASM / COMMITTEE TRAINING & RECOGNITION ROSTER
// ============================================================================

export const Troop377AdultTrainingAndRecognitionCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave8: (next: Season2Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave8, onToast }) => {
  const s2w8 = useMemo(() => resolveSeason2Wave8Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377AdultRecognition(state), [state]);

  const toggleField = (
    id: string,
    field:
      | 'safeguardingCurrent'
      | 'positionSpecificTrained'
      | 'iolsOutdoorTrained'
      | 'woodBadgeOrKnotEligible'
  ) => {
    const now = new Date().toISOString();
    onUpdateSeason2Wave8({
      ...s2w8,
      troop377AdultRecognitionRoster: s2w8.troop377AdultRecognitionRoster.map((r) =>
        r.id === id ? { ...r, [field]: !r[field], updatedAt: now } : r
      ),
    });
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Adult Leadership Bench
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            ASM & Committee Training, IOLS & Scouter Training Knot Tracker
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            SAFEguarding: {ev.safeguardingCurrentCount}/{ev.roster.length} • Full Position + IOLS:{' '}
            {ev.fullyTrainedOutdoorCount}/{ev.roster.length} • Knot/WB Ready:{' '}
            {ev.knotEligibleCount}
          </p>
        </div>

        <button
          type="button"
          onClick={() =>
            copyPlainText(
              buildTroop377AdultRecognitionBriefText(state),
              onToast,
              'Copied Troop 377F Adult Training & Recognition Roster'
            )
          }
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy Training Roster
        </button>
      </div>

      <div className="space-y-2">
        {ev.roster.map((r) => (
          <div
            key={r.id}
            className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2"
          >
            <div>
              <p className="text-xs font-extrabold text-white">{r.adultName}</p>
              <p className="text-[11px] text-slate-400">{r.roleLabel}</p>
            </div>
            <div className="flex flex-wrap gap-1.5 text-[11px] font-bold">
              {(
                [
                  { key: 'safeguardingCurrent', label: 'SAFEguarding' },
                  { key: 'positionSpecificTrained', label: 'Position' },
                  { key: 'iolsOutdoorTrained', label: 'IOLS' },
                  { key: 'woodBadgeOrKnotEligible', label: 'Knot / WB' },
                ] as const
              ).map((f) => (
                <button
                  key={f.key}
                  type="button"
                  onClick={() => toggleField(r.id, f.key)}
                  className={`px-2.5 py-1 rounded-lg border transition ${
                    r[f.key]
                      ? 'bg-emerald-800/80 text-emerald-100 border-emerald-400/50'
                      : 'bg-slate-900/70 text-slate-400 border-slate-700/50'
                  }`}
                >
                  {r[f.key] ? '✓ ' : ''}
                  {f.label}
                </button>
              ))}
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 9. OFFLINE QR MULTI-FRAME RELAY, STORAGE SELF-HEALER, FIREWALL AUDITOR,
//    LAST-5-EDITS ROLLBACK & SELECTIVE ROLE EXPORT SUITE
// ============================================================================

export const OfflineResilienceAndFirewallSuiteCard: React.FC<{
  state: FieldhouseState;
  undoDepthCount?: number;
  onUndoSteps?: (steps: number) => void;
  onApplyHealedState: (healed: FieldhouseState, repairsCount: number) => void;
  onUpdateSeason2Wave9: (next: Season2Wave9OperationsState) => void;
  onOpenQrSheet?: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  undoDepthCount = 0,
  onUndoSteps,
  onApplyHealedState,
  onUpdateSeason2Wave9,
  onOpenQrSheet,
  onToast,
}) => {
  const s2w9 = useMemo(() => resolveSeason2Wave9Operations(state), [state]);
  const [subTab, setSubTab] = useState<'qr-relay' | 'health-firewall' | 'rollback-export'>(
    'qr-relay'
  );
  const [frameIndex, setFrameIndex] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [reassembleInput, setReassembleInput] = useState('');

  const relayBundle = useMemo(
    () => buildMultiFrameOfflineQrRelay(state, s2w9.qrRelayPacketMode),
    [state, s2w9.qrRelayPacketMode]
  );
  const health = useMemo(() => evaluateStorageHealthAndIntegrity(state), [state]);
  const firewall = useMemo(() => runConfidentialityFirewallLiveAudit(state), [state]);
  const reassembled = useMemo(
    () => reassembleMultiFrameOfflineQrRelay(reassembleInput),
    [reassembleInput]
  );

  useEffect(() => {
    setFrameIndex(0);
  }, [s2w9.qrRelayPacketMode, relayBundle.frames.length]);

  useEffect(() => {
    if (!playing || relayBundle.frames.length <= 1) return;
    const id = window.setInterval(() => {
      setFrameIndex((prev) => (prev + 1) % relayBundle.frames.length);
    }, 950);
    return () => window.clearInterval(id);
  }, [playing, relayBundle.frames.length]);

  const currentFrame = relayBundle.frames[frameIndex] || relayBundle.frames[0] || '';

  const handleDownloadRoleSlice = (includeConfidential: boolean) => {
    const json = buildSelectiveRoleExportJson(
      state,
      s2w9.selectedRoleExportScope,
      includeConfidential
    );
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `frontier-fieldhouse-${s2w9.selectedRoleExportScope}-${new Date()
      .toISOString()
      .slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
    onToast(
      `Downloaded ${s2w9.selectedRoleExportScope} JSON backup (${
        includeConfidential ? 'full private' : 'sanitized'
      })`
    );
  };

  return (
    <section className="fh-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400 flex items-center gap-1.5">
            <ShieldCheck className="w-3.5 h-3.5" />
            Zero-Signal Offline Relay, Data Self-Healer & Confidentiality Firewall
          </p>
          <h3 className="text-base font-extrabold text-white mt-0.5">
            Multi-Frame QR Stream, Integrity Audit, Last-5 Rollback & Selective Role Backup
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Storage: {(health.serializedBytes / 1024).toFixed(1)} KB ({health.firestoreHeadroomPct}%
            headroom) • Firewall:{' '}
            {firewall.passed
              ? `PASS (0 leaks across ${firewall.surfacesCheckedCount} exports)`
              : 'ALERT'}
          </p>
        </div>
      </div>

      <div className="flex flex-wrap gap-1.5 border-b border-emerald-800/40 pb-2.5">
        {(
          [
            { id: 'qr-relay', label: `Animated QR Relay (${relayBundle.frames.length}f)` },
            { id: 'health-firewall', label: 'Storage Healer & Firewall' },
            { id: 'rollback-export', label: 'Last-5 Undo & Role Export' },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setSubTab(t.id)}
            className={`px-3 py-1.5 rounded-xl text-xs font-bold transition ${
              subTab === t.id
                ? 'bg-emerald-800/80 text-amber-300 border border-amber-500/40'
                : 'text-slate-300 hover:bg-emerald-950/60'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {subTab === 'qr-relay' && (
        <div className="space-y-3">
          <div className="flex flex-wrap gap-1.5">
            {(
              [
                { id: 'rt-rollcall', label: 'Oley RT Roll-Call Packet' },
                { id: 'klondike-scores', label: 'Klondike Multi-Station Scores' },
                { id: 'six-unit-matrix', label: 'Sanitized 6-Unit Matrix' },
              ] as const
            ).map((m) => (
              <button
                key={m.id}
                type="button"
                onClick={() =>
                  onUpdateSeason2Wave9({ ...s2w9, qrRelayPacketMode: m.id })
                }
                className={`px-3 py-1.5 rounded-full text-xs font-extrabold border ${
                  s2w9.qrRelayPacketMode === m.id
                    ? 'bg-amber-500 text-slate-950 border-amber-400'
                    : 'bg-emerald-950/60 text-slate-200 border-emerald-800/50'
                }`}
              >
                {m.label}
              </button>
            ))}
          </div>

          <div className="rounded-xl bg-slate-950/80 border border-emerald-800/50 p-3 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
              <span className="font-extrabold text-amber-300">
                Frame {frameIndex + 1} of {relayBundle.frames.length} • Hash{' '}
                {relayBundle.checksum}
              </span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    setFrameIndex(
                      (prev) =>
                        (prev - 1 + relayBundle.frames.length) % relayBundle.frames.length
                    )
                  }
                  className="px-2.5 py-1 rounded-lg bg-emerald-950 text-slate-200 font-bold"
                >
                  Prev
                </button>
                <button
                  type="button"
                  onClick={() => setPlaying((p) => !p)}
                  className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-amber-500 text-slate-950 font-extrabold"
                >
                  {playing ? <Pause className="w-3 h-3" /> : <Play className="w-3 h-3" />}
                  {playing ? 'Pause' : 'Cycle'}
                </button>
                <button
                  type="button"
                  onClick={() =>
                    setFrameIndex((prev) => (prev + 1) % relayBundle.frames.length)
                  }
                  className="px-2.5 py-1 rounded-lg bg-emerald-950 text-slate-200 font-bold"
                >
                  Next
                </button>
                {onOpenQrSheet && (
                  <button
                    type="button"
                    onClick={() =>
                      onOpenQrSheet({
                        mode: 'qr',
                        title: `Offline QR Frame ${frameIndex + 1}/${relayBundle.frames.length}`,
                        subtitle: `Packet ${s2w9.qrRelayPacketMode} • Checksum ${relayBundle.checksum}`,
                        qrText: currentFrame,
                        fullText: relayBundle.frames.join('\n'),
                      })
                    }
                    className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-emerald-800 text-white font-extrabold"
                  >
                    <QrCode className="w-3 h-3" />
                    Show QR
                  </button>
                )}
              </div>
            </div>
            <p className="font-mono text-[11px] text-emerald-200 break-all">{currentFrame}</p>
          </div>

          <div className="space-y-1.5">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold text-slate-300">
                Multi-Frame Receiver & Checksum Reassembler (Paste scanned FFH2| lines)
              </span>
              <button
                type="button"
                onClick={() => setReassembleInput(relayBundle.frames.join('\n'))}
                className="text-[11px] font-bold text-amber-300 hover:underline"
              >
                Test Loopback
              </button>
            </div>
            <textarea
              rows={2}
              value={reassembleInput}
              onChange={(e) => setReassembleInput(e.target.value)}
              placeholder="Paste one or more FFH2|1/N|HASH|... frames here..."
              className="fh-input w-full rounded-xl px-3 py-2 text-xs font-mono"
            />
            {reassembleInput.trim().length > 0 && (
              <p
                className={`text-xs font-bold ${
                  reassembled.complete ? 'text-emerald-300' : 'text-amber-300'
                }`}
              >
                {reassembled.complete
                  ? `✓ Verified ${reassembled.receivedFrames}/${reassembled.totalFrames} frames (${reassembled.payloadJson.length} chars reconstructed)`
                  : reassembled.errorNote}
              </p>
            )}
          </div>
        </div>
      )}

      {subTab === 'health-firewall' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold text-white flex items-center gap-1.5">
                <Wrench className="w-3.5 h-3.5 text-amber-400" />
                Storage & Schema Verifier
              </span>
              <span
                className={`px-2 py-0.5 rounded-full text-[10px] font-extrabold ${
                  health.isHealthy
                    ? 'bg-emerald-900 text-emerald-200'
                    : 'bg-amber-900 text-amber-200'
                }`}
              >
                {health.isHealthy ? 'HEALTHY ✓' : `${health.anomalyNotes.length} ISSUE(S)`}
              </span>
            </div>
            <p className="text-[11px] text-slate-300">
              Payload: {(health.serializedBytes / 1024).toFixed(1)} KB • Cloud Sync Headroom:{' '}
              {health.firestoreHeadroomPct}% • 6 Portfolio Units:{' '}
              {health.allSixPortfolioUnitsPresent ? 'Intact ✓' : 'Missing'}
            </p>
            {health.anomalyNotes.map((n, idx) => (
              <p key={idx} className="text-[11px] text-amber-300">
                • {n}
              </p>
            ))}
            <button
              type="button"
              onClick={() => {
                const { healedState, repairsApplied } =
                  runAutomaticWorkspaceSelfHealer(state);
                onApplyHealedState(healedState, repairsApplied);
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
            >
              <CheckCircle2 className="w-3.5 h-3.5" />
              Run Automatic Self-Healer
            </button>
          </div>

          <div className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold text-white flex items-center gap-1.5">
                <Lock className="w-3.5 h-3.5 text-emerald-400" />
                Confidentiality Firewall Auditor
              </span>
              <span
                className={`px-2 py-0.5 rounded-full text-[10px] font-extrabold ${
                  firewall.passed
                    ? 'bg-emerald-900 text-emerald-200'
                    : 'bg-rose-900 text-rose-200'
                }`}
              >
                {firewall.passed ? '0 LEAKS ✓' : 'ALERT'}
              </span>
            </div>
            <p className="text-[11px] text-slate-300">
              Canary + live red-team verification across {firewall.surfacesCheckedCount} shareable
              exports confirms private unit struggle notes & RT commissioner notes never leak.
            </p>
            <button
              type="button"
              onClick={() => {
                onUpdateSeason2Wave9({
                  ...s2w9,
                  lastFirewallAuditIso: new Date().toISOString(),
                });
                onToast(
                  firewall.passed
                    ? `Firewall Audit PASSED: 0 confidential leaks across ${firewall.surfacesCheckedCount} export surfaces`
                    : `Firewall Alert: ${firewall.leaksDetected.join(', ')}`
                );
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
            >
              <ShieldAlert className="w-3.5 h-3.5" />
              Verify Firewall Now
            </button>
          </div>
        </div>
      )}

      {subTab === 'rollback-export' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {/* Last-5-Edits Rollback Buffer */}
          <div className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold text-white flex items-center gap-1.5">
                <RotateCcw className="w-3.5 h-3.5 text-amber-400" />
                Last-5-Edits Rollback Buffer
              </span>
              <span className="text-[11px] font-bold text-slate-300">
                {undoDepthCount} step(s) buffered
              </span>
            </div>
            <p className="text-[11px] text-slate-300">
              Accidental tap with cold gloves or in a dim church basement? Roll back 1 to 5 recent
              edits immediately:
            </p>
            <div className="flex flex-wrap gap-1.5">
              {[1, 2, 3, 5].map((steps) => (
                <button
                  key={steps}
                  type="button"
                  disabled={!onUndoSteps || undoDepthCount < steps}
                  onClick={() => onUndoSteps?.(steps)}
                  className="px-2.5 py-1.5 rounded-xl text-xs font-extrabold bg-amber-500 text-slate-950 disabled:opacity-35"
                >
                  Undo {steps}x
                </button>
              ))}
            </div>
            {s2w9.recentEditHistory.length > 0 && (
              <div className="space-y-1 pt-1">
                {s2w9.recentEditHistory.slice(0, 3).map((e) => (
                  <p key={e.id} className="text-[11px] text-slate-400 truncate">
                    • {e.timestampIso.slice(11, 19)} — {e.summaryLabel}
                  </p>
                ))}
              </div>
            )}
          </div>

          {/* Selective Role Export */}
          <div className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-2.5">
            <span className="text-xs font-extrabold text-white flex items-center gap-1.5">
              <Download className="w-3.5 h-3.5 text-emerald-400" />
              Selective Role Archival Backup
            </span>
            <select
              value={s2w9.selectedRoleExportScope}
              onChange={(e) =>
                onUpdateSeason2Wave9({
                  ...s2w9,
                  selectedRoleExportScope: e.target.value as
                    | 'units'
                    | 'roundtable'
                    | 'troop377',
                })
              }
              className="fh-input w-full rounded-xl px-3 py-2 text-xs"
            >
              <option value="units">6 Units Only (Commissioner Portfolio)</option>
              <option value="roundtable">Frontier RT & District Events Only</option>
              <option value="troop377">Troop 377F Outings, HMSR & Events Only</option>
            </select>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => handleDownloadRoleSlice(false)}
                className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
              >
                <Download className="w-3.5 h-3.5" />
                Sanitized JSON
              </button>
              <button
                type="button"
                onClick={() =>
                  copyPlainText(
                    buildSelectiveRoleExportJson(state, s2w9.selectedRoleExportScope, false),
                    onToast,
                    `Copied sanitized ${s2w9.selectedRoleExportScope} JSON slice`
                  )
                }
                className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-extrabold"
              >
                <ClipboardCopy className="w-3.5 h-3.5" />
                Copy Slice
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 10. 2027 CHARTER, RESIDENT CAMP PART C, ADULT 91U & DIGITAL TWO-DEEP REFEREE
// ============================================================================

export const CharterCampAdultDigital2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedDomain, setSelectedDomain] = useState<string>('All');
  const domains = [
    'All',
    'Charter & Facility',
    'Resident Camp & Part C',
    'Adult Reg & 91U',
    'Digital Two-Deep',
  ];

  const visible = useMemo(
    () =>
      GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS.filter(
        (r) => selectedDomain === 'All' || r.domainBadge === selectedDomain
      ),
    [selectedDomain]
  );

  return (
    <section className="fh-card p-5 space-y-4">
      <div>
        <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
          2027 Charter, Resident Camp, Adult 91U & Digital Privacy Referee
        </p>
        <h3 className="text-base font-extrabold text-white mt-0.5">
          COI Contracts, &gt;72-Hr Part C Medicals, Multiple Registration &amp; No 1-on-1 Texting
        </h3>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {domains.map((d) => (
          <button
            key={d}
            type="button"
            onClick={() => setSelectedDomain(d)}
            className={`px-3 py-1.5 rounded-full text-xs font-extrabold border ${
              selectedDomain === d
                ? 'bg-amber-500 text-slate-950 border-amber-400'
                : 'bg-emerald-950/60 text-slate-200 border-emerald-800/50'
            }`}
          >
            {d}
          </button>
        ))}
      </div>

      <div className="space-y-3">
        {visible.map((rule) => (
          <div
            key={rule.id}
            className="rounded-xl bg-emerald-950/50 border border-emerald-800/40 p-3.5 space-y-2"
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-[11px] font-extrabold uppercase tracking-wide text-amber-300">
                {rule.domainBadge} • {rule.verdictBadge}
              </span>
              <button
                type="button"
                onClick={() =>
                  copyPlainText(
                    formatPolicy2027Waves6To9ShareText(rule),
                    onToast,
                    `Copied 2027 ruling: ${rule.topicTitle}`
                  )
                }
                className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[11px] font-extrabold"
              >
                <ClipboardCopy className="w-3 h-3" />
                Cite Ruling
              </button>
            </div>
            <h4 className="text-sm font-extrabold text-white">{rule.topicTitle}</h4>
            <p className="text-xs text-slate-200 leading-relaxed">{rule.ruleSummary}</p>
            <ul className="space-y-1 text-[11px] text-slate-300">
              {rule.fieldChecklist.map((b, i) => (
                <li key={i}>• {b}</li>
              ))}
            </ul>
            <p className="text-[10px] font-mono text-emerald-300/90">Ref: {rule.citation}</p>
          </div>
        ))}
      </div>
    </section>
  );
};
