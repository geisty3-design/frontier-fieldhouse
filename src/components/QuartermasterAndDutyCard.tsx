import React, { useEffect, useRef, useState } from 'react';
import {
  Camera,
  Nfc,
  Plus,
  Printer,
  QrCode,
  RefreshCw,
  Trash2,
} from 'lucide-react';
import { QuartermasterDutyState, QuartermasterItemStatus } from '../types';
import { DEFAULT_QUARTERMASTER_DUTY } from '../utils/v220DefaultsAndHelpers';
import { parseScannedQrPayload } from '../utils/workspaceMergeAndClean';
import {
  encodeGearQrPayload,
  openPrintableGearQrLabelsSheet,
} from '../utils/v340Features';
import {
  isWebNfcSupported,
  startWebNfcCrateScan,
  writeWebNfcCrateTag,
} from '../utils/v350FieldSuite';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import { PhotoBannerStrip } from './ProUiPrimitives';

interface QuartermasterAndDutyCardProps {
  qmDuty?: QuartermasterDutyState;
  onUpdateQmDuty: (updated: QuartermasterDutyState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenQrScanner?: () => void;
  onScanGearPayload?: (gearId: string, gearLabel: string, gearCategory: string) => void;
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
  onOpenQrScanner,
  onScanGearPayload,
  onToast,
}) => {
  const qm = qmDuty || DEFAULT_QUARTERMASTER_DUTY;
  const [addingGear, setAddingGear] = useState(false);
  const [editingPatrols, setEditingPatrols] = useState(false);
  const [newGearLabel, setNewGearLabel] = useState('');
  const [newPatrolDraft, setNewPatrolDraft] = useState('');
  const [nfcListening, setNfcListening] = useState(false);
  const nfcAbortRef = useRef<AbortController | null>(null);

  useEffect(() => {
    return () => {
      nfcAbortRef.current?.abort();
    };
  }, []);

  const patrols = qm.patrolNames.length > 0 ? qm.patrolNames : ['Raven Patrol', 'Hawk Patrol'];
  const patrolAssignmentOptions = ['', ...patrols];
  const nfcAvailable = isWebNfcSupported();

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

  const cycleGearPatrol = (id: string) => {
    triggerHaptic(6);
    onUpdateQmDuty({
      ...qm,
      gearItems: qm.gearItems.map((item) => {
        if (item.id !== id) return item;
        const cur = item.assignedPatrol || '';
        const idx = patrolAssignmentOptions.indexOf(cur);
        const next =
          patrolAssignmentOptions[(idx + 1 + patrolAssignmentOptions.length) % patrolAssignmentOptions.length];
        return { ...item, assignedPatrol: next || undefined };
      }),
    });
  };

  const handleToggleNfcTapScan = async () => {
    triggerHaptic(10);
    if (nfcListening) {
      nfcAbortRef.current?.abort();
      nfcAbortRef.current = null;
      setNfcListening(false);
      onToast('Stopped NFC reader');
      return;
    }
    if (!nfcAvailable) {
      onToast('Web NFC requires Chrome on Android (or use the Native Pixel App NFC tap)');
      return;
    }
    const ctrl = new AbortController();
    nfcAbortRef.current = ctrl;
    try {
      await startWebNfcCrateScan((raw) => {
        const parsed = parseScannedQrPayload(raw);
        if (parsed.kind === 'gear' && onScanGearPayload) {
          triggerHaptic(18);
          onScanGearPayload(
            parsed.gearId || '',
            parsed.gearLabel || 'Quartermaster Crate',
            parsed.gearCategory || 'Gear'
          );
        } else {
          onToast(`NFC Tag: ${raw.slice(0, 48)}`);
        }
      }, ctrl.signal);
      setNfcListening(true);
      onToast('Hold Pixel near chuckbox NFC sticker to check out / check in');
    } catch {
      setNfcListening(false);
      onToast('Could not start NFC reader — check Android NFC setting');
    }
  };

  const buildDutyRosterSheet = () => {
    const shiftLines = SHIFTS.map((shift, sIdx) => {
      const assignments = DUTY_ROLES.map((role, rIdx) => {
        const patrol = patrols[(sIdx + rIdx + qm.rotationOffset) % patrols.length];
        return `• ${role}: ${patrol}`;
      }).join('\n');
      return `[${shift.toUpperCase()}]\n${assignments}`;
    });

    const gearLines = qm.gearItems.map((g) => {
      const who = g.assignedPatrol ? ` (${g.assignedPatrol})` : '';
      return `• [${g.status}] ${g.label}${who}`;
    });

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
      className="fieldhouse-card"
    >
      <PhotoBannerStrip
        imageSrc="./images/camp-coffee.jpg"
        imageAlt="Camp table commissary and morning coffee"
        badge="QUARTERMASTER & DINING FLY"
        title="Trailer Loadout & Patrol Duty"
        subtitle={`${patrols.length} Patrols · NFC & QR Crate Checkout`}
        heightClass="h-36 sm:h-40"
        rightSlot={
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => void handleToggleNfcTapScan()}
              className={`inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-bold ${
                nfcListening
                  ? 'bg-emerald-500/30 text-emerald-200 ring-1 ring-emerald-400'
                  : 'fh-glass-pill'
              }`}
              title="Tap waterproof NTAG213/215 NFC chuckbox stickers"
            >
              <Nfc className="h-3.5 w-3.5 text-emerald-300" />
              {nfcListening ? 'NFC Active' : 'Tap NFC'}
            </button>
            {onOpenQrScanner && (
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onOpenQrScanner();
                }}
                className="fh-glass-pill inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-bold"
              >
                <Camera className="h-3.5 w-3.5 text-amber-300" />
                Scan QR
              </button>
            )}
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
              className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3 text-xs shadow"
            >
              <QrCode className="h-3.5 w-3.5" />
              Duty PDF
            </button>
          </div>
        }
      />

      <div className="p-6 sm:p-7 space-y-6">
        {/* Quartermaster Gear Check-Out / Dry Check-In + Printable QR Tag Sheet */}
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span
              className="text-xs font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              Chuckboxes &amp; Tents ({qm.gearItems.length})
            </span>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  const ok = openPrintableGearQrLabelsSheet(qm.gearItems);
                  if (!ok) onToast('Allow pop-ups to print QR crate labels');
                }}
                className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
              >
                <Printer className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
                Print QR Tags
              </button>

              <button
                type="button"
                onClick={() => setAddingGear((v) => !v)}
                className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs"
              >
                <Plus className="h-3.5 w-3.5" />
                {addingGear ? 'Close' : 'Gear'}
              </button>
            </div>
          </div>

          {addingGear && (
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
                setAddingGear(false);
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
              <button type="submit" className="fh-btn-primary px-4 py-2 text-xs">
                Save
              </button>
            </form>
          )}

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
                className="fieldhouse-subcard flex flex-wrap items-center justify-between gap-2.5 p-3.5"
              >
                <button
                  type="button"
                  onClick={() => cycleGearStatus(item.id)}
                  className="flex min-w-0 flex-1 items-center justify-between gap-3 text-left"
                >
                  <span className="truncate text-xs font-bold">{item.label}</span>
                  <span
                    className={`shrink-0 rounded-full px-3 py-1 text-[11px] font-extrabold ${pillStyle}`}
                  >
                    {item.status}
                  </span>
                </button>

                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => cycleGearPatrol(item.id)}
                    title="Tap to assign patrol"
                    className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold"
                  >
                    {item.assignedPatrol || 'Pool'}
                  </button>

                  {nfcAvailable && (
                    <button
                      type="button"
                      aria-label={`Write NFC sticker for ${item.label}`}
                      title="Write to blank NTAG213/215 NFC sticker"
                      onClick={async () => {
                        triggerHaptic(8);
                        try {
                          onToast(`Hold blank NFC sticker to phone for "${item.label}"...`);
                          await writeWebNfcCrateTag(encodeGearQrPayload(item));
                          onToast(`Wrote NFC tag for ${item.label}`);
                        } catch {
                          onToast('NFC write canceled or unavailable');
                        }
                      }}
                      className="fh-btn-tonal p-2 text-emerald-300"
                    >
                      <Nfc className="h-3.5 w-3.5" />
                    </button>
                  )}

                  <button
                    type="button"
                    aria-label={`QR label for ${item.label}`}
                    onClick={() => {
                      triggerHaptic(6);
                      const qrPayload = encodeGearQrPayload(item);
                      onOpenQrSheet({
                        mode: 'qr',
                        title: item.label,
                        subtitle: `Troop 377 ${item.category} · ${item.assignedPatrol || 'Trailer Pool'}`,
                        qrText: qrPayload,
                        fullText: [
                          `TROOP 377 QUARTERMASTER CRATE TAG`,
                          `Item: ${item.label}`,
                          `Category: ${item.category}`,
                          `Status: ${item.status}`,
                          `Patrol Assignment: ${item.assignedPatrol || 'Trailer Pool'}`,
                          `QR / NFC Payload: ${qrPayload}`,
                        ].join('\n'),
                      });
                    }}
                    className="fh-btn-tonal p-2"
                  >
                    <QrCode className="h-3.5 w-3.5" />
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
              </div>
            );
          })}
        </div>

        {/* Patrol Duty Rotation Matrix (Patrol-Level Only) */}
        <div className="fieldhouse-subcard p-4.5 space-y-3.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="text-xs font-extrabold">Patrol Duty Rotation Matrix</span>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {patrols.join(' · ')}
              </p>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setEditingPatrols((v) => !v)}
                className="fh-btn-tonal px-3 py-1.5 text-xs font-bold"
              >
                {editingPatrols ? 'Done' : 'Patrols'}
              </button>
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
                Rotate
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            {SHIFTS.map((shift, sIdx) => (
              <div key={shift} className="fieldhouse-tile-high rounded-2xl p-3.5 space-y-1.5">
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

          {editingPatrols && (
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
              <button type="submit" className="fh-btn-primary px-3.5 py-2 text-xs">
                + Patrol
              </button>
              {patrols.length > 2 && (
                <button
                  type="button"
                  onClick={() =>
                    onUpdateQmDuty({
                      ...qm,
                      patrolNames: patrols.slice(0, -1),
                      rotationOffset: 0,
                    })
                  }
                  className="fh-btn-tonal px-3 py-2 text-xs text-rose-300"
                >
                  Remove Last
                </button>
              )}
            </form>
          )}
        </div>
      </div>
    </section>
  );
};
