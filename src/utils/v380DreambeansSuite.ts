import {
  CapturedBeanItem,
  DreambeansBridgeState,
  FieldhouseState,
  TabId,
} from '../types';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { evaluateColdExposureProtocol, resolveFieldOpsV370 } from './v370FieldSuite';

export const DREAMBEANS_WEB_URL = 'https://labs.google/dreambeans';
export const DREAMBEANS_PLAY_STORE_URL =
  'https://play.google.com/store/apps/details?id=com.google.android.apps.labs.lotus';
export const DREAMBEANS_ANDROID_PACKAGE = 'com.google.android.apps.labs.lotus';

export const DEFAULT_DREAMBEANS_BRIDGE: DreambeansBridgeState = {
  digestRecipientEmail: 'geisty3@gmail.com',
  lastBrewReadDate: '',
  brewShuffleSeed: 0,
  deckExpanded: true,
  capturedBeans: [],
};

export function resolveDreambeansBridge(
  bridge?: DreambeansBridgeState,
  fallbackEmail?: string | null
): DreambeansBridgeState {
  if (!bridge) {
    return {
      ...DEFAULT_DREAMBEANS_BRIDGE,
      digestRecipientEmail: fallbackEmail || DEFAULT_DREAMBEANS_BRIDGE.digestRecipientEmail,
    };
  }
  return {
    digestRecipientEmail:
      (bridge.digestRecipientEmail || '').trim() ||
      fallbackEmail ||
      DEFAULT_DREAMBEANS_BRIDGE.digestRecipientEmail,
    lastBrewReadDate: bridge.lastBrewReadDate || '',
    brewShuffleSeed: typeof bridge.brewShuffleSeed === 'number' ? bridge.brewShuffleSeed : 0,
    deckExpanded: typeof bridge.deckExpanded === 'boolean' ? bridge.deckExpanded : true,
    capturedBeans: Array.isArray(bridge.capturedBeans) ? bridge.capturedBeans : [],
  };
}

export interface MorningScoutingBeanCard {
  id: string;
  beanNumber: 1 | 2 | 3;
  tag: string;
  title: string;
  story: string;
  imageSrc: string;
  ctaLabel: string;
  targetTab: TabId;
  targetUnitId?: string;
}

function computeDaysBetweenIso(olderIso: string, newerIso: string): number {
  const [y1, m1, d1] = olderIso.split('-').map(Number);
  const [y2, m2, d2] = newerIso.split('-').map(Number);
  const u1 = Date.UTC(y1 || 2026, (m1 || 1) - 1, d1 || 1);
  const u2 = Date.UTC(y2 || 2026, (m2 || 1) - 1, d2 || 1);
  return Math.max(0, Math.round((u2 - u1) / 86400000));
}

/**
 * Generates a calm, finite 3-Bean Morning Coffee Deck from real Fieldhouse state
 * (zero endless scroll, zero youth PII, deterministic per day + shuffle seed).
 */
