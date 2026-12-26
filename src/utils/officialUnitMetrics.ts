import {
  FrontierUnit,
  OfficialUnitMetrics,
  OfficialUnitMetricsSnapshot,
} from '../types';

export type OfficialUnitMetricKey = keyof OfficialUnitMetrics;

export interface OfficialUnitMetricSpec {
  key: OfficialUnitMetricKey;
  label: string;
  shortLabel: string;
  placeholder: string;
  tooltip: string;
  isRetentionColumn?: boolean;
}

/**
 * Exact 6 official my.scouting Commissioner Tools Unit Metrics columns
 * matching Scouting America's Unit Metrics header bar left-to-right.
 */
export const OFFICIAL_UNIT_METRIC_SPECS: readonly OfficialUnitMetricSpec[] = [
  {
    key: 'training',
    label: 'Training',
    shortLabel: 'Training',
    placeholder: 'e.g. 85%',
    tooltip:
      'Direct-contact / registered adult leaders who have completed position-specific training in my.scouting.',
  },
  {
    key: 'size',
    label: 'Size',
    shortLabel: 'Size',
    placeholder: 'e.g. 24',
    tooltip:
      'Current registered youth membership size (aggregate headcount only — strictly zero youth PII).',
  },
  {
    key: 'growth',
    label: 'Growth',
    shortLabel: 'Growth',
    placeholder: 'e.g. +12%',
    tooltip: 'Net youth membership growth (% or +/- change) reported in my.scouting Unit Metrics.',
  },
  {
    key: 'advancementsLeadership',
    label: 'Advancements / Leadership',
    shortLabel: 'Adv / Ldr',
    placeholder: 'e.g. 72%',
    tooltip:
      'Percentage of youth advancing rank/adventures and active youth leadership / Den Chiefs / PLC.',
  },
  {
    key: 'outdoorSuperActivity',
    label: 'Outdoor / Super Activity',
    shortLabel: 'Outdoor',
    placeholder: 'e.g. Yes / 80%',
    tooltip:
      'Outdoor program & camping participation, Pack overnighter, or Troop annual Super Activity.',
  },
  {
    key: 'retention',
    label: 'Retention',
    shortLabel: 'Retention',
    placeholder: 'e.g. 88%',
    tooltip: 'On-time youth membership retention percentage highlighted in my.scouting Unit Metrics.',
    isRetentionColumn: true,
  },
] as const;

export const EMPTY_OFFICIAL_UNIT_METRICS: OfficialUnitMetrics = {
  training: '',
  size: '',
  growth: '',
  advancementsLeadership: '',
  outdoorSuperActivity: '',
  retention: '',
};

export function resolveUnitMetrics(
  unitOrMetrics?: FrontierUnit | OfficialUnitMetrics | null
): OfficialUnitMetrics {
  if (!unitOrMetrics) return { ...EMPTY_OFFICIAL_UNIT_METRICS };
  const raw: Partial<OfficialUnitMetrics> =
    'id' in unitOrMetrics && 'unitType' in unitOrMetrics
      ? unitOrMetrics.unitMetrics || {}
      : (unitOrMetrics as Partial<OfficialUnitMetrics>);

  return {
    training: (raw.training || '').trim(),
    size: (raw.size || '').trim(),
    growth: (raw.growth || '').trim(),
    advancementsLeadership: (raw.advancementsLeadership || '').trim(),
    outdoorSuperActivity: (raw.outdoorSuperActivity || '').trim(),
    retention: (raw.retention || '').trim(),
  };
}

export function countEnteredUnitMetrics(
  unitOrMetrics?: FrontierUnit | OfficialUnitMetrics | null
): number {
  const m = resolveUnitMetrics(unitOrMetrics);
  return OFFICIAL_UNIT_METRIC_SPECS.filter((s) => m[s.key].length > 0).length;
}

export function formatMetricCell(val: string): string {
  const clean = (val || '').trim();
  return clean.length > 0 ? clean : '—';
}

