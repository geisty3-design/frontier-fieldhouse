import {
  CampMealSlot,
  CeremonyProgramState,
  CeremonySlot,
  CeremonyTypeId,
  CommissaryAisle,
  DistrictDeActionItem,
  EventRadioChannelSlot,
  FieldCommandV360State,
  FrontierUnit,
  FundraiserCashBoxState,
  HmsrBellSlot,
  PatrolCommissaryState,
  UnitContactEntry,
  UnitLeader,
} from '../types';

// ============================================================================
// CLEAN REAL-DATA BASELINE DEFAULTS (ZERO FAKE NUMBERS OR DATES)
// ============================================================================

export const DEFAULT_RADIO_CHANNELS: EventRadioChannelSlot[] = [
  {
    id: 'rad-ch1',
    channelLabel: 'FRS/GMRS Ch 1',
    assignment: 'Event HQ, Mayor Tent & Campmaster Net',
    leadAdult: '',
    checkedIn: false,
  },
  {
    id: 'rad-ch3',
    channelLabel: 'FRS/GMRS Ch 3',
    assignment: 'First-Aid Triage, Health Officer & Warming Tent',
    leadAdult: '',
    checkedIn: false,
  },
  {
    id: 'rad-ch5',
    channelLabel: 'FRS/GMRS Ch 5',
    assignment: 'Trail Stations & Sled Inspection Dispatch',
    leadAdult: '',
    checkedIn: false,
  },
  {
    id: 'rad-ch7',
    channelLabel: 'FRS/GMRS Ch 7',
    assignment: 'Parking, Trailer Staging & Check-In Gate',
    leadAdult: '',
    checkedIn: false,
  },
];

export const DEFAULT_CASH_BOX: FundraiserCashBoxState = {
  startingFloatDollars: 0,
  donutPricePerDozen: 14,
  coffeePricePerBag: 15,
  extraDozensLoaded: 0,
  extraDozensSold: 0,
  extraBagsLoaded: 0,
  extraBagsSold: 0,
  cashCollectedDollars: 0,
  digitalVenmoChecksDollars: 0,
  supplyReceiptsDollars: 0,
  treasurerNote: '',
};

export const DEFAULT_CAMP_MEALS: CampMealSlot[] = [
  { id: 'meal-fri', mealLabel: 'Fri Cracker Barrel', menuPlan: '', leadPatrol: 'Raven Patrol' },
  { id: 'meal-sat-b', mealLabel: 'Sat Breakfast', menuPlan: '', leadPatrol: 'Timberwolf Patrol' },
  { id: 'meal-sat-l', mealLabel: 'Sat Trail Lunch', menuPlan: '', leadPatrol: 'Hawk Patrol' },
  { id: 'meal-sat-d', mealLabel: 'Sat Camp Dinner', menuPlan: '', leadPatrol: 'Cobra Patrol' },
  { id: 'meal-sun-b', mealLabel: 'Sun Quick Trail Breakfast', menuPlan: '', leadPatrol: 'All Patrols' },
];

export const DEFAULT_COMMISSARY: PatrolCommissaryState = {
  meals: DEFAULT_CAMP_MEALS,
  patrolDietaryFlags: {},
  threeTubSanitizeReady: false,
  coldChainUnder40Ready: false,
  groceryItems: [],
};

export const DEFAULT_HMSR_BELLS: HmsrBellSlot[] = [
  { id: 'bell-0700', time24: '07:00', label: 'Reveille & Morning Wash', locationNote: 'Campsites' },
  { id: 'bell-0740', time24: '07:40', label: 'Waiters Call', locationNote: 'Main Dining Hall' },
  { id: 'bell-0750', time24: '07:50', label: 'Morning Colors & Assembly', locationNote: 'Parade Field' },
  { id: 'bell-0800', time24: '08:00', label: 'Breakfast', locationNote: 'Main Dining Hall' },
  { id: 'bell-0900', time24: '09:00', label: 'Morning Program Block 1', locationNote: 'Program Areas' },
  { id: 'bell-1000', time24: '10:00', label: 'Morning Program Block 2', locationNote: 'Program Areas' },
  { id: 'bell-1100', time24: '11:00', label: 'Morning Program Block 3', locationNote: 'Program Areas' },
  { id: 'bell-1215', time24: '12:15', label: 'Lunch', locationNote: 'Main Dining Hall' },
  { id: 'bell-1300', time24: '13:00', label: 'Siesta & Leaders Roundtable', locationNote: 'Campsite / Admin' },
  { id: 'bell-1400', time24: '14:00', label: 'Afternoon Program Block 4', locationNote: 'Program Areas' },
  { id: 'bell-1500', time24: '15:00', label: 'Afternoon Program Block 5', locationNote: 'Program Areas' },
  { id: 'bell-1600', time24: '16:00', label: 'Troop Open Swim, Shoot & Patrol Time', locationNote: 'Pool / Ranges' },
  { id: 'bell-1745', time24: '17:45', label: 'Evening Retreat & Colors', locationNote: 'Parade Field' },
  { id: 'bell-1800', time24: '18:00', label: 'Dinner', locationNote: 'Main Dining Hall' },
  { id: 'bell-1930', time24: '19:30', label: 'Evening Campwide Game / OA Campfire', locationNote: 'Parade / OA Ring' },
  { id: 'bell-2200', time24: '22:00', label: 'Taps & Quiet Hours', locationNote: 'All Campsites' },
];

export function defaultCeremonySlotsFor(type: CeremonyTypeId): CeremonySlot[] {
  if (type === 'Blue & Gold / Crossover') {
    return [
      { id: 'cer-1', title: 'Color Guard Opening, Pledge & Scout Oath/Law', presenterRole: 'AOL Den & Welcoming Troop', minutes: 5 },
      { id: 'cer-2', title: 'Cubmaster Welcome & Year-in-Review Highlights', presenterRole: 'Cubmaster & Committee Chair', minutes: 7 },
      { id: 'cer-3', title: 'Arrow of Light Recognition & Parent Pinning', presenterRole: 'AOL Den Leader', minutes: 10 },
      { id: 'cer-4', title: 'Bridging Ceremony & Troop Neckerchief Welcome', presenterRole: 'Troop SPL & Scoutmaster', minutes: 12 },
      { id: 'cer-5', title: 'Commissioner Congratulations & Retiring Colors', presenterRole: 'Unit Commissioner & Color Guard', minutes: 5 },
    ];
  }
  return [
    { id: 'cer-1', title: 'Color Guard Opening, Scout Oath & Law Candle Lighting', presenterRole: 'SPL & Color Guard Patrol', minutes: 6 },
    { id: 'cer-2', title: 'Scout, Tenderfoot, Second Class & First Class Recognitions', presenterRole: 'SPL & ASMs', minutes: 12 },
    { id: 'cer-3', title: 'Star, Life & Special Outdoor Award Presentations', presenterRole: 'Scoutmaster & Committee', minutes: 10 },
    { id: 'cer-4', title: 'Upcoming Campouts, Fundraiser & 2027 HMSR Preview', presenterRole: 'Special Events Chair & PLC', minutes: 7 },
    { id: 'cer-5', title: 'Scoutmaster Minute, Retiring Colors & Fellowship', presenterRole: 'Scoutmaster / ASM & Color Guard', minutes: 6 },
  ];
}