export function brewMorningScoutingBeans(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): MorningScoutingBeanCard[] {
  const bridge = resolveDreambeansBridge(state.dreambeansBridge);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const dayHash =
    todayIso
      .split('-')
      .reduce((acc, part) => acc * 31 + (Number(part) || 0), 7) + bridge.brewShuffleSeed;

  // BEAN 1: Unit Commissioner Relationship & 2027 Cutover Bean
  const unitWithAge = state.units.map((u) => {
    const latest = state.contacts
      .filter((c) => c.unitId === u.id)
      .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];
    const age = latest ? computeDaysBetweenIso(latest.contactDate, todayIso) : 999;
    return { unit: u, latestDate: latest?.contactDate || null, age };
  });
  const sortedByNeed = [...unitWithAge].sort((a, b) => b.age - a.age);
  const pickIdx = sortedByNeed.length > 0 ? Math.abs(dayHash) % Math.min(2, sortedByNeed.length) : 0;
  const focusUnit = sortedByNeed[pickIdx]?.unit || state.units[0];
  const focusAge = sortedByNeed[pickIdx]?.age ?? 999;
  const leadNames = (focusUnit?.leaders || [])
    .map((l) => l.name.trim())
    .filter(Boolean)
    .slice(0, 2)
    .join(' & ');

  const bean1: MorningScoutingBeanCard = {
    id: 'bean-unit-coaching',
    beanNumber: 1,
    tag: 'Bean 01 · Unit Coaching',
    title: focusUnit
      ? `${focusUnit.name} Check-In & Jan 1 Cutover Spark`
      : '6-Unit Portfolio Morning Check',
    story: focusUnit
      ? `${
          focusAge >= 900
            ? `Ready for your first logged ${focusUnit.name} touchpoint`
            : `${focusAge} days since last logged ${focusUnit.name} contact`
        }${leadNames ? ` (${leadNames})` : ''}. Quick friendly ask: confirm everyone attending January outings cleared the Dec 31 registration grace sunset.`
      : 'Review your 6 Frontier units ahead of the January 1, 2027 registration and GTSS cutover.',
    imageSrc: './images/frontier-ridge.jpg',
    ctaLabel: focusUnit ? `Open ${focusUnit.name}` : 'Open My 6 Units',
    targetTab: 'units',
    targetUnitId: focusUnit?.id,
  };

  // BEAN 2: Frontier District Roundtable & Winter Klondike Bean
  const cold = evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph);
  const rtVenue =
    state.roundtable.location || 'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547';
  const bean2: MorningScoutingBeanCard = {
    id: 'bean-frontier-district',
    beanNumber: 2,
    tag: 'Bean 02 · Frontier District',
    title: `Oley Roundtable & ${cold.windChillF}°F Klondike Trail Prep`,
    story: `Next 2nd Wednesday (${state.roundtable.nextMeetingDate}) meets at ${rtVenue} (6:15 PM Commissioners / 7:00 PM RT). HMSR Klondike wind-chill model currently sits at ${cold.windChillF}°F (${cold.recommendedRotationMinutes}-min warming cycle).`,
    imageSrc: './images/klondike-sled.jpg',
    ctaLabel: 'Open Frontier RT',
    targetTab: 'roundtable',
  };

  // BEAN 3: Troop 377 & 2027 Pocket Policy Spark Bean
  const policyPool = state.policies.length > 0 ? state.policies : [];
  const chosenPolicy =
    policyPool.length > 0 ? policyPool[Math.abs(dayHash) % policyPool.length] : null;
  const activeCampaign =
    state.troopCampaigns.find((c) => c.status === 'Active') || state.troopCampaigns[0];

  const bean3: MorningScoutingBeanCard = {
    id: 'bean-troop377-policy',
    beanNumber: 3,
    tag: 'Bean 03 · Troop 377 & 2027 Rule',
    title: chosenPolicy
      ? chosenPolicy.title
      : activeCampaign?.title || 'Feb 8 Delivery & Winter Outing Prep',
    story: chosenPolicy
      ? `${chosenPolicy.summary} Pair this quick 60-second safety reminder with Troop 377's ${
          activeCampaign ? activeCampaign.keyDateLabel : 'upcoming winter campout shakedown'
        }.`
      : 'Review Feb 8 Krispy Kreme & Giving Bean table shifts and OKPIK cold-weather gear readiness.',
    imageSrc: './images/camp-coffee.jpg',
    ctaLabel: 'Open Troop 377',
    targetTab: 'troop377',
  };

  return [bean1, bean2, bean3];
}

/**
 * Builds an opt-in, zero-PII Scouting context email body for your personal Gmail
 * so Google Dreambeans can synthesize relevant morning stories overnight.
 */