export function formatCompactUnitMetricsSummary(unit: FrontierUnit): string {
  const m = resolveUnitMetrics(unit);
  const entered = countEnteredUnitMetrics(m);
  if (entered === 0) return 'Metrics: — (0/6)';
  const parts: string[] = [];
  if (m.size) parts.push(`Sz ${m.size}`);
  if (m.training) parts.push(`Trn ${m.training}`);
  if (m.retention) parts.push(`Ret ${m.retention}`);
  if (parts.length === 0) {
    for (const spec of OFFICIAL_UNIT_METRIC_SPECS) {
      if (m[spec.key]) {
        parts.push(`${spec.shortLabel} ${m[spec.key]}`);
        if (parts.length >= 2) break;
      }
    }
  }
  return `${parts.join(' · ')} (${entered}/6)`;
}

export function formatUnitMetricsOneLine(unit: FrontierUnit): string {
  const m = resolveUnitMetrics(unit);
  return [
    `Training ${formatMetricCell(m.training)}`,
    `Size ${formatMetricCell(m.size)}`,
    `Growth ${formatMetricCell(m.growth)}`,
    `Adv/Leadership ${formatMetricCell(m.advancementsLeadership)}`,
    `Outdoor/Super ${formatMetricCell(m.outdoorSuperActivity)}`,
    `Retention ${formatMetricCell(m.retention)}`,
  ].join(' · ');
}

export function formatUnitMetricsBulletLines(unit: FrontierUnit, indent = '   • '): string[] {
  const m = resolveUnitMetrics(unit);
  return [
    `${indent}Training: ${formatMetricCell(m.training)}`,
    `${indent}Size: ${formatMetricCell(m.size)}`,
    `${indent}Growth: ${formatMetricCell(m.growth)}`,
    `${indent}Advancements / Leadership: ${formatMetricCell(m.advancementsLeadership)}`,
    `${indent}Outdoor / Super Activity: ${formatMetricCell(m.outdoorSuperActivity)}`,
    `${indent}Retention: ${formatMetricCell(m.retention)}`,
  ];
}

// ============================================================================
// WAVE 1 ITEM 1: 1-PASTE MY.SCOUTING UNIT METRICS PARSER
// ============================================================================

const HEADER_MATCHERS: Array<{ key: OfficialUnitMetricKey; re: RegExp }> = [
  { key: 'advancementsLeadership', re: /^(advancements?\s*\/?\s*leadership|adv\s*\/\s*ldr|advancement)$/i },
  { key: 'outdoorSuperActivity', re: /^(outdoor\s*\/?\s*super\s*activity|out\s*\/\s*sup|outdoor|super\s*activity)$/i },
  { key: 'training', re: /^(training|trn|trained\s*%?)$/i },
  { key: 'size', re: /^(size|youth\s*size|headcount|members)$/i },
  { key: 'growth', re: /^(growth|grw|net\s*growth)$/i },
  { key: 'retention', re: /^(retention|ret|on-?time\s*retention)$/i },
];

function cleanHeaderToken(raw: string): string {
  return raw
    .replace(/[ⓘℹ]/g, '')
    .replace(/\(\s*i\s*\)/gi, '')
    .replace(/\s+\bi\b$/i, '')
    .replace(/[:\-–—]+$/, '')
    .trim();
}

function matchMetricHeaderKey(raw: string): OfficialUnitMetricKey | null {
  const cleaned = cleanHeaderToken(raw);
  if (!cleaned) return null;
  for (const m of HEADER_MATCHERS) {
    if (m.re.test(cleaned)) return m.key;
  }
  return null;
}

function cleanMetricValueToken(raw: string): string {
  const v = raw.replace(/[ⓘℹ]/g, '').trim();
  if (!v || v === '—' || v === '-' || /^n\/?a$/i.test(v) || /^none$/i.test(v)) return '';
  return v.slice(0, 32);
}

/**
 * Parses a pasted row, table, stacked multi-line block, or labeled list from
 * my.scouting Commissioner Tools into the 6 official Unit Metrics columns.
 */
