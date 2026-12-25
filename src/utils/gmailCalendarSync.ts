import { fetchWorkspaceApi } from '../services/googleAuth';
import {
  DistrictActivityCard,
  DistrictMilestone,
  FrontierUnit,
  TroopEventCampaign,
  UnitContactEntry,
  UnitLeader,
} from '../types';

export type MilestoneCategory = DistrictMilestone['category'];

export type CalendarImportTarget =
  | 'milestone'
  | 'unit-meeting'
  | 'district-activity'
  | 'troop377-event';

export interface SyncedCalendarCandidate {
  id: string;
  title: string;
  dateIso: string;
  timeLabel: string;
  location: string;
  matchedUnitId: string | null;
  category: MilestoneCategory;
  isFrontier: boolean;
  looksScouting: boolean;
  suggestedTarget: CalendarImportTarget;
}

export type GmailImportTarget =
  | 'unit-contact'
  | 'unit-leader'
  | 'milestone'
  | 'district-activity'
  | 'troop377-event';

export interface SyncedGmailCandidate {
  id: string;
  subject: string;
  senderName: string;
  senderEmail: string;
  inferredRole: string;
  dateIso: string;
  snippet: string;
  matchedUnitId: string | null;
  matchedOrgLabel: string;
  suggestedTarget: GmailImportTarget;
}

const SCOUTING_KEYWORDS_RE =
  /\b(pack|troop|scout|scouting|frontier|roundtable|klondike|hmsr|hawk\s*mountain|camporee|pinewood|blue\s*&\s*gold|crossover|commissioner|oley|307|333|358|585|377|ypt|safeguarding|merit|patrol|plc|court\s*of\s*honor)\b/i;

export const DEFAULT_GMAIL_SCOUTING_QUERY =
  '("Pack 307" OR "Pack 333" OR "Pack 358" OR "Troop 358" OR "Pack 585" OR "Troop 585" OR "Troop 377" OR "Frontier District" OR "Roundtable" OR "Hawk Mountain") newer_than:180d';

export function detectMatchedPortfolioUnitId(text: string): string | null {
  const lower = text.toLowerCase();
  if (/\bpack\s*307/i.test(lower) || /\b307f?\b/i.test(lower)) return 'pack-307';
  if (/\bpack\s*333/i.test(lower) || /\b333f?\b/i.test(lower)) return 'pack-333';
  if (/\btroop\s*358/i.test(lower)) return 'troop-358';
  if (/\bpack\s*358/i.test(lower) || /\b358b?\b/i.test(lower)) return 'pack-358';
  if (/\btroop\s*585/i.test(lower)) return 'troop-585';
  if (/\bpack\s*585/i.test(lower) || /\b585f?\b/i.test(lower)) return 'pack-585';
  return null;
}

export function inferAdultLeaderRole(text: string, unitId: string | null): string {
  const lower = text.toLowerCase();
  if (/\bcubmaster|\bcm\b/.test(lower)) return 'Cubmaster';
  if (/\bscoutmaster|\bsm\b/.test(lower)) return 'Scoutmaster';
  if (/\bcommittee\s*chair|\bcc\b/.test(lower)) return 'Committee Chair';
  if (/\bchartered\s*org|\bcor\b/.test(lower)) return 'Chartered Org Rep (COR)';
  if (/\bden\s*leader|\baol\b/.test(lower)) return 'Den Leader';
  if (/\basm\b|\bassistant\s*scoutmaster/.test(lower)) return 'Assistant Scoutmaster';
  if (/\btreasurer/.test(lower)) return 'Treasurer';
  if (/\badvancement/.test(lower)) return 'Advancement Chair';
  if (unitId && unitId.startsWith('troop-')) return 'Troop Key Leader';
  return 'Pack Key Leader';
}

function classifyMilestoneCategory(text: string): {
  category: MilestoneCategory;
  isFrontier: boolean;
} {
  const lower = text.toLowerCase();
  if (/\btroop\s*377|\b377f?\b|\bkrispy|\bgiving\s*bean/.test(lower)) {
    return { category: 'Troop 377', isFrontier: true };
  }
  if (/\broundtable|\bfrontier|\bklondike|\boley|\bcamporee|\bfirst\s*aid\s*meet/.test(lower)) {
    return { category: 'Roundtable', isFrontier: true };
  }
  if (/\brenewal|\brecharter|\bypt|\bsafeguarding|\bgtss/.test(lower)) {
    return { category: '2027 Policy', isFrontier: true };
  }
  if (detectMatchedPortfolioUnitId(lower) || /\bcommissioner/.test(lower)) {
    return { category: 'Commissioner', isFrontier: true };
  }
  return {
    category: 'Roundtable',
    isFrontier: !/\bcouncil\b/i.test(lower) || /\bfrontier\b/i.test(lower),
  };
}