export function buildOutboundDreambeansSignalDigest(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): { subject: string; body: string } {
  const profile = resolveActiveProfile(state.profileOverride);
  const beans = brewMorningScoutingBeans(state, todayIso);
  const upcomingFrontier = state.milestones
    .filter((m) => m.isFrontier && m.date >= todayIso)
    .slice(0, 4)
    .map((m) => `• ${m.date}: ${m.title}${m.location ? ` (${m.location})` : ''}`);

  const activeCamp = state.troopCampaigns.find((c) => c.status === 'Active');

  const subject = `[Dreambeans Scouting Signal] Frontier District & Troop 377 Priorities (${todayIso})`;
  const body = [
    `Personal Scouting Planning Signal for ${profile.name} (${profile.district}, ${profile.council})`,
    `Privacy Guardrail: Adult leadership & aggregate logistics only — zero youth personal data.`,
    ``,
    `1. CURRENT MORNING FOCUS BEANS:`,
    ...beans.map((b) => `• ${b.title}: ${b.story}`),
    ``,
    `2. UPCOMING FRONTIER DISTRICT & TROOP 377 DATES:`,
    ...(upcomingFrontier.length > 0
      ? upcomingFrontier
      : [
          `• ${state.roundtable.nextMeetingDate}: Frontier Commissioners (6:15 PM) & Roundtable (7:00 PM) at ${state.roundtable.location}`,
          `• 2027-01-12: Frontier Activities Committee at Grand Central Taproom, Fleetwood, PA`,
          `• 2027-01-16: 2027 HMSR Scouts BSA Klondike Derby at Hawk Mountain Scout Reservation, Schuylkill Haven, PA`,
          `• 2027-02-08: ${activeCamp?.title || 'Troop 377 Krispy Kreme & Giving Bean Delivery Day'}`,
        ]),
    ``,
    `3. IDEAS TO SURFACE IN TOMORROW'S DREAMBEANS STORIES:`,
    `• Pennsylvania winter trail weather, OKPIK cold-weather layering, and warming-tent logistics near Oley & Schuylkill Haven, PA`,
    `• Volunteer appreciation, collaborative unit coaching questions, and 3-minute campfire Scoutmaster Minute analogies`,
    `• Smooth community coffee & donut pickup table workflows for Sunday morning volunteer crews`,
  ].join('\n');

  return { subject, body };
}

export function buildDreambeansTuningPrompt(): string {
  return [
    'Tune my future Dreambeans stories toward my volunteer Scouting leadership roles in Berks & Schuylkill County, PA:',
    '1) Winter outdoor trail safety, NWS wind-chill prep, and Hawk Mountain / Blue Mountain campcraft.',
    '2) Collaborative volunteer coaching ideas for supporting 6 local Scouting units and monthly Oley Roundtable workshops.',
    '3) Practical event logistics for our Feb 8 Krispy Kreme & Giving Bean coffee fundraiser and memorable 3-minute campfire stories.',
    '(Keep stories focused on adult leadership, outdoor skills, and event ideas — never youth personal info.)',
  ].join(' ');
}

/**
 * Sanitizes incoming shared text from Google Dreambeans / Android Share Sheet / Web Share Target
 * and creates a CapturedBeanItem ready for 1-tap routing into Fieldhouse workflows.
 */
export function createCapturedBeanFromShare(
  rawTitle: string,
  rawText: string,
  rawUrl = '',
  sourceLabel = 'Google Dreambeans Share'
): CapturedBeanItem | null {
  const combinedBody = [rawText.trim(), rawUrl.trim()].filter(Boolean).join('\n').trim();
  const cleanTitle =
    rawTitle.trim() ||
    combinedBody.split(/\r?\n/)[0]?.slice(0, 72).trim() ||
    'Captured Dreambeans Spark';
  const finalBody = (combinedBody || cleanTitle).slice(0, 1800);
  if (!finalBody) return null;

  return {
    id: `bean-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
    title: cleanTitle.slice(0, 96),
    body: finalBody,
    sourceLabel,
    routedTo: 'inbox',
    createdAt: new Date().toISOString(),
  };
}
