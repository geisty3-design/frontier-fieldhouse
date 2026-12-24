import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Award,
  CheckCircle2,
  ClipboardCopy,
  Clock,
  Compass,
  Download,
  Fingerprint,
  Flag,
  History,
  Lock,
  Minus,
  Plus,
  Printer,
  QrCode,
  RotateCcw,
  Scale,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Trash2,
  Trophy,
  Unlock,
  Wrench,
} from 'lucide-react';
import {
  FieldhouseState,
  MissionModeId,
  PlatformV400State,
  QuartermasterDutyState,
  TabId,
  UnitServicePlanGoal,
  UspGoalCategory,
} from '../types';
import { DEFAULT_QUARTERMASTER_DUTY } from '../utils/v220DefaultsAndHelpers';
import { resolveFieldOpsV370 } from '../utils/v370FieldSuite';
import { resolveFlagshipV390 } from '../utils/v390FlagshipSuite';
import {
  buildMissionCockpitTiles,
  buildPatrolAwardCertificateHtml,
  computeCheckpointDiff,
  computeMayorHqRaceStandings,
  createFieldCheckpoint,
  createUspGoalFromTemplate,
  cycleUspGoalStatus,
  evaluateGta2027GrandfatheringReferee,
  evaluateTroop377OutingLifecycle,
  evaluateYouthTentingAndBuddyMatrix,
  formatKey3UnitGoalSheet,
  formatUnitServicePlanForMyScouting,
  hashVaultPin,
  MISSION_MODES,
  resolvePlatformV400,
  USP_COACHING_TEMPLATES,
  verifyVaultPin,
} from '../utils/v400PlatformSuite';
import { triggerHaptic } from './HeaderMilestones';