export const CEREMONY_GEAR_CHECKLIST: { id: string; label: string }[] = [
  { id: 'cg-flags', label: 'U.S. Flag, Troop/Pack Flag, Stands & Color Guard Sashes' },
  { id: 'cg-candles', label: 'Scout Oath/Law Candle Log or LED Ceremonial Lanterns' },
  { id: 'cg-packets', label: 'Rank Patches, Pocket Cards & Parent Pins Sorted by Patrol (Zero PII Posted)' },
  { id: 'cg-bridge', label: 'Crossover Wooden Bridge / Troop Neckerchiefs & Slides (if Bridging)' },
  { id: 'cg-programs', label: 'Printed 1-Page Ceremony Run-of-Show & Refreshment Table Setup' },
];

export const DEFAULT_CEREMONY_PROGRAM: CeremonyProgramState = {
  ceremonyTitle: 'Troop 377 Seasonal Court of Honor',
  ceremonyType: 'Court of Honor',
  slots: defaultCeremonySlotsFor('Court of Honor'),
  checkedGearIds: {},
};

export const DEFAULT_FIELD_COMMAND_V360: FieldCommandV360State = {
  rtAttendingUnitIds: [],
  deActionQueue: [],
  radioChannels: DEFAULT_RADIO_CHANNELS,
  shortTermCampChecks: {},
  cashBox: DEFAULT_CASH_BOX,
  commissary: DEFAULT_COMMISSARY,
  hmsrBells: DEFAULT_HMSR_BELLS,
  ceremony: DEFAULT_CEREMONY_PROGRAM,
};

export function ensureFieldCommandV360(raw?: FieldCommandV360State | null): FieldCommandV360State {
  if (!raw) return DEFAULT_FIELD_COMMAND_V360;
  return {
    rtAttendingUnitIds: Array.isArray(raw.rtAttendingUnitIds) ? raw.rtAttendingUnitIds : [],
    deActionQueue: Array.isArray(raw.deActionQueue) ? raw.deActionQueue : [],
    radioChannels:
      Array.isArray(raw.radioChannels) && raw.radioChannels.length > 0
        ? raw.radioChannels
        : DEFAULT_RADIO_CHANNELS,
    shortTermCampChecks: raw.shortTermCampChecks || {},
    cashBox: { ...DEFAULT_CASH_BOX, ...(raw.cashBox || {}) },
    commissary: {
      ...DEFAULT_COMMISSARY,
      ...(raw.commissary || {}),
      meals:
        Array.isArray(raw.commissary?.meals) && raw.commissary.meals.length > 0
          ? raw.commissary.meals
          : DEFAULT_CAMP_MEALS,
      patrolDietaryFlags: raw.commissary?.patrolDietaryFlags || {},
      groceryItems: Array.isArray(raw.commissary?.groceryItems)
        ? raw.commissary.groceryItems
        : [],
    },
    hmsrBells:
      Array.isArray(raw.hmsrBells) && raw.hmsrBells.length > 0
        ? raw.hmsrBells
        : DEFAULT_HMSR_BELLS,
    ceremony: {
      ...DEFAULT_CEREMONY_PROGRAM,
      ...(raw.ceremony || {}),
      slots:
        Array.isArray(raw.ceremony?.slots) && raw.ceremony.slots.length > 0
          ? raw.ceremony.slots
          : defaultCeremonySlotsFor(raw.ceremony?.ceremonyType || 'Court of Honor'),
      checkedGearIds: raw.ceremony?.checkedGearIds || {},
    },
  };
}

// ============================================================================
// 1. MY.SCOUTING CSV ROSTER & TRAINING IMPORTER (ADULT-ONLY / STRIPS YOUTH PII)
// ============================================================================

export interface MyScoutingCsvImportResult {
  updatedUnits: FrontierUnit[];
  adultsImportedOrUpdated: number;
  youthRowsCountedAndStripped: number;
  unitsTouched: string[];
}

function splitCsvRow(line: string): string[] {
  const out: string[] = [];
  let cur = '';
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (ch === '"') {
      if (inQuotes && line[i + 1] === '"') {
        cur += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === ',' && !inQuotes) {
      out.push(cur.trim());
      cur = '';
    } else {
      cur += ch;
    }
  }
  out.push(cur.trim());
  return out;
}

export function normalizeCsvDateToIso(raw: string): string {
  const trimmed = (raw || '').trim();
  if (!trimmed) return '';
  if (/^\d{4}-\d{2}-\d{2}/.test(trimmed)) return trimmed.slice(0, 10);
  const slash = trimmed.match(/^(\d{1,2})[/-](\d{1,2})[/-](\d{2,4})/);
  if (slash) {
    const mm = slash[1].padStart(2, '0');
    const dd = slash[2].padStart(2, '0');
    const yr = slash[3].length === 2 ? `20${slash[3]}` : slash[3];
    return `${yr}-${mm}-${dd}`;
  }
  return '';
}

function matchUnitIdFromCsvFields(unitText: string): string | null {
  const norm = (unitText || '').toLowerCase();
  if (!norm) return null;
  const isPack = norm.includes('pack') || /\bp[-\s]?0?(307|333|358|585)\b/.test(norm);
  const isTroop = norm.includes('troop') || /\bt[-\s]?0?(358|585)\b/.test(norm);
  if (norm.includes('307')) return 'pack-307';
  if (norm.includes('333')) return 'pack-333';
  if (norm.includes('358')) return isTroop && !isPack ? 'troop-358' : isPack ? 'pack-358' : null;
  if (norm.includes('585')) return isTroop && !isPack ? 'troop-585' : isPack ? 'pack-585' : null;
  return null;
}

