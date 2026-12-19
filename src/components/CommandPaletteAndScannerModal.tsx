import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  BookOpen,
  Camera,
  CloudLightning,
  Compass,
  FileText,
  Flame,
  Plus,
  QrCode,
  Search,
  SunDim,
  Tent,
  Upload,
  X,
} from 'lucide-react';
import {
  FieldhouseState,
  FocusLensId,
  StationJudgeEntry,
  TabId,
} from '../types';
import { parseScannedQrPayload } from '../utils/workspaceMergeAndClean';
import { DEFAULT_FIELD_SAFETY } from '../utils/v220DefaultsAndHelpers';
import { computeDaysSince } from './UnitsHubTab';
import { triggerHaptic } from './HeaderMilestones';

// ============================================================================
// 1. GLOBAL `⌘K` / `Ctrl+K` QUICK-JUMP COMMAND PALETTE
// ============================================================================
interface CommandItem {
  id: string;
  group: string;
  title: string;
  subtitle: string;
  icon: React.ReactNode;
  onRun: () => void;
}

export const CommandPaletteModal: React.FC<{
  isOpen: boolean;
  state: FieldhouseState;
  onClose: () => void;
  onNavigateTab: (tab: TabId) => void;
  onSelectUnit: (unitId: string) => void;
  onOpenContactLogger: (target: string) => void;
  onSetFocusLens: (lens: FocusLensId) => void;
  onTriggerThunderReset: () => void;
  onOpenRedLantern: () => void;
  onOpenQrScanner: () => void;
  onOpenMonthlyReport: () => void;
}> = ({
  isOpen,
  state,
  onClose,
  onNavigateTab,
  onSelectUnit,
  onOpenContactLogger,
  onSetFocusLens,
  onTriggerThunderReset,
  onOpenRedLantern,
  onOpenQrScanner,
  onOpenMonthlyReport,
}) => {
  const [query, setQuery] = useState('');
  const [activeIndex, setActiveIndex] = useState(0);
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (isOpen) {
      setQuery('');
      setActiveIndex(0);
      setTimeout(() => inputRef.current?.focus(), 25);
    }
  }, [isOpen]);

  const allItems: CommandItem[] = useMemo(() => {
    const actions: CommandItem[] = [
      {
        id: 'act-log-358',
        group: 'Quick Actions',
        title: 'Log Paired 358 Visit (Pack & Troop 358)',
        subtitle: 'Open 30-second logger for shared 358 charter',
        icon: <Plus className="h-4 w-4" />,
        onRun: () => onOpenContactLogger('paired-358'),
      },
      {
        id: 'act-log-585',
        group: 'Quick Actions',
        title: 'Log Paired 585 Visit (Pack & Troop 585)',
        subtitle: 'Open 30-second logger for shared 585 charter',
        icon: <Plus className="h-4 w-4" />,
        onRun: () => onOpenContactLogger('paired-585'),
      },
      {
        id: 'act-thunder',
        group: 'Quick Actions',
        title: 'Thunder Heard — Start 30:00 GTSS Lightning Hold',
        subtitle: 'Reset 30-minute outdoor shelter countdown immediately',
        icon: <CloudLightning className="h-4 w-4 text-amber-400" />,
        onRun: () => {
          onTriggerThunderReset();
          onNavigateTab('troop377');
        },
      },
      {
        id: 'act-lantern',
        group: 'Quick Actions',
        title: 'Open Tent-Safe Red Map Lantern',
        subtitle: 'Full-screen zero-blue-light dimmable crimson overlay',
        icon: <SunDim className="h-4 w-4 text-red-400" />,
        onRun: onOpenRedLantern,
      },
      {
        id: 'act-scan-qr',
        group: 'Quick Actions',
        title: 'Scan Station Judge QR Code (Camera Tabulator)',
        subtitle: 'Import offline Klondike or First Aid station scores via camera',
        icon: <QrCode className="h-4 w-4" />,
        onRun: onOpenQrScanner,
      },
      {
        id: 'act-report',
        group: 'Quick Actions',
        title: 'Generate Monthly Frontier District Report',
        subtitle: 'Executive summary for Andy Rimby & Abby Wertman',
        icon: <FileText className="h-4 w-4" />,
        onRun: onOpenMonthlyReport,
      },
      {
        id: 'lens-campout',
        group: 'Focus Lens',
        title: 'Switch Focus Lens → Campout / Trail Mode',
        subtitle: 'Surface Lightning Clock, Red Lantern, Ratios & Quartermaster',
        icon: <Flame className="h-4 w-4" />,
        onRun: () => onSetFocusLens('campout'),
      },
      {
        id: 'lens-comm',
        group: 'Focus Lens',
        title: 'Switch Focus Lens → Commissioner Night',
        subtitle: 'Surface due units, tonight radar & my.scouting queue',
        icon: <Compass className="h-4 w-4" />,
        onRun: () => onSetFocusLens('commissioner'),
      },
      {
        id: 'lens-rt',
        group: 'Focus Lens',
        title: 'Switch Focus Lens → 2nd Wednesday Roundtable',
        subtitle: 'Surface 6:15 PM huddle, 7:00 PM RT & Station Judge',
        icon: <Tent className="h-4 w-4" />,
        onRun: () => onSetFocusLens('roundtable'),
      },
    ];

    const unitItems: CommandItem[] = state.units.map((u) => ({
      id: `unit-${u.id}`,
      group: 'Frontier Units',
      title: `${u.name} — Open Dossier`,
      subtitle: `${u.meetingNight} · ${u.meetingLocation}`,
      icon: <Compass className="h-4 w-4" />,
      onRun: () => {
        onNavigateTab('units');
        onSelectUnit(u.id);
      },
    }));

    const policyItems: CommandItem[] = state.policies.map((p) => ({
      id: `pol-${p.id}`,
      group: '2027 Policy',
      title: p.title,
      subtitle: `${p.effectiveBadge} · ${p.citation}`,
      icon: <BookOpen className="h-4 w-4" />,
      onRun: () => onNavigateTab('policy2027'),
    }));

    return [...actions, ...unitItems, ...policyItems];
  }, [
    state.units,
    state.policies,
    onNavigateTab,
    onSelectUnit,
    onOpenContactLogger,
    onSetFocusLens,
    onTriggerThunderReset,
    onOpenRedLantern,
    onOpenQrScanner,
    onOpenMonthlyReport,
  ]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return allItems.slice(0, 12);
    return allItems
      .filter((item) =>
        `${item.title} ${item.subtitle} ${item.group}`.toLowerCase().includes(q)
      )
      .slice(0, 14);
  }, [allItems, query]);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center bg-black/65 p-4 pt-14 backdrop-blur-sm"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label="Quick Jump Command Palette"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="fieldhouse-card w-full max-w-xl overflow-hidden"
      >
        <div
          className="flex items-center gap-3 px-4 py-3.5"
          style={{ borderBottom: '1px solid var(--fh-outline)' }}
        >
          <Search className="h-4 w-4 shrink-0 opacity-65" />
          <input
            ref={inputRef}
            type="text"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setActiveIndex(0);
            }}
            onKeyDown={(e) => {
              if (e.key === 'Escape') {
                onClose();
              } else if (e.key === 'ArrowDown') {
                e.preventDefault();
                setActiveIndex((i) => Math.min(filtered.length - 1, i + 1));
              } else if (e.key === 'ArrowUp') {
                e.preventDefault();
                setActiveIndex((i) => Math.max(0, i - 1));
              } else if (e.key === 'Enter' && filtered[activeIndex]) {
                e.preventDefault();
                filtered[activeIndex].onRun();
                onClose();
              }
            }}
            placeholder="Jump to unit, 2027 rule, thunder timer, QR scanner..."
            className="w-full bg-transparent text-sm font-semibold focus:outline-none"
          />
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg px-2 py-1 text-[11px] font-mono opacity-60 hover:opacity-100"
          >
            ESC
          </button>
        </div>

        <div className="max-h-[60vh] overflow-y-auto p-2 space-y-0.5">
          {filtered.length === 0 ? (
            <p className="p-6 text-center text-xs opacity-65">
              No matching units, rules, or actions.
            </p>
          ) : (
            filtered.map((item, idx) => {
              const active = idx === activeIndex;
              return (
                <button
                  key={item.id}
                  type="button"
                  onMouseEnter={() => setActiveIndex(idx)}
                  onClick={() => {
                    triggerHaptic(8);
                    item.onRun();
                    onClose();
                  }}
                  className="flex w-full items-center justify-between gap-3 rounded-2xl px-3.5 py-2.5 text-left transition"
                  style={{
                    backgroundColor: active ? 'var(--fh-surface-high)' : 'transparent',
                  }}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <span
                      className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl"
                      style={{
                        backgroundColor: 'var(--fh-surface)',
                        color: 'var(--fh-primary)',
                      }}
                    >
                      {item.icon}
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-xs font-bold">{item.title}</p>
                      <p
                        className="truncate text-[11px]"
                        style={{ color: 'var(--fh-ink-muted)' }}
                      >
                        {item.subtitle}
                      </p>
                    </div>
                  </div>
                  <span
                    className="shrink-0 rounded-full px-2 py-0.5 text-[10px] font-bold"
                    style={{
                      backgroundColor: 'var(--fh-surface)',
                      color: 'var(--fh-ink-muted)',
                    }}
                  >
                    {item.group}
                  </span>
                </button>
              );
            })
          )}
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 2. IN-APP CAMERA QR SCANNER & MAYOR STATION TABULATOR
// ============================================================================
interface BarcodeDetectorLike {
  detect: (source: ImageBitmapSource) => Promise<{ rawValue?: string }[]>;
}