function downloadHtmlCard(filename: string, html: string) {
  const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

function openPrintableHtmlWindow(html: string) {
  const win = window.open('', '_blank');
  if (!win) return false;
  win.document.open();
  win.document.write(html);
  win.document.close();
  setTimeout(() => {
    win.focus();
    win.print();
  }, 200);
  return true;
}

function toBase64Url(buf: ArrayBuffer): string {
  const bytes = new Uint8Array(buf);
  let bin = '';
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function fromBase64Url(str: string): ArrayBuffer {
  const pad = str.length % 4 === 0 ? '' : '='.repeat(4 - (str.length % 4));
  const b64 = str.replace(/-/g, '+').replace(/_/g, '/') + pad;
  const bin = atob(b64);
  const buf = new ArrayBuffer(bin.length);
  const out = new Uint8Array(buf);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return buf;
}

// ============================================================================
// 1. ROLE-AWARE "MISSION MODE" SWITCHER & UNIFIED TODAY COCKPIT
// ============================================================================

interface MissionModeCockpitCardProps {
  state: FieldhouseState;
  onUpdateV400: (updated: PlatformV400State) => void;
  onNavigateAction: (tab: TabId, domId?: string) => void;
  onOpenQuickContact: () => void;
  onOpenQrScanner: () => void;
  onToast: (msg: string) => void;
}

export const MissionModeCockpitCard: React.FC<MissionModeCockpitCardProps> = ({
  state,
  onUpdateV400,
  onNavigateAction,
  onOpenQuickContact,
  onOpenQrScanner,
  onToast,
}) => {
  const v400 = resolvePlatformV400(state.platformV400);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const activeMeta =
    MISSION_MODES.find((m) => m.id === v400.missionMode) || MISSION_MODES[0];
  const tiles = useMemo(() => buildMissionCockpitTiles(state), [state]);

  // Live Klondike Warming Rotation Countdown Timer + Browser Notification
  const [nowMs, setNowMs] = useState<number>(() => Date.now());
  const notifiedRotationRef = useRef<number | null>(null);

  const rotationDurationMs = Math.max(5, v370.klondikeWarmupMinutes || 30) * 60_000;
  const rotationStarted = v400.klondikeRotationStartedEpochMs;
  const remainingRotationSec =
    rotationStarted !== null
      ? Math.max(0, Math.ceil((rotationStarted + rotationDurationMs - nowMs) / 1000))
      : null;

  useEffect(() => {
    if (rotationStarted === null) return;
    const t = setInterval(() => setNowMs(Date.now()), 1000);
    return () => clearInterval(t);
  }, [rotationStarted]);

  useEffect(() => {
    if (
      rotationStarted !== null &&
      remainingRotationSec === 0 &&
      notifiedRotationRef.current !== rotationStarted
    ) {
      notifiedRotationRef.current = rotationStarted;
      triggerHaptic(40);
      onToast('Klondike Warming Rotation DUE — check station crews & patrols!');
      if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
        try {
          new Notification('Frontier Fieldhouse — Klondike Warming Rotation Due', {
            body: `${v370.klondikeWarmupMinutes}m cold-weather rotation expired. Rotate patrols/judges through warming tent.`,
          });
        } catch {
          // ignore
        }
      }
    }
  }, [onToast, remainingRotationSec, rotationStarted, v370.klondikeWarmupMinutes]);

  const handleSelectMode = (modeId: MissionModeId) => {
    triggerHaptic(10);
    const meta = MISSION_MODES.find((m) => m.id === modeId) || MISSION_MODES[0];
    onUpdateV400({
      ...v400,
      missionMode: modeId,
    });
    onNavigateAction(meta.primaryTab);
    onToast(`Mission Mode: ${meta.title}`);
  };

  const handleStartKlondikeRotationTimer = async () => {
    triggerHaptic(12);
    if (typeof Notification !== 'undefined' && Notification.permission === 'default') {
      try {
        await Notification.requestPermission();
      } catch {
        // ignore
      }
    }
    const started = Date.now();
    setNowMs(started);
    onUpdateV400({
      ...v400,
      klondikeRotationStartedEpochMs: started,
    });
    onToast(`Started ${v370.klondikeWarmupMinutes}m Klondike warming rotation clock`);
  };

  return (
    <section
      id="v400-mission-cockpit"
      className="fieldhouse-card p-5 sm:p-6 space-y-4 border border-amber-400/30"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <span className="inline-flex items-center gap-1 rounded-full bg-amber-500/20 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
              <Sparkles className="h-3 w-3" />
              {activeMeta.badge} · v4.0
            </span>
            {remainingRotationSec !== null && (
              <span className="inline-flex items-center gap-1 rounded-full bg-sky-500/20 px-2.5 py-0.5 text-[10px] font-extrabold font-mono text-sky-200">
                <Clock className="h-3 w-3" />
                {remainingRotationSec > 0
                  ? `Warm-Up ${Math.floor(remainingRotationSec / 60)}:${String(
                      remainingRotationSec % 60
                    ).padStart(2, '0')}`
                  : 'ROTATION DUE!'}
              </span>
            )}
          </div>
          <h2 className="mt-1 text-base sm:text-lg font-extrabold">{activeMeta.title}</h2>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            {activeMeta.subtitle}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={onOpenQuickContact}
            className="fh-btn-primary inline-flex h-9 items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold"
          >
            <Compass className="h-3.5 w-3.5" />
            + Log Visit
          </button>
          {v400.missionMode === 'hmsr-klondike-command' && (
            <>
              <button
                type="button"
                onClick={handleStartKlondikeRotationTimer}
                className="inline-flex h-9 items-center gap-1.5 rounded-full px-3 text-xs font-extrabold"
                style={{
                  backgroundColor: 'var(--fh-surface-high)',
                  border: '1px solid var(--fh-outline)',
                }}
              >
                <Clock className="h-3.5 w-3.5 text-amber-300" />
                {v370.klondikeWarmupMinutes}m Clock
              </button>
              <button
                type="button"
                onClick={onOpenQrScanner}
                className="inline-flex h-9 items-center gap-1.5 rounded-full px-3 text-xs font-extrabold"
                style={{
                  backgroundColor: 'var(--fh-surface-high)',
                  border: '1px solid var(--fh-outline)',
                }}
              >
                <QrCode className="h-3.5 w-3.5 text-emerald-300" />
                Scan Mayor QR
              </button>
            </>
          )}
        </div>
      </div>

      {/* 5 Mission Mode Switcher Pills */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        {MISSION_MODES.map((m) => {
          const active = m.id === v400.missionMode;
          return (
            <button
              key={m.id}
              type="button"
              onClick={() => handleSelectMode(m.id)}
              className={`shrink-0 rounded-full px-3.5 py-2 text-xs font-extrabold transition ${
                active ? 'fh-btn-primary shadow-sm' : 'opacity-80 hover:opacity-100'
              }`}
              style={
                !active
                  ? {
                      backgroundColor: 'var(--fh-surface-high)',
                      border: '1px solid var(--fh-outline)',
                    }
                  : undefined
              }
            >
              {m.shortLabel}
            </button>
          );
        })}
      </div>

      {/* 3 Live Role-Prioritized Mission Action Tiles */}
      <div className="grid gap-3 md:grid-cols-3">
        {tiles.map((tile) => (
          <button
            key={tile.id}
            type="button"
            onClick={() => {
              triggerHaptic(8);
              onNavigateAction(tile.targetTab, tile.targetDomId);
            }}
            className="text-left rounded-2xl p-3.5 transition hover:border-amber-400/50"
            style={{
              backgroundColor: 'var(--fh-surface-high)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            <div className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
              {tile.eyebrow}
            </div>
            <div className="mt-1 text-sm font-extrabold leading-snug">{tile.headline}</div>
            <div
              className="mt-1 text-xs line-clamp-2"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              {tile.detail}
            </div>
          </button>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 2. BIOMETRIC / PASSKEY "COMMISSIONER VAULT" & TIME-MACHINE CHECKPOINTS
// ============================================================================

interface CommissionerVaultAndCheckpointsCardProps {
  state: FieldhouseState;
  privacyBlurMode: boolean;
  onSetPrivacyBlurMode: (locked: boolean) => void;
  onUpdateV400: (updated: PlatformV400State) => void;
  onRestoreCheckpointState: (restored: FieldhouseState, label: string) => void;
  onToast: (msg: string) => void;
}

const CHECKPOINT_PRESETS = [
  'Jan 1 Cutover Baseline',
  'Pre-Oley Roundtable',
  'Post-Klondike 2027',
  'Pre-Feb 8 Delivery',
];

export const CommissionerVaultAndCheckpointsCard: React.FC<
  CommissionerVaultAndCheckpointsCardProps
> = ({
  state,
  privacyBlurMode,
  onSetPrivacyBlurMode,
  onUpdateV400,
  onRestoreCheckpointState,
  onToast,
}) => {
  const v400 = resolvePlatformV400(state.platformV400);
  const [pinInput, setPinInput] = useState('');
  const [settingNewPin, setSettingNewPin] = useState(false);
  const [checkpointLabel, setCheckpointLabel] = useState('');
  const [selectedCheckpointId, setSelectedCheckpointId] = useState<string>(
    v400.checkpoints[0]?.id || ''
  );

  const hasVaultProtection = Boolean(v400.vaultPinHash || v400.vaultPasskeyCredentialId);
  const supportsWebAuthn =
    typeof window !== 'undefined' && Boolean(window.PublicKeyCredential);

  const activeCheckpoint =
    v400.checkpoints.find((c) => c.id === selectedCheckpointId) ||
    v400.checkpoints[0] ||
    null;

  const diffSummary = useMemo(
    () => (activeCheckpoint ? computeCheckpointDiff(state, activeCheckpoint) : null),
    [activeCheckpoint, state]
  );

  const handleSavePin = () => {
    const cleaned = pinInput.replace(/\D/g, '').slice(0, 6);
    if (cleaned.length < 4) {
      onToast('Enter a 4 to 6 digit Commissioner Vault PIN');
      return;
    }
    onUpdateV400({
      ...v400,
      vaultPinHash: hashVaultPin(cleaned),
      vaultAutoLockConfidential: true,
    });
    setPinInput('');
    setSettingNewPin(false);
    onToast('Saved Commissioner Vault PIN');
  };

  const handleRegisterPasskey = async () => {
    if (!supportsWebAuthn || !navigator.credentials?.create) {
      onToast('Hardware Passkey unavailable in this browser — use 4-digit Vault PIN');
      return;
    }
    try {
      const challengeBuf = new ArrayBuffer(32);
      crypto.getRandomValues(new Uint8Array(challengeBuf));
      const encodedUser = new TextEncoder().encode('chad-geist-14690091');
      const userBuf = new ArrayBuffer(encodedUser.byteLength);
      new Uint8Array(userBuf).set(encodedUser);
      const cred = (await navigator.credentials.create({
        publicKey: {
          challenge: challengeBuf,
          rp: { name: 'Frontier Fieldhouse Commissioner Vault' },
          user: {
            id: userBuf,
            name: 'chad.geist@frontier-fieldhouse',
            displayName: 'Chad D. Geist (Frontier UC)',
          },
          pubKeyCredParams: [
            { type: 'public-key', alg: -7 },
            { type: 'public-key', alg: -257 },
          ],
          authenticatorSelection: {
            authenticatorAttachment: 'platform',
            userVerification: 'required',
          },
          timeout: 45000,
        },
      })) as PublicKeyCredential | null;

      if (cred?.rawId) {
        onUpdateV400({
          ...v400,
          vaultPasskeyCredentialId: toBase64Url(cred.rawId),
          vaultAutoLockConfidential: true,
        });
        onToast('Linked device Fingerprint / Face Passkey to Commissioner Vault');
      }
    } catch {
      onToast('Passkey prompt cancelled — 4-digit Vault PIN remains available');
    }
  };

  const handleLockVault = () => {
    triggerHaptic(12);
    onSetPrivacyBlurMode(true);
    onToast('Commissioner Vault LOCKED — confidential notes masked for tabletop sharing');
  };

  const handleUnlockWithPasskey = async () => {
    if (!v400.vaultPasskeyCredentialId || !navigator.credentials?.get) return;
    try {
      const challengeBuf = new ArrayBuffer(32);
      crypto.getRandomValues(new Uint8Array(challengeBuf));
      const assertion = await navigator.credentials.get({
        publicKey: {
          challenge: challengeBuf,
          allowCredentials: [
            {
              type: 'public-key',
              id: fromBase64Url(v400.vaultPasskeyCredentialId),
            },
          ],
          userVerification: 'required',
          timeout: 45000,
        },
      });
      if (assertion) {
        onSetPrivacyBlurMode(false);
        onToast('Commissioner Vault unlocked via Biometric Passkey');
      }
    } catch {
      onToast('Biometric unlock cancelled');
    }
  };

  const handleUnlockWithPin = () => {
    if (!v400.vaultPinHash) {
      onSetPrivacyBlurMode(false);
      onToast('Privacy Shield unlocked');
      return;
    }
    if (verifyVaultPin(pinInput, v400.vaultPinHash)) {
      setPinInput('');
      onSetPrivacyBlurMode(false);
      onToast('Commissioner Vault unlocked');
    } else {
      triggerHaptic(30);
      onToast('Incorrect Vault PIN');
    }
  };

  const handleCreateCheckpoint = (labelOverride?: string) => {
    const label = (labelOverride || checkpointLabel).trim() || 'Field Checkpoint';
    const created = createFieldCheckpoint(state, label);
    const nextList = [created, ...v400.checkpoints].slice(0, 12);
    onUpdateV400({
      ...v400,
      checkpoints: nextList,
    });
    setSelectedCheckpointId(created.id);
    setCheckpointLabel('');
    onToast(`Saved checkpoint: "${created.label}"`);
  };

  const handleRestoreCheckpoint = () => {
    if (!activeCheckpoint) return;
    try {
      const parsed = JSON.parse(activeCheckpoint.snapshotJson) as FieldhouseState;
      const restored: FieldhouseState = {
        ...parsed,
        platformV400: {
          ...resolvePlatformV400(parsed.platformV400),
          checkpoints: v400.checkpoints,
          vaultPinHash: v400.vaultPinHash,
          vaultPasskeyCredentialId: v400.vaultPasskeyCredentialId,
        },
      };
      onRestoreCheckpointState(restored, activeCheckpoint.label);
    } catch {
      onToast('Could not parse checkpoint snapshot');
    }
  };

  return (
    <section
      id="v400-vault-checkpoints"
      className="fieldhouse-card p-5 sm:p-6 space-y-5"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
            HARDWARE PRIVACY &amp; TIME-MACHINE VAULT
          </span>
          <h3 className="text-base sm:text-lg font-extrabold">
            Biometric Commissioner Vault &amp; Milestone Checkpoints
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Lock confidential coaching notes before handing your screen to a unit leader, and compare progress across monthly checkpoints.
          </p>
        </div>

        <div className="flex items-center gap-2">
          {!privacyBlurMode ? (
            <button
              type="button"
              onClick={handleLockVault}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold"
            >
              <Lock className="h-3.5 w-3.5" />
              Lock Confidential Notes
            </button>
          ) : (
            <span className="inline-flex items-center gap-1.5 rounded-full bg-red-500/20 px-3 py-1 text-xs font-extrabold text-red-200">
              <Lock className="h-3.5 w-3.5" />
              Vault Locked (Notes Masked)
            </span>
          )}
        </div>
      </div>

      {/* Part A: Biometric Passkey + PIN Vault Controls */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-high)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="text-xs font-extrabold">
            Vault Security:{' '}
            <span className="text-amber-300">
              {v400.vaultPasskeyCredentialId && v400.vaultPinHash
                ? 'Biometric Passkey + PIN Armed'
                : v400.vaultPasskeyCredentialId
                  ? 'Biometric Passkey Armed'
                  : v400.vaultPinHash
                    ? '4-Digit PIN Armed'
                    : 'Quick Shield Only (Set PIN or Passkey)'}
            </span>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {supportsWebAuthn && !privacyBlurMode && (
              <button
                type="button"
                onClick={handleRegisterPasskey}
                className="inline-flex h-8 items-center gap-1 rounded-full px-3 text-[11px] font-extrabold"
                style={{
                  backgroundColor: 'var(--fh-surface-low)',
                  border: '1px solid var(--fh-outline)',
                }}
              >
                <Fingerprint className="h-3.5 w-3.5 text-amber-300" />
                {v400.vaultPasskeyCredentialId ? 'Refresh Passkey' : 'Link Biometric Passkey'}
              </button>
            )}
            {!privacyBlurMode && (
              <button
                type="button"
                onClick={() => setSettingNewPin((s) => !s)}
                className="inline-flex h-8 items-center gap-1 rounded-full px-3 text-[11px] font-extrabold"
                style={{
                  backgroundColor: 'var(--fh-surface-low)',
                  border: '1px solid var(--fh-outline)',
                }}
              >
                {v400.vaultPinHash ? 'Change PIN' : 'Set 4-Digit PIN'}
              </button>
            )}
          </div>
        </div>

        {settingNewPin && !privacyBlurMode && (
          <div className="flex flex-wrap items-center gap-2">
            <input
              type="password"
              inputMode="numeric"
              maxLength={6}
              value={pinInput}
              onChange={(e) => setPinInput(e.target.value)}
              placeholder="Enter 4–6 digit PIN"
              className="fh-input h-9 w-44 px-3 text-xs"
            />
            <button
              type="button"
              onClick={handleSavePin}
              className="fh-btn-primary h-9 rounded-full px-3.5 text-xs font-extrabold"
            >
              Save PIN
            </button>
            {hasVaultProtection && (
              <button
                type="button"
                onClick={() => {
                  onUpdateV400({
                    ...v400,
                    vaultPinHash: '',
                    vaultPasskeyCredentialId: undefined,
                    vaultAutoLockConfidential: false,
                  });
                  setSettingNewPin(false);
                  onToast('Cleared Vault PIN & Passkey');
                }}
                className="h-9 rounded-full px-3 text-xs font-bold text-red-300"
              >
                Remove Lock
              </button>
            )}
          </div>
        )}

        {privacyBlurMode && (
          <div className="flex flex-wrap items-center gap-2 pt-1">
            {v400.vaultPasskeyCredentialId && (
              <button
                type="button"
                onClick={handleUnlockWithPasskey}
                className="fh-btn-primary inline-flex h-9 items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold"
              >
                <Fingerprint className="h-3.5 w-3.5" />
                Unlock with Fingerprint / Face
              </button>
            )}
            {v400.vaultPinHash ? (
              <>
                <input
                  type="password"
                  inputMode="numeric"
                  maxLength={6}
                  value={pinInput}
                  onChange={(e) => setPinInput(e.target.value)}
                  placeholder="Vault PIN"
                  className="fh-input h-9 w-36 px-3 text-xs"
                />
                <button
                  type="button"
                  onClick={handleUnlockWithPin}
                  className="fh-btn-primary inline-flex h-9 items-center gap-1 rounded-full px-3.5 text-xs font-extrabold"
                >
                  <Unlock className="h-3.5 w-3.5" />
                  Unlock PIN
                </button>
              </>
            ) : (
              <button
                type="button"
                onClick={() => onSetPrivacyBlurMode(false)}
                className="fh-btn-primary inline-flex h-9 items-center gap-1 rounded-full px-3.5 text-xs font-extrabold"
              >
                <Unlock className="h-3.5 w-3.5" />
                Unlock Notes
              </button>
            )}
          </div>
        )}
      </div>

      {/* Part B: Named Milestone Checkpoints & Live Diff Viewer */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-high)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex items-center gap-2 text-xs font-extrabold text-amber-300">
          <History className="h-4 w-4" />
          <span>Named Milestone Checkpoints &amp; Monthly Diff</span>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <input
            type="text"
            value={checkpointLabel}
            onChange={(e) => setCheckpointLabel(e.target.value)}
            placeholder="Checkpoint name (e.g. Pre-January Oley RT)"
            className="fh-input h-9 flex-1 min-w-[200px] px-3 text-xs"
          />
          <button
            type="button"
            onClick={() => handleCreateCheckpoint()}
            className="fh-btn-primary inline-flex h-9 items-center gap-1 rounded-full px-3.5 text-xs font-extrabold"
          >
            <Plus className="h-3.5 w-3.5" />
            Save Checkpoint
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {CHECKPOINT_PRESETS.map((preset) => (
            <button
              key={preset}
              type="button"
              onClick={() => handleCreateCheckpoint(preset)}
              className="rounded-full px-2.5 py-1 text-[11px] font-bold opacity-85 hover:opacity-100"
              style={{
                backgroundColor: 'var(--fh-surface-low)',
                border: '1px solid var(--fh-outline)',
              }}
            >
              + {preset}
            </button>
          ))}
        </div>

        {v400.checkpoints.length > 0 && activeCheckpoint && diffSummary && (
          <div
            className="rounded-xl p-3.5 space-y-2.5"
            style={{
              backgroundColor: 'var(--fh-surface-low)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <select
                value={activeCheckpoint.id}
                onChange={(e) => setSelectedCheckpointId(e.target.value)}
                className="fh-input h-8 px-2.5 text-xs font-bold"
              >
                {v400.checkpoints.map((cp) => (
                  <option key={cp.id} value={cp.id}>
                    {cp.label} ({cp.createdAt.slice(0, 10)})
                  </option>
                ))}
              </select>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleRestoreCheckpoint}
                  className="inline-flex h-8 items-center gap-1 rounded-full bg-amber-500/20 px-3 text-[11px] font-extrabold text-amber-200"
                >
                  <RotateCcw className="h-3 w-3" />
                  Restore
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const next = v400.checkpoints.filter((c) => c.id !== activeCheckpoint.id);
                    onUpdateV400({ ...v400, checkpoints: next });
                    setSelectedCheckpointId(next[0]?.id || '');
                  }}
                  className="inline-flex h-8 items-center rounded-full px-2 text-red-300"
                  aria-label="Delete checkpoint"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>

            <div className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-300">
              What Changed Since &ldquo;{diffSummary.checkpointLabel}&rdquo; ({diffSummary.createdAtDate}):
            </div>
            <ul className="space-y-1 text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              {diffSummary.narrativeLines.map((line, i) => (
                <li key={i}>• {line}</li>
              ))}
            </ul>
          </div>
        )}
      </div>
    </section>
  );
};

// ============================================================================
// 3. INTERACTIVE SCOUTING AMERICA "UNIT SERVICE PLAN" (USP) CO-BUILDER
// ============================================================================

interface UnitServicePlanBuilderCardProps {
  state: FieldhouseState;
  selectedUnitId: string;
  onSelectUnitId: (uid: string) => void;
  onUpdateV400: (updated: PlatformV400State) => void;
  onIncrementUspRecognitionCount: (unitId: string, count: number) => void;
  onToast: (msg: string) => void;
}

export const UnitServicePlanBuilderCard: React.FC<UnitServicePlanBuilderCardProps> = ({
  state,
  selectedUnitId,
  onSelectUnitId,
  onUpdateV400,
  onIncrementUspRecognitionCount,
  onToast,
}) => {
  const v400 = resolvePlatformV400(state.platformV400);
  const activeUnit =
    state.units.find((u) => u.id === selectedUnitId) || state.units[0];
  const unitGoals = v400.unitServicePlanGoals.filter((g) => g.unitId === activeUnit.id);

  const [customTitle, setCustomTitle] = useState('');
  const [customCategory, setCustomCategory] = useState<UspGoalCategory>(
    'Membership & Renewal'
  );
  const [customOwner, setCustomOwner] = useState('Key 3 Leadership Team');
  const [customTargetDate, setCustomTargetDate] = useState('2027-03-15');
  const [customSupport, setCustomSupport] = useState('');
  const [addingCustom, setAddingCustom] = useState(false);

  const applicableTemplates = USP_COACHING_TEMPLATES.filter(
    (t) => t.forType === 'Both' || t.forType === activeUnit.unitType
  );

  const syncGoals = (nextGoals: UnitServicePlanGoal[]) => {
    onUpdateV400({
      ...v400,
      unitServicePlanGoals: nextGoals,
    });
    const forUnit = nextGoals.filter((g) => g.unitId === activeUnit.id).length;
    onIncrementUspRecognitionCount(activeUnit.id, Math.min(4, Math.max(1, forUnit)));
  };

  const handleAddTemplate = (tplId: string) => {
    const preset = USP_COACHING_TEMPLATES.find((t) => t.id === tplId);
    if (!preset) return;
    const goal = createUspGoalFromTemplate(activeUnit, preset, customTargetDate);
    syncGoals([goal, ...v400.unitServicePlanGoals]);
    onToast(`Added USP goal for ${activeUnit.name}`);
  };

  const handleAddCustomGoal = () => {
    if (!customTitle.trim()) return;
    const created: UnitServicePlanGoal = {
      id: `usp-${activeUnit.id}-${Date.now()}`,
      unitId: activeUnit.id,
      title: customTitle.trim(),
      category: customCategory,
      targetDate: customTargetDate || '2027-03-15',
      status: 'Active',
      unitOwnerRole: customOwner.trim() || 'Key 3 Leadership Team',
      collaborativeSupportNote:
        customSupport.trim() ||
        'Collaborative check-in aligned with unit-chosen priorities.',
      milestones: [
        { id: 'ms-1', label: 'Confirm target plan with unit Key 3', done: false },
        { id: 'ms-2', label: 'Mid-point coaching check-in', done: false },
        { id: 'ms-3', label: 'Celebrate milestone completion', done: false },
      ],
      updatedAt: new Date().toISOString(),
    };
    syncGoals([created, ...v400.unitServicePlanGoals]);
    setCustomTitle('');
    setCustomSupport('');
    setAddingCustom(false);
    onToast(`Saved collaborative USP goal for ${activeUnit.name}`);
  };

  return (
    <section id="v400-usp-builder" className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
            COMMISSIONER AWARD OF EXCELLENCE • DETAILED ASSESSMENT &amp; USP
          </span>
          <h3 className="text-base sm:text-lg font-extrabold">
            Collaborative Unit Service Plan (USP) Co-Builder
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Co-create unit-owned goals with Key-3 leaders and copy straight into my.scouting Commissioner Tools (confidential coaching notes excluded).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={async () => {
              const txt = formatUnitServicePlanForMyScouting(
                activeUnit,
                v400.unitServicePlanGoals,
                state
              );
              await navigator.clipboard?.writeText(txt);
              onToast(`Copied ${activeUnit.name} Detailed Assessment & USP for my.scouting`);
            }}
            className="fh-btn-primary inline-flex h-9 items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy for my.scouting
          </button>
          <button
            type="button"
            onClick={async () => {
              const txt = formatKey3UnitGoalSheet(
                activeUnit,
                v400.unitServicePlanGoals,
                state
              );
              await navigator.clipboard?.writeText(txt);
              onToast(`Copied confidentiality-safe Key-3 Goal Snapshot for ${activeUnit.name}`);
            }}
            className="inline-flex h-9 items-center gap-1.5 rounded-full px-3 text-xs font-extrabold"
            style={{
              backgroundColor: 'var(--fh-surface-high)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            Share with Key 3
          </button>
        </div>
      </div>

      {/* 6-Unit Selector Row */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        {state.units.map((u) => {
          const count = v400.unitServicePlanGoals.filter((g) => g.unitId === u.id).length;
          const active = u.id === activeUnit.id;
          return (
            <button
              key={u.id}
              type="button"
              onClick={() => onSelectUnitId(u.id)}
              className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
                active ? 'fh-btn-primary' : 'opacity-80 hover:opacity-100'
              }`}
              style={
                !active
                  ? {
                      backgroundColor: 'var(--fh-surface-high)',
                      border: '1px solid var(--fh-outline)',
                    }
                  : undefined
              }
            >
              {u.name} ({count})
            </button>
          );
        })}
      </div>

      {/* 1-Tap Scouting America Coaching Templates */}
      <div className="flex flex-wrap items-center gap-2">
        {applicableTemplates.map((tpl) => (
          <button
            key={tpl.id}
            type="button"
            onClick={() => handleAddTemplate(tpl.id)}
            className="rounded-full px-3 py-1.5 text-[11px] font-bold transition hover:border-amber-400/50"
            style={{
              backgroundColor: 'var(--fh-surface-high)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            + {tpl.title.slice(0, 44)}
          </button>
        ))}
        <button
          type="button"
          onClick={() => setAddingCustom((v) => !v)}
          className="rounded-full px-3 py-1.5 text-[11px] font-extrabold text-amber-300"
          style={{
            backgroundColor: 'var(--fh-surface-high)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          {addingCustom ? 'Cancel Custom' : '+ Custom Key-3 Goal'}
        </button>
      </div>

      {addingCustom && (
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{
            backgroundColor: 'var(--fh-surface-high)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <input
            type="text"
            value={customTitle}
            onChange={(e) => setCustomTitle(e.target.value)}
            placeholder={`Unit-owned goal for ${activeUnit.name}`}
            className="fh-input h-9 w-full px-3 text-xs"
          />
          <div className="grid gap-2 sm:grid-cols-3">
            <select
              value={customCategory}
              onChange={(e) => setCustomCategory(e.target.value as UspGoalCategory)}
              className="fh-input h-9 px-2.5 text-xs"
            >
              <option value="Membership & Renewal">Membership &amp; Renewal</option>
              <option value="Key-3 & Leadership">Key-3 &amp; Leadership</option>
              <option value="Outdoor & Program">Outdoor &amp; Program</option>
              <option value="Advancement & Bridging">Advancement &amp; Bridging</option>
            </select>
            <input
              type="text"
              value={customOwner}
              onChange={(e) => setCustomOwner(e.target.value)}
              placeholder="Unit Owner Role (e.g. Cubmaster & CC)"
              className="fh-input h-9 px-3 text-xs"
            />
            <input
              type="date"
              value={customTargetDate}
              onChange={(e) => setCustomTargetDate(e.target.value)}
              className="fh-input h-9 px-3 text-xs"
            />
          </div>
          <input
            type="text"
            value={customSupport}
            onChange={(e) => setCustomSupport(e.target.value)}
            placeholder="Collaborative Commissioner support step (shared with Key 3)"
            className="fh-input h-9 w-full px-3 text-xs"
          />
          <button
            type="button"
            onClick={handleAddCustomGoal}
            className="fh-btn-primary h-9 rounded-full px-4 text-xs font-extrabold"
          >
            Save Goal to {activeUnit.name} USP
          </button>
        </div>
      )}

      {/* Active Unit Goals List */}
      {unitGoals.length === 0 ? (
        <div
          className="rounded-2xl p-4 text-xs"
          style={{
            backgroundColor: 'var(--fh-surface-high)',
            color: 'var(--fh-ink-muted)',
          }}
        >
          No Unit Service Plan goals added for <strong>{activeUnit.name}</strong> yet — tap one of the Scouting America coaching templates above during your next Key-3 check-in.
        </div>
      ) : (
        <div className="space-y-3">
          {unitGoals.map((goal) => (
            <div
              key={goal.id}
              className="rounded-2xl p-4 space-y-2.5"
              style={{
                backgroundColor: 'var(--fh-surface-high)',
                border: '1px solid var(--fh-outline)',
              }}
            >
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <span className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
                    {goal.category} · Lead: {goal.unitOwnerRole} · Target {goal.targetDate}
                  </span>
                  <div className="text-sm font-extrabold">{goal.title}</div>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      const nextStatus = cycleUspGoalStatus(goal.status);
                      syncGoals(
                        v400.unitServicePlanGoals.map((g) =>
                          g.id === goal.id
                            ? { ...g, status: nextStatus, updatedAt: new Date().toISOString() }
                            : g
                        )
                      );
                    }}
                    className="rounded-full bg-emerald-500/20 px-3 py-1 text-[11px] font-extrabold text-emerald-200"
                  >
                    {goal.status}
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      syncGoals(v400.unitServicePlanGoals.filter((g) => g.id !== goal.id))
                    }
                    className="p-1 text-red-300 opacity-80 hover:opacity-100"
                    aria-label="Delete USP goal"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                {goal.collaborativeSupportNote}
              </p>

              <div className="space-y-1.5 pt-1">
                {goal.milestones.map((ms) => (
                  <label
                    key={ms.id}
                    className="flex items-center gap-2.5 text-xs cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={ms.done}
                      onChange={() => {
                        syncGoals(
                          v400.unitServicePlanGoals.map((g) =>
                            g.id !== goal.id
                              ? g
                              : {
                                  ...g,
                                  updatedAt: new Date().toISOString(),
                                  milestones: g.milestones.map((m) =>
                                    m.id === ms.id ? { ...m, done: !m.done } : m
                                  ),
                                }
                          )
                        );
                      }}
                      className="h-4 w-4 rounded accent-amber-400"
                    />
                    <span className={ms.done ? 'line-through opacity-65' : ''}>
                      {ms.label}
                    </span>
                  </label>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. KLONDIKE & FIRST-AID MEET "MAYOR HQ RACE CONTROL" + AWARD CERTIFICATES
// ============================================================================

interface MayorHqRaceControlCardProps {
  state: FieldhouseState;
  onUpdateV400: (updated: PlatformV400State) => void;
  onOpenQrScanner: () => void;
  onToast: (msg: string) => void;
}

export const MayorHqRaceControlCard: React.FC<MayorHqRaceControlCardProps> = ({
  state,
  onUpdateV400,
  onOpenQrScanner,
  onToast,
}) => {
  const v400 = resolvePlatformV400(state.platformV400);
  const v390 = resolveFlagshipV390(state.flagshipV390);
  const standings = useMemo(() => computeMayorHqRaceStandings(state), [state]);
  const stationCodes = v390.hmsrStationPins.map((p) => p.code);
  const [newPatrolDraft, setNewPatrolDraft] = useState('');
  const [eventName, setEventName] = useState(
    '2027 Frontier District Klondike Derby — Hawk Mountain Scout Reservation'
  );

  // Merge scored patrols + manually tracked trail patrols (patrol names only — zero youth PII)
  const trackedPatrols = useMemo(() => {
    const byName = new Map(
      v400.patrolTrailAccountability.map((p) => [p.patrolName.toLowerCase(), p])
    );
    for (const s of standings) {
      const key = s.unitAndPatrolName.toLowerCase();
      if (!byName.has(key)) {
        byName.set(key, {
          patrolName: s.unitAndPatrolName,
          clearedStationCodes: [],
          lastSeenHHMM: '--:--',
        });
      }
    }
    return Array.from(byName.values());
  }, [standings, v400.patrolTrailAccountability]);

  const toggleStationCleared = (patrolName: string, stationCode: string) => {
    triggerHaptic(8);
    const nowHHMM = new Date().toTimeString().slice(0, 5);
    const existing = v400.patrolTrailAccountability.find(
      (p) => p.patrolName.toLowerCase() === patrolName.toLowerCase()
    );
    const nextList = existing
      ? v400.patrolTrailAccountability.map((p) => {
          if (p.patrolName.toLowerCase() !== patrolName.toLowerCase()) return p;
          const has = p.clearedStationCodes.includes(stationCode);
          return {
            ...p,
            clearedStationCodes: has
              ? p.clearedStationCodes.filter((c) => c !== stationCode)
              : [...p.clearedStationCodes, stationCode],
            lastSeenHHMM: nowHHMM,
          };
        })
      : [
          ...v400.patrolTrailAccountability,
          {
            patrolName,
            clearedStationCodes: [stationCode],
            lastSeenHHMM: nowHHMM,
          },
        ];

    onUpdateV400({
      ...v400,
      patrolTrailAccountability: nextList,
    });
  };

  const handleAddTrackedPatrol = () => {
    const cleaned = newPatrolDraft.trim();
    if (!cleaned) return;
    if (
      v400.patrolTrailAccountability.some(
        (p) => p.patrolName.toLowerCase() === cleaned.toLowerCase()
      )
    ) {
      setNewPatrolDraft('');
      return;
    }
    onUpdateV400({
      ...v400,
      patrolTrailAccountability: [
        ...v400.patrolTrailAccountability,
        {
          patrolName: cleaned,
          clearedStationCodes: [],
          lastSeenHHMM: new Date().toTimeString().slice(0, 5),
        },
      ],
    });
    setNewPatrolDraft('');
    onToast(`Added ${cleaned} to HMSR trail accountability board`);
  };

  return (
    <section
      id="v400-mayor-race-control"
      className="fieldhouse-card p-5 sm:p-6 space-y-5"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
            MAYOR HQ RACE CONTROL • TIE-BREAKER &amp; CERTIFICATES
          </span>
          <h3 className="text-base sm:text-lg font-extrabold">
            District Leaderboard, Trail Check-In &amp; Award Certificates
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Scan Mayor QR sheets, verify every patrol sled clears the trail before dark, and print instant Gold/Silver/Bronze &amp; Spirit certificates (zero youth PII).
          </p>
        </div>

        <button
          type="button"
          onClick={onOpenQrScanner}
          className="fh-btn-primary inline-flex h-9 items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold"
        >
          <QrCode className="h-3.5 w-3.5" />
          Scan Station Mayor QR
        </button>
      </div>

      <input
        type="text"
        value={eventName}
        onChange={(e) => setEventName(e.target.value)}
        className="fh-input h-9 w-full px-3 text-xs font-bold"
        aria-label="Certificate Event Title"
      />

      {/* District Leaderboard + 1-Tap HTML / Print Award Certificates */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-high)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex items-center justify-between">
          <span className="inline-flex items-center gap-1.5 text-xs font-extrabold text-amber-300">
            <Trophy className="h-4 w-4" />
            Official District Standings ({standings.length} Scored Patrols)
          </span>
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Tie-Break: Total → Spirit → Patrol Method
          </span>
        </div>

        {standings.length === 0 ? (
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            No patrol scores scanned or entered yet — score patrols in the Station Judge tab or tap <strong>Scan Station Mayor QR</strong> above.
          </p>
        ) : (
          <div className="space-y-2.5">
            {standings.map((row) => {
              const cert = buildPatrolAwardCertificateHtml(eventName, row, state);
              return (
                <div
                  key={row.unitAndPatrolName}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl p-3"
                  style={{
                    backgroundColor: 'var(--fh-surface-low)',
                    border: '1px solid var(--fh-outline)',
                  }}
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="rounded-full bg-amber-500/20 px-2 py-0.5 text-[11px] font-extrabold font-mono text-amber-300">
                        #{row.rank}
                      </span>
                      <span className="text-sm font-extrabold">
                        {row.unitAndPatrolName}
                      </span>
                      <span className="text-[11px] font-bold text-emerald-300">
                        {row.ribbonTitle}
                      </span>
                    </div>
                    <div
                      className="mt-0.5 text-[11px]"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {row.totalPoints} pts ({row.stationsCompleted} stn · Spirit{' '}
                      {row.spiritPoints} · {row.tieBreakReason})
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => {
                        const ok = openPrintableHtmlWindow(cert.html);
                        if (!ok) {
                          downloadHtmlCard(cert.filename, cert.html);
                          onToast(`Downloaded ${cert.filename}`);
                        }
                      }}
                      className="fh-btn-primary inline-flex h-8 items-center gap-1 rounded-full px-3 text-[11px] font-extrabold"
                    >
                      <Printer className="h-3 w-3" />
                      Certificate
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        downloadHtmlCard(cert.filename, cert.html);
                        onToast(`Saved ${cert.filename}`);
                      }}
                      className="inline-flex h-8 items-center gap-1 rounded-full px-2.5 text-[11px] font-bold"
                      style={{
                        backgroundColor: 'var(--fh-surface-high)',
                        border: '1px solid var(--fh-outline)',
                      }}
                    >
                      <Download className="h-3 w-3" />
                      .HTML
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Patrol Trail Station Accountability Matrix */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{
          backgroundColor: 'var(--fh-surface-high)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-extrabold text-emerald-300">
            <Flag className="h-4 w-4" />
            HMSR Patrol Sled Trail Accountability (Zero Youth PII)
          </span>
          <div className="flex items-center gap-1.5">
            <input
              type="text"
              value={newPatrolDraft}
              onChange={(e) => setNewPatrolDraft(e.target.value)}
              placeholder="Add Unit + Patrol (e.g. Troop 358 Wolf)"
              className="fh-input h-8 w-52 px-2.5 text-xs"
            />
            <button
              type="button"
              onClick={handleAddTrackedPatrol}
              className="fh-btn-primary h-8 rounded-full px-3 text-xs font-extrabold"
            >
              + Sled
            </button>
          </div>
        </div>

        {trackedPatrols.length === 0 ? (
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Add participating patrol sleds above at morning check-in to track live station clearances across {stationCodes.join(', ')}.
          </p>
        ) : (
          <div className="space-y-2">
            {trackedPatrols.map((p) => {
              const allCleared =
                stationCodes.length > 0 &&
                stationCodes.every((code) => p.clearedStationCodes.includes(code));
              return (
                <div
                  key={p.patrolName}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl p-2.5"
                  style={{
                    backgroundColor: 'var(--fh-surface-low)',
                    border: '1px solid var(--fh-outline)',
                  }}
                >
                  <div>
                    <span className="text-xs font-extrabold">{p.patrolName}</span>
                    <span
                      className="ml-2 text-[11px] font-mono"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {p.clearedStationCodes.length}/{stationCodes.length} cleared · Last{' '}
                      {p.lastSeenHHMM}
                    </span>
                    {allCleared && (
                      <span className="ml-2 rounded-full bg-emerald-500/20 px-2 py-0.5 text-[10px] font-extrabold text-emerald-300">
                        FINISHER ✓
                      </span>
                    )}
                  </div>
                  <div className="flex flex-wrap items-center gap-1">
                    {stationCodes.map((code) => {
                      const cleared = p.clearedStationCodes.includes(code);
                      return (
                        <button
                          key={code}
                          type="button"
                          onClick={() => toggleStationCleared(p.patrolName, code)}
                          className={`rounded-full px-2.5 py-1 text-[10px] font-extrabold transition ${
                            cleared
                              ? 'bg-emerald-500/25 text-emerald-200 border border-emerald-400/40'
                              : 'opacity-70 hover:opacity-100'
                          }`}
                          style={
                            !cleared
                              ? {
                                  backgroundColor: 'var(--fh-surface-high)',
                                  border: '1px solid var(--fh-outline)',
                                }
                              : undefined
                          }
                        >
                          {cleared ? `✓ ${code}` : code}
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377 END-TO-END "OUTING LIFECYCLE AUTOPILOT"
// ============================================================================

interface Troop377OutingAutopilotCardProps {
  state: FieldhouseState;
  onUpdateQuartermaster: (updated: QuartermasterDutyState) => void;
  onToast: (msg: string) => void;
}

export const Troop377OutingAutopilotCard: React.FC<Troop377OutingAutopilotCardProps> = ({
  state,
  onUpdateQuartermaster,
  onToast,
}) => {
  const lifecycle = useMemo(() => evaluateTroop377OutingLifecycle(state), [state]);
  const qm = state.quartermasterDuty || DEFAULT_QUARTERMASTER_DUTY;

  const markGearRepairedAndPacked = (gearId: string, label: string) => {
    triggerHaptic(10);
    onUpdateQuartermaster({
      ...qm,
      gearItems: qm.gearItems.map((g) =>
        g.id === gearId ? { ...g, status: 'Packed Ready' } : g
      ),
    });
    onToast(`Resolved & packed: ${label}`);
  };

  return (
    <section id="v400-outing-autopilot" className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
            TROOP 377 OUTING LIFECYCLE AUTOPILOT • T-30D → TRAILHEAD → RETURN
          </span>
          <h3 className="text-base sm:text-lg font-extrabold">
            {state.outingCalculator.outingName} — {lifecycle.readinessPct}% Pre-Flight
          </h3>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Unified Go/No-Go rollup across 2027 GTSS leadership, two-leg seatbelts, SAFE checklist, OKPIK shakedown, commissary, and Quartermaster carry-forward repairs.
          </p>
        </div>

        <span
          className={`inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-extrabold ${
            lifecycle.readinessPct >= 85
              ? 'bg-emerald-500/20 text-emerald-200'
              : lifecycle.readinessPct >= 60
                ? 'bg-amber-500/20 text-amber-200'
                : 'bg-red-500/20 text-red-200'
          }`}
        >
          {lifecycle.readinessPct >= 85 ? (
            <ShieldCheck className="h-4 w-4" />
          ) : (
            <ShieldAlert className="h-4 w-4" />
          )}
          {lifecycle.verdictLabel} ({lifecycle.readinessPct}%)
        </span>
      </div>

      {/* Progress Bar */}
      <div
        className="h-2.5 w-full overflow-hidden rounded-full"
        style={{ backgroundColor: 'var(--fh-surface-high)' }}
      >
        <div
          className="h-full rounded-full transition-all duration-300"
          style={{
            width: `${lifecycle.readinessPct}%`,
            backgroundColor:
              lifecycle.readinessPct >= 85
                ? '#34d399'
                : lifecycle.readinessPct >= 60
                  ? '#f3be58'
                  : '#f87171',
          }}
        />
      </div>

      {/* Automatic Sunday Post-Outing Gear Repair / Wet Tent Carry-Forward Banner */}
      {lifecycle.carryForwardRepairs.length > 0 && (
        <div
          role="alert"
          className="rounded-2xl border border-amber-400/40 bg-amber-500/10 p-4 space-y-2.5"
        >
          <div className="flex items-center gap-2 text-xs font-extrabold text-amber-200">
            <Wrench className="h-4 w-4" />
            <span>
              Post-Outing Quartermaster Carry-Forward ({lifecycle.carryForwardRepairs.length}{' '}
              Item{lifecycle.carryForwardRepairs.length === 1 ? '' : 's'} Needs Repair / Wet)
            </span>
          </div>
          {lifecycle.carryForwardRepairs.map((item) => (
            <div
              key={item.id}
              className="flex flex-wrap items-center justify-between gap-2 rounded-xl px-3 py-2"
              style={{ backgroundColor: 'var(--fh-surface-low)' }}
            >
              <span className="text-xs font-bold">
                {item.label}{' '}
                {item.assignedPatrol ? `(${item.assignedPatrol})` : ''}
              </span>
              <button
                type="button"
                onClick={() => markGearRepairedAndPacked(item.id, item.label)}
                className="fh-btn-primary rounded-full px-3 py-1 text-[11px] font-extrabold"
              >
                Mark Dried &amp; Packed Ready
              </button>
            </div>
          ))}
        </div>
      )}

      {/* 6 Pre-Flight Gate Tiles */}
      <div className="grid gap-2.5 sm:grid-cols-2">
        {lifecycle.gates.map((gate) => (
          <div
            key={gate.id}
            className="flex items-start justify-between gap-2 rounded-2xl p-3"
            style={{
              backgroundColor: 'var(--fh-surface-high)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            <div className="space-y-0.5">
              <div className="flex items-center gap-1.5 text-xs font-extrabold">
                <CheckCircle2
                  className={`h-3.5 w-3.5 shrink-0 ${
                    gate.passed ? 'text-emerald-300' : 'text-amber-300'
                  }`}
                />
                <span>{gate.label}</span>
              </div>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {gate.detail}
              </p>
            </div>
            <span className="shrink-0 font-mono text-xs font-extrabold text-amber-300">
              {gate.earnedPct}/{gate.weightPct}%
            </span>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 6. INTERACTIVE 2027 GTSS & ADVANCEMENT "FIELD REFEREE" CALCULATORS
// ============================================================================

interface Policy2027FieldRefereeSuiteProps {
  onToast: (msg: string) => void;
}

export const Policy2027FieldRefereeSuite: React.FC<Policy2027FieldRefereeSuiteProps> = ({
  onToast,
}) => {
  // Calculator A: 2-Year Age-Gap Youth Tenting & Buddy/Truddy Matrix
  const [m10, setM10] = useState(2);
  const [m12, setM12] = useState(4);
  const [m14, setM14] = useState(3);
  const [m16, setM16] = useState(1);
  const [f10, setF10] = useState(0);
  const [f12, setF12] = useState(2);
  const [f14, setF14] = useState(0);
  const [f16, setF16] = useState(0);
  const [adults, setAdults] = useState(3);

  const tentVerdict = useMemo(
    () =>
      evaluateYouthTentingAndBuddyMatrix({
        maleAge10to11: m10,
        maleAge12to13: m12,
        maleAge14to15: m14,
        maleAge16to17: m16,
        femaleAge10to11: f10,
        femaleAge12to13: f12,
        femaleAge14to15: f14,
        femaleAge16to17: f16,
        adultLeadersAndParents: adults,
        tentCapacityPerYouthTent: 2,
      }),
    [adults, f10, f12, f14, f16, m10, m12, m14, m16]
  );

  // Calculator B: Jan 1, 2027 GTA 7.0.4.3 / 4.0.0.1 Grandfathering & Registration Referee
  const [itemType, setItemType] = useState<'Rank Advancement' | 'Merit Badge'>(
    'Rank Advancement'
  );
  const [startedBefore2027, setStartedBefore2027] = useState(true);
  const [nextRankTransition, setNextRankTransition] = useState(false);
  const [activeRegistration, setActiveRegistration] = useState(true);

  const gtaVerdict = useMemo(
    () =>
      evaluateGta2027GrandfatheringReferee({
        itemType,
        workStartedBeforeJan1_2027: startedBefore2027,
        transitioningToNextRank: nextRankTransition,
        registrationCurrentlyActiveUnexpired: activeRegistration,
      }),
    [activeRegistration, itemType, nextRankTransition, startedBefore2027]
  );

  const renderBracketStepper = (
    label: string,
    val: number,
    setVal: React.Dispatch<React.SetStateAction<number>>
  ) => (
    <div
      className="flex items-center justify-between rounded-xl px-3 py-2"
      style={{
        backgroundColor: 'var(--fh-surface-low)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      <span className="text-xs font-bold">{label}</span>
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => setVal((v) => Math.max(0, v - 1))}
          className="flex h-7 w-7 items-center justify-center rounded-full"
          style={{ backgroundColor: 'var(--fh-surface-high)' }}
        >
          <Minus className="h-3 w-3" />
        </button>
        <span className="w-5 text-center font-mono text-xs font-extrabold">{val}</span>
        <button
          type="button"
          onClick={() => setVal((v) => v + 1)}
          className="fh-btn-primary flex h-7 w-7 items-center justify-center rounded-full"
        >
          <Plus className="h-3 w-3" />
        </button>
      </div>
    </div>
  );

  return (
    <section id="v400-policy-referee" className="fieldhouse-card p-5 sm:p-6 space-y-5">
      <div>
        <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
          V4.0 INTERACTIVE 2027 FIELD REFEREE • INSTANT CITED VERDICT CARDS
        </span>
        <h3 className="text-base sm:text-lg font-extrabold">
          2-Year Tenting/Truddy Matrix &amp; GTA 7.0.4.3 Grandfathering Referee
        </h3>
        <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
          Compute exact 2027 GTSS tenting/buddy combinations and Jan 1 advancement rulings, then copy a citation-backed card for unit leaders or parents.
        </p>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        {/* Calculator A: 2-Year Age-Gap Youth Tenting & Buddy/Truddy Matrix */}
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{
            backgroundColor: 'var(--fh-surface-high)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div className="flex items-center justify-between gap-2">
            <span className="inline-flex items-center gap-1.5 text-xs font-extrabold text-amber-300">
              <Scale className="h-4 w-4" />
              Scouts BSA 2-Year Tenting &amp; Truddy Matrix
            </span>
            <button
              type="button"
              onClick={async () => {
                await navigator.clipboard?.writeText(tentVerdict.citedCardText);
                onToast('Copied cited 2027 Tenting & Buddy verdict');
              }}
              className="fh-btn-primary inline-flex h-8 items-center gap-1 rounded-full px-3 text-[11px] font-extrabold"
            >
              <ClipboardCopy className="h-3 w-3" />
              Copy Verdict
            </button>
          </div>

          <div className="grid gap-2 sm:grid-cols-2">
            {renderBracketStepper('Male 10–11', m10, setM10)}
            {renderBracketStepper('Female 10–11', f10, setF10)}
            {renderBracketStepper('Male 12–13', m12, setM12)}
            {renderBracketStepper('Female 12–13', f12, setF12)}
            {renderBracketStepper('Male 14–15', m14, setM14)}
            {renderBracketStepper('Female 14–15', f14, setF14)}
            {renderBracketStepper('Male 16–17', m16, setM16)}
            {renderBracketStepper('Female 16–17', f16, setF16)}
          </div>
          {renderBracketStepper('Adults (21+ Leaders & Parents)', adults, setAdults)}

          <div
            className="rounded-xl p-3 space-y-1.5"
            style={{
              backgroundColor: 'var(--fh-surface-low)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            <div
              className={`text-xs font-extrabold ${
                tentVerdict.compliant ? 'text-emerald-300' : 'text-amber-300'
              }`}
            >
              {tentVerdict.headline}
            </div>
            {tentVerdict.guidanceLines.map((line, i) => (
              <p key={i} className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                • {line}
              </p>
            ))}
          </div>
        </div>

        {/* Calculator B: GTA 7.0.4.3 & 4.0.0.1 Grandfathering Referee */}
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{
            backgroundColor: 'var(--fh-surface-high)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <div className="flex items-center justify-between gap-2">
            <span className="inline-flex items-center gap-1.5 text-xs font-extrabold text-emerald-300">
              <Award className="h-4 w-4" />
              Jan 1, 2027 GTA Grandfathering &amp; Grace Referee
            </span>
            <button
              type="button"
              onClick={async () => {
                await navigator.clipboard?.writeText(gtaVerdict.citedReplyText);
                onToast('Copied cited GTA 2027 ruling');
              }}
              className="fh-btn-primary inline-flex h-8 items-center gap-1 rounded-full px-3 text-[11px] font-extrabold"
            >
              <ClipboardCopy className="h-3 w-3" />
              Copy Ruling
            </button>
          </div>

          <div className="flex gap-2">
            {(['Rank Advancement', 'Merit Badge'] as const).map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setItemType(t)}
                className={`flex-1 rounded-full py-2 text-xs font-extrabold ${
                  itemType === t ? 'fh-btn-primary' : 'opacity-80'
                }`}
                style={
                  itemType !== t
                    ? {
                        backgroundColor: 'var(--fh-surface-low)',
                        border: '1px solid var(--fh-outline)',
                      }
                    : undefined
                }
              >
                {t}
              </button>
            ))}
          </div>

          <div className="space-y-2 text-xs">
            <label className="flex items-center gap-2.5 cursor-pointer">
              <input
                type="checkbox"
                checked={startedBefore2027}
                onChange={(e) => setStartedBefore2027(e.target.checked)}
                className="h-4 w-4 rounded accent-amber-400"
              />
              <span>Scout genuinely started requirement work BEFORE Jan 1, 2027</span>
            </label>

            {itemType === 'Rank Advancement' && (
              <label className="flex items-center gap-2.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={nextRankTransition}
                  onChange={(e) => setNextRankTransition(e.target.checked)}
                  className="h-4 w-4 rounded accent-amber-400"
                />
                <span>Scout finished prior rank and is starting the NEXT rank in 2027</span>
              </label>
            )}

            <label className="flex items-center gap-2.5 cursor-pointer">
              <input
                type="checkbox"
                checked={activeRegistration}
                onChange={(e) => setActiveRegistration(e.target.checked)}
                className="h-4 w-4 rounded accent-amber-400"
              />
              <span>
                Active paid registration on my.scouting (Dec 31, 2026 grace periods ended)
              </span>
            </label>
          </div>

          <div
            className="rounded-xl p-3.5 space-y-1.5"
            style={{
              backgroundColor: 'var(--fh-surface-low)',
              border: '1px solid var(--fh-outline)',
            }}
          >
            <span
              className={`inline-block rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                gtaVerdict.status === 'blocked-unregistered'
                  ? 'bg-red-500/20 text-red-200'
                  : gtaVerdict.status === 'grandfathered-2026'
                    ? 'bg-emerald-500/20 text-emerald-200'
                    : 'bg-amber-500/20 text-amber-200'
              }`}
            >
              {gtaVerdict.badgeLabel}
            </span>
            <div className="text-xs font-extrabold">{gtaVerdict.headline}</div>
            <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              {gtaVerdict.explanation}
            </p>
          </div>
        </div>
      </div>
    </section>
  );
};