export function parseMyScoutingCsvToUnits(
  csvText: string,
  existingUnits: FrontierUnit[],
  todayIso: string = new Date().toISOString().slice(0, 10)
): MyScoutingCsvImportResult {
  const lines = (csvText || '')
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .split('\n')
    .map((l) => l.trim())
    .filter(Boolean);

  if (lines.length < 2) {
    return {
      updatedUnits: existingUnits,
      adultsImportedOrUpdated: 0,
      youthRowsCountedAndStripped: 0,
      unitsTouched: [],
    };
  }

  // Locate header row (some my.scouting exports have 1-3 report title lines above headers)
  let headerIdx = 0;
  for (let i = 0; i < Math.min(8, lines.length); i++) {
    const low = lines[i].toLowerCase();
    if (
      (low.includes('unit') || low.includes('organization') || low.includes('position')) &&
      (low.includes('name') || low.includes('member') || low.includes('ypt') || low.includes('trained'))
    ) {
      headerIdx = i;
      break;
    }
  }

  const headers = splitCsvRow(lines[headerIdx]).map((h) => h.toLowerCase().trim());
  const findCol = (patterns: RegExp[]): number =>
    headers.findIndex((h) => patterns.some((rx) => rx.test(h)));

  const colUnit = findCol([/^unit/, /organization/, /org\s*name/, /program/]);
  const colUnitType = findCol([/unit\s*type/, /program\s*type/]);
  const colMemberType = findCol([/member\s*type/, /youth\s*\/?\s*adult/, /participant/, /^type$/]);
  const colAge = findCol([/^age$/]);
  const colRole = findCol([/position/, /^role$/, /registration\s*position/]);
  const colFullName = findCol([/full\s*name/, /member\s*name/, /leader\s*name/, /^name$/]);
  const colFirst = findCol([/first\s*name/, /^first$/]);
  const colLast = findCol([/last\s*name/, /^last$/]);
  const colYptExp = findCol([/ypt.*exp/, /safeguard.*exp/, /youth\s*protection.*exp/, /ypt\s*expiration/]);
  const colYptStatus = findCol([/ypt\s*status/, /ypt\s*current/, /safeguard.*status/]);
  const colTrained = findCol([/position\s*trained/, /^trained$/, /is\s*trained/]);
  const colWeather = findCol([/hazardous\s*weather/, /sco[_\s-]?800/, /weather\s*trained/]);
  const colEmail = findCol([/email/]);
  const colPhone = findCol([/phone/, /mobile/, /cell/]);
  const colCharterExp = findCol([/charter.*exp/, /unit.*exp/, /renewal\s*date/]);

  const unitClones = new Map<string, FrontierUnit>(
    existingUnits.map((u) => [
      u.id,
      {
        ...u,
        leaders: u.leaders.map((l) => ({ ...l })),
      },
    ])
  );
  const youthCountsByUnit = new Map<string, number>();
  const touchedSet = new Set<string>();
  let adultsCount = 0;
  let youthStripped = 0;

  for (let r = headerIdx + 1; r < lines.length; r++) {
    const cols = splitCsvRow(lines[r]);
    if (cols.length < 2) continue;

    const unitText = [
      colUnitType >= 0 ? cols[colUnitType] : '',
      colUnit >= 0 ? cols[colUnit] : cols[0],
    ]
      .filter(Boolean)
      .join(' ');
    const unitId = matchUnitIdFromCsvFields(unitText);
    if (!unitId) continue;

    const memberTypeVal = (colMemberType >= 0 ? cols[colMemberType] : '').toLowerCase();
    const roleVal = (colRole >= 0 ? cols[colRole] : '').trim();
    const roleLow = roleVal.toLowerCase();
    const ageNum = colAge >= 0 ? parseInt(cols[colAge] || '', 10) : NaN;

    const isYouthRow =
      memberTypeVal.includes('youth') ||
      roleLow === 'youth member' ||
      roleLow === 'cub scout' ||
      roleLow === 'scouts bsa youth' ||
      (!Number.isNaN(ageNum) && ageNum > 0 && ageNum < 18);

    // STRICT PRIVACY FIREWALL: Never read or store youth names, emails, or phones
    if (isYouthRow) {
      youthStripped += 1;
      youthCountsByUnit.set(unitId, (youthCountsByUnit.get(unitId) || 0) + 1);
      touchedSet.add(unitId);
      continue;
    }

    const rawName =
      colFullName >= 0 && cols[colFullName]
        ? cols[colFullName].trim()
        : [colFirst >= 0 ? cols[colFirst] : '', colLast >= 0 ? cols[colLast] : '']
            .map((s) => (s || '').trim())
            .filter(Boolean)
            .join(' ');
    if (!rawName) continue;

    const unitObj = unitClones.get(unitId);
    if (!unitObj) continue;

    const yptExp = colYptExp >= 0 ? normalizeCsvDateToIso(cols[colYptExp]) : '';
    const yptStatusRaw = (colYptStatus >= 0 ? cols[colYptStatus] : '').toLowerCase();
    const yptCurrent = yptExp
      ? yptExp >= todayIso
      : yptStatusRaw
        ? yptStatusRaw.includes('yes') || yptStatusRaw.includes('current') || yptStatusRaw.includes('valid')
        : true;

    const trainedRaw = (colTrained >= 0 ? cols[colTrained] : '').toLowerCase();
    const posTrained = trainedRaw
      ? trainedRaw.includes('yes') || trainedRaw === 'y' || trainedRaw.includes('true') || trainedRaw.includes('trained')
      : undefined;

    const weatherRaw = (colWeather >= 0 ? cols[colWeather] : '').toLowerCase();
    const weatherTrained = weatherRaw
      ? weatherRaw.includes('yes') || weatherRaw === 'y' || weatherRaw.includes('current')
      : undefined;

    const emailVal = colEmail >= 0 ? (cols[colEmail] || '').trim() : '';
    const phoneVal = colPhone >= 0 ? (cols[colPhone] || '').trim() : '';
    const charterExp = colCharterExp >= 0 ? normalizeCsvDateToIso(cols[colCharterExp]) : '';
    if (charterExp) {
      unitObj.charterExpiresOn = charterExp;
    }

    if (
      roleLow.includes('chartered organization rep') ||
      roleLow === 'cor' ||
      roleLow.includes('charter rep')
    ) {
      unitObj.corName = rawName;
    }

    // Match existing leader by name or unassigned matching role slot
    const normName = rawName.toLowerCase();
    let existingIdx = unitObj.leaders.findIndex(
      (l) => l.name.trim().toLowerCase() === normName
    );
    if (existingIdx < 0 && roleVal) {
      existingIdx = unitObj.leaders.findIndex(
        (l) =>
          !l.name.trim() &&
          ((roleLow.includes('cubmaster') && l.role.toLowerCase().includes('cubmaster')) ||
            (roleLow.includes('scoutmaster') &&
              !roleLow.includes('assistant') &&
              l.role.toLowerCase().includes('scoutmaster')) ||
            (roleLow.includes('committee chair') &&
              l.role.toLowerCase().includes('committee chair')))
      );
    }

    if (existingIdx >= 0) {
      const target = unitObj.leaders[existingIdx];
      unitObj.leaders[existingIdx] = {
        ...target,
        name: rawName,
        role: roleVal || target.role,
        phone: phoneVal || target.phone,
        email: emailVal || target.email,
        yptExpiresOn: yptExp || target.yptExpiresOn,
        yptCurrent,
        positionTrained: posTrained !== undefined ? posTrained : target.positionTrained,
        hazardousWeatherTrained:
          weatherTrained !== undefined ? weatherTrained : target.hazardousWeatherTrained,
      };
    } else {
      unitObj.leaders.push({
        id: `ldr-${unitId}-${Date.now()}-${adultsCount}`,
        role: roleVal || 'Unit Leader',
        name: rawName,
        contactNote: 'Imported from my.scouting CSV',
        phone: phoneVal || undefined,
        email: emailVal || undefined,
        yptExpiresOn: yptExp || undefined,
        yptCurrent,
        positionTrained: posTrained !== undefined ? posTrained : true,
        hazardousWeatherTrained: weatherTrained || false,
      });
    }

    unitObj.updatedAt = new Date().toISOString();
    touchedSet.add(unitId);
    adultsCount += 1;
  }

  for (const [unitId, youthCnt] of youthCountsByUnit.entries()) {
    const unitObj = unitClones.get(unitId);
    if (unitObj && youthCnt > 0) {
      unitObj.youthMemberCount = youthCnt;
      unitObj.updatedAt = new Date().toISOString();
    }
  }

  return {
    updatedUnits: existingUnits.map((u) => unitClones.get(u.id) || u),
    adultsImportedOrUpdated: adultsCount,
    youthRowsCountedAndStripped: youthStripped,
    unitsTouched: Array.from(touchedSet),
  };
}