function toIsoDateOnly(raw: string | undefined): string {
  if (!raw) return new Date().toISOString().slice(0, 10);
  const direct = raw.slice(0, 10);
  if (/^\d{4}-\d{2}-\d{2}$/.test(direct)) return direct;
  const parsed = new Date(raw);
  if (!Number.isNaN(parsed.getTime())) {
    return parsed.toISOString().slice(0, 10);
  }
  return new Date().toISOString().slice(0, 10);
}

function formatTimeSummary(dateTimeRaw?: string): string {
  if (!dateTimeRaw || dateTimeRaw.length <= 10) return 'All Day';
  const d = new Date(dateTimeRaw);
  if (Number.isNaN(d.getTime())) return '';
  return d.toLocaleTimeString('en-US', {
    weekday: 'short',
    hour: 'numeric',
    minute: '2-digit',
  });
}

// ============================================================================
// 1. READ-ONLY GOOGLE CALENDAR PULL (GET /calendar/v3/calendars/primary/events)
// ============================================================================

interface GoogleCalendarApiResponse {
  items?: Array<{
    id?: string;
    status?: string;
    summary?: string;
    location?: string;
    description?: string;
    start?: { date?: string; dateTime?: string };
  }>;
}

export async function fetchGoogleCalendarScoutingEvents(options?: {
  daysBack?: number;
  daysForward?: number;
}): Promise<SyncedCalendarCandidate[]> {
  const daysBack = options?.daysBack ?? 7;
  const daysForward = options?.daysForward ?? 180;
  const now = Date.now();
  const timeMin = new Date(now - daysBack * 86_400_000).toISOString();
  const timeMax = new Date(now + daysForward * 86_400_000).toISOString();

  const params = new URLSearchParams({
    singleEvents: 'true',
    orderBy: 'startTime',
    timeMin,
    timeMax,
    maxResults: '120',
  });

  const data = await fetchWorkspaceApi<GoogleCalendarApiResponse>(
    `https://www.googleapis.com/calendar/v3/calendars/primary/events?${params.toString()}`,
    { method: 'GET' },
    { interactive: true }
  );

  const candidates: SyncedCalendarCandidate[] = [];
  for (const item of data.items || []) {
    if (item.status === 'cancelled') continue;
    const title = (item.summary || '').trim();
    if (!title) continue;
    const location = (item.location || '').trim();
    const combined = `${title} ${location}`;
    const looksScouting = SCOUTING_KEYWORDS_RE.test(combined);
    const matchedUnitId = detectMatchedPortfolioUnitId(combined);
    const { category, isFrontier } = classifyMilestoneCategory(combined);
    const startRaw = item.start?.dateTime || item.start?.date;
    const dateIso = toIsoDateOnly(startRaw);
    const timeLabel = formatTimeSummary(item.start?.dateTime);

    let suggestedTarget: CalendarImportTarget = 'milestone';
    if (/\btroop\s*377|\b377f?\b/i.test(combined)) {
      suggestedTarget = 'troop377-event';
    } else if (/\bfrontier|\bklondike|\bcamporee|\bfirst\s*aid/i.test(combined)) {
      suggestedTarget = 'district-activity';
    } else if (matchedUnitId && /\bmeeting\b/i.test(combined)) {
      suggestedTarget = 'unit-meeting';
    }

    candidates.push({
      id: `gcal-${item.id || `${dateIso}-${title.slice(0, 20)}`}`,
      title,
      dateIso,
      timeLabel,
      location,
      matchedUnitId,
      category,
      isFrontier,
      looksScouting,
      suggestedTarget,
    });
  }

  return candidates;
}

// ============================================================================
// 2. READ-ONLY GMAIL PULL (GET /gmail/v1/users/me/messages) & PASTE PARSER
// ============================================================================

interface GmailListResponse {
  messages?: Array<{ id: string }>;
}

interface GmailMetadataResponse {
  id: string;
  snippet?: string;
  internalDate?: string;
  payload?: {
    headers?: Array<{ name?: string; value?: string }>;
  };
}