export function parsePastedMyScoutingMetrics(rawText: string): {
  parsed: OfficialUnitMetrics;
  matchedCount: number;
} {
  const out: OfficialUnitMetrics = { ...EMPTY_OFFICIAL_UNIT_METRICS };
  const trimmed = (rawText || '').trim();
  if (!trimmed) return { parsed: out, matchedCount: 0 };

  // 1. Check inline "Label: Value" or "Label = Value" patterns first
  const inlineRegexes: Array<{ key: OfficialUnitMetricKey; re: RegExp }> = [
    {
      key: 'advancementsLeadership',
      re: /(?:advancements?\s*\/\s*leadership|adv\s*\/\s*ldr)\s*[:=]\s*([^\n|;,·]+)/i,
    },
    {
      key: 'outdoorSuperActivity',
      re: /(?:outdoor\s*\/\s*super\s*activity|out\s*\/\s*sup)\s*[:=]\s*([^\n|;,·]+)/i,
    },
    { key: 'training', re: /\btraining\s*[:=]\s*([^\n|;,·]+)/i },
    { key: 'size', re: /\bsize\s*[:=]\s*([^\n|;,·]+)/i },
    { key: 'growth', re: /\bgrowth\s*[:=]\s*([^\n|;,·]+)/i },
    { key: 'retention', re: /\bretention\s*[:=]\s*([^\n|;,·]+)/i },
  ];

  let inlineMatches = 0;
  for (const item of inlineRegexes) {
    const m = trimmed.match(item.re);
    if (m && m[1]) {
      const cleaned = cleanMetricValueToken(m[1]);
      if (cleaned) {
        out[item.key] = cleaned;
        inlineMatches += 1;
      }
    }
  }
  if (inlineMatches >= 2) {
    return { parsed: out, matchedCount: countEnteredUnitMetrics(out) };
  }

  const lines = trimmed
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .split('\n')
    .map((l) => l.trim())
    .filter((l) => l.length > 0);

  // 2. Stacked multi-line copy from my.scouting DOM (Header line followed by Value line)
  let stackedMatches = 0;
  for (let i = 0; i < lines.length - 1; i++) {
    const key = matchMetricHeaderKey(lines[i]);
    if (key && !matchMetricHeaderKey(lines[i + 1])) {
      const val = cleanMetricValueToken(lines[i + 1]);
      if (val) {
        out[key] = val;
        stackedMatches += 1;
      }
      i += 1;
    }
  }
  if (stackedMatches >= 2) {
    return { parsed: out, matchedCount: countEnteredUnitMetrics(out) };
  }

  // 3. Tab / Pipe / Multi-Space / Comma table rows (with optional header row or leading unit name)
  const splitRow = (line: string): string[] => {
    if (line.includes('\t')) return line.split('\t').map((c) => c.trim());
    if (line.includes('|'))
      return line
        .split('|')
        .map((c) => c.trim())
        .filter((c, idx, arr) => !((idx === 0 || idx === arr.length - 1) && c === ''));
    if (/\s{2,}/.test(line)) return line.split(/\s{2,}/).map((c) => c.trim());
    if (line.includes(',')) return line.split(',').map((c) => c.trim());
    return line.split(/\s+/).map((c) => c.trim());
  };

  if (lines.length >= 2) {
    const headerCells = splitRow(lines[0]);
    const mappedKeys = headerCells.map(matchMetricHeaderKey);
    const knownHeaderCnt = mappedKeys.filter(Boolean).length;
    if (knownHeaderCnt >= 3) {
      const valueCells = splitRow(lines[1]);
      // Handle offset if value row has a leading unit name column
      const offset =
        valueCells.length === headerCells.length + 1 && /^(pack|troop|crew|\d)/i.test(valueCells[0])
          ? 1
          : 0;
      mappedKeys.forEach((k, idx) => {
        if (k && valueCells[idx + offset] !== undefined) {
          out[k] = cleanMetricValueToken(valueCells[idx + offset]);
        }
      });
      return { parsed: out, matchedCount: countEnteredUnitMetrics(out) };
    }
  }

  // 4. Bare 6-column value row (or 7-column row starting with "Pack 358" / "358B")
  const candidateLine = lines[lines.length - 1];
  let cells = splitRow(candidateLine).filter((c) => c.length > 0);
  if (cells.length >= 7 && /^(pack|troop|crew)/i.test(cells[0]) && /^\d+[a-z]?$/i.test(cells[1])) {
    cells = cells.slice(2);
  } else if (cells.length === 7 && /^(pack|troop|crew|[pt]-\d+)/i.test(cells[0])) {
    cells = cells.slice(1);
  }

  if (cells.length === 6) {
    const orderedKeys: OfficialUnitMetricKey[] = [
      'training',
      'size',
      'growth',
      'advancementsLeadership',
      'outdoorSuperActivity',
      'retention',
    ];
    orderedKeys.forEach((k, idx) => {
      out[k] = cleanMetricValueToken(cells[idx]);
    });
  }

  return { parsed: out, matchedCount: countEnteredUnitMetrics(out) };
}