// ============================================================================
// 2. ADULT LEADER CALL / SMS / EMAIL DOCK & FOLLOW-UPS DUE INBOX
// ============================================================================

export function buildAdultLeaderOutreachDraft(
  unit: FrontierUnit,
  leader: UnitLeader,
  commissionerName: string
): {
  telHref: string | null;
  smsHref: string | null;
  mailtoHref: string | null;
  messageBody: string;
} {
  const firstName = leader.name.trim().split(/\s+/)[0] || 'there';
  const messageBody = `Hi ${firstName} — checking in as your Frontier Unit Commissioner for ${unit.name}. Hope your program week is going smoothly! Let me know if you'd like me to swing by an upcoming meeting or help with anything from District Roundtable. — ${commissionerName}`;
  const cleanPhone = (leader.phone || '').replace(/[^\d+]/g, '');
  const cleanEmail = (leader.email || '').trim();
  const subject = `${unit.name} — Frontier Commissioner Check-In`;

  return {
    telHref: cleanPhone ? `tel:${cleanPhone}` : null,
    smsHref: cleanPhone ? `sms:${cleanPhone}?body=${encodeURIComponent(messageBody)}` : null,
    mailtoHref: cleanEmail
      ? `mailto:${cleanEmail}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(messageBody)}`
      : null,
    messageBody,
  };
}

export function getOpenFollowUpContacts(contacts: UnitContactEntry[]): UnitContactEntry[] {
  return contacts
    .filter((c) => Boolean(c.followUpAction?.trim()) && !c.followUpCompleted)
    .slice()
    .sort((a, b) => {
      const da = a.followUpDueDate?.trim() || '9999-12-31';
      const db = b.followUpDueDate?.trim() || '9999-12-31';
      return da.localeCompare(db);
    });
}

// ============================================================================
// 3. 60-DAY UNIT RENEWAL & KEY-3 SAFEGUARDING/YPT EXPIRATION RADAR
// ============================================================================

export interface ExpirationRadarAlert {
  id: string;
  unitId: string;
  unitName: string;
  kind: 'Unit Renewal' | 'Adult SAFEguarding/YPT';
  subjectLabel: string;
  expiresOn: string;
  daysRemaining: number;
  severity: 'expired' | 'critical-30d' | 'warning-60d';
  reminderText: string;
  smsPhone?: string;
}

function daysBetweenIso(todayIso: string, targetIso: string): number | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(targetIso)) return null;
  const [y1, m1, d1] = todayIso.split('-').map(Number);
  const [y2, m2, d2] = targetIso.split('-').map(Number);
  const u1 = Date.UTC(y1, m1 - 1, d1);
  const u2 = Date.UTC(y2, m2 - 1, d2);
  return Math.round((u2 - u1) / 86400000);
}

