import { FrontierUnit, OfficialUnitMetrics } from '../types';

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
