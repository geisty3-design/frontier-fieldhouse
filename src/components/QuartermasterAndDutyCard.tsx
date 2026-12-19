import React, { useState } from 'react';
import {
  Backpack,
  Plus,
  QrCode,
  RefreshCw,
  Trash2,
} from 'lucide-react';
import { QuartermasterDutyState, QuartermasterItemStatus } from '../types';
import { DEFAULT_QUARTERMASTER_DUTY } from '../utils/v220DefaultsAndHelpers';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';

interface QuartermasterAndDutyCardProps {
  qmDuty?: QuartermasterDutyState;
  onUpdateQmDuty: (updated: QuartermasterDutyState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}

const STATUS_ORDER: QuartermasterItemStatus[] = [
  'Packed Ready',
  'Checked Out',
  'Returned Dry',
  'Needs Repair / Wet',
];

const DUTY_ROLES = [
  'Cook & Menu Prep',
  'KP / 3-Tub Sanitation',
  'Water & Stove Safety',
  'Site & Kybo Sweep',
];

const SHIFTS = ['Sat Breakfast', 'Sat Dinner', 'Sun Breakfast', 'Camp Breakdown'];

export const QuartermasterAndDutyCard: React.FC<QuartermasterAndDutyCardProps> = ({
  qmDuty,
  onUpdateQmDuty,
  onOpenQrSheet,
  onToast,
}) => {
  const qm = qmDuty || DEFAULT_QUARTERMASTER_DUTY;
  const [newGearLabel, setNewGearLabel] = useState('');
  const [newPatrolDraft, setNewPatrolDraft] = useState('');

  const cycleGearStatus = (id: string) => {
    triggerHaptic(6);
    onUpdateQmDuty({
      ...qm,
      gearItems: qm.gearItems.map((item) => {
        if (item.id !== id) return item;
        const nextStatus =
          STATUS_ORDER[(STATUS_ORDER.indexOf(item.status) + 1) % STATUS_ORDER.length];
        return { ...item, status: nextStatus };
      }),
    });
  };

  const patrols = qm.patrolNames.length > 0 ? qm.patrolNames : ['Raven Patrol', 'Hawk Patrol'];

  const buildDutyRosterSheet = () => {
    const shiftLines = SHIFTS.map((shift, sIdx) => {
      const assignments = DUTY_ROLES.map((role, rIdx) => {
        const patrol = patrols[(sIdx + rIdx + qm.rotationOffset) % patrols.length];
        return `   • ${role}: ${patrol}`;
      }).join('\n');
      return `[${shift.toUpperCase()}]\n${assignments}`;
    });

    const gearLines = qm.gearItems.map((g) => `• [${g.status}] ${g.label}`);

    return [
      `TROOP 377 PATROL DUTY MATRIX & QUARTERMASTER LOADOUT`,
      `Patrol-Level Assignments Only (Strictly Zero Youth PII)`,
      `======================================================`,
      ...shiftLines,
      ``,
      `QUARTERMASTER TRAILER & CHUCKBOX CHECK:`,
      ...gearLines,
    ].join('\n');
  };

  return (
    <section
      aria-label="Troop 377 Quartermaster Loadout and Patrol Duty Roster Matrix"
      className="fieldhouse-card p-5 sm:p-6 space-y-5"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <span
            className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[10px] font-extrabold uppercase tracking-wider"
            style={{
              backgroundColor: 'var(--fh-secondary-container)',
              color: 'var(--fh-on-secondary-container)',
            }}
          >
            <Backpack className="h-3.5 w-3.5" />
            Quartermaster &amp; Dining-Fly Duty Matrix · Zero Youth PII
          </span>
          <h3 className="text-lg sm:text-xl font-extrabold tracking-tight">
            Troop 377 Trailer Loadout &amp; Patrol Duty Roster
          </h3>
        </div>

        <button
          type="button"
          onClick={() => {
            triggerHaptic(8);
            const full = buildDutyRosterSheet();
            onOpenQrSheet({
              mode: 'qr',
              title: 'Troop 377 Patrol Duty Matrix & Gear Check',
              subtitle: `${patrols.length} Patrols • Printable 1-Page Dining-Fly Sheet`,
              qrText: full,
              fullText: full,
            });
          }}
          className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs"
        >
          <QrCode className="h-4 w-4" />
          QR / Print Dining-Fly Sheet
        </button>
      </div>

      {/* Quartermaster Gear Check-Out / Dry Check-In */}
      <div className="space-y-2.5">
        <span
          className="block text-xs font-extrabold uppercase tracking-wider"
          style={{ color: 'var(--fh-ink-muted)' }}
        >
          Quartermaster Gear Status (Tap Item to Cycle Status)
        </span>
        {qm.gearItems.map((item) => {
          const pillStyle =
            item.status === 'Returned Dry'
              ? 'bg-emerald-500/20 text-emerald-300'
              : item.status === 'Needs Repair / Wet'
                ? 'bg-rose-500/20 text-rose-300'
                : item.status === 'Checked Out'
                  ? 'bg-amber-500/20 text-amber-300'
                  : 'bg-white/10 text-slate-200';
          return (
            <div
              key={item.id}
              className="fieldhouse-subcard flex flex-wrap items-center justify-between gap-2 p-3.5"
            >
              <button
                type="button"
                onClick={() => cycleGearStatus(item.id)}
                className="flex flex-1 items-center justify-between gap-3 text-left"
              >
                <span className="text-xs font-bold">{item.label}</span>
                <span className={`shrink-0 rounded-full px-3 py-1 text-[11px] font-extrabold ${pillStyle}`}>
                  {item.status}
                </span>
              </button>
              <button
                type="button"
                aria-label={`Delete ${item.label}`}
                onClick={() =>
                  onUpdateQmDuty({
                    ...qm,
                    gearItems: qm.gearItems.filter((g) => g.id !== item.id),
                  })
                }
                className="fh-btn-tonal p-2 text-rose-400"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          );
        })}

        <form
          onSubmit={(e) => {
            e.preventDefault();
            const label = newGearLabel.trim();
            if (!label) return;
            onUpdateQmDuty({
              ...qm,
              gearItems: [
                ...qm.gearItems,
                {
                  id: `qm-${Date.now()}`,
                  label,
                  category: 'Campcraft',
                  status: 'Packed Ready',
                },
              ],
            });
            setNewGearLabel('');
            onToast('Added gear item to Quartermaster checklist');
          }}
          className="flex gap-2"
        >
          <input
            type="text"
            placeholder="Add tent, chuckbox, stove, or trailer item..."
            value={newGearLabel}
            onChange={(e) => setNewGearLabel(e.target.value)}
            className="fh-input flex-1 text-xs"
          />
          <button type="submit" className="fh-btn-tonal px-4 py-2 text-xs font-extrabold">
            <Plus className="h-3.5 w-3.5 inline mr-1" />
            Add Gear
          </button>
        </form>
      </div>

      {/* Patrol Duty Rotation Matrix (Patrol-Level Only) */}
      <div className="fieldhouse-subcard p-4 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <span className="text-xs font-extrabold">
              Patrol Duty Rotation Matrix (Patrol Names Only)
            </span>
            <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Active Patrols: {patrols.join(' • ')}
            </p>
          </div>
          <button
            type="button"
            onClick={() => {
              triggerHaptic(8);
              onUpdateQmDuty({
                ...qm,
                rotationOffset: (qm.rotationOffset + 1) % patrols.length,
              });
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs"
          >
            <RefreshCw className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
            Rotate Shifts
          </button>
        </div>

        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
          {SHIFTS.map((shift, sIdx) => (
            <div key={shift} className="fieldhouse-tile-high rounded-2xl p-3 space-y-1.5">
              <span
                className="block font-mono text-[11px] font-extrabold uppercase"
                style={{ color: 'var(--fh-primary)' }}
              >
                {shift}
              </span>
              {DUTY_ROLES.map((role, rIdx) => {
                const assignedPatrol =
                  patrols[(sIdx + rIdx + qm.rotationOffset) % patrols.length];
                return (
                  <div key={role} className="flex items-center justify-between text-[11px]">
                    <span style={{ color: 'var(--fh-ink-muted)' }}>{role}:</span>
                    <strong className="font-bold">{assignedPatrol}</strong>
                  </div>
                );
              })}
            </div>
          ))}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            const clean = newPatrolDraft.trim();
            if (!clean) return;
            onUpdateQmDuty({
              ...qm,
              patrolNames: [...patrols, clean],
            });
            setNewPatrolDraft('');
          }}
          className="flex flex-wrap items-center gap-2 pt-1"
        >
          <input
            type="text"
            placeholder="Add patrol name (e.g. Fox Patrol)..."
            value={newPatrolDraft}
            onChange={(e) => setNewPatrolDraft(e.target.value)}
            className="fh-input flex-1 text-xs"
          />
          <button type="submit" className="fh-btn-tonal px-3.5 py-2 text-xs">
            + Patrol
          </button>
          {patrols.length > 2 && (
            <button
              type="button"
              onClick={() =>
                onUpdateQmDuty({ ...qm, patrolNames: patrols.slice(0, -1), rotationOffset: 0 })
              }
              className="fh-btn-tonal px-3 py-2 text-xs text-rose-300"
            >
              Remove Last
            </button>
          )}
        </form>
      </div>
    </section>
  );
};