export function computeExpirationRadarAlerts(
  units: FrontierUnit[],
  commissionerName: string,
  todayIso: string = new Date().toISOString().slice(0, 10)
): ExpirationRadarAlert[] {
  const alerts: ExpirationRadarAlert[] = [];

  for (const unit of units) {
    if (unit.charterExpiresOn?.trim()) {
      const days = daysBetweenIso(todayIso, unit.charterExpiresOn.trim());
      if (days !== null && days <= 60) {
        const severity = days < 0 ? 'expired' : days <= 30 ? 'critical-30d' : 'warning-60d';
        alerts.push({
          id: `exp-unit-${unit.id}`,
          unitId: unit.id,
          unitName: unit.name,
          kind: 'Unit Renewal',
          subjectLabel: `${unit.name} Charter / Unit Renewal`,
          expiresOn: unit.charterExpiresOn.trim(),
          daysRemaining: days,
          severity,
          reminderText: `Hi ${unit.name} Key-3 — friendly heads-up that ${unit.name}'s unit renewal target (${unit.charterExpiresOn.trim()}) is ${days < 0 ? `${Math.abs(days)} days past due` : `${days} days out`}. With 2027 zero-grace-period rules in effect, let me know if I can help review your my.scouting renewal queue! — ${commissionerName}`,
        });
      }
    }

    for (const ldr of unit.leaders) {
      if (!ldr.name?.trim() || !ldr.yptExpiresOn?.trim()) continue;
      const days = daysBetweenIso(todayIso, ldr.yptExpiresOn.trim());
      if (days !== null && days <= 60) {
        const severity = days < 0 ? 'expired' : days <= 30 ? 'critical-30d' : 'warning-60d';
        const first = ldr.name.trim().split(/\s+/)[0] || ldr.name.trim();
        alerts.push({
          id: `exp-ypt-${unit.id}-${ldr.id}`,
          unitId: unit.id,
          unitName: unit.name,
          kind: 'Adult SAFEguarding/YPT',
          subjectLabel: `${ldr.name.trim()} (${ldr.role})`,
          expiresOn: ldr.yptExpiresOn.trim(),
          daysRemaining: days,
          severity,
          smsPhone: ldr.phone,
          reminderText: `Hi ${first} — quick heads-up that your Scouting America SAFEguarding / YPT certification for ${unit.name} ${days < 0 ? `expired on ${ldr.yptExpiresOn.trim()}` : `comes due on ${ldr.yptExpiresOn.trim()} (${days} days)`}. Renewing early at my.scouting.org keeps your active adult registration uninterrupted! — ${commissionerName}`,
        });
      }
    }
  }

  return alerts.sort((a, b) => a.daysRemaining - b.daysRemaining);
}

// ============================================================================
// 4. ROUNDTABLE UNIT ROLL-CALL BATCH LOGGER & DE ACTION QUEUE
// ============================================================================

export function buildRoundtableRollCallContacts(
  units: FrontierUnit[],
  attendingUnitIds: string[],
  existingContacts: UnitContactEntry[],
  meetingDateIso: string,
  workshopTopic: string
): UnitContactEntry[] {
  const dateStr = /^\d{4}-\d{2}-\d{2}$/.test(meetingDateIso)
    ? meetingDateIso
    : new Date().toISOString().slice(0, 10);
  const nowIso = new Date().toISOString();
  const created: UnitContactEntry[] = [];

  for (const unitId of attendingUnitIds) {
    const unit = units.find((u) => u.id === unitId);
    if (!unit) continue;
    const alreadyLogged = existingContacts.some(
      (c) =>
        c.unitId === unitId &&
        c.contactDate === dateStr &&
        c.contactFormat === 'District Event'
    );
    if (alreadyLogged) continue;

    const namedKey3 = unit.leaders
      .map((l) => l.name.trim())
      .filter(Boolean)
      .slice(0, 2)
      .join(', ');

    created.push({
      id: `cnt-rt-${unitId}-${dateStr}`,
      unitId: unit.id,
      unitName: unit.name,
      contactDate: dateStr,
      contactFormat: 'District Event',
      leadersSpokenWith: namedKey3 || `${unit.name} Roundtable Representative`,
      strengthsObserved: `Unit represented at Frontier District 2nd Wednesday Roundtable (${workshopTopic || 'Monthly Program Breakout'}).`,
      collaborativeGoals:
        'Shared Frontier District program announcements, seasonal activity dates, and 2027 renewal/policy updates.',
      followUpAction: '',
      followUpDueDate: '',
      followUpCompleted: false,
      syncedToMyScouting: false,
      createdAt: nowIso,
      updatedAt: nowIso,
    });
  }

  return created;
}

export function formatDeActionQueueText(
  items: DistrictDeActionItem[],
  attendingUnitNames: string[],
  meetingDateLabel: string
): string {
  const openItems = items.filter((i) => !i.resolved);
  const resolvedItems = items.filter((i) => i.resolved);
  return [
    `FRONTIER DISTRICT ROUNDTABLE — UNIT ROLL-CALL & DE ACTION QUEUE`,
    `Meeting: ${meetingDateLabel || '2nd Wednesday Roundtable'} • Prepared for Andy Rimby & Abby Wertman`,
    `Assigned Units Represented (${attendingUnitNames.length}/6): ${attendingUnitNames.length > 0 ? attendingUnitNames.join(', ') : 'None checked in yet'}`,
    ``,
    `OPEN COUNCIL / DISTRICT FOLLOW-UPS (${openItems.length}):`,
    ...(openItems.length > 0
      ? openItems.map((it, idx) => `${idx + 1}. [${it.unitLabel}] ${it.question}`)
      : ['• No open action items queued.']),
    ...(resolvedItems.length > 0
      ? [
          ``,
          `RESOLVED TONIGHT (${resolvedItems.length}):`,
          ...resolvedItems.map((it) => `✓ [${it.unitLabel}] ${it.question}`),
        ]
      : []),
  ].join('\n');
}

// ============================================================================
// 5. EVENT RADIO PLAN & EARLY 2027 SHORT-TERM CAMP PRE-FLIGHT
// ============================================================================

export const SHORT_TERM_CAMP_PREFLIGHT_ITEMS: {
  id: string;
  label: string;
  citation: string;
}[] = [
  {
    id: 'stc-admin',
    label: 'Certified Short-Term Camp Administrator (STCA) assigned for council/district overnight (1–3 nights)',
    citation: 'Early 2027 GTSS — 5-Year STCA Certificate Rule',
  },
  {
    id: 'stc-twodeep',
    label: 'Activity-wide 21+ two-deep registered leadership verified (excl. MBC-only Code 42)',
    citation: 'Early 2027 GTSS — Leadership Requirements',
  },
  {
    id: 'stc-female',
    label: 'Registered 21+ female adult leader scheduled if female youth attend overnight',
    citation: 'Early 2027 GTSS — Overnight Female Adult Rule',
  },
  {
    id: 'stc-medical',
    label: 'Designated Event Health Officer, First-Aid Triage Tent & locked AHMR Parts A/B binder procedure',
    citation: 'GTSS Medical & Health Record Safeguards',
  },
  {
    id: 'stc-weather',
    label: 'SCO_800 Hazardous Weather current + 30-minute lightning/warming-shelter plan briefed',
    citation: 'GTSS Hazardous Weather & Cold-Weather Safety',
  },
  {
    id: 'stc-prohibited',
    label: 'Prohibited items check: Zero e-scooters, e-bikes, unauthorized fuels, or unsafe sleds',
    citation: 'Early 2027 GTSS — Prohibited Activities',
  },
  {
    id: 'stc-facility',
    label: 'Reservation / Host Facility permit, parking flow & HMC emergency contacts posted at HQ',
    citation: 'Hawk Mountain Council District Operations',
  },
];