// ============================================================================
// WAVE 1 ITEM 2: DATED MY.SCOUTING SNAPSHOTS & REAL DELTA ARROWS
// ============================================================================

export interface UnitMetricDeltaInfo {
  direction: 'up' | 'down' | 'same' | 'changed';
  deltaLabel: string;
  previousValue: string;
  previousDate: string;
}

function parseNumericMetricValue(raw: string): { num: number; hasPercent: boolean } | null {
  const clean = (raw || '').trim();
  if (!clean) return null;
  const match = clean.match(/^([+-]?\d+(?:\.\d+)?)\s*(%?)$/);
  if (!match) return null;
  const num = parseFloat(match[1]);
  if (Number.isNaN(num)) return null;
  return { num, hasPercent: match[2] === '%' };
}

/**
 * Compares current entered OfficialUnitMetrics against the most recent prior snapshot
 * (from an earlier date or earlier entry) to render real movement arrows with zero fake numbers.
 */
export function computeUnitMetricDeltas(
  unit: FrontierUnit
): Partial<Record<OfficialUnitMetricKey, UnitMetricDeltaInfo>> {
  const current = resolveUnitMetrics(unit);
  const history = (unit.unitMetricsHistory || []).slice().sort((a, b) =>
    (b.recordedDate || '').localeCompare(a.recordedDate || '')
  );
  if (history.length === 0) return {};

  // Pick the first snapshot whose values differ from current, or fallback to history[0] if >1
  const baseline =
    history.find((snap) => {
      const sm = resolveUnitMetrics(snap.metrics);
      return OFFICIAL_UNIT_METRIC_SPECS.some((s) => sm[s.key] !== current[s.key]);
    }) || (history.length >= 2 ? history[1] : null);

  if (!baseline) return {};

  const prev = resolveUnitMetrics(baseline.metrics);
  const deltas: Partial<Record<OfficialUnitMetricKey, UnitMetricDeltaInfo>> = {};

  for (const spec of OFFICIAL_UNIT_METRIC_SPECS) {
    const curVal = current[spec.key];
    const prevVal = prev[spec.key];
    if (!curVal || !prevVal) continue;

    const curNum = parseNumericMetricValue(curVal);
    const prevNum = parseNumericMetricValue(prevVal);

    if (curNum && prevNum) {
      const diff = Number((curNum.num - prevNum.num).toFixed(1));
      const suffix = curNum.hasPercent || prevNum.hasPercent ? '%' : '';
      if (diff > 0) {
        deltas[spec.key] = {
          direction: 'up',
          deltaLabel: `↑ +${diff}${suffix}`,
          previousValue: prevVal,
          previousDate: baseline.recordedDate,
        };
      } else if (diff < 0) {
        deltas[spec.key] = {
          direction: 'down',
          deltaLabel: `↓ ${diff}${suffix}`,
          previousValue: prevVal,
          previousDate: baseline.recordedDate,
        };
      } else {
        deltas[spec.key] = {
          direction: 'same',
          deltaLabel: '→ 0',
          previousValue: prevVal,
          previousDate: baseline.recordedDate,
        };
      }
    } else if (curVal.toLowerCase() !== prevVal.toLowerCase()) {
      deltas[spec.key] = {
        direction: 'changed',
        deltaLabel: `${prevVal} → ${curVal}`,
        previousValue: prevVal,
        previousDate: baseline.recordedDate,
      };
    }
  }

  return deltas;
}

export function stampUnitMetricsSnapshot(
  unit: FrontierUnit,
  recordedDate = new Date().toISOString().slice(0, 10),
  note?: string
): OfficialUnitMetricsSnapshot[] {
  const current = resolveUnitMetrics(unit);
  if (countEnteredUnitMetrics(current) === 0) {
    return unit.unitMetricsHistory || [];
  }
  const existing = (unit.unitMetricsHistory || []).filter(
    (s) => s.recordedDate !== recordedDate
  );
  const nextSnap: OfficialUnitMetricsSnapshot = {
    id: `ums-${unit.id}-${recordedDate}`,
    recordedDate,
    metrics: current,
    note: note?.trim() || undefined,
  };
  return [nextSnap, ...existing]
    .sort((a, b) => (b.recordedDate || '').localeCompare(a.recordedDate || ''))
    .slice(0, 24);
}
