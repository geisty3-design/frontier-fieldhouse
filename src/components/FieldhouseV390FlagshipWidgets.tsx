import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  ArrowUpRight,
  CheckCircle2,
  ClipboardCopy,
  ClipboardPaste,
  Compass,
  Crosshair,
  Download,
  FileCode2,
  FileText,
  Flame,
  Layers,
  MapPin,
  Mic,
  MicOff,
  Minus,
  Plus,
  Printer,
  QrCode,
  Send,
  Share2,
  Sparkles,
  TrendingUp,
} from 'lucide-react';
import {
  DistrictActivityCard,
  DistrictMilestone,
  FieldhouseState,
  FlagshipV390State,
  HmsrTacticalStationPin,
  UnitContactEntry,
} from '../types';
import { computeCompassBearingAndDistance } from '../utils/v360FieldSuite';
import {
  buildDistrictCommissionerHuddlePacket,
  buildFrontierActivitiesHandoffPacket,
  buildGeistCommandCenterHandoffPacket,
  buildShareableVisualBriefHtml,
  buildTroop377CommitteeNightPacket,
  computeUnitMomentumForecasts,
  cycleHmsrStationStatus,
  encodeHmsrMapPinsQr,
  FRONTIER_ACTIVITIES_WEB_URL,
  GEIST_COMMAND_CENTER_WEB_URL,
  HMSR_FIXED_LANDMARKS,
  parseIncomingEcosystemPacket,
  parseVoiceDebriefToContactDraft,
  projectHmsrLatLonToCanvas,
  resolveFlagshipV390,
  VisualBriefTemplateId,
} from '../utils/v390FlagshipSuite';
import { ContactLoggerPrefill } from './ContactLoggerModal';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';

