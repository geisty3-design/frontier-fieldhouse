import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  Download,
  Minus,
  Pause,
  Play,
  Plus,
  QrCode,
  RotateCcw,
  Timer,
  Trash2,
} from 'lucide-react';
import { StationJudgeEntry, StationJudgeState } from '../types';
import { DEFAULT_STATION_JUDGE } from '../utils/v220DefaultsAndHelpers';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';

interface StationJudgeCardProps {
  stationJudge?: StationJudgeState;
  onUpdateStationJudge: (updated: StationJudgeState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}

export const StationJudgeCard: React.FC<StationJudgeCardProps> = ({
  stationJudge,
  onUpdateStationJudge,
  onOpenQrSheet,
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
          onToast('Station Problem Clock Expired!');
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
      return `#${idx + 1} ${entry.unitAndPatrolName}: ${total}/100 (Patrol:${entry.patrolMethodScore} Tech:${entry.technicalSkillScore} Spirit:${entry.scoutSpiritScore} Safety:${entry.safetyGearScore})`;
    });
    return [
      `FRONTIER STATION SCORECARD — ${judge.activeStationName.toUpperCase()}`,
      `Patrol-Level Scoring Only (Zero Youth PII)`,
      `--------------------------------------------------`,
      ...lines,
    ].join('\n');
  };

  const handleExportCsv = () => {
    triggerHaptic(8);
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
    onToast('Downloaded Frontier Station Scorecard CSV!');
  };

  return (
    <section
      aria-label="Klondike and First Aid Meet Station Judge and Stopwatch"
      className="fieldhouse-card p-5 sm:p-6 space-y-5"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1 flex-1 min-w-[220px]">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-500/20 px-3 py-1 text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
            <Timer className="h-3.5 w-3.5" />
            Offline Station Judge Mode · Patrol-Level Only
          </span>
          <input
            type="text"
            value={judge.activeStationName}
            onChange={(e) =>
              onUpdateStationJudge({ ...judge, activeStationName: e.target.value })
            }
            aria-label="Active Klondike or First Aid Station Name"
            className="mt-1 w-full bg-transparent text-lg sm:text-xl font-extrabold tracking-tight focus:outline-none"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => {
              triggerHaptic(8);
              const summary = buildLeaderboardSummary();
              onOpenQrSheet({
                mode: 'qr',
                title: judge.activeStationName,
                subtitle: `${rankedEntries.length} Patrols Scored • Offline Master Table Handoff`,
                qrText: summary,
                fullText: summary,
              });
            }}
            className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
          >
            <QrCode className="h-3.5 w-3.5" />
            QR / Print Scores
          </button>
          <button
            type="button"
            onClick={handleExportCsv}
            className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
          >
            <Download className="h-3.5 w-3.5" />
            CSV
          </button>
        </div>
      </div>

      {/* Patrol Problem Countdown Stopwatch */}
      <div
        className={`fieldhouse-subcard p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4 ${
          secondsRemaining === 0
            ? 'border border-rose-500/50'
            : isWarningWindow
              ? 'border border-amber-400/50'
              : ''
        }`}
      >
        <div>
          <span
            className="block text-[11px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-ink-muted)' }}
          >
            Patrol Scenario Clock {isWarningWindow ? '• 2-MIN WARNING' : ''}
          </span>
          <div className="mt-1 flex items-baseline gap-3">
            <span
              className={`font-mono text-3xl sm:text-4xl font-extrabold ${
                secondsRemaining === 0
                  ? 'text-rose-400'
                  : isWarningWindow
                    ? 'text-amber-300'
                    : ''
              }`}
              style={
                secondsRemaining > 120 ? { color: 'var(--fh-primary)' } : undefined
              }
            >
              {mm}:{ss}
            </span>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => setSecondsRemaining((s) => Math.max(60, s - 60))}
                className="fh-btn-tonal px-2.5 py-1 text-[11px]"
              >
                -1m
              </button>
              <button
                type="button"
                onClick={() => setSecondsRemaining((s) => s + 60)}
                className="fh-btn-tonal px-2.5 py-1 text-[11px]"
              >
                +1m
              </button>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              triggerHaptic(10);
              setTimerRunning((r) => !r);
            }}
            className="fh-btn-primary inline-flex h-11 items-center gap-2 px-5 text-xs"
          >
            {timerRunning ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />}
            {timerRunning ? 'Pause' : 'Start Clock'}
          </button>
          <button
            type="button"
            onClick={() => {
              triggerHaptic(8);
              setTimerRunning(false);
              setSecondsRemaining((judge.timerMinutesDefault || 12) * 60);
            }}
            className="fh-btn-tonal inline-flex h-11 items-center gap-1.5 px-4 text-xs"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Reset
          </button>
        </div>
      </div>

      {/* Add Patrol Input (Unit # + Patrol Name Only — Zero Youth PII) */}
      <form onSubmit={handleAddPatrol} className="flex flex-col gap-2 sm:flex-row">
        <input
          type="text"
          placeholder="Add Unit # & Patrol Name (e.g. Troop 358 • Cobra Patrol — no youth names)"
          value={newPatrolLabel}
          onChange={(e) => setNewPatrolLabel(e.target.value)}
          className="fh-input flex-1"
        />
        <button type="submit" className="fh-btn-tonal px-5 py-2.5 text-xs font-extrabold">
          + Add Patrol to Pad
        </button>
      </form>

      {/* Live Ranked Patrol Leaderboard & 100-Pt Rubric */}
      <div className="space-y-3">
        {rankedEntries.map((entry, idx) => {
          const total =
            entry.patrolMethodScore +
            entry.technicalSkillScore +
            entry.scoutSpiritScore +
            entry.safetyGearScore;
          return (
            <div key={entry.id} className="fieldhouse-subcard p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <span
                    className={`inline-flex h-7 w-7 items-center justify-center rounded-full font-mono text-xs font-extrabold ${
                      idx === 0
                        ? 'bg-[#f3be58] text-[#0b1b14]'
                        : 'bg-white/10 text-emerald-200'
                    }`}
                  >
                    #{idx + 1}
                  </span>
                  <span className="text-sm font-extrabold">{entry.unitAndPatrolName}</span>
                </div>
                <div className="flex items-center gap-2">
                  <span
                    className="inline-flex items-center gap-1 rounded-full px-3 py-1 font-mono text-xs font-extrabold"
                    style={{
                      backgroundColor: 'var(--fh-secondary-container)',
                      color: 'var(--fh-primary)',
                    }}
                  >
                    <Award className="h-3.5 w-3.5" />
                    {total} / 100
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
                    className="fh-btn-tonal p-2 text-rose-400"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
                {[
                  { key: 'patrolMethodScore' as const, label: 'Patrol Method' },
                  { key: 'technicalSkillScore' as const, label: 'Tech / First Aid' },
                  { key: 'scoutSpiritScore' as const, label: 'Scout Spirit' },
                  { key: 'safetyGearScore' as const, label: 'Gear & Safety' },
                ].map((cat) => (
                  <div key={cat.key} className="fieldhouse-tile-high rounded-2xl px-3 py-2">
                    <span
                      className="block text-[10px] font-bold"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {cat.label} (/25)
                    </span>
                    <div className="mt-1 flex items-center justify-between">
                      <button
                        type="button"
                        onClick={() => updateScore(entry.id, cat.key, -1)}
                        className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                      >
                        <Minus className="h-3 w-3" />
                      </button>
                      <span className="font-mono text-xs font-extrabold">{entry[cat.key]}</span>
                      <button
                        type="button"
                        onClick={() => updateScore(entry.id, cat.key, 1)}
                        className="fh-btn-primary h-6 w-6 flex items-center justify-center"
                      >
                        <Plus className="h-3 w-3" />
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