export function formatRadioAndPreFlightBrief(
  channels: EventRadioChannelSlot[],
  shortTermChecks: Record<string, boolean>,
  eventTitle: string
): string {
  const readyCount = SHORT_TERM_CAMP_PREFLIGHT_ITEMS.filter((i) => shortTermChecks[i.id]).length;
  return [
    `FRONTIER DISTRICT EVENT — RADIO NET & 2027 GTSS PRE-FLIGHT BRIEF`,
    `Event: ${eventTitle || 'Frontier District Field Event'}`,
    `GTSS Pre-Flight Readiness: ${readyCount}/${SHORT_TERM_CAMP_PREFLIGHT_ITEMS.length} Verified`,
    ``,
    `FRS / GMRS RADIO CHANNEL PLAN:`,
    ...channels.map(
      (c) =>
        `• ${c.channelLabel}: ${c.assignment} — Lead: ${c.leadAdult.trim() || 'TBD'} [${c.checkedIn ? 'ON NET' : 'Pending'}]`
    ),
    ``,
    `2027 GTSS & SHORT-TERM CAMP CHECKLIST:`,
    ...SHORT_TERM_CAMP_PREFLIGHT_ITEMS.map(
      (item) => `${shortTermChecks[item.id] ? '[✓]' : '[ ]'} ${item.label}`
    ),
  ].join('\n');
}

// ============================================================================
// 6. FUNDRAISER CASH BOX, WALK-UP POS & TREASURER RECONCILIATION
// ============================================================================

export function computeFundraiserCashBoxSummary(box: FundraiserCashBoxState) {
  const extraDozensRemaining = Math.max(0, box.extraDozensLoaded - box.extraDozensSold);
  const extraBagsRemaining = Math.max(0, box.extraBagsLoaded - box.extraBagsSold);
  const walkUpComputedSales =
    box.extraDozensSold * box.donutPricePerDozen +
    box.extraBagsSold * box.coffeePricePerBag;
  const expectedCashInBox =
    box.startingFloatDollars + box.cashCollectedDollars - box.supplyReceiptsDollars;
  const grossSalesCollected = box.cashCollectedDollars + box.digitalVenmoChecksDollars;
  const netTreasurerDeposit = grossSalesCollected - box.supplyReceiptsDollars;

  return {
    extraDozensRemaining,
    extraBagsRemaining,
    walkUpComputedSales,
    expectedCashInBox,
    grossSalesCollected,
    netTreasurerDeposit,
  };
}

export function formatTreasurerReconciliationText(
  box: FundraiserCashBoxState,
  campaignTitle: string
): string {
  const s = computeFundraiserCashBoxSummary(box);
  return [
    `TROOP 377 SPECIAL EVENTS — TREASURER CASH BOX & POS RECONCILIATION`,
    `Campaign: ${campaignTitle}`,
    `Generated: ${new Date().toISOString().slice(0, 10)}`,
    ``,
    `EXTRA WALK-UP INVENTORY:`,
    `• Extra Donut Dozens ($${box.donutPricePerDozen}/doz): ${box.extraDozensSold} sold / ${box.extraDozensLoaded} loaded (${s.extraDozensRemaining} left)`,
    `• Extra Giving Bean Bags ($${box.coffeePricePerBag}/bag): ${box.extraBagsSold} sold / ${box.extraBagsLoaded} loaded (${s.extraBagsRemaining} left)`,
    `• Walk-Up Unit Sales Value: $${s.walkUpComputedSales.toFixed(2)}`,
    ``,
    `CASH BOX & DEPOSIT LEDGER:`,
    `• Starting Cash Float: $${box.startingFloatDollars.toFixed(2)}`,
    `• Cash Collected: $${box.cashCollectedDollars.toFixed(2)}`,
    `• Checks / Venmo / Digital Collected: $${box.digitalVenmoChecksDollars.toFixed(2)}`,
    `• Out-of-Pocket Supply Receipts Paid from Cash: -$${box.supplyReceiptsDollars.toFixed(2)}`,
    `• Expected Physical Cash in Box (incl. Float): $${s.expectedCashInBox.toFixed(2)}`,
    `• NET TROOP 377 TREASURER DEPOSIT (Excl. Starting Float): $${s.netTreasurerDeposit.toFixed(2)}`,
    ...(box.treasurerNote.trim() ? [``, `Notes: ${box.treasurerNote.trim()}`] : []),
  ].join('\n');
}

// ============================================================================
// 7. PATROL CAMPOUT MENU, ALLERGY MATRIX (NO YOUTH PII) & GROCERY BUILDER
// ============================================================================

export const PATROL_DIETARY_FLAGS = [
  'Peanut-Free',
  'Tree-Nut-Free',
  'Gluten-Free',
  'Dairy-Free',
  'Vegetarian',
  'Pork-Free',
] as const;

export const COMMISSARY_AISLES: CommissaryAisle[] = [
  'Produce',
  'Cooler & Protein',
  'Dry Goods',
  'Camp Fuel & Paper',
];

export function formatCommissaryShoppingText(
  commissary: PatrolCommissaryState,
  outingName: string
): string {
  const flagLines = Object.entries(commissary.patrolDietaryFlags)
    .filter(([, flags]) => flags && flags.length > 0)
    .map(([patrol, flags]) => `• ${patrol}: ${flags.join(', ')}`);

  const aisleBlocks = COMMISSARY_AISLES.map((aisle) => {
    const items = commissary.groceryItems.filter((g) => g.aisle === aisle);
    if (items.length === 0) return `${aisle.toUpperCase()}:\n  (No items added)`;
    return [
      `${aisle.toUpperCase()}:`,
      ...items.map(
        (i) =>
          `  ${i.checked ? '[✓]' : '[ ]'} ${i.itemLabel}${i.quantityNote ? ` (${i.quantityNote})` : ''}`
      ),
    ].join('\n');
  });

  return [
    `TROOP 377 GRUBMASTER MENU & AISLE-SORTED COMMISSARY SHEET`,
    `Outing: ${outingName || 'Troop 377 Campout'} (Zero Youth PII — Patrol-Level Only)`,
    `Food Safety Pre-Flight: 3-Tub Hot Sanitize [${commissary.threeTubSanitizeReady ? 'READY' : 'CHECK'}] • <40°F Cooler Ice [${commissary.coldChainUnder40Ready ? 'READY' : 'CHECK'}]`,
    ``,
    `WEEKEND MEAL PLAN:`,
    ...commissary.meals.map(
      (m) => `• ${m.mealLabel} (${m.leadPatrol}): ${m.menuPlan.trim() || 'Menu TBD'}`
    ),
    ``,
    `PATROL DIETARY & ALLERGY FLAGS:`,
    ...(flagLines.length > 0 ? flagLines : ['• None flagged on current patrol roster.']),
    ``,
    ...aisleBlocks,
  ].join('\n');
}