// Minimal Web Speech API typing for Chrome / Android WebView / Edge
interface BrowserSpeechRecognitionInstance {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((ev: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

function createBrowserSpeechRecognizer(): BrowserSpeechRecognitionInstance | null {
  if (typeof window === 'undefined') return null;
  const w = window as unknown as {
    SpeechRecognition?: new () => BrowserSpeechRecognitionInstance;
    webkitSpeechRecognition?: new () => BrowserSpeechRecognitionInstance;
  };
  const Ctor = w.SpeechRecognition || w.webkitSpeechRecognition;
  return Ctor ? new Ctor() : null;
}

// ============================================================================
// 1. HANDS-FREE "DRIVE-HOME VOICE DEBRIEF" -> AUTO-PARSED MY.SCOUTING LOG
// ============================================================================

interface DriveHomeVoiceDebriefCardProps {
  state: FieldhouseState;
  selectedUnitId: string;
  onUpdateV390: (updated: FlagshipV390State) => void;
  onInstantSaveContacts: (entries: UnitContactEntry[]) => void;
  onOpenFullContactLogger: (unitTarget: string, prefill: ContactLoggerPrefill) => void;
  onToast: (msg: string) => void;
}

export const DriveHomeVoiceDebriefCard: React.FC<DriveHomeVoiceDebriefCardProps> = ({
  state,
  selectedUnitId,
  onUpdateV390,
  onInstantSaveContacts,
  onOpenFullContactLogger,
  onToast,
}) => {
  const v390 = resolveFlagshipV390(state.flagshipV390);
  const [transcript, setTranscript] = useState<string>(v390.lastVoiceTranscript || '');
  const [listening, setListening] = useState<boolean>(false);
  const recRef = useRef<BrowserSpeechRecognitionInstance | null>(null);

  useEffect(() => {
    return () => {
      try {
        recRef.current?.stop();
      } catch {
        // ignore
      }
    };
  }, []);

  const parsed = useMemo(
    () =>
      parseVoiceDebriefToContactDraft(
        transcript,
        state.units,
        selectedUnitId || 'pack-358'
      ),
    [transcript, state.units, selectedUnitId]
  );

  const toggleDictation = () => {
    triggerHaptic(10);
    if (listening) {
      recRef.current?.stop();
      setListening(false);
      return;
    }
    const recognizer = createBrowserSpeechRecognizer();
    if (!recognizer) {
      onToast('Use your keyboard microphone key or type a quick 1-sentence debrief below');
      return;
    }
    recognizer.continuous = true;
    recognizer.interimResults = true;
    recognizer.lang = 'en-US';
    const basePrefix = transcript.trim() ? `${transcript.trim()} ` : '';
    recognizer.onresult = (ev) => {
      const pieces: string[] = [];
      for (let i = 0; i < ev.results.length; i += 1) {
        const piece = ev.results[i]?.[0]?.transcript || '';
        if (piece) pieces.push(piece);
      }
      const nextTxt = `${basePrefix}${pieces.join(' ')}`.trim();
      setTranscript(nextTxt);
    };
    recognizer.onerror = () => {
      setListening(false);
    };
    recognizer.onend = () => {
      setListening(false);
    };
    recRef.current = recognizer;
    recognizer.start();
    setListening(true);
  };

  const handleInstantLog = () => {
    if (!transcript.trim()) {
      onToast('Speak or type a quick unit debrief first');
      return;
    }
    triggerHaptic(12);
    const nowIso = new Date().toISOString();
    const todayIso = nowIso.slice(0, 10);
    const targetUnits = parsed.unitTarget.startsWith('paired-')
      ? state.units.filter(
          (u) => u.pairedGroup === parsed.unitTarget.replace('paired-', '')
        )
      : state.units.filter((u) => u.id === parsed.unitTarget);

    const entries: UnitContactEntry[] = (targetUnits.length > 0
      ? targetUnits
      : [state.units[0]]
    ).map((u, idx) => ({
      id: `cnt-voice-${Date.now()}-${idx}`,
      unitId: u.id,
      unitName: u.name,
      contactDate: todayIso,
      contactFormat: parsed.contactFormat,
      leadersSpokenWith: parsed.leadersSpokenWith,
      strengthsObserved: parsed.strengthsObserved,
      collaborativeGoals: parsed.collaborativeGoals,
      followUpAction: parsed.followUpAction,
      followUpDueDate: parsed.followUpDueDate,
      syncedToMyScouting: false,
      createdAt: nowIso,
      updatedAt: nowIso,
    }));

    onInstantSaveContacts(entries);
    setTranscript('');
    onUpdateV390({ ...v390, lastVoiceTranscript: '' });
  };

  return (
    <section id="v390-voice-debrief" className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span
            className="inline-flex items-center gap-1.5 text-[10px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            <Mic className="h-3.5 w-3.5" />
            Hands-Free Drive-Home Debrief · On-Device Only
          </span>
          <h3 className="mt-0.5 text-base sm:text-lg font-extrabold tracking-tight">
            15-Second Voice Note → Auto-Parsed Commissioner Log
          </h3>
        </div>

        <button
          type="button"
          onClick={toggleDictation}
          className={`inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-extrabold transition ${
            listening
              ? 'bg-rose-500 text-white ring-2 ring-rose-300 animate-pulse'
              : 'fh-btn-primary'
          }`}
        >
          {listening ? (
            <>
              <MicOff className="h-3.5 w-3.5" />
              <span>Stop Listening</span>
            </>
          ) : (
            <>
              <Mic className="h-3.5 w-3.5" />
              <span>Start Voice Debrief</span>
            </>
          )}
        </button>
      </div>

      <textarea
        rows={2}
        value={transcript}
        onChange={(e) => {
          setTranscript(e.target.value);
          onUpdateV390({ ...v390, lastVoiceTranscript: e.target.value });
        }}
        placeholder='Speak or type naturally: "Visited Pack and Troop 358, talked with Terence Wade and William Lander, strong winter den plans, working on AOL crossover visit, follow up next Thursday on registrar sync."'
        className="fh-input w-full text-xs"
      />

      {transcript.trim().length > 0 && (
        <div className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-full bg-amber-500/20 px-2.5 py-0.5 font-extrabold text-amber-300">
                {parsed.unitDisplayLabel}
              </span>
              <span className="rounded-full bg-white/10 px-2.5 py-0.5 font-bold">
                {parsed.contactFormat}
              </span>
              <span className="opacity-80">
                Leaders: <strong>{parsed.leadersSpokenWith}</strong>
              </span>
            </div>
            <span className="font-mono text-[11px] text-emerald-300">
              Follow-Up Due: {parsed.followUpDueDate}
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-2 text-[11px]">
            <div className="rounded-xl bg-black/20 p-2.5">
              <span className="block font-extrabold text-emerald-300">Strengths</span>
              <p className="mt-0.5 opacity-85">{parsed.strengthsObserved}</p>
            </div>
            <div className="rounded-xl bg-black/20 p-2.5">
              <span className="block font-extrabold text-amber-300">Collaborative Goals</span>
              <p className="mt-0.5 opacity-85">{parsed.collaborativeGoals}</p>
            </div>
            <div className="rounded-xl bg-black/20 p-2.5">
              <span className="block font-extrabold text-sky-300">Follow-Up Action</span>
              <p className="mt-0.5 opacity-85">{parsed.followUpAction}</p>
            </div>
          </div>

          <div className="flex flex-wrap justify-end gap-2 pt-1">
            <button
              type="button"
              onClick={() =>
                onOpenFullContactLogger(parsed.unitTarget, {
                  strengths: parsed.strengthsObserved,
                  goals: parsed.collaborativeGoals,
                  followUp: parsed.followUpAction,
                })
              }
              className="fh-btn-tonal px-3.5 py-1.5 text-xs font-bold"
            >
              Review in Full Logger
            </button>
            <button
              type="button"
              onClick={handleInstantLog}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-4 py-1.5 text-xs"
            >
              <Send className="h-3.5 w-3.5" />
              <span>1-Tap Instant Log</span>
            </button>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 2. COMMISSIONER EARLY-WARNING & UNIT MOMENTUM FORECASTING ENGINE
// ============================================================================

interface UnitMomentumForecastCardProps {
  state: FieldhouseState;
  onSelectUnit: (unitId: string) => void;
  onStartCoachingLog: (unitId: string, recommendedMove: string) => void;
}

export const UnitMomentumForecastCard: React.FC<UnitMomentumForecastCardProps> = ({
  state,
  onSelectUnit,
  onStartCoachingLog,
}) => {
  const forecasts = useMemo(() => computeUnitMomentumForecasts(state), [state]);

  return (
    <section id="v390-momentum-forecast" className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span
            className="inline-flex items-center gap-1.5 text-[10px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            <TrendingUp className="h-3.5 w-3.5" />
            60–90 Day Early-Warning &amp; Unit Service Plan Engine
          </span>
          <h3 className="mt-0.5 text-base sm:text-lg font-extrabold tracking-tight">
            6-Unit Momentum Forecast &amp; Recommended Coaching Moves
          </h3>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {forecasts.map((f) => {
          const badgeClass =
            f.band === 'priority-coaching'
              ? 'bg-rose-500/20 text-rose-300 border-rose-400/40'
              : f.band === 'watch-60d'
                ? 'bg-amber-500/20 text-amber-300 border-amber-400/40'
                : 'bg-emerald-500/20 text-emerald-300 border-emerald-400/40';

          return (
            <article key={f.unitId} className="fieldhouse-subcard p-3.5 space-y-2 text-xs">
              <div className="flex items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => onSelectUnit(f.unitId)}
                  className="text-sm font-extrabold hover:underline text-left"
                >
                  {f.unitName}
                </button>
                <span
                  className={`rounded-full border px-2.5 py-0.5 font-mono text-[10px] font-extrabold ${badgeClass}`}
                >
                  {f.score100}/100 · {f.bandLabel}
                </span>
              </div>

              <ul className="space-y-0.5 text-[11px] opacity-80">
                {f.signals.slice(0, 2).map((sig, idx) => (
                  <li key={idx}>• {sig}</li>
                ))}
              </ul>

              <div className="rounded-xl bg-black/20 p-2.5 text-[11px] flex items-center justify-between gap-2">
                <span className="opacity-90">
                  <strong className="text-amber-300">USP Move:</strong>{' '}
                  {f.recommendedServiceMove}
                </span>
                <button
                  type="button"
                  onClick={() => onStartCoachingLog(f.unitId, f.recommendedServiceMove)}
                  className="fh-btn-tonal shrink-0 px-2.5 py-1 text-[11px] font-bold"
                >
                  Log
                </button>
              </div>
            </article>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 3. OFFLINE HMSR CAMPUS & KLONDIKE STATION TACTICAL VECTOR MAP
// ============================================================================

interface OfflineHmsrTacticalMapCardProps {
  v390?: FlagshipV390State;
  onUpdateV390: (updated: FlagshipV390State) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}

export const OfflineHmsrTacticalMapCard: React.FC<OfflineHmsrTacticalMapCardProps> = ({
  v390,
  onUpdateV390,
  onOpenQrSheet,
  onToast,
}) => {
  const ops = resolveFlagshipV390(v390);
  const [liveGps, setLiveGps] = useState<{ lat: number; lon: number } | null>(null);
  const [newPinTitle, setNewPinTitle] = useState('');

  const activePin: HmsrTacticalStationPin =
    ops.hmsrStationPins.find((p) => p.id === ops.selectedMapPinId) ||
    ops.hmsrStationPins[0];

  const originCoord = liveGps || { lat: 40.635, lon: -76.028 }; // Live GPS or Campmaster HQ
  const navInfo = useMemo(
    () =>
      computeCompassBearingAndDistance(
        originCoord.lat,
        originCoord.lon,
        activePin.lat,
        activePin.lon
      ),
    [originCoord.lat, originCoord.lon, activePin.lat, activePin.lon]
  );

  const handleLockGps = () => {
    if (!navigator.geolocation) {
      onToast('Device GPS unavailable — measuring bearing from HMSR Campmaster HQ');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLiveGps({ lat: pos.coords.latitude, lon: pos.coords.longitude });
        onToast(
          `Locked GPS (${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)})`
        );
      },
      () => {
        onToast('GPS permission declined — measuring from HMSR Campmaster HQ');
      },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  };

  const gpsCanvas = liveGps
    ? projectHmsrLatLonToCanvas(liveGps.lat, liveGps.lon)
    : null;

  return (
    <section id="v390-hmsr-map" className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span
            className="inline-flex items-center gap-1.5 text-[10px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            <MapPin className="h-3.5 w-3.5" />
            100% Offline Vector Topo Canvas · Zero Cell Signal Required
          </span>
          <h3 className="mt-0.5 text-base sm:text-lg font-extrabold tracking-tight">
            HMSR Campus &amp; Klondike Tactical Station Map
          </h3>
        </div>

        <div className="flex items-center gap-1.5">
          <button
            type="button"
            onClick={handleLockGps}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
          >
            <Crosshair className="h-3.5 w-3.5 text-emerald-300" />
            <span>{liveGps ? 'GPS Active' : 'Lock My GPS'}</span>
          </button>

          <button
            type="button"
            onClick={() => {
              const qrPayload = encodeHmsrMapPinsQr(ops.hmsrStationPins);
              const readable = ops.hmsrStationPins
                .map(
                  (p) =>
                    `${p.code} ${p.title} (${p.lat.toFixed(4)}, ${p.lon.toFixed(4)}) [${p.status}${
                      p.hasWarmingTent ? ' • Warm Tent' : ''
                    }]`
                )
                .join('\n');
              onOpenQrSheet({
                mode: 'qr',
                title: 'HMSR Klondike Tactical Map Pins',
                subtitle: `${ops.hmsrStationPins.length} Stations • Offline QR Sync`,
                qrText: qrPayload,
                fullText: `HMSR TACTICAL STATIONS\n${readable}\n\n${qrPayload}`,
              });
            }}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
          >
            <QrCode className="h-3.5 w-3.5" />
            <span>Beam Map QR</span>
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
        {/* OFFLINE VECTOR TOPOGRAPHIC SVG CANVAS */}
        <div className="lg:col-span-7 rounded-2xl overflow-hidden border border-emerald-400/20 bg-[#0b1913] relative">
          <svg
            viewBox="0 0 100 72"
            className="w-full h-auto block select-none"
            role="img"
            aria-label="Hawk Mountain Scout Reservation offline vector trail and station map"
          >
            {/* Topographic Elevation Contours */}
            <ellipse
              cx="54"
              cy="28"
              rx="42"
              ry="22"
              fill="none"
              stroke="rgba(118,211,158,0.10)"
              strokeWidth="0.4"
              strokeDasharray="1.5 1"
            />
            <ellipse
              cx="58"
              cy="22"
              rx="28"
              ry="13"
              fill="none"
              stroke="rgba(118,211,158,0.14)"
              strokeWidth="0.4"
            />
            {/* HMSR Lake / Waterfront */}
            <path
              d="M 55 48 Q 66 44 74 51 Q 70 60 58 58 Q 50 55 55 48 Z"
              fill="rgba(56,189,248,0.18)"
              stroke="rgba(56,189,248,0.45)"
              strokeWidth="0.45"
            />
            {/* Main Camp Loop Road & North Ridge Sled Trail */}
            <path
              d="M 20 62 Q 32 48 44 45 T 68 34 T 78 18"
              fill="none"
              stroke="rgba(243,190,88,0.35)"
              strokeWidth="0.8"
              strokeDasharray="1.6 1.1"
            />
            <path
              d="M 44 45 Q 36 30 34 22 T 56 24"
              fill="none"
              stroke="rgba(243,190,88,0.28)"
              strokeWidth="0.65"
              strokeDasharray="1.2 1"
            />

            {/* North Compass Rose */}
            <g transform="translate(8, 9)">
              <circle r="4" fill="rgba(0,0,0,0.45)" stroke="rgba(255,255,255,0.2)" strokeWidth="0.3" />
              <text
                x="0"
                y="1.1"
                textAnchor="middle"
                fill="#f3be58"
                fontSize="3.1"
                fontWeight="800"
              >
                N▲
              </text>
            </g>

            {/* Fixed HMSR Landmarks */}
            {HMSR_FIXED_LANDMARKS.map((lm) => {
              const pt = projectHmsrLatLonToCanvas(lm.lat, lm.lon);
              const yScaled = (pt.yPct * 72) / 100;
              return (
                <g key={lm.id} transform={`translate(${pt.xPct}, ${yScaled})`}>
                  <rect
                    x="-3.6"
                    y="-2.2"
                    width="7.2"
                    height="4.4"
                    rx="1.1"
                    fill={lm.kind === 'medical' ? '#7f1d1d' : '#163528'}
                    stroke={lm.kind === 'medical' ? '#fca5a5' : 'rgba(255,255,255,0.35)'}
                    strokeWidth="0.35"
                  />
                  <text
                    x="0"
                    y="0.9"
                    textAnchor="middle"
                    fill="#edf5f0"
                    fontSize="2.3"
                    fontWeight="700"
                  >
                    {lm.code}
                  </text>
                </g>
              );
            })}

            {/* Interactive Klondike Tactical Station Pins */}
            {ops.hmsrStationPins.map((pin) => {
              const pt = projectHmsrLatLonToCanvas(pin.lat, pin.lon);
              const yScaled = (pt.yPct * 72) / 100;
              const isSelected = pin.id === activePin.id;
              const fill =
                pin.status === 'Hold'
                  ? '#ef4444'
                  : pin.status === 'Active Patrol'
                    ? '#f59e0b'
                    : '#10b981';

              return (
                <g
                  key={pin.id}
                  transform={`translate(${pt.xPct}, ${yScaled})`}
                  onClick={() => {
                    triggerHaptic(6);
                    onUpdateV390({ ...ops, selectedMapPinId: pin.id });
                  }}
                  style={{ cursor: 'pointer' }}
                >
                  {isSelected && (
                    <circle
                      r="5.2"
                      fill="none"
                      stroke="#f3be58"
                      strokeWidth="0.55"
                    />
                  )}
                  <circle r="3.4" fill={fill} stroke="#09130f" strokeWidth="0.5" />
                  <text
                    x="0"
                    y="0.9"
                    textAnchor="middle"
                    fill="#07130e"
                    fontSize="2.2"
                    fontWeight="900"
                  >
                    {pin.code.replace('ST-', 'S')}
                  </text>
                  {pin.hasWarmingTent && (
                    <text x="3.5" y="-2.2" fontSize="2.8">
                      🔥
                    </text>
                  )}
                </g>
              );
            })}

            {/* Live Phone GPS Dot (if within HMSR bounds) */}
            {gpsCanvas && gpsCanvas.insideBounds && (
              <g
                transform={`translate(${gpsCanvas.xPct}, ${
                  (gpsCanvas.yPct * 72) / 100
                })`}
              >
                <circle r="3.8" fill="rgba(56,189,248,0.28)" />
                <circle r="1.9" fill="#38bdf8" stroke="#ffffff" strokeWidth="0.45" />
              </g>
            )}
          </svg>
        </div>

        {/* SELECTED STATION INSPECTOR & TELEMETRY */}
        <div className="lg:col-span-5 space-y-3">
          <div className="fieldhouse-subcard p-4 space-y-2.5 text-xs">
            <div className="flex items-start justify-between gap-2">
              <div>
                <span className="font-mono text-[11px] font-bold text-amber-300">
                  {activePin.code} · {activePin.lat.toFixed(4)}, {activePin.lon.toFixed(4)}
                </span>
                <h4 className="text-sm font-extrabold">{activePin.title}</h4>
              </div>
              <button
                type="button"
                onClick={() =>
                  onUpdateV390({
                    ...ops,
                    hmsrStationPins: ops.hmsrStationPins.map((p) =>
                      p.id === activePin.id
                        ? { ...p, status: cycleHmsrStationStatus(p.status) }
                        : p
                    ),
                  })
                }
                className="fh-btn-tonal px-2.5 py-1 text-[11px] font-extrabold"
              >
                {activePin.status} ↻
              </button>
            </div>

            <div className="rounded-xl bg-black/25 p-2.5 flex items-center justify-between font-mono text-xs">
              <span className="inline-flex items-center gap-1.5 text-emerald-300 font-bold">
                <Compass className="h-3.5 w-3.5" />
                {navInfo.bearingDeg}° {navInfo.cardinal}
              </span>
              <span>
                {navInfo.distanceYards} yds from {liveGps ? 'My GPS' : 'HQ Parade'}
              </span>
            </div>

            <div className="flex items-center justify-between gap-2 pt-1">
              <button
                type="button"
                onClick={() =>
                  onUpdateV390({
                    ...ops,
                    hmsrStationPins: ops.hmsrStationPins.map((p) =>
                      p.id === activePin.id
                        ? { ...p, hasWarmingTent: !p.hasWarmingTent }
                        : p
                    ),
                  })
                }
                className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-bold ${
                  activePin.hasWarmingTent
                    ? 'bg-amber-500/25 text-amber-200 ring-1 ring-amber-400'
                    : 'fh-btn-tonal opacity-75'
                }`}
              >
                <Flame className="h-3 w-3" />
                <span>{activePin.hasWarmingTent ? 'Warming Tent ON' : 'No Warm Tent'}</span>
              </button>

              <div className="flex items-center gap-1.5">
                <span className="text-[11px] opacity-75">Queue:</span>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateV390({
                      ...ops,
                      hmsrStationPins: ops.hmsrStationPins.map((p) =>
                        p.id === activePin.id
                          ? {
                              ...p,
                              patrolQueueCount: Math.max(0, p.patrolQueueCount - 1),
                            }
                          : p
                      ),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <strong className="font-mono w-5 text-center">
                  {activePin.patrolQueueCount}
                </strong>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateV390({
                      ...ops,
                      hmsrStationPins: ops.hmsrStationPins.map((p) =>
                        p.id === activePin.id
                          ? { ...p, patrolQueueCount: p.patrolQueueCount + 1 }
                          : p
                      ),
                    })
                  }
                  className="fh-btn-primary h-7 w-7 flex items-center justify-center"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap gap-1.5">
            {ops.hmsrStationPins.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => onUpdateV390({ ...ops, selectedMapPinId: p.id })}
                className={`rounded-full px-2.5 py-1 text-[11px] font-bold ${
                  p.id === activePin.id ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {p.code}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!newPinTitle.trim()) return;
              const nextNum = ops.hmsrStationPins.length + 1;
              const baseCoord = liveGps || {
                lat: 40.6358 + (nextNum % 4) * 0.0007,
                lon: -76.0275 + (nextNum % 3) * 0.0009,
              };
              const created: HmsrTacticalStationPin = {
                id: `pin-custom-${Date.now()}`,
                code: `ST-${nextNum}`,
                title: newPinTitle.trim(),
                lat: baseCoord.lat,
                lon: baseCoord.lon,
                status: 'Open',
                hasWarmingTent: false,
                patrolQueueCount: 0,
              };
              onUpdateV390({
                ...ops,
                selectedMapPinId: created.id,
                hmsrStationPins: [...ops.hmsrStationPins, created],
              });
              setNewPinTitle('');
              onToast(`Pinned ${created.code} on HMSR tactical map`);
            }}
            className="flex gap-1.5"
          >
            <input
              type="text"
              value={newPinTitle}
              onChange={(e) => setNewPinTitle(e.target.value)}
              placeholder="+ Drop new station pin (uses live GPS)..."
              className="fh-input flex-1 text-xs py-1.5"
            />
            <button type="submit" className="fh-btn-tonal px-3 text-xs font-bold">
              + Pin
            </button>
          </form>
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 4. CROSS-APP PIXEL ECOSYSTEM BRIDGE (FIELDHOUSE <-> ACTIVITIES HUB & COMMAND)
// ============================================================================

interface CrossAppEcosystemBridgeCardProps {
  state: FieldhouseState;
  onApplyImportedPacket: (
    updatedActivities?: DistrictActivityCard[],
    addedMilestones?: DistrictMilestone[]
  ) => void;
  onToast: (msg: string) => void;
}

export const CrossAppEcosystemBridgeCard: React.FC<CrossAppEcosystemBridgeCardProps> = ({
  state,
  onApplyImportedPacket,
  onToast,
}) => {
  const [importDraft, setImportDraft] = useState('');

  const handleImportRaw = (raw: string) => {
    const parsed = parseIncomingEcosystemPacket(raw);
    if (!parsed) {
      onToast('No Frontier Ecosystem packet detected in text');
      return;
    }
    let nextActivities: DistrictActivityCard[] | undefined;
    if (parsed.patrolCountUpdate) {
      const upd = parsed.patrolCountUpdate;
      nextActivities = state.districtActivities.map((a) =>
        a.title.toLowerCase().includes(upd.activityTitleContains.toLowerCase())
          ? { ...a, patrolCount: upd.patrolCount }
          : a
      );
    }
    const addedMs: DistrictMilestone[] | undefined =
      parsed.incomingMilestones && parsed.incomingMilestones.length > 0
        ? parsed.incomingMilestones.map((m, idx) => ({
            id: `ms-eco-${Date.now()}-${idx}`,
            title: m.title,
            date: m.date,
            category: 'Roundtable',
            isFrontier: true,
            location: m.location,
          }))
        : undefined;

    onApplyImportedPacket(nextActivities, addedMs);
    setImportDraft('');
    onToast(`Synced packet from ${parsed.sourceApp}`);
  };

  return (
    <section id="v390-ecosystem-bridge" className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span
            className="inline-flex items-center gap-1.5 text-[10px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            <Layers className="h-3.5 w-3.5" />
            Sibling App Ecosystem Handoff · Zero Re-Typing
          </span>
          <h3 className="mt-0.5 text-base sm:text-lg font-extrabold tracking-tight">
            Frontier Activities Hub &amp; Geist Command Center Bridge
          </h3>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <div className="flex items-center justify-between">
            <strong className="text-sm">Frontier Activities Hub</strong>
            <span className="font-mono text-[10px] text-amber-300">
              com.chadgeist.frontieractivities
            </span>
          </div>
          <p className="opacity-75">
            Beams active Frontier District events, HMSR Klondike station pins, FRS radio channels, and NWS wind-chill cycle.
          </p>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={async () => {
                const pkt = buildFrontierActivitiesHandoffPacket(state);
                await navigator.clipboard?.writeText(pkt);
                onToast('Copied Event Packet — opening Frontier Activities Hub');
                window.open(FRONTIER_ACTIVITIES_WEB_URL, '_blank', 'noopener,noreferrer');
              }}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
            >
              <span>Beam &amp; Open Activities Hub</span>
              <ArrowUpRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <div className="flex items-center justify-between">
            <strong className="text-sm">Geist Command Center</strong>
            <span className="font-mono text-[10px] text-emerald-300">
              com.geist.commandcenter
            </span>
          </div>
          <p className="opacity-75">
            Beams your top 3 unit visit priorities, Oley Roundtable date, unsynced `my.scouting` count, and Feb 8 Troop 377 focus.
          </p>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={async () => {
                const pkt = buildGeistCommandCenterHandoffPacket(state);
                await navigator.clipboard?.writeText(pkt);
                onToast('Copied Weekly Scouting Priorities — opening Geist Command Center');
                window.open(GEIST_COMMAND_CENTER_WEB_URL, '_blank', 'noopener,noreferrer');
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
            >
              <span>Beam &amp; Open Command Center</span>
              <ArrowUpRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <input
          type="text"
          value={importDraft}
          onChange={(e) => setImportDraft(e.target.value)}
          placeholder="Paste FFH1|ECOSYSTEM|... packet from Activities Hub or Command Center..."
          className="fh-input flex-1 min-w-[220px] text-xs py-1.5"
        />
        <button
          type="button"
          onClick={async () => {
            if (importDraft.trim()) {
              handleImportRaw(importDraft);
              return;
            }
            try {
              const clip = await navigator.clipboard.readText();
              handleImportRaw(clip);
            } catch {
              onToast('Paste packet into the box first');
            }
          }}
          className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
        >
          <ClipboardPaste className="h-3.5 w-3.5" />
          <span>Import Sibling Packet</span>
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 5. ZERO-LOGIN MOBILE HTML "CREW & KEY-3 VISUAL BRIEFS" + 6. COMMITTEE PACKETS
// ============================================================================

interface VisualBriefAndCommitteeSuiteProps {
  state: FieldhouseState;
  defaultCommitteeRole?: 'district' | 'troop377';
  onOpenReportModal: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}

export const VisualBriefAndCommitteeSuite: React.FC<
  VisualBriefAndCommitteeSuiteProps
> = ({
  state,
  defaultCommitteeRole = 'district',
  onOpenReportModal,
  onToast,
}) => {
  const [templateId, setTemplateId] =
    useState<VisualBriefTemplateId>('feb8-delivery-crew');
  const [targetUnitId, setTargetUnitId] = useState<string>(
    state.units[0]?.id || 'pack-358'
  );
  const [committeeRole, setCommitteeRole] = useState<'district' | 'troop377'>(
    defaultCommitteeRole
  );

  const brief = useMemo(
    () => buildShareableVisualBriefHtml(state, templateId, targetUnitId),
    [state, templateId, targetUnitId]
  );

  const committeePacketText = useMemo(
    () =>
      committeeRole === 'district'
        ? buildDistrictCommissionerHuddlePacket(state)
        : buildTroop377CommitteeNightPacket(state),
    [state, committeeRole]
  );

  const handleDownloadHtmlBrief = () => {
    const blob = new Blob([brief.html], { type: 'text/html;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = brief.filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast(`Downloaded zero-login mobile brief (${brief.filename})`);
  };

  const handlePrintHtmlBrief = () => {
    const win = window.open('', '_blank');
    if (!win) {
      handleDownloadHtmlBrief();
      return;
    }
    win.document.write(brief.html);
    win.document.close();
    win.focus();
  };

  return (
    <section
      id="v390-visual-briefs"
      className="fieldhouse-card p-5 space-y-5"
    >
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
        {/* LEFT: 1-TAP ZERO-LOGIN MOBILE HTML VISUAL BRIEFS */}
        <div className="lg:col-span-6 fieldhouse-subcard p-4 space-y-3 text-xs">
          <div>
            <span className="inline-flex items-center gap-1 text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
              <FileCode2 className="h-3.5 w-3.5" />
              Zero-Login Crew &amp; Key-3 Visual Briefs
            </span>
            <h3 className="text-sm font-extrabold">
              1-Page Mobile HTML / PDF Card (Confidentiality-Safe)
            </h3>
            <p className="mt-0.5 opacity-75">
              Automatically strips private commissioner coaching notes so you can safely text or email the card to volunteers or Key-3 leaders.
            </p>
          </div>

          <div className="flex flex-wrap gap-1.5">
            {(
              [
                ['feb8-delivery-crew', 'Feb 8 Delivery Crew'],
                ['klondike-station-card', 'Jan 16 Klondike Judge'],
                ['unit-key3-2027-sheet', 'Unit Key-3 2027 Sheet'],
              ] as [VisualBriefTemplateId, string][]
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                onClick={() => setTemplateId(id)}
                className={`rounded-full px-3 py-1 text-[11px] font-bold ${
                  templateId === id ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          {templateId === 'unit-key3-2027-sheet' && (
            <select
              value={targetUnitId}
              onChange={(e) => setTargetUnitId(e.target.value)}
              aria-label="Select unit for Key-3 visual sheet"
              className="fh-input w-full text-xs"
            >
              {state.units.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.name}
                </option>
              ))}
            </select>
          )}

          <div className="flex flex-wrap gap-2 pt-1">
            <button
              type="button"
              onClick={handleDownloadHtmlBrief}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
            >
              <Download className="h-3.5 w-3.5" />
              <span>Download .html Card</span>
            </button>
            <button
              type="button"
              onClick={handlePrintHtmlBrief}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
            >
              <Printer className="h-3.5 w-3.5" />
              <span>Preview / PDF</span>
            </button>
            <button
              type="button"
              onClick={async () => {
                if (navigator.share) {
                  navigator
                    .share({ title: brief.title, text: brief.plainSummary })
                    .catch(() => {});
                } else {
                  await navigator.clipboard?.writeText(brief.plainSummary);
                  onToast('Copied clean visual brief summary');
                }
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
            >
              <Share2 className="h-3.5 w-3.5" />
              <span>Share</span>
            </button>
          </div>
        </div>

        {/* RIGHT: ROLE-SEPARATED COMMITTEE-NIGHT PACKET BUILDER */}
        <div className="lg:col-span-6 fieldhouse-subcard p-4 space-y-3 text-xs">
          <div>
            <span className="inline-flex items-center gap-1 text-[10px] font-extrabold uppercase tracking-wider text-emerald-300">
              <CheckCircle2 className="h-3.5 w-3.5" />
              Role-Separated Committee-Night Packets
            </span>
            <h3 className="text-sm font-extrabold">
              6:15 PM Andy &amp; Abby Huddle vs. Troop 377 Committee
            </h3>
            <p className="mt-0.5 opacity-75">
              Keeps Frontier District Commissioner metrics cleanly separated from Troop 377 ASM &amp; Special Events reports.
            </p>
          </div>

          <div className="flex flex-wrap gap-1.5">
            <button
              type="button"
              onClick={() => setCommitteeRole('district')}
              className={`rounded-full px-3 py-1 text-[11px] font-bold ${
                committeeRole === 'district' ? 'fh-btn-primary' : 'fh-btn-tonal'
              }`}
            >
              6:15 PM District Huddle (Andy &amp; Abby)
            </button>
            <button
              type="button"
              onClick={() => setCommitteeRole('troop377')}
              className={`rounded-full px-3 py-1 text-[11px] font-bold ${
                committeeRole === 'troop377' ? 'fh-btn-primary' : 'fh-btn-tonal'
              }`}
            >
              Troop 377 Committee Night
            </button>
          </div>

          <div className="flex flex-wrap gap-2 pt-1">
            <button
              type="button"
              onClick={() =>
                onOpenReportModal({
                  mode: 'report',
                  title:
                    committeeRole === 'district'
                      ? 'Frontier District 6:15 PM Commissioner Huddle Packet'
                      : 'Troop 377 ASM & Special Events Committee Report',
                  subtitle: 'Role-Separated Executive Packet • Zero Youth PII',
                  qrText: committeePacketText.slice(0, 380),
                  fullText: committeePacketText,
                })
              }
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
            >
              <FileText className="h-3.5 w-3.5" />
              <span>Open &amp; Print Packet</span>
            </button>

            <button
              type="button"
              onClick={async () => {
                await navigator.clipboard?.writeText(committeePacketText);
                onToast(
                  committeeRole === 'district'
                    ? 'Copied 6:15 PM District Huddle packet for Google Docs'
                    : 'Copied Troop 377 Committee report for Google Docs'
                );
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              <span>Copy for Google Docs</span>
            </button>
          </div>
        </div>
      </div>
    </section>
  );
};