export const QrCameraScannerModal: React.FC<{
  isOpen: boolean;
  onClose: () => void;
  onImportStationScores: (stationName: string, entries: StationJudgeEntry[]) => void;
  onScanGearItem?: (gearId: string, gearLabel: string, gearCategory: string) => void;
  onToast: (msg: string) => void;
}> = ({ isOpen, onClose, onImportStationScores, onScanGearItem, onToast }) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const fileRef = useRef<HTMLInputElement | null>(null);
  const [cameraError, setCameraError] = useState<string | null>(null);
  const [manualPaste, setManualPaste] = useState('');
  const [detectorSupported, setDetectorSupported] = useState(true);

  const handleRawDecoded = (rawText: string) => {
    const parsed = parseScannedQrPayload(rawText);
    if (parsed.kind === 'gear' && onScanGearItem) {
      triggerHaptic(18);
      onScanGearItem(
        parsed.gearId || '',
        parsed.gearLabel || 'Quartermaster Crate',
        parsed.gearCategory || 'Gear'
      );
      onClose();
    } else if (parsed.kind === 'station' && parsed.stationName && parsed.entries) {
      triggerHaptic(18);
      onImportStationScores(parsed.stationName, parsed.entries);
      onToast(
        `Imported ${parsed.entries.length} patrol score(s) from ${parsed.stationName}`
      );
      onClose();
    } else if (parsed.rawText) {
      navigator.clipboard?.writeText(parsed.rawText).catch(() => {});
      onToast('Scanned QR text copied to clipboard');
      onClose();
    }
  };

  useEffect(() => {
    if (!isOpen) return;
    let stream: MediaStream | null = null;
    let rafTimer: ReturnType<typeof setInterval> | null = null;
    let stopped = false;

    const DetectorCtor = (
      window as unknown as {
        BarcodeDetector?: new (opts: { formats: string[] }) => BarcodeDetectorLike;
      }
    ).BarcodeDetector;

    if (!DetectorCtor) {
      setDetectorSupported(false);
    } else {
      setDetectorSupported(true);
    }

    async function startCamera() {
      try {
        setCameraError(null);
        stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: 'environment' } },
          audio: false,
        });
        if (stopped) {
          stream.getTracks().forEach((t) => t.stop());
          return;
        }
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          await videoRef.current.play();
        }
        if (DetectorCtor) {
          const detector = new DetectorCtor({ formats: ['qr_code'] });
          rafTimer = setInterval(async () => {
            if (!videoRef.current || videoRef.current.readyState < 2) return;
            try {
              const codes = await detector.detect(videoRef.current);
              if (codes.length > 0 && codes[0].rawValue) {
                handleRawDecoded(codes[0].rawValue);
              }
            } catch {
              // Ignore transient frame errors
            }
          }, 350);
        }
      } catch {
        setCameraError(
          'Live camera preview unavailable in this browser context. Snap a QR photo or paste payload below.'
        );
      }
    }

    void startCamera();

    return () => {
      stopped = true;
      if (rafTimer) clearInterval(rafTimer);
      if (stream) stream.getTracks().forEach((t) => t.stop());
    };
  }, [isOpen]);

  if (!isOpen) return null;

  const handlePhotoUpload = async (file: File) => {
    const DetectorCtor = (
      window as unknown as {
        BarcodeDetector?: new (opts: { formats: string[] }) => BarcodeDetectorLike;
      }
    ).BarcodeDetector;
    if (!DetectorCtor) {
      onToast('Paste the station QR text payload below on desktop browsers without BarcodeDetector.');
      return;
    }
    try {
      const bitmap = await createImageBitmap(file);
      const detector = new DetectorCtor({ formats: ['qr_code'] });
      const codes = await detector.detect(bitmap);
      if (codes.length > 0 && codes[0].rawValue) {
        handleRawDecoded(codes[0].rawValue);
      } else {
        onToast('No QR code detected in image — move closer and try again.');
      }
    } catch {
      onToast('Could not decode image.');
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label="Scan Station Judge QR"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="fieldhouse-card w-full max-w-md p-5 space-y-4"
      >
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-extrabold">Scan Station QR Code</h2>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Point at another Station Mayor&apos;s QR screen to merge patrol scores
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal inline-flex h-9 w-9 items-center justify-center"
            aria-label="Close scanner"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="relative overflow-hidden rounded-2xl bg-black aspect-square max-h-64 mx-auto flex items-center justify-center">
          {!cameraError ? (
            <>
              <video
                ref={videoRef}
                playsInline
                muted
                className="h-full w-full object-cover"
              />
              <div className="pointer-events-none absolute inset-8 rounded-2xl border-2 border-amber-400/75" />
            </>
          ) : (
            <div className="p-6 text-center space-y-2">
              <Camera className="h-8 w-8 mx-auto opacity-50 text-amber-300" />
              <p className="text-xs opacity-80">{cameraError}</p>
            </div>
          )}
        </div>

        {!detectorSupported && !cameraError && (
          <p className="text-[11px] text-center opacity-75">
            Live QR decoding uses Chrome/Android Pixel BarcodeDetector — or paste any copied station payload below.
          </p>
        )}

        <div className="flex items-center gap-2">
          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            capture="environment"
            className="hidden"
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) void handlePhotoUpload(f);
            }}
          />
          <button
            type="button"
            onClick={() => fileRef.current?.click()}
            className="fh-btn-tonal inline-flex h-10 flex-1 items-center justify-center gap-2 px-4 text-xs"
          >
            <Upload className="h-3.5 w-3.5" />
            Scan QR Photo
          </button>
        </div>

        <div className="space-y-2 pt-1" style={{ borderTop: '1px solid var(--fh-outline)' }}>
          <textarea
            rows={2}
            value={manualPaste}
            onChange={(e) => setManualPaste(e.target.value)}
            placeholder="Or paste station QR code text / FFH1|STATION|... payload"
            className="fh-input w-full text-xs font-mono"
          />
          {manualPaste.trim() && (
            <button
              type="button"
              onClick={() => handleRawDecoded(manualPaste)}
              className="fh-btn-primary h-10 w-full text-xs"
            >
              Import Patrol Scores into Standings
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

// ============================================================================
// 3. CONTEXT-AWARE ROLE "FOCUS LENS" COCKPIT STRIP
// ============================================================================
export const FocusLensCockpitCard: React.FC<{
  lens: FocusLensId;
  state: FieldhouseState;
  onNavigateTab: (tab: TabId) => void;
  onOpenContactLogger: (target: string) => void;
  onTriggerThunderReset: () => void;
  onOpenRedLantern: () => void;
  onOpenQrScanner: () => void;
}> = ({
  lens,
  state,
  onNavigateTab,
  onOpenContactLogger,
  onTriggerThunderReset,
  onOpenRedLantern,
  onOpenQrScanner,
}) => {
  if (lens === 'all') return null;

  if (lens === 'campout') {
    const safety = state.fieldSafety || DEFAULT_FIELD_SAFETY;
    const holdRemainingMs = safety.lastThunderEpochMs
      ? Math.max(0, 30 * 60 * 1000 - (Date.now() - safety.lastThunderEpochMs))
      : 0;
    const holdMins = Math.ceil(holdRemainingMs / 60000);
    const needsRepair = (state.quartermasterDuty?.gearItems || []).filter(
      (g) => g.status === 'Needs Repair / Wet'
    ).length;

    return (
      <section className="fieldhouse-hero p-5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-amber-300">
              Campout / Trail Focus
            </p>
            <h2 className="text-base font-extrabold">
              {state.outingCalculator.outingName}
            </h2>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onTriggerThunderReset}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <CloudLightning className="h-3.5 w-3.5" />
              {holdRemainingMs > 0 ? `Hold (${holdMins}m left)` : '30m Thunder Hold'}
            </button>
            <button
              type="button"
              onClick={onOpenRedLantern}
              className="inline-flex h-9 items-center gap-1.5 rounded-full bg-red-950/90 border border-red-500/40 px-3.5 text-xs font-bold text-red-200"
            >
              <SunDim className="h-3.5 w-3.5" />
              Red Light
            </button>
          </div>
        </div>
        <div className="grid grid-cols-3 gap-2.5 text-xs tabular-nums">
          <button
            type="button"
            onClick={() => onNavigateTab('troop377')}
            className="rounded-2xl bg-black/25 p-3 text-left hover:bg-black/35"
          >
            <span className="block text-[11px] opacity-75">Roster &amp; Ratios</span>
            <strong className="text-sm font-extrabold">
              {state.outingCalculator.youthCount} Youth ·{' '}
              {state.outingCalculator.registered21PlusLeaders} 21+
            </strong>
          </button>
          <button
            type="button"
            onClick={() => onNavigateTab('troop377')}
            className="rounded-2xl bg-black/25 p-3 text-left hover:bg-black/35"
          >
            <span className="block text-[11px] opacity-75">Quartermaster</span>
            <strong className="text-sm font-extrabold">
              {needsRepair > 0 ? `${needsRepair} Alert` : 'All Gear Ready'}
            </strong>
          </button>
          <button
            type="button"
            onClick={() => onNavigateTab('policy2027')}
            className="rounded-2xl bg-black/25 p-3 text-left hover:bg-black/35"
          >
            <span className="block text-[11px] opacity-75">2027 GTSS</span>
            <strong className="text-sm font-extrabold">
              {state.policies.filter((p) => p.pinned).length} Pinned Rules
            </strong>
          </button>
        </div>
      </section>
    );
  }

  if (lens === 'commissioner') {
    const dueUnits = state.units.filter((u) => {
      const latest = state.contacts
        .filter((c) => c.unitId === u.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];
      const days = computeDaysSince(latest?.contactDate ?? null);
      return days === null || days >= 25;
    });
    const unsynced = state.contacts.filter((c) => !c.syncedToMyScouting).length;

    return (
      <section className="fieldhouse-hero p-5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-emerald-300">
              Commissioner Focus
            </p>
            <h2 className="text-base font-extrabold">
              {dueUnits.length === 0
                ? 'All 6 Units Current (<25d)'
                : `${dueUnits.length} Unit(s) Due for Check-In`}
            </h2>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => onOpenContactLogger('paired-358')}
              className="rounded-full bg-white/15 px-3 py-1.5 text-xs font-bold hover:bg-white/25"
            >
              + 358 Pair
            </button>
            <button
              type="button"
              onClick={() => onOpenContactLogger('paired-585')}
              className="rounded-full bg-white/15 px-3 py-1.5 text-xs font-bold hover:bg-white/25"
            >
              + 585 Pair
            </button>
          </div>
        </div>
        <p className="text-xs opacity-85">
          {dueUnits.length > 0
            ? `Priority: ${dueUnits.map((u) => u.name).join(', ')}`
            : 'Portfolio cadence on track'}{' '}
          · <span className="font-mono">{unsynced}</span> unsynced my.scouting log(s).
        </p>
      </section>
    );
  }

  // Roundtable Focus
  return (
    <section className="fieldhouse-hero p-5 space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <p className="text-[11px] font-bold uppercase tracking-wider text-amber-300">
            2nd Wednesday &amp; Activities Focus
          </p>
          <h2 className="text-base font-extrabold">
            {state.roundtable.nextMeetingDate} · 6:15 PM Staff / 7:00 PM RT
          </h2>
        </div>
        <button
          type="button"
          onClick={onOpenQrScanner}
          className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
        >
          <QrCode className="h-3.5 w-3.5" />
          Scan Station QR
        </button>
      </div>
      <p className="text-xs opacity-85 truncate">
        Breakout: {state.roundtable.workshopBreakoutTopic}
      </p>
    </section>
  );
};
