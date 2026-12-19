import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  Camera,
  Download,
  Minus,
  Pause,
  Play,
  Plus,
  QrCode,
  RotateCcw,
  Trash2,
  Trophy,
} from 'lucide-react';
import { StationJudgeEntry, StationJudgeState } from '../types';
import { DEFAULT_STATION_JUDGE } from '../utils/v220DefaultsAndHelpers';
import {
  computeOverallDistrictStandings,
  encodeStationQrPayload,
} from '../utils/workspaceMergeAndClean';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import { ActionOverflowMenu } from './ProUiPrimitives';
import { SledInspectionAndDispatchStrip } from './FieldhouseV310Widgets';

interface StationJudgeCardProps {
  stationJudge?: StationJudgeState;
  onUpdateStationJudge: (updated: StationJudgeState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenQrScanner?: () => void;
  onToast: (msg: string) => void;
}

export const StationJudgeCard: React.FC<StationJudgeCardProps> = ({
  stationJudge,
  onUpdateStationJudge,
  onOpenQrSheet,
  onOpenQrScanner,
  onToast,
}) => {
  const judge = stationJudge || DEFAULT_STATION_JUDGE;
  const [secondsRemaining, setSecondsRemaining] = useState<number>(
    (judge.timerMinutesDefault || 12) * 60
  );
  const [timerRunning, setTimerRunning] = useState<boolean>(false);
  const [newPatrolLabel, setNewPatrolLabel] = useState<string>('');

  useEffect(() => {
    if (!timerRunning) return;
    const interval = setInterval(() => {
      setSecondsRemaining((prev) => {
        if (prev <= 1) {
          setTimerRunning(false);
          triggerHaptic(40);
          onToast('Scenario clock expired');
          return 0;
        }
        if (prev === 121) {
          triggerHaptic(20);
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(interval);
  }, [timerRunning, onToast]);

  const rankedEntries = useMemo(() => {
    return [...judge.entries].sort((a, b) => {
      const totalA =
        a.patrolMethodScore + a.technicalSkillScore + a.scoutSpiritScore + a.safetyGearScore;
      const totalB =
        b.patrolMethodScore + b.technicalSkillScore + b.scoutSpiritScore + b.safetyGearScore;
      return totalB - totalA;
    });
  }, [judge.entries]);

  const scannedStationNames = Object.keys(judge.multiStationScores || {});
  const overallDistrictStandings = useMemo(
    () => computeOverallDistrictStandings(judge),
    [judge]
  );

  const mm = String(Math.floor(secondsRemaining / 60)).padStart(2, '0');
  const ss = String(secondsRemaining % 60).padStart(2, '0');
  const isWarningWindow = secondsRemaining > 0 && secondsRemaining <= 120;

  const updateScore = (
    entryId: string,
    field: keyof Pick<
      StationJudgeEntry,
      'patrolMethodScore' | 'technicalSkillScore' | 'scoutSpiritScore' | 'safetyGearScore'
    >,
    delta: number
  ) => {
    triggerHaptic(5);
    onUpdateStationJudge({
      ...judge,
      entries: judge.entries.map((e) =>
        e.id === entryId
          ? { ...e, [field]: Math.max(0, Math.min(25, e[field] + delta)) }
          : e
      ),
    });
  };

  const handleAddPatrol = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = newPatrolLabel.trim();
    if (!cleaned) return;
    triggerHaptic(8);
    onUpdateStationJudge({
      ...judge,
      entries: [
        ...judge.entries,
        {
          id: `st-${Date.now()}`,
          unitAndPatrolName: cleaned,
          patrolMethodScore: 20,
          technicalSkillScore: 20,
          scoutSpiritScore: 22,
          safetyGearScore: 20,
          judgeNote: '',
        },
      ],
    });
    setNewPatrolLabel('');
  };

  const buildLeaderboardSummary = () => {
    const lines = rankedEntries.map((entry, idx) => {
      const total =
        entry.patrolMethodScore +
        entry.technicalSkillScore +
        entry.scoutSpiritScore +
        entry.safetyGearScore;
      return `#${idx + 1} ${entry.unitAndPatrolName}: ${total}/100 (Patrol Method ${entry.patrolMethodScore} | Tech ${entry.technicalSkillScore} | Spirit ${entry.scoutSpiritScore} | Safety/Gear ${entry.safetyGearScore})`;
    });
    return [
      `FRONTIER STATION JUDGE LEADERBOARD — ${judge.activeStationName}`,
      `--------------------------------------------------`,
      ...lines,
    ].join('\n');
  };

  const handleOpenStationQr = () => {
    const summary = buildLeaderboardSummary();
    const structuredQr = encodeStationQrPayload(judge.activeStationName, rankedEntries);
    onOpenQrSheet({
      mode: 'qr',
      title: judge.activeStationName,
      subtitle: `${rankedEntries.length} patrols scored • Ready for Mayor QR camera scan`,
      qrText: structuredQr,
      fullText: `${summary}\n\nQR Sync Payload:\n${structuredQr}`,
    });
  };

  const handleExportCsv = () => {
    const header =
      'Rank,Unit_And_Patrol,Total_100,Patrol_Method_25,Technical_25,Scout_Spirit_25,Safety_Gear_25,Judge_Note';
    const rows = rankedEntries.map((e, idx) => {
      const total =
        e.patrolMethodScore + e.technicalSkillScore + e.scoutSpiritScore + e.safetyGearScore;
      const safeName = `"${e.unitAndPatrolName.replace(/"/g, '""')}"`;
      const safeNote = `"${(e.judgeNote || '').replace(/"/g, '""')}"`;
      return `${idx + 1},${safeName},${total},${e.patrolMethodScore},${e.technicalSkillScore},${e.scoutSpiritScore},${e.safetyGearScore},${safeNote}`;
    });
    const blob = new Blob([[header, ...rows].join('\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `frontier-station-scores-${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast('Downloaded station CSV');
  };

  return (
    <section
      aria-label="Station Judge and Stopwatch"
      className="fieldhouse-card p-5 space-y-4"
    >
      {/* Clean Header: 1 Primary CTA + `⋯` Overflow */}
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <span
            className="text-[11px] font-bold uppercase tracking-wider"
            style={{ color: 'var(--fh-ink-muted)' }}
          >
            Station Judge &amp; Mayor Tabulator
          </span>
          <input
            type="text"
            value={judge.activeStationName}
            onChange={(e) =>
              onUpdateStationJudge({ ...judge, activeStationName: e.target.value })
            }
            aria-label="Active station name"
            className="mt-0.5 w-full bg-transparent text-lg font-extrabold tracking-tight focus:outline-none"
          />
        </div>

        <div className="flex items-center gap-1.5 shrink-0">
          {onOpenQrScanner ? (
            <button
              type="button"
              onClick={onOpenQrScanner}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <Camera className="h-3.5 w-3.5" />
              Scan QR
            </button>
          ) : (
            <button
              type="button"
              onClick={handleOpenStationQr}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <QrCode className="h-3.5 w-3.5" />
              Station QR
            </button>
          )}
          <ActionOverflowMenu
            ariaLabel="Station Judge export actions"
            items={[
              {
                id: 'qr',
                label: 'Show Station QR & 1-Page Sheet',
                icon: <QrCode className="h-3.5 w-3.5" />,
                onSelect: handleOpenStationQr,
              },
              {
                id: 'csv',
                label: 'Download CSV Scorecard',
                icon: <Download className="h-3.5 w-3.5" />,
                onSelect: handleExportCsv,
              },
              ...(scannedStationNames.length > 0
                ? [
                    {
                      id: 'clear-scans',
                      label: `Clear ${scannedStationNames.length} Scanned Station(s)`,
                      icon: <Trash2 className="h-3.5 w-3.5" />,
                      danger: true,
                      onSelect: () =>
                        onUpdateStationJudge({ ...judge, multiStationScores: {} }),
                    },
                  ]
                : []),
            ]}
          />
        </div>
      </div>

      {/* Multi-Station Overall District Standings (Appears automatically once QRs are scanned) */}
      {scannedStationNames.length > 0 && (
        <div className="fieldhouse-hero p-4 space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <span className="inline-flex items-center gap-1.5 text-xs font-extrabold text-amber-300">
              <Trophy className="h-4 w-4" />
              District Overall Standings ({scannedStationNames.length + 1} Stations Merged)
            </span>
          </div>
          <div className="space-y-1.5 text-xs tabular-nums">
            {overallDistrictStandings.slice(0, 5).map((row, idx) => (
              <div
                key={row.unitAndPatrolName}
                className="flex items-center justify-between rounded-xl bg-black/25 px-3 py-2"
              >
                <span className="font-bold">
                  #{idx + 1} {row.unitAndPatrolName}{' '}
                  <span className="opacity-70">({row.stationsCompleted} stn)</span>
                </span>
                <strong className="font-mono text-amber-300">
                  {row.totalPoints} pts (avg {row.averagePerStation})
                </strong>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Klondike / First Aid Meet Patrol Check-In & 25-Pt Sled/Kit Gear Inspection */}
      <SledInspectionAndDispatchStrip
        stationJudge={judge}
        onUpdateStationJudge={onUpdateStationJudge}
        onStartClockForPatrol={() => {
          setSecondsRemaining((judge.timerMinutesDefault || 12) * 60);
          setTimerRunning(true);
        }}
        onToast={onToast}
      />

      {/* Problem Countdown Stopwatch */}
      <div
        className={`fieldhouse-subcard p-4 flex flex-wrap items-center justify-between gap-3 tabular-nums ${
          secondsRemaining === 0
            ? 'border border-rose-500/50'
            : isWarningWindow
              ? 'border border-amber-400/50'
              : ''
        }`}
      >
        <div className="flex items-center gap-3">
          <span
            className={`font-mono text-3xl font-extrabold ${
              secondsRemaining === 0
                ? 'text-rose-400'
                : isWarningWindow
                  ? 'text-amber-300'
                  : ''
            }`}
            style={secondsRemaining > 120 ? { color: 'var(--fh-primary)' } : undefined}
          >
            {mm}:{ss}
          </span>
          <div className="flex items-center gap-1">
            {[10, 12, 15, 20].map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => {
                  setTimerRunning(false);
                  setSecondsRemaining(m * 60);
                  onUpdateStationJudge({ ...judge, timerMinutesDefault: m });
                }}
                className={`rounded-full px-2.5 py-1 text-[11px] font-bold ${
                  judge.timerMinutesDefault === m ? 'fh-btn-primary' : 'fh-btn-tonal opacity-75'
                }`}
              >
                {m}m
              </button>
            ))}
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              triggerHaptic(10);
              setTimerRunning((r) => !r);
            }}
            className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs"
          >
            {timerRunning ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
            {timerRunning ? 'Pause' : 'Start'}
          </button>
          <button
            type="button"
            onClick={() => {
              setTimerRunning(false);
              setSecondsRemaining((judge.timerMinutesDefault || 12) * 60);
            }}
            className="fh-btn-tonal inline-flex h-10 items-center gap-1 px-3 text-xs"
            aria-label="Reset clock"
          >
            <RotateCcw className="h-3.5 w-3.5" />
          </button>
        </div>
      </div>

      {/* Add Patrol */}
      <form onSubmit={handleAddPatrol} className="flex gap-2">
        <input
          type="text"
          placeholder="Unit # & Patrol Name (e.g. Troop 358 • Cobra Patrol)"
          value={newPatrolLabel}
          onChange={(e) => setNewPatrolLabel(e.target.value)}
          className="fh-input flex-1 text-xs"
        />
        <button type="submit" className="fh-btn-tonal px-4 text-xs">
          + Patrol
        </button>
      </form>

      {/* Ranked Patrol List */}
      <div className="space-y-2.5 tabular-nums">
        {rankedEntries.map((entry, idx) => {
          const total =
            entry.patrolMethodScore +
            entry.technicalSkillScore +
            entry.scoutSpiritScore +
            entry.safetyGearScore;
          return (
            <div key={entry.id} className="fieldhouse-subcard p-3.5 space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 min-w-0">
                  <span
                    className={`inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-full font-mono text-[11px] font-extrabold ${
                      idx === 0 ? 'bg-[#f3be58] text-[#0b1b14]' : 'bg-white/10'
                    }`}
                  >
                    {idx + 1}
                  </span>
                  <span className="text-xs sm:text-sm font-extrabold truncate">
                    {entry.unitAndPatrolName}
                  </span>
                </div>
                <div className="flex items-center gap-1.5 shrink-0">
                  <span
                    className="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 font-mono text-xs font-extrabold"
                    style={{
                      backgroundColor: 'var(--fh-secondary-container)',
                      color: 'var(--fh-primary)',
                    }}
                  >
                    <Award className="h-3 w-3" />
                    {total}
                  </span>
                  <button
                    type="button"
                    aria-label={`Remove ${entry.unitAndPatrolName}`}
                    onClick={() =>
                      onUpdateStationJudge({
                        ...judge,
                        entries: judge.entries.filter((e) => e.id !== entry.id),
                      })
                    }
                    className="p-1.5 opacity-60 hover:opacity-100 text-rose-400"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                {[
                  { key: 'patrolMethodScore' as const, label: 'Patrol' },
                  { key: 'technicalSkillScore' as const, label: 'Skill' },
                  { key: 'scoutSpiritScore' as const, label: 'Spirit' },
                  { key: 'safetyGearScore' as const, label: 'Gear' },
                ].map((cat) => (
                  <div
                    key={cat.key}
                    className="fieldhouse-tile-high flex items-center justify-between rounded-xl px-2.5 py-1.5"
                  >
                    <span className="text-[11px] font-semibold opacity-75">{cat.label}</span>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => updateScore(entry.id, cat.key, -1)}
                        className="fh-btn-tonal h-5 w-5 flex items-center justify-center"
                      >
                        <Minus className="h-2.5 w-2.5" />
                      </button>
                      <span className="font-mono text-xs font-extrabold w-4 text-center">
                        {entry[cat.key]}
                      </span>
                      <button
                        type="button"
                        onClick={() => updateScore(entry.id, cat.key, 1)}
                        className="fh-btn-primary h-5 w-5 flex items-center justify-center"
                      >
                        <Plus className="h-2.5 w-2.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};