// ============================================================================
// 8. ASM SCOUTMASTER CONFERENCE & BOR PROMPT DECK (GTA 8.0.1.2 — EPHEMERAL)
// ============================================================================

export type ScoutsBsaRankId =
  | 'Scout'
  | 'Tenderfoot'
  | 'Second Class'
  | 'First Class'
  | 'Star'
  | 'Life'
  | 'Eagle';

export interface AsmRankConferenceGuide {
  rank: ScoutsBsaRankId;
  gtaFocus: string;
  grandfathering2027Note: string;
  conferencePrompts: string[];
  borPrepPrompts: string[];
}

export const ASM_RANK_CONFERENCE_DECK: AsmRankConferenceGuide[] = [
  {
    rank: 'Scout',
    gtaFocus: 'Welcome, patrol belonging, Scout Oath/Law meaning & youth-led troop basics.',
    grandfathering2027Note: 'GTA 7.0.4.3: Verify whether rank work began before Jan 1, 2027 or under 2027 requirements.',
    conferencePrompts: [
      'Which Patrol did you join, and what has been your favorite part of your first troop meetings or campout?',
      'In your own words, what does "On my honor I will do my best" mean at home or school?',
      'Who in your Patrol (PL, Troop Guide, or buddy) can you go to when you have a question on a campout?',
    ],
    borPrepPrompts: [
      'Note: Scout rank requires a Scoutmaster Conference only (no Board of Review; Eagle Palms also do not require a BOR).',
    ],
  },
  {
    rank: 'Tenderfoot',
    gtaFocus: 'First campouts, buddy system, Patrol spirit, physical fitness growth & basic trail care.',
    grandfathering2027Note: 'GTA 8.0.1.2: Conference is a supportive growth conversation — never a retest of signed-off skills.',
    conferencePrompts: [
      'Tell me about a campout meal or tent setup where your Patrol had to solve a surprise problem together.',
      'Which point of the Scout Law was tested the most on your recent campout?',
      'What personal fitness or outdoor goal are you excited to tackle next toward Second Class?',
    ],
    borPrepPrompts: [
      'How has camping with a Patrol felt different from what you expected when you joined?',
      'Share one Good Turn you did recently without being asked.',
    ],
  },
  {
    rank: 'Second Class',
    gtaFocus: 'Navigation, fire/stove safety, outdoor self-reliance & helping newer Scouts.',
    grandfathering2027Note: 'If Scout began Second Class prior to Jan 1, 2027, they may finish under the requirements in effect when started.',
    conferencePrompts: [
      'Now that you have several campouts under your belt, how do you help younger Scouts feel welcome in your Patrol?',
      'What was the most rewarding outdoor skill (map & compass, cooking, or first aid) you practiced on this rank?',
      'Where would you like to see our PLC take Troop 377 on an upcoming weekend trip?',
    ],
    borPrepPrompts: [
      'Describe a time when the Buddy System or SAFE scouting rules kept an activity smooth and safe.',
      'If you could teach one trail skill to a brand-new Arrow of Light crossover, which would you pick?',
    ],
  },
  {
    rank: 'First Class',
    gtaFocus: 'Full trail self-sufficiency, Patrol Method ownership & transition into servant leadership.',
    grandfathering2027Note: 'Confirm active registration currency (post-Dec 31, 2026 zero-grace-period rule) before BOR scheduling.',
    conferencePrompts: [
      'Reaching First Class means you can take care of yourself and help others in the outdoors — when did you first feel confident on the trail?',
      'Which Troop Position of Responsibility interests you next for Star rank, and what would you like to accomplish in it?',
      'How does your Patrol handle disagreements when everyone is tired or cold on Sunday morning?',
    ],
    borPrepPrompts: [
      'What does "Be Prepared" look like in your life outside of Scouting?',
      'What is one thing Troop 377 does really well, and one thing our youth leaders could improve?',
    ],
  },
  {
    rank: 'Star',
    gtaFocus: 'First Position of Responsibility reflection, service mindset & mentoring First Class trail Scouts.',
    grandfathering2027Note: 'GTA 4.2.3.4: Evaluate that the Scout held the Position of Responsibility and was coached during tenure.',
    conferencePrompts: [
      'Looking back at your Position of Responsibility, what worked well and what would you do differently next term?',
      'Tell me about the service hours you completed — what impact did that project have on the community or camp?',
      'How are you helping newer Scouts in Troop 377 advance toward First Class?',
    ],
    borPrepPrompts: [
      'What did you learn about leading peers versus simply doing a job yourself?',
      'Which points of the Scout Law matter most in a good Patrol Leader or SPL?',
    ],
  },
  {
    rank: 'Life',
    gtaFocus: 'EDGE teaching, deeper Troop leadership, Heart-sign resilience & framing the Eagle journey.',
    grandfathering2027Note: 'Remind Scout that Eagle Project proposal approval must occur before starting project work (GTA 9.0.2.0).',
    conferencePrompts: [
      'Teaching a skill using EDGE often teaches the instructor as much as the learner — how did your EDGE session go?',
      'Life rank wears the heart patch: what keeps you motivated in Scouting as school, sports, and life get busier?',
      'Have you started noticing community organizations or beneficiaries you might explore for an Eagle Scout Service Project?',
    ],
    borPrepPrompts: [
      'How has your understanding of the Scout Oath changed between Tenderfoot and Life?',
      'What legacy do you want your age group of older Scouts to set for Troop 377?',
    ],
  },
  {
    rank: 'Eagle',
    gtaFocus: 'Life purpose, Eagle Service Project leadership reflection, gratitude & continuing service.',
    grandfathering2027Note: 'Verify my.scouting Member ID match, exact requirement dates, and Council Eagle application verification steps.',
    conferencePrompts: [
      'During your Eagle Service Project, what was the toughest leadership pivot you had to make on work day?',
      'Who are the mentors, family members, or fellow Scouts who helped you reach this milestone?',
      'How do you plan to stay connected or give back as an older youth leader or young adult Scouter?',
    ],
    borPrepPrompts: [
      'How did planning and leading volunteers on your Eagle Project stretch your communication skills?',
      'What single experience in Troop 377 shaped you the most?',
    ],
  },
];