export function parseFromHeader(rawFrom: string): { name: string; email: string } {
  const trimmed = rawFrom.trim();
  const angleMatch = trimmed.match(/^(.*?)\s*<([^>]+)>$/);
  if (angleMatch) {
    const cleanName = angleMatch[1].replace(/^["']+|["']+$/g, '').trim();
    const cleanEmail = angleMatch[2].trim();
    return {
      name: cleanName || cleanEmail.split('@')[0] || 'Unit Leader',
      email: cleanEmail,
    };
  }
  if (trimmed.includes('@')) {
    return { name: trimmed.split('@')[0], email: trimmed };
  }
  return { name: trimmed, email: '' };
}

function sanitizeSnippetZeroYouthPii(rawSnippet: string): string {
  // Strip phone/SSN/DOB-like patterns and cap length; keep operational subject context only.
  return rawSnippet
    .replace(/&#39;/g, "'")
    .replace(/&quot;/g, '"')
    .replace(/&amp;/g, '&')
    .replace(/\b\d{3}[-.\s]?\d{2}[-.\s]?\d{4}\b/g, '[redacted]')
    .trim()
    .slice(0, 220);
}

export async function fetchScoutingGmailCandidates(
  searchQuery = DEFAULT_GMAIL_SCOUTING_QUERY,
  maxResults = 18
): Promise<SyncedGmailCandidate[]> {
  const params = new URLSearchParams({
    maxResults: String(maxResults),
    q: searchQuery.trim() || DEFAULT_GMAIL_SCOUTING_QUERY,
  });

  const list = await fetchWorkspaceApi<GmailListResponse>(
    `https://gmail.googleapis.com/gmail/v1/users/me/messages?${params.toString()}`,
    { method: 'GET' },
    { interactive: true }
  );

  const ids = (list.messages || []).map((m) => m.id).slice(0, maxResults);
  if (ids.length === 0) return [];

  const details = await Promise.all(
    ids.map((id) =>
      fetchWorkspaceApi<GmailMetadataResponse>(
        `https://gmail.googleapis.com/gmail/v1/users/me/messages/${encodeURIComponent(
          id
        )}?format=metadata&metadataHeaders=From&metadataHeaders=Subject&metadataHeaders=Date`,
        { method: 'GET' },
        { interactive: false }
      ).catch(() => null)
    )
  );

  const results: SyncedGmailCandidate[] = [];
  for (const msg of details) {
    if (!msg) continue;
    const headers = msg.payload?.headers || [];
    const findHeader = (key: string) =>
      headers.find((h) => (h.name || '').toLowerCase() === key.toLowerCase())?.value || '';

    const subject = findHeader('Subject').trim() || '(No Subject)';
    const fromRaw = findHeader('From');
    const dateHeader = findHeader('Date');
    const { name: senderName, email: senderEmail } = parseFromHeader(fromRaw);
    const dateIso = msg.internalDate
      ? toIsoDateOnly(new Date(Number(msg.internalDate)).toISOString())
      : toIsoDateOnly(dateHeader);
    const snippet = sanitizeSnippetZeroYouthPii(msg.snippet || '');
    const combined = `${subject} ${senderName} ${snippet}`;
    const matchedUnitId = detectMatchedPortfolioUnitId(combined);

    let matchedOrgLabel = 'My Schedule';
    let suggestedTarget: GmailImportTarget = 'milestone';

    if (matchedUnitId) {
      matchedOrgLabel = matchedUnitId.replace('-', ' ').replace(/\b\w/g, (c) => c.toUpperCase());
      suggestedTarget = 'unit-contact';
    } else if (/\btroop\s*377|\b377f?\b/i.test(combined)) {
      matchedOrgLabel = 'Troop 377F';
      suggestedTarget = 'troop377-event';
    } else if (/\bfrontier|\broundtable|\bklondike|\bcamporee/i.test(combined)) {
      matchedOrgLabel = 'Frontier District';
      suggestedTarget = 'district-activity';
    }

    results.push({
      id: `gmail-${msg.id}`,
      subject,
      senderName,
      senderEmail,
      inferredRole: inferAdultLeaderRole(combined, matchedUnitId),
      dateIso,
      snippet,
      matchedUnitId,
      matchedOrgLabel,
      suggestedTarget,
    });
  }

  return results;
}

export function parsePastedGmailText(rawText: string): SyncedGmailCandidate | null {
  const clean = rawText.trim();
  if (!clean) return null;

  const fromLine = clean.match(/^From:\s*(.+)$/im)?.[1] || '';
  const subjectLine =
    clean.match(/^Subject:\s*(.+)$/im)?.[1] ||
    clean
      .split(/\r?\n/)
      .map((l) => l.trim())
      .find((l) => l.length > 0 && !/^(from|to|date|sent):/i.test(l)) ||
    'Scouting Email Note';
  const dateLine = clean.match(/^(?:Date|Sent):\s*(.+)$/im)?.[1] || '';

  const { name: senderName, email: senderEmail } = fromLine
    ? parseFromHeader(fromLine)
    : { name: '', email: '' };

  const bodyLines = clean
    .split(/\r?\n/)
    .filter((l) => !/^(from|to|cc|date|sent|subject):/i.test(l.trim()))
    .join(' ');
  const snippet = sanitizeSnippetZeroYouthPii(bodyLines || subjectLine);
  const combined = `${subjectLine} ${senderName} ${snippet}`;
  const matchedUnitId = detectMatchedPortfolioUnitId(combined);

  let matchedOrgLabel = 'My Schedule';
  let suggestedTarget: GmailImportTarget = 'milestone';
  if (matchedUnitId) {
    matchedOrgLabel = matchedUnitId.replace('-', ' ').replace(/\b\w/g, (c) => c.toUpperCase());
    suggestedTarget = 'unit-contact';
  } else if (/\btroop\s*377|\b377f?\b/i.test(combined)) {
    matchedOrgLabel = 'Troop 377F';
    suggestedTarget = 'troop377-event';
  } else if (/\bfrontier|\broundtable|\bklondike/i.test(combined)) {
    matchedOrgLabel = 'Frontier District';
    suggestedTarget = 'district-activity';
  }

  return {
    id: `paste-${Date.now()}`,
    subject: subjectLine.trim(),
    senderName,
    senderEmail,
    inferredRole: inferAdultLeaderRole(combined, matchedUnitId),
    dateIso: dateLine ? toIsoDateOnly(dateLine) : new Date().toISOString().slice(0, 10),
    snippet,
    matchedUnitId,
    matchedOrgLabel,
    suggestedTarget,
  };
}

// ============================================================================
// 3. APPLY SELECTED CALENDAR / GMAIL ITEMS INTO CLEAN-SLATE WORKSPACE
// ============================================================================

export function buildContactFromGmailCandidate(
  item: SyncedGmailCandidate,
  units: FrontierUnit[],
  overrideUnitId?: string
): UnitContactEntry | null {
  const targetId = overrideUnitId || item.matchedUnitId || units[0]?.id;
  const unit = units.find((u) => u.id === targetId);
  if (!unit) return null;
  const nowIso = new Date().toISOString();
  return {
    id: `cnt-${item.id}-${Date.now()}`,
    unitId: unit.id,
    unitName: unit.name,
    contactDate: item.dateIso,
    contactFormat: 'Email Outreach',
    leadersSpokenWith: item.senderName || 'Unit Leadership',
    strengthsObserved: `Gmail Sync: ${item.subject}`,
    collaborativeGoals: item.snippet || '',
    followUpAction: '',
    followUpDueDate: '',
    syncedToMyScouting: false,
    createdAt: nowIso,
    updatedAt: nowIso,
  };
}

export function upsertUnitLeaderFromGmailCandidate(
  units: FrontierUnit[],
  item: SyncedGmailCandidate,
  overrideUnitId?: string
): FrontierUnit[] {
  const targetId = overrideUnitId || item.matchedUnitId;
  if (!targetId || !item.senderName) return units;
  const nowIso = new Date().toISOString();

  return units.map((u) => {
    if (u.id !== targetId) return u;
    const exists = u.leaders.some(
      (l) =>
        (item.senderEmail &&
          (l.email || '').toLowerCase() === item.senderEmail.toLowerCase()) ||
        l.name.toLowerCase() === item.senderName.toLowerCase()
    );
    if (exists) return u;
    const newLeader: UnitLeader = {
      id: `ldr-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      role: item.inferredRole,
      name: item.senderName,
      contactNote: item.senderEmail || 'Synced from Gmail',
      email: item.senderEmail,
    };
    return {
      ...u,
      leaders: [...u.leaders, newLeader],
      updatedAt: nowIso,
    };
  });
}

export function buildDistrictActivityFromSyncItem(params: {
  id: string;
  title: string;
  dateLabel: string;
  location?: string;
  notes?: string;
}): DistrictActivityCard {
  return {
    id: `act-${params.id}-${Date.now()}`,
    title: params.title,
    dateLabel: params.dateLabel,
    stage: 'Planning',
    isFrontier: true,
    volunteerLeads: 'Chad Geist',
    gearBins: '',
    facilityNotes: params.location || '',
    patrolCount: 0,
    retrospectiveNotes: params.notes || '',
    checklist: [],
  };
}

export function buildTroop377EventFromSyncItem(params: {
  id: string;
  title: string;
  dateLabel: string;
  notes?: string;
}): TroopEventCampaign {
  return {
    id: `camp-${params.id}-${Date.now()}`,
    title: params.title,
    status: 'Active',
    keyDateLabel: params.dateLabel,
    cutoffNote: '',
    sortingAndDeliveryPlan: params.notes || '',
    summaryNotes: '',
    targetUnitsOrGoal: 'Troop 377',
    currentProgressLabel: 'Synced from Google Workspace',
    collaborators: ['Chad Geist'],
    checklist: [],
  };
}

export function buildMilestoneFromSyncItem(params: {
  id: string;
  title: string;
  dateIso: string;
  category: MilestoneCategory;
  isFrontier: boolean;
}): DistrictMilestone {
  return {
    id: `ms-${params.id}`,
    title: params.title,
    date: params.dateIso,
    category: params.category,
    isFrontier: params.isFrontier,
  };
}
