import React, { useState } from 'react';
import {
  AlertTriangle,
  Calendar,
  Check,
  FileText,
  Mail,
  RefreshCw,
  ShieldCheck,
  Upload,
  X,
} from 'lucide-react';
import {
  GoogleAuthorizeButton,
  hasValidAccessToken,
  isWorkspaceClientConfigured,
  resolveClientId,
  revokeAccessToken,
  setRuntimePublicClientId,
} from '../services/googleAuth';
import {
  buildContactFromGmailCandidate,
  buildDistrictActivityFromSyncItem,
  buildMilestoneFromSyncItem,
  buildTroop377EventFromSyncItem,
  CalendarImportTarget,
  DEFAULT_GMAIL_SCOUTING_QUERY,
  fetchGoogleCalendarScoutingEvents,
  fetchScoutingGmailCandidates,
  GmailImportTarget,
  parsePastedGmailText,
  SyncedCalendarCandidate,
  SyncedGmailCandidate,
  upsertUnitLeaderFromGmailCandidate,
} from '../utils/gmailCalendarSync';
import { mergeImportedMilestones, parseIcsCalendarEvents } from '../utils/v340Features';
import {
  buildCalendarSyncFingerprints,
  buildGmailSyncFingerprints,
  findTrustedLeaderForEmail,
  isCalendarCandidateAlreadySynced,
  isGmailCandidateAlreadySynced,
  removeTrustedLeaderSender,
  resolveWave1Onboarding,
  upsertTrustedLeaderSender,
} from '../utils/wave1OnboardingSuite';
import { FieldhouseState } from '../types';

interface GmailCalendarSyncModalProps {
  isOpen: boolean;
  state: FieldhouseState;
  onApplySyncedState: (updater: (prev: FieldhouseState) => FieldhouseState, summary: string) => void;
  onClose: () => void;
}

type SyncTabId = 'calendar' | 'gmail' | 'paste-ics';