// ============================================================================
// 9. HMSR OFFLINE CAMP BELL SCHEDULE & CAMPUS COMPASS BEARING ENGINE
// ============================================================================

export interface HmsrCampusLandmark {
  id: string;
  name: string;
  areaTag: string;
  lat: number;
  lon: number;
}

export const HMSR_CAMPUS_LANDMARKS: HmsrCampusLandmark[] = [
  {
    id: 'hmsr-parade',
    name: 'Parade Field & Campmaster HQ',
    areaTag: 'Central Campus',
    lat: 40.6350,
    lon: -76.0280,
  },
  {
    id: 'hmsr-health',
    name: 'HMSR Health Lodge & First Aid',
    areaTag: 'Medical / Admin',
    lat: 40.6357,
    lon: -76.0271,
  },
  {
    id: 'hmsr-dining',
    name: 'Main Dining Hall & Commissary',
    areaTag: 'Central Campus',
    lat: 40.6344,
    lon: -76.0287,
  },
  {
    id: 'hmsr-trading',
    name: 'Trading Post & Quartermaster',
    areaTag: 'Central Campus',
    lat: 40.6348,
    lon: -76.0294,
  },
  {
    id: 'hmsr-aquatics',
    name: 'Pool & Aquatics Program Area',
    areaTag: 'Waterfront / Pool',
    lat: 40.6336,
    lon: -76.0268,
  },
  {
    id: 'hmsr-ranges',
    name: 'Shooting Sports & Archery Ranges',
    areaTag: 'East Ridge',
    lat: 40.6368,
    lon: -76.0249,
  },
  {
    id: 'hmsr-oa-ring',
    name: 'Order of the Arrow Council Ring',
    areaTag: 'Woods Amphitheater',
    lat: 40.6376,
    lon: -76.0305,
  },
];

const CARDINALS_16 = [
  'N', 'NNE', 'NE', 'ENE', 'E', 'ESE', 'SE', 'SSE',
  'S', 'SSW', 'SW', 'WSW', 'W', 'WNW', 'NW', 'NNW',
];

export function computeCompassBearingAndDistance(
  fromLat: number,
  fromLon: number,
  toLat: number,
  toLon: number
): {
  distanceYards: number;
  distanceLabel: string;
  bearingDeg: number;
  cardinal: string;
} {
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const toDeg = (rad: number) => (rad * 180) / Math.PI;
  const R = 6371000; // meters

  const phi1 = toRad(fromLat);
  const phi2 = toRad(toLat);
  const dPhi = toRad(toLat - fromLat);
  const dLam = toRad(toLon - fromLon);

  const a =
    Math.sin(dPhi / 2) * Math.sin(dPhi / 2) +
    Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLam / 2) * Math.sin(dLam / 2);
  const meters = R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  const yards = Math.round(meters * 1.09361);

  const y = Math.sin(dLam) * Math.cos(phi2);
  const x =
    Math.cos(phi1) * Math.sin(phi2) -
    Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLam);
  const bearingDeg = Math.round((toDeg(Math.atan2(y, x)) + 360) % 360);
  const cardinal = CARDINALS_16[Math.round(bearingDeg / 22.5) % 16];
  const miles = meters / 1609.344;
  const distanceLabel = yards < 880 ? `${yards} yd` : `${miles.toFixed(2)} mi`;

  return {
    distanceYards: yards,
    distanceLabel,
    bearingDeg,
    cardinal,
  };
}

function parseTime24ToMinutes(time24: string): number {
  const [hh, mm] = (time24 || '00:00').split(':').map((n) => parseInt(n, 10) || 0);
  return Math.max(0, Math.min(1439, hh * 60 + mm));
}

export function evaluateActiveHmsrBell(
  bells: HmsrBellSlot[],
  nowDate: Date = new Date()
): {
  currentBell: HmsrBellSlot | null;
  nextBell: HmsrBellSlot | null;
  minutesUntilNext: number;
} {
  if (!bells || bells.length === 0) {
    return { currentBell: null, nextBell: null, minutesUntilNext: 0 };
  }
  const sorted = [...bells].sort(
    (a, b) => parseTime24ToMinutes(a.time24) - parseTime24ToMinutes(b.time24)
  );
  const nowMin = nowDate.getHours() * 60 + nowDate.getMinutes();

  let currentBell: HmsrBellSlot | null = sorted[sorted.length - 1];
  let nextBell: HmsrBellSlot = sorted[0];
  let minutesUntilNext = 1440 - nowMin + parseTime24ToMinutes(sorted[0].time24);

  for (let i = 0; i < sorted.length; i++) {
    const slotMin = parseTime24ToMinutes(sorted[i].time24);
    if (slotMin <= nowMin) {
      currentBell = sorted[i];
    } else {
      nextBell = sorted[i];
      minutesUntilNext = slotMin - nowMin;
      break;
    }
  }

  return { currentBell, nextBell, minutesUntilNext };
}

// ============================================================================
// 10. COURT OF HONOR & BLUE-AND-GOLD / CROSSOVER CEREMONY BUILDER
// ============================================================================

export function formatCeremonyProgramText(ceremony: CeremonyProgramState): string {
  const totalMinutes = ceremony.slots.reduce((s, x) => s + (x.minutes || 0), 0);
  const gearReady = CEREMONY_GEAR_CHECKLIST.filter((g) => ceremony.checkedGearIds[g.id]).length;
  return [
    `${ceremony.ceremonyTitle.toUpperCase()} (${ceremony.ceremonyType.toUpperCase()})`,
    `Estimated Runtime: ~${totalMinutes} Minutes • Table & Flag Prep: ${gearReady}/${CEREMONY_GEAR_CHECKLIST.length} Ready`,
    `(Role & Patrol Run-of-Show — Zero Youth PII Stored)`,
    ``,
    `ORDER OF CEREMONY:`,
    ...ceremony.slots.map(
      (slot, idx) =>
        `${idx + 1}. ${slot.title} (${slot.minutes}m) — Lead: ${slot.presenterRole}`
    ),
    ``,
    `CEREMONIAL EQUIPMENT & STAGING:`,
    ...CEREMONY_GEAR_CHECKLIST.map(
      (g) => `${ceremony.checkedGearIds[g.id] ? '[✓]' : '[ ]'} ${g.label}`
    ),
  ].join('\n');
}