export const GmailCalendarSyncModal: React.FC<GmailCalendarSyncModalProps> = ({
  isOpen,
  state,
  onApplySyncedState,
  onClose,
}) => {
  const [tab, setTab] = useState<SyncTabId>('calendar');
  const [busy, setBusy] = useState(false);
  const [errorAlert, setErrorAlert] = useState<string | null>(null);
  const [showClientConfig, setShowClientConfig] = useState(!isWorkspaceClientConfigured());
  const [clientIdDraft, setClientIdDraft] = useState(resolveClientId());

  // Calendar state
  const [scoutingFilterOnly, setScoutingFilterOnly] = useState(true);
  const [calendarItems, setCalendarItems] = useState<SyncedCalendarCandidate[]>([]);
  const [checkedCalIds, setCheckedCalIds] = useState<Record<string, boolean>>({});
  const [calTargets, setCalTargets] = useState<Record<string, CalendarImportTarget>>({});
  const [calUnitOverrides, setCalUnitOverrides] = useState<Record<string, string>>({});

  // Gmail state
  const [gmailQuery, setGmailQuery] = useState(DEFAULT_GMAIL_SCOUTING_QUERY);
  const [gmailItems, setGmailItems] = useState<SyncedGmailCandidate[]>([]);
  const [checkedGmailIds, setCheckedGmailIds] = useState<Record<string, boolean>>({});
  const [gmailTargets, setGmailTargets] = useState<Record<string, GmailImportTarget>>({});
  const [gmailUnitOverrides, setGmailUnitOverrides] = useState<Record<string, string>>({});
  const [rememberTrustedSenders, setRememberTrustedSenders] = useState(true);

  // Paste Email / .ICS state
  const [pastedEmailRaw, setPastedEmailRaw] = useState('');
  const [pastedIcsRaw, setPastedIcsRaw] = useState('');

  if (!isOpen) return null;

  const wave1 = resolveWave1Onboarding(state);

  const applyClientOverrideIfEntered = () => {
    if (clientIdDraft.trim().endsWith('.apps.googleusercontent.com')) {
      setRuntimePublicClientId(clientIdDraft.trim());
    }
  };

  const handlePullGoogleCalendar = async () => {
    setErrorAlert(null);
    applyClientOverrideIfEntered();
    setBusy(true);
    try {
      const items = await fetchGoogleCalendarScoutingEvents({ daysBack: 7, daysForward: 180 });
      setCalendarItems(items);
      const nextChecked: Record<string, boolean> = {};
      const nextTargets: Record<string, CalendarImportTarget> = {};
      const nextUnits: Record<string, string> = {};
      for (const it of items) {
        const already = isCalendarCandidateAlreadySynced(it, state);
        nextChecked[it.id] = it.looksScouting && !already;
        nextTargets[it.id] = it.suggestedTarget;
        if (it.matchedUnitId) nextUnits[it.id] = it.matchedUnitId;
      }
      setCheckedCalIds(nextChecked);
      setCalTargets(nextTargets);
      setCalUnitOverrides(nextUnits);
    } catch (err) {
      setErrorAlert(err instanceof Error ? err.message : String(err));
      setShowClientConfig(true);
    } finally {
      setBusy(false);
    }
  };

  const handlePullGmail = async () => {
    setErrorAlert(null);
    applyClientOverrideIfEntered();
    setBusy(true);
    try {
      const items = await fetchScoutingGmailCandidates(gmailQuery, 18);
      setGmailItems(items);
      const nextChecked: Record<string, boolean> = {};
      const nextTargets: Record<string, GmailImportTarget> = {};
      const nextUnits: Record<string, string> = {};
      for (const it of items) {
        const already = isGmailCandidateAlreadySynced(it, state);
        const trusted = findTrustedLeaderForEmail(it.senderEmail, state);
        nextChecked[it.id] = !already;
        if (trusted) {
          nextTargets[it.id] =
            trusted.targetOrgId === 'frontier-rt'
              ? 'district-activity'
              : trusted.targetOrgId === 'troop-377'
                ? 'troop377-event'
                : trusted.defaultTarget;
          if (state.units.some((u) => u.id === trusted.targetOrgId)) {
            nextUnits[it.id] = trusted.targetOrgId;
          } else if (it.matchedUnitId) {
            nextUnits[it.id] = it.matchedUnitId;
          }
        } else {
          nextTargets[it.id] = it.suggestedTarget;
          if (it.matchedUnitId) nextUnits[it.id] = it.matchedUnitId;
        }
      }
      setCheckedGmailIds(nextChecked);
      setGmailTargets(nextTargets);
      setGmailUnitOverrides(nextUnits);
    } catch (err) {
      setErrorAlert(err instanceof Error ? err.message : String(err));
      setShowClientConfig(true);
    } finally {
      setBusy(false);
    }
  };

  const visibleCalItems = scoutingFilterOnly
    ? calendarItems.filter((c) => c.looksScouting)
    : calendarItems;

  const handleImportCheckedCalendarItems = () => {
    const selected = visibleCalItems.filter((c) => checkedCalIds[c.id]);
    if (selected.length === 0) return;

    onApplySyncedState((prev) => {
      const incomingMilestones = selected.map((c) =>
        buildMilestoneFromSyncItem({
          id: c.id,
          title: c.title,
          dateIso: c.dateIso,
          category: c.category,
          isFrontier: c.isFrontier,
        })
      );
      const { merged: nextMilestones } = mergeImportedMilestones(
        prev.milestones,
        incomingMilestones
      );

      let nextUnits = [...prev.units];
      let nextActivities = [...prev.districtActivities];
      let nextCampaigns = [...prev.troopCampaigns];
      const prevW1 = resolveWave1Onboarding(prev);
      const newSyncKeys = [...prevW1.importedSyncKeys];

      for (const c of selected) {
        newSyncKeys.push(...buildCalendarSyncFingerprints(c));
        const target = calTargets[c.id] || c.suggestedTarget;
        if (target === 'unit-meeting') {
          const uid = calUnitOverrides[c.id] || c.matchedUnitId || 'pack-307';
          nextUnits = nextUnits.map((u) =>
            u.id === uid
              ? {
                  ...u,
                  meetingNight: c.timeLabel && c.timeLabel !== 'All Day' ? c.timeLabel : u.meetingNight,
                  meetingLocation: c.location || u.meetingLocation,
                  updatedAt: new Date().toISOString(),
                }
              : u
          );
        } else if (target === 'district-activity') {
          if (!nextActivities.some((a) => a.title.toLowerCase() === c.title.toLowerCase())) {
            nextActivities = [
              buildDistrictActivityFromSyncItem({
                id: c.id,
                title: c.title,
                dateLabel: `${c.dateIso}${c.timeLabel ? ` · ${c.timeLabel}` : ''}`,
                location: c.location,
              }),
              ...nextActivities,
            ];
          }
        } else if (target === 'troop377-event') {
          if (!nextCampaigns.some((t) => t.title.toLowerCase() === c.title.toLowerCase())) {
            nextCampaigns = [
              buildTroop377EventFromSyncItem({
                id: c.id,
                title: c.title,
                dateLabel: c.dateIso,
                notes: c.location,
              }),
              ...nextCampaigns,
            ];
          }
        }
      }

      return {
        ...prev,
        milestones: nextMilestones,
        units: nextUnits,
        districtActivities: nextActivities,
        troopCampaigns: nextCampaigns,
        wave1Onboarding: {
          ...prevW1,
          importedSyncKeys: Array.from(new Set(newSyncKeys)).slice(-500),
        },
      };
    }, `Synced ${selected.length} event${selected.length === 1 ? '' : 's'} from Google Calendar (deduplicated)`);
    onClose();
  };

  const applyGmailCandidates = (selected: SyncedGmailCandidate[], sourceLabel: string) => {
    if (selected.length === 0) return;

    onApplySyncedState((prev) => {
      let nextContacts = [...prev.contacts];
      let nextUnits = [...prev.units];
      let nextMilestones = [...prev.milestones];
      let nextActivities = [...prev.districtActivities];
      let nextCampaigns = [...prev.troopCampaigns];
      const prevW1 = resolveWave1Onboarding(prev);
      let nextTrusted = [...prevW1.trustedLeaderSenders];
      const nextKeys = [...prevW1.importedSyncKeys];

      for (const item of selected) {
        const trusted = findTrustedLeaderForEmail(item.senderEmail, prev);
        const target =
          gmailTargets[item.id] ||
          (trusted
            ? trusted.targetOrgId === 'frontier-rt'
              ? 'district-activity'
              : trusted.targetOrgId === 'troop-377'
                ? 'troop377-event'
                : trusted.defaultTarget
            : item.suggestedTarget);
        const unitOverride =
          gmailUnitOverrides[item.id] ||
          (trusted && prev.units.some((u) => u.id === trusted.targetOrgId)
            ? trusted.targetOrgId
            : item.matchedUnitId) ||
          'pack-307';

        const enrichedItem: SyncedGmailCandidate = trusted
          ? {
              ...item,
              senderName: item.senderName || trusted.name,
              inferredRole: trusted.role || item.inferredRole,
            }
          : item;

        nextKeys.push(...buildGmailSyncFingerprints(enrichedItem));

        if (target === 'unit-contact') {
          if (!nextContacts.some((c) => c.id === `cnt-${enrichedItem.id}`)) {
            const entry = buildContactFromGmailCandidate(enrichedItem, nextUnits, unitOverride);
            if (entry) {
              nextContacts = [entry, ...nextContacts];
            }
          }
          if (enrichedItem.senderName) {
            nextUnits = upsertUnitLeaderFromGmailCandidate(nextUnits, enrichedItem, unitOverride);
          }
        } else if (target === 'unit-leader') {
          nextUnits = upsertUnitLeaderFromGmailCandidate(nextUnits, enrichedItem, unitOverride);
        } else if (target === 'district-activity') {
          if (!nextActivities.some((a) => a.title.toLowerCase() === enrichedItem.subject.toLowerCase())) {
            nextActivities = [
              buildDistrictActivityFromSyncItem({
                id: enrichedItem.id,
                title: enrichedItem.subject,
                dateLabel: enrichedItem.dateIso,
                notes: enrichedItem.snippet,
              }),
              ...nextActivities,
            ];
          }
        } else if (target === 'troop377-event') {
          if (!nextCampaigns.some((c) => c.title.toLowerCase() === enrichedItem.subject.toLowerCase())) {
            nextCampaigns = [
              buildTroop377EventFromSyncItem({
                id: enrichedItem.id,
                title: enrichedItem.subject,
                dateLabel: enrichedItem.dateIso,
                notes: enrichedItem.snippet,
              }),
              ...nextCampaigns,
            ];
          }
        } else {
          const ms = buildMilestoneFromSyncItem({
            id: enrichedItem.id,
            title: enrichedItem.subject,
            dateIso: enrichedItem.dateIso,
            category: 'Commissioner',
            isFrontier: true,
          });
          nextMilestones = mergeImportedMilestones(nextMilestones, [ms]).merged;
        }

        if (rememberTrustedSenders && enrichedItem.senderEmail && enrichedItem.senderEmail.includes('@')) {
          const targetOrgId =
            target === 'district-activity'
              ? 'frontier-rt'
              : target === 'troop377-event'
                ? 'troop-377'
                : unitOverride;
          nextTrusted = upsertTrustedLeaderSender(nextTrusted, {
            email: enrichedItem.senderEmail,
            name: enrichedItem.senderName || enrichedItem.senderEmail.split('@')[0],
            role: enrichedItem.inferredRole || 'Unit Leader',
            targetOrgId,
            defaultTarget: target,
          });
        }
      }

      return {
        ...prev,
        contacts: nextContacts,
        units: nextUnits,
        milestones: nextMilestones,
        districtActivities: nextActivities,
        troopCampaigns: nextCampaigns,
        wave1Onboarding: {
          ...prevW1,
          trustedLeaderSenders: nextTrusted,
          importedSyncKeys: Array.from(new Set(nextKeys)).slice(-500),
        },
      };
    }, `Imported ${selected.length} ${sourceLabel} item${selected.length === 1 ? '' : 's'} (deduplicated)`);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 backdrop-blur-sm sm:items-center p-0 sm:p-5"
      role="dialog"
      aria-modal="true"
      aria-labelledby="gmail-calendar-sync-title"
    >
      <div className="fieldhouse-card w-full max-w-2xl max-h-[92vh] overflow-y-auto rounded-t-[32px] sm:rounded-[32px] p-5 sm:p-7 space-y-4">
        <div
          className="flex items-start justify-between gap-3 pb-3"
          style={{ borderBottom: '1px solid var(--fh-outline)' }}
        >
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/15 px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider text-emerald-300">
              <ShieldCheck className="h-3.5 w-3.5" />
              Read-Only Sync • Zero Auto-Writes to Your Calendar
            </span>
            <h2 id="gmail-calendar-sync-title" className="mt-2 text-xl font-extrabold">
              Sync from Gmail &amp; Google Calendar
            </h2>
            <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Pull only real events, adult unit leaders, and outreach threads from your own Google
              account — zero pre-seeded guesses and zero youth PII.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal flex h-10 w-10 shrink-0 items-center justify-center"
            aria-label="Close Gmail and Calendar Sync"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Mode Tabs */}
        <div className="grid grid-cols-3 gap-2">
          {[
            { id: 'calendar' as const, label: 'Google Calendar', icon: <Calendar className="h-3.5 w-3.5" /> },
            { id: 'gmail' as const, label: 'Gmail Scouting', icon: <Mail className="h-3.5 w-3.5" /> },
            { id: 'paste-ics' as const, label: 'Paste Email / .ICS', icon: <FileText className="h-3.5 w-3.5" /> },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => {
                setTab(t.id);
                setErrorAlert(null);
              }}
              className={`inline-flex items-center justify-center gap-1.5 rounded-2xl py-2.5 px-2 text-xs font-extrabold transition ${
                tab === t.id ? 'fh-btn-primary shadow-sm' : 'fieldhouse-tile-high'
              }`}
            >
              {t.icon}
              <span>{t.label}</span>
            </button>
          ))}
        </div>

        {/* Error Alert Banner */}
        {errorAlert && (
          <div
            role="alert"
            className="rounded-2xl border border-amber-400/40 bg-amber-500/12 p-3.5 text-xs space-y-2"
          >
            <div className="flex items-start gap-2 font-bold text-amber-200">
              <AlertTriangle className="h-4 w-4 shrink-0 text-amber-400 mt-0.5" />
              <span>{errorAlert}</span>
            </div>
            <p className="text-[11px] text-amber-100/85">
              Tip: You can paste your public Google OAuth Web Client ID below, or switch to the{' '}
              <strong>Paste Email / .ICS</strong> tab for instant zero-OAuth import right now.
            </p>
          </div>
        )}

        {/* Collapsible OAuth Web Client ID Setup (for Direct Calendar & Gmail API) */}
        {(tab === 'calendar' || tab === 'gmail') && (
          <div className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-extrabold">
                Direct Google Workspace Connection{' '}
                {hasValidAccessToken() ? (
                  <span className="text-emerald-400">(Connected in-memory)</span>
                ) : (
                  <span style={{ color: 'var(--fh-ink-muted)' }}>(Read-Only OAuth 2.0)</span>
                )}
              </span>
              <div className="flex items-center gap-2">
                {hasValidAccessToken() && (
                  <button
                    type="button"
                    onClick={() => {
                      revokeAccessToken();
                      setCalendarItems([]);
                      setGmailItems([]);
                    }}
                    className="text-[11px] font-bold text-rose-300 underline"
                  >
                    Disconnect Session
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setShowClientConfig((v) => !v)}
                  className="fh-btn-tonal px-2.5 py-1 text-[11px]"
                >
                  {showClientConfig ? 'Hide OAuth Setup' : 'OAuth Client ID'}
                </button>
              </div>
            </div>

            {showClientConfig && (
              <div className="space-y-2 pt-1 text-xs">
                <input
                  type="text"
                  value={clientIdDraft}
                  onChange={(e) => setClientIdDraft(e.target.value)}
                  placeholder="Public Web Client ID (e.g. 123456-abc.apps.googleusercontent.com)"
                  className="fh-input w-full text-xs font-mono"
                />
                <p className="text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                  Uses public OAuth 2.0 Web Client ID only (never a client secret) with in-memory
                  tokens. Manage authorized origins &amp; test users in Google Cloud Console:{' '}
                  <a
                    href="https://console.cloud.google.com/auth/clients?project=single-complex-h3x0l&utm_source=antigravity"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-amber-300 underline font-bold"
                  >
                    OAuth Clients
                  </a>{' '}
                  ·{' '}
                  <a
                    href="https://console.cloud.google.com/auth/audience?project=single-complex-h3x0l&utm_source=antigravity"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-amber-300 underline font-bold"
                  >
                    Audience &amp; Test Users
                  </a>
                </p>
              </div>
            )}
          </div>
        )}

        {/* TAB 1: GOOGLE CALENDAR READ-ONLY PULL */}
        {tab === 'calendar' && (
          <div className="space-y-3.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <GoogleAuthorizeButton
                onClick={handlePullGoogleCalendar}
                label={
                  busy
                    ? 'Reading Google Calendar...'
                    : calendarItems.length > 0
                      ? 'Refresh Google Calendar Events'
                      : 'Pull Events from Google Calendar'
                }
              />

              <label className="flex items-center gap-2 text-xs font-semibold cursor-pointer">
                <input
                  type="checkbox"
                  checked={scoutingFilterOnly}
                  onChange={(e) => setScoutingFilterOnly(e.target.checked)}
                  className="accent-amber-500 h-4 w-4 rounded"
                />
                Scouting keywords only
              </label>
            </div>

            {visibleCalItems.length > 0 && (
              <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
                {visibleCalItems.map((ev) => {
                  const alreadySynced = isCalendarCandidateAlreadySynced(ev, state);
                  return (
                  <div key={ev.id} className="fieldhouse-subcard p-3 space-y-2 text-xs">
                    <div className="flex items-start justify-between gap-2">
                      <label className="flex items-start gap-2.5 cursor-pointer min-w-0">
                        <input
                          type="checkbox"
                          checked={Boolean(checkedCalIds[ev.id])}
                          onChange={(e) =>
                            setCheckedCalIds((p) => ({ ...p, [ev.id]: e.target.checked }))
                          }
                          className="mt-0.5 h-4 w-4 rounded accent-amber-500"
                        />
                        <div className="min-w-0">
                          <div className="flex flex-wrap items-center gap-1.5">
                            <span className="font-extrabold truncate">{ev.title}</span>
                            {alreadySynced && (
                              <span className="rounded-full bg-emerald-500/20 px-2 py-0.5 text-[10px] font-extrabold text-emerald-300">
                                Already Synced ✓
                              </span>
                            )}
                          </div>
                          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                            {ev.dateIso}
                            {ev.timeLabel ? ` · ${ev.timeLabel}` : ''}
                            {ev.location ? ` · ${ev.location}` : ''}
                          </div>
                        </div>
                      </label>

                      <select
                        value={calTargets[ev.id] || ev.suggestedTarget}
                        onChange={(e) =>
                          setCalTargets((p) => ({
                            ...p,
                            [ev.id]: e.target.value as CalendarImportTarget,
                          }))
                        }
                        className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-[11px] font-bold"
                      >
                        <option value="milestone">My Schedule</option>
                        <option value="unit-meeting">Unit Meeting Night/Venue</option>
                        <option value="district-activity">Frontier District Event</option>
                        <option value="troop377-event">Troop 377 Event</option>
                      </select>
                    </div>

                    {(calTargets[ev.id] || ev.suggestedTarget) === 'unit-meeting' && (
                      <div className="flex items-center gap-2 pl-6">
                        <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                          Target Unit:
                        </span>
                        <select
                          value={calUnitOverrides[ev.id] || ev.matchedUnitId || 'pack-307'}
                          onChange={(e) =>
                            setCalUnitOverrides((p) => ({ ...p, [ev.id]: e.target.value }))
                          }
                          className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-[11px] font-bold"
                        >
                          {state.units.map((u) => (
                            <option key={u.id} value={u.id}>
                              {u.name}
                            </option>
                          ))}
                        </select>
                      </div>
                    )}
                  </div>
                  );
                })}
              </div>
            )}

            {visibleCalItems.length > 0 && (
              <button
                type="button"
                onClick={handleImportCheckedCalendarItems}
                className="fh-btn-primary inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs font-extrabold"
              >
                <Check className="h-4 w-4" />
                Import Checked Calendar Events
              </button>
            )}
          </div>
        )}

        {/* TAB 2: GMAIL READ-ONLY PULL */}
        {tab === 'gmail' && (
          <div className="space-y-3.5">
            <div className="space-y-2">
              <label className="block text-[11px] font-extrabold uppercase tracking-wider">
                Gmail Scouting Search Filter (Read-Only)
              </label>
              <input
                type="text"
                value={gmailQuery}
                onChange={(e) => setGmailQuery(e.target.value)}
                className="fh-input w-full text-xs font-mono"
              />
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <GoogleAuthorizeButton
                onClick={handlePullGmail}
                label={
                  busy
                    ? 'Scanning Gmail Scouting Threads...'
                    : gmailItems.length > 0
                      ? 'Refresh Gmail Scouting Threads'
                      : 'Pull Scouting Emails from Gmail'
                }
              />

              <label className="flex items-center gap-2 text-xs font-semibold cursor-pointer">
                <input
                  type="checkbox"
                  checked={rememberTrustedSenders}
                  onChange={(e) => setRememberTrustedSenders(e.target.checked)}
                  className="accent-emerald-400 h-4 w-4 rounded"
                />
                Remember approved adult senders
              </label>
            </div>

            {wave1.trustedLeaderSenders.length > 0 && (
              <div className="fieldhouse-subcard p-3 space-y-2">
                <div className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-300">
                  Trusted Leader Memory ({wave1.trustedLeaderSenders.length}) — Auto-Routes Future Emails
                </div>
                <div className="flex flex-wrap gap-1.5">
                  {wave1.trustedLeaderSenders.map((s) => (
                    <span
                      key={s.email}
                      className="inline-flex items-center gap-1.5 rounded-full border border-emerald-400/30 bg-emerald-500/12 px-2.5 py-1 text-[11px]"
                    >
                      <strong className="font-bold text-emerald-200">{s.name || s.email}</strong>
                      <span className="opacity-75">({s.targetOrgId})</span>
                      <button
                        type="button"
                        aria-label={`Forget ${s.email}`}
                        onClick={() =>
                          onApplySyncedState(
                            (prev) => {
                              const pw1 = resolveWave1Onboarding(prev);
                              return {
                                ...prev,
                                wave1Onboarding: {
                                  ...pw1,
                                  trustedLeaderSenders: removeTrustedLeaderSender(
                                    pw1.trustedLeaderSenders,
                                    s.email
                                  ),
                                },
                              };
                            },
                            `Removed ${s.email} from Trusted Leader Memory`
                          )
                        }
                        className="text-rose-300 hover:text-rose-200 font-extrabold"
                      >
                        ×
                      </button>
                    </span>
                  ))}
                </div>
              </div>
            )}

            {gmailItems.length > 0 && (
              <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
                {gmailItems.map((m) => {
                  const alreadySynced = isGmailCandidateAlreadySynced(m, state);
                  const trusted = findTrustedLeaderForEmail(m.senderEmail, state);
                  return (
                  <div key={m.id} className="fieldhouse-subcard p-3 space-y-2 text-xs">
                    <div className="flex items-start justify-between gap-2">
                      <label className="flex items-start gap-2.5 cursor-pointer min-w-0">
                        <input
                          type="checkbox"
                          checked={Boolean(checkedGmailIds[m.id])}
                          onChange={(e) =>
                            setCheckedGmailIds((p) => ({ ...p, [m.id]: e.target.checked }))
                          }
                          className="mt-0.5 h-4 w-4 rounded accent-amber-500"
                        />
                        <div className="min-w-0">
                          <div className="flex flex-wrap items-center gap-1.5">
                            <span className="font-extrabold truncate">{m.subject}</span>
                            {trusted && (
                              <span className="rounded-full bg-sky-500/20 px-2 py-0.5 text-[10px] font-extrabold text-sky-200">
                                Trusted ✓ {trusted.role}
                              </span>
                            )}
                            {alreadySynced && (
                              <span className="rounded-full bg-emerald-500/20 px-2 py-0.5 text-[10px] font-extrabold text-emerald-300">
                                Already Synced ✓
                              </span>
                            )}
                          </div>
                          <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                            {m.dateIso} · {m.senderName || 'Sender'}{' '}
                            {m.senderEmail ? `<${m.senderEmail}>` : ''}
                          </div>
                          {m.snippet && (
                            <p className="mt-1 text-[11px] opacity-80 line-clamp-2">{m.snippet}</p>
                          )}
                        </div>
                      </label>

                      <select
                        value={gmailTargets[m.id] || m.suggestedTarget}
                        onChange={(e) =>
                          setGmailTargets((p) => ({
                            ...p,
                            [m.id]: e.target.value as GmailImportTarget,
                          }))
                        }
                        className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-[11px] font-bold"
                      >
                        <option value="unit-contact">Unit Contact + Key Leader</option>
                        <option value="unit-leader">Unit Key-3 Leader Only</option>
                        <option value="milestone">My Schedule</option>
                        <option value="district-activity">Frontier District Event</option>
                        <option value="troop377-event">Troop 377 Event</option>
                      </select>
                    </div>

                    {['unit-contact', 'unit-leader'].includes(
                      gmailTargets[m.id] || m.suggestedTarget
                    ) && (
                      <div className="flex items-center gap-2 pl-6">
                        <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                          Unit:
                        </span>
                        <select
                          value={gmailUnitOverrides[m.id] || m.matchedUnitId || 'pack-307'}
                          onChange={(e) =>
                            setGmailUnitOverrides((p) => ({ ...p, [m.id]: e.target.value }))
                          }
                          className="rounded-lg border border-white/10 bg-black/30 px-2 py-1 text-[11px] font-bold"
                        >
                          {state.units.map((u) => (
                            <option key={u.id} value={u.id}>
                              {u.name}
                            </option>
                          ))}
                        </select>
                      </div>
                    )}
                  </div>
                  );
                })}
              </div>
            )}

            {gmailItems.length > 0 && (
              <button
                type="button"
                onClick={() => {
                  const selected = gmailItems.filter((m) => checkedGmailIds[m.id]);
                  applyGmailCandidates(selected, 'Gmail');
                  onClose();
                }}
                className="fh-btn-primary inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs font-extrabold"
              >
                <Check className="h-4 w-4" />
                Import Checked Gmail Items
              </button>
            )}
          </div>
        )}

        {/* TAB 3: ZERO-OAUTH PASTE GMAIL THREAD OR UPLOAD .ICS CALENDAR */}
        {tab === 'paste-ics' && (
          <div className="space-y-4">
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <h3 className="text-xs font-extrabold uppercase tracking-wider">
                1. Paste Any Gmail Scouting Email (Instant Zero-Setup Parser)
              </h3>
              <textarea
                rows={4}
                value={pastedEmailRaw}
                onChange={(e) => setPastedEmailRaw(e.target.value)}
                placeholder={`From: Jane Leader <jane@example.org>\nSubject: Pack 307 Committee Meeting Tuesday 7:00 PM\nDate: 2027-01-12\nNotes on Blue & Gold planning...`}
                className="fh-input w-full text-xs"
              />
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => {
                    const parsed = parsePastedGmailText(pastedEmailRaw);
                    if (!parsed) return;
                    applyGmailCandidates([parsed], 'pasted Gmail');
                    setPastedEmailRaw('');
                    onClose();
                  }}
                  disabled={!pastedEmailRaw.trim()}
                  className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-2 text-xs font-extrabold disabled:opacity-40"
                >
                  <Mail className="h-3.5 w-3.5" />
                  Import Pasted Email (Auto-Matches Unit / Event)
                </button>
              </div>
            </div>

            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <h3 className="text-xs font-extrabold uppercase tracking-wider">
                2. Import Google Calendar .ICS File or Feed Text
              </h3>
              <label className="fh-btn-tonal inline-flex cursor-pointer items-center gap-2 px-3.5 py-2 text-xs font-extrabold">
                <Upload className="h-3.5 w-3.5" />
                <span>Choose .ICS File from Google Calendar</span>
                <input
                  type="file"
                  accept=".ics,text/calendar"
                  className="hidden"
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (!f) return;
                    const reader = new FileReader();
                    reader.onload = () => setPastedIcsRaw(String(reader.result || ''));
                    reader.readAsText(f);
                    e.target.value = '';
                  }}
                />
              </label>

              <textarea
                rows={3}
                value={pastedIcsRaw}
                onChange={(e) => setPastedIcsRaw(e.target.value)}
                placeholder="Or paste BEGIN:VCALENDAR ... END:VCALENDAR text here..."
                className="fh-input w-full text-xs font-mono"
              />

              <button
                type="button"
                disabled={!pastedIcsRaw.includes('BEGIN:VEVENT')}
                onClick={() => {
                  const events = parseIcsCalendarEvents(pastedIcsRaw);
                  if (events.length === 0) return;
                  onApplySyncedState((prev) => {
                    const { merged } = mergeImportedMilestones(prev.milestones, events);
                    return { ...prev, milestones: merged };
                  }, `Imported ${events.length} Google Calendar (.ics) event${events.length === 1 ? '' : 's'}`);
                  setPastedIcsRaw('');
                  onClose();
                }}
                className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-2 text-xs font-extrabold disabled:opacity-40"
              >
                <RefreshCw className="h-3.5 w-3.5" />
                Import .ICS Events to My Schedule
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
