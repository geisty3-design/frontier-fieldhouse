import React, { useEffect, useRef, useState } from 'react';
import {
  Cloud,
  Download,
  ExternalLink,
  Flame,
  LogIn,
  LogOut,
  Moon,
  RefreshCw,
  RotateCcw,
  ShieldCheck,
  Smartphone,
  Sun,
  Upload,
  X,
} from 'lucide-react';
import { USER_PROFILE } from '../seedData';
import { FieldhouseState, FieldhouseThemeMode, ScouterProfileOverride } from '../types';
import { triggerHaptic } from './HeaderMilestones';
import {
  buildSanitizedStarterTemplate,
  resolveActiveProfile,
} from '../utils/v220DefaultsAndHelpers';
import { SnapshotVaultSection } from './FieldhouseV310Widgets';

const APP_VERSION = '9.0.0';
const DEFAULT_GITHUB_REPO = 'geisty3-design/frontier-fieldhouse';

interface SettingsModalProps {
  isOpen: boolean;
  state: FieldhouseState;
  themeMode: FieldhouseThemeMode;
  onSelectThemeMode: (mode: FieldhouseThemeMode) => void;
  onUpdateProfile: (profile: ScouterProfileOverride) => void;
  userEmail: string | null;
  authFallbackNeeded: boolean;
  cloudSyncBusy?: boolean;
  lastCloudSyncIso?: string | null;
  onManualCloudSync?: (mode: 'merge' | 'pull' | 'push') => Promise<void>;
  onSignInGoogle: () => Promise<void>;
  onSignOutGoogle: () => Promise<void>;
  onImportState: (imported: FieldhouseState) => void;
  onResetDemoData: () => void;
  onResetCustomCoverPhotos?: () => void;
  onOpenSelectiveClear?: () => void;
  onOpenMonthlyReport?: () => void;
  onOpenGmailCalendarSync?: () => void;
  canInstallPwa: boolean;
  onTriggerInstallPwa: () => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}

export const SettingsModal: React.FC<SettingsModalProps> = ({
  isOpen,
  state,
  themeMode,
  onSelectThemeMode,
  onUpdateProfile,
  userEmail,
  authFallbackNeeded,
  cloudSyncBusy = false,
  lastCloudSyncIso = null,
  onManualCloudSync,
  onSignInGoogle,
  onSignOutGoogle,
  onImportState,
  onResetDemoData,
  onResetCustomCoverPhotos,
  onOpenSelectiveClear,
  onOpenMonthlyReport,
  onOpenGmailCalendarSync,
  canInstallPwa,
  onTriggerInstallPwa,
  onClose,
  onToast,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [confirmReset, setConfirmReset] = useState(false);
  const [editingProfile, setEditingProfile] = useState(false);
  const [checkingPwaUpdate, setCheckingPwaUpdate] = useState(false);
  const activeProfile = resolveActiveProfile(state);
  const [latestGithubTag, setLatestGithubTag] = useState<string | null>(null);
  const [latestApkUrl, setLatestApkUrl] = useState<string>(
    `https://github.com/${DEFAULT_GITHUB_REPO}/releases/latest`
  );

  useEffect(() => {
    if (!isOpen) return;
    let cancelled = false;
    fetch(`https://api.github.com/repos/${DEFAULT_GITHUB_REPO}/releases/latest`, {
      headers: { Accept: 'application/vnd.github+json' },
    })
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (cancelled || !data) return;
        if (data.tag_name) setLatestGithubTag(String(data.tag_name));
        if (Array.isArray(data.assets)) {
          const apkAsset =
            data.assets.find((a: { name?: string }) =>
              String(a?.name || '').toLowerCase().includes('pixel10.apk')
            ) ||
            data.assets.find(
              (a: { name?: string }) =>
                String(a?.name || '').toLowerCase().endsWith('.apk') &&
                !String(a?.name || '').toLowerCase().includes('pixelwatch')
            );
          if (apkAsset?.browser_download_url) {
            setLatestApkUrl(String(apkAsset.browser_download_url));
          }
        }
      })
      .catch(() => {});
    return () => {
      cancelled = true;
    };
  }, [isOpen]);

  if (!isOpen) return null;

  const isInIframe = typeof window !== 'undefined' && window.self !== window.top;
  const standaloneUrl = typeof window !== 'undefined' ? window.location.href : '/';

  const handleCheckPwaUpdateNow = async () => {
    setCheckingPwaUpdate(true);
    try {
      if ('serviceWorker' in navigator) {
        const reg = await navigator.serviceWorker.getRegistration();
        if (reg) {
          await reg.update();
          if (reg.waiting) {
            reg.waiting.postMessage({ type: 'SKIP_WAITING' });
            onToast('Applying new Frontier Fieldhouse update...');
            return;
          }
        }
      }
      onToast(`Frontier Fieldhouse v${APP_VERSION} is up to date`);
    } catch {
      onToast('Offline — cached build remains active.');
    } finally {
      setCheckingPwaUpdate(false);
    }
  };

  const handleExportJson = () => {
    const datePart = new Date().toISOString().slice(0, 10);
    const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `frontier-fieldhouse-backup-${datePart}.json`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    onToast('Exported Frontier Fieldhouse JSON backup');
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result));
        if (!parsed || !Array.isArray(parsed.units) || !Array.isArray(parsed.contacts)) {
          onToast('Invalid backup JSON — missing units or contacts array.');
          return;
        }
        onImportState({
          ...parsed,
          updatedAt: new Date().toISOString(),
        });
        onToast('Restored Frontier Fieldhouse state from JSON backup!');
        onClose();
      } catch {
        onToast('Could not parse JSON backup file.');
      }
    };
    reader.readAsText(file);
    e.target.value = '';
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 backdrop-blur-sm sm:items-center p-0 sm:p-5"
      role="dialog"
      aria-modal="true"
      aria-labelledby="settings-modal-title"
    >
      <div className="fieldhouse-card w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-t-[32px] sm:rounded-[32px] p-5 sm:p-7 space-y-5">
        <div
          className="flex items-start justify-between pb-4"
          style={{ borderBottom: '1px solid var(--fh-outline)' }}
        >
          <div>
            <span
              className="inline-block rounded-full px-3 py-1 text-[11px] font-bold"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              AllTrails Outdoor · v{APP_VERSION}
            </span>
            <h2 id="settings-modal-title" className="mt-2 text-xl font-extrabold tracking-tight">
              Fieldhouse Settings &amp; Sync
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal flex h-10 w-10 items-center justify-center"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* 3-Mode Outdoor Lighting Switcher */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <h3 className="text-xs font-bold">
            Outdoor &amp; Basement Lighting Mode
          </h3>
          <div className="grid grid-cols-3 gap-2">
            {[
              { id: 'pine' as const, label: 'Woodland Dark', icon: <Moon className="h-4 w-4" /> },
              { id: 'daylight' as const, label: 'Daylight Trail', icon: <Sun className="h-4 w-4" /> },
              { id: 'campfire' as const, label: 'Campfire', icon: <Flame className="h-4 w-4" /> },
            ].map((m) => {
              const active = themeMode === m.id;
              return (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => {
                    triggerHaptic(8);
                    onSelectThemeMode(m.id);
                  }}
                  className={`flex flex-col items-center justify-center gap-1.5 rounded-2xl py-3 text-xs font-bold transition ${
                    active ? 'fh-btn-primary shadow-sm' : 'fieldhouse-tile-high'
                  }`}
                >
                  {m.icon}
                  <span>{m.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Wave 15: Outdoor Cover Photo Gallery & Pixel Watch 4 Companion Summary */}
        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-xs font-bold">
              Outdoor Photo Gallery &amp; Pixel Watch 4 Suite 2.0
            </h3>
            <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-400">
              10 PA Scenes Ready
            </span>
          </div>
          <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
            Tap <strong>Cover</strong> on any unit, Roundtable, event, or outing card to pick from 10
            curated Pennsylvania outdoor scenes or attach your own camera photo offline (EXIF GPS
            stripped automatically). Pixel Watch 4 Suite 2.0 pairs directly with the native Android
            app for rotary-crown scoring, Wear OS Tile/Complications, and offline wrist visit logs.
          </p>
          {Object.keys(state.customCoverPhotos || {}).length > 0 && onResetCustomCoverPhotos && (
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                onResetCustomCoverPhotos();
              }}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Reset Custom Cover Photos ({Object.keys(state.customCoverPhotos || {}).length})
            </button>
          )}
        </div>

        {/* User Profile & Guardrails (Editable for Fellow Commissioners/ASMs) */}
        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-sm font-extrabold">{activeProfile.name}</span>
            <div className="flex items-center gap-2">
              <span
                className="rounded-full px-3 py-0.5 font-mono text-xs font-bold"
                style={{
                  backgroundColor: 'var(--fh-secondary-container)',
                  color: 'var(--fh-on-secondary-container)',
                }}
              >
                BSA ID: {activeProfile.bsaId}
              </span>
              <button
                type="button"
                onClick={() => setEditingProfile((p) => !p)}
                className="fh-btn-tonal px-2.5 py-1 text-[11px]"
              >
                {editingProfile ? 'Done' : 'Edit Profile'}
              </button>
            </div>
          </div>
          <p className="text-xs font-bold" style={{ color: 'var(--fh-secondary)' }}>
            {activeProfile.district} · {activeProfile.council}
          </p>

          {editingProfile && (
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 pt-1">
              <input
                type="text"
                placeholder="Scouter Name"
                value={activeProfile.name}
                onChange={(e) => onUpdateProfile({ ...activeProfile, name: e.target.value })}
                className="fh-input text-xs"
              />
              <input
                type="text"
                placeholder="BSA Member ID"
                value={activeProfile.bsaId}
                onChange={(e) => onUpdateProfile({ ...activeProfile, bsaId: e.target.value })}
                className="fh-input font-mono text-xs"
              />
              <input
                type="text"
                placeholder="District"
                value={activeProfile.district}
                onChange={(e) => onUpdateProfile({ ...activeProfile, district: e.target.value })}
                className="fh-input text-xs"
              />
              <input
                type="text"
                placeholder="Council"
                value={activeProfile.council}
                onChange={(e) => onUpdateProfile({ ...activeProfile, council: e.target.value })}
                className="fh-input text-xs"
              />
            </div>
          )}

          <ul className="space-y-1.5 text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            {USER_PROFILE.roles.map((r, i) => (
              <li key={i} className="flex items-start gap-2">
                <span
                  className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full"
                  style={{ backgroundColor: 'var(--fh-primary)' }}
                />
                <span>{r}</span>
              </li>
            ))}
          </ul>
          <p className="flex items-start gap-2 rounded-2xl bg-emerald-500/12 p-3 text-[11px] text-emerald-400">
            <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{USER_PROFILE.guardrailNote}</span>
          </p>
        </div>

        {/* Zero-Tap Auto-Update & Pixel OTA Sync */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <RefreshCw
                className={`h-4 w-4 ${checkingPwaUpdate ? 'animate-spin' : ''}`}
                style={{ color: 'var(--fh-primary)' }}
              />
              <h3 className="text-xs font-extrabold uppercase tracking-wider">
                Zero-Tap Auto-Update &amp; Pixel OTA
              </h3>
            </div>
            <span className="rounded-full bg-emerald-500/18 px-2.5 py-0.5 font-mono text-[10px] font-bold text-emerald-400">
              Auto-Sync ON
            </span>
          </div>
          <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
            PWA checks every 30 minutes &amp; on app resume. The Native Pixel APK checks GitHub
            Releases on launch, resume &amp; 12-hour Wi-Fi Autopilot and installs signed updates
            in-place.
          </p>
          <div className="flex flex-col gap-2.5 sm:flex-row">
            <button
              type="button"
              onClick={handleCheckPwaUpdateNow}
              disabled={checkingPwaUpdate}
              className="fh-btn-tonal inline-flex flex-1 min-h-[44px] items-center justify-center gap-1.5 px-4 text-xs"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${checkingPwaUpdate ? 'animate-spin' : ''}`} />
              {checkingPwaUpdate ? 'Checking...' : `Check Web Update (v${APP_VERSION})`}
            </button>
            <a
              href={latestApkUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="fh-btn-primary inline-flex flex-1 min-h-[44px] items-center justify-center gap-1.5 px-4 text-xs"
            >
              <Download className="h-3.5 w-3.5" />
              {latestGithubTag ? `Pixel 10 APK (${latestGithubTag})` : 'Download Pixel 10 APK'}
            </a>
          </div>
          <a
            href={`https://github.com/${DEFAULT_GITHUB_REPO}/releases/latest/download/FrontierFieldhouse-pixelwatch4.apk`}
            target="_blank"
            rel="noopener noreferrer"
            className="fh-btn-tonal inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs font-extrabold"
          >
            <Download className="h-4 w-4 text-emerald-400" />
            {latestGithubTag
              ? `Download Pixel Watch 4 Wear OS APK (${latestGithubTag})`
              : 'Download Pixel Watch 4 Wear OS APK'}
          </a>
          <p className="text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
            Pixel Watch 4 includes built-in Wi-Fi OTA Auto-Update + Pixel 10 Bluetooth APK Beam
            (unlock self-updates once during first ADB install with{' '}
            <code>adb shell appops set com.chadgeist.frontierfieldhouse REQUEST_INSTALL_PACKAGES allow</code>).
          </p>
          {canInstallPwa && (
            <button
              type="button"
              onClick={onTriggerInstallPwa}
              className="fh-btn-tonal inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs"
            >
              <Smartphone className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
              Install PWA to Home Screen
            </button>
          )}
        </div>

        {/* Wave 1 Item 4: Full-Workspace Cross-Device Cloud Sync */}
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Cloud className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
              <h3 className="text-xs font-extrabold uppercase tracking-wider">
                Full-Workspace Cloud Sync (All 4 Tabs)
              </h3>
            </div>
            {lastCloudSyncIso && (
              <span className="font-mono text-[10px] text-emerald-300">
                Synced {new Date(lastCloudSyncIso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
              </span>
            )}
          </div>
          <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
            Syncs your entire clean-slate workspace (6 units, official my.scouting metrics &amp;
            snapshots, Frontier RT, Troop 377 events, and Trusted Leader memory) across Web PWA,
            Pixel 10 Pro XL, and tablet without overwriting newer data on sign-in.
          </p>

          {userEmail ? (
            <div className="space-y-2.5">
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-emerald-500/14 px-4 py-3">
                <span className="text-xs font-semibold text-emerald-400">
                  Signed in as <strong>{userEmail}</strong>
                </span>
                <button
                  type="button"
                  onClick={onSignOutGoogle}
                  className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Sign Out
                </button>
              </div>

              {onManualCloudSync && (
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                  <button
                    type="button"
                    disabled={cloudSyncBusy}
                    onClick={() => void onManualCloudSync('merge')}
                    className="fh-btn-primary inline-flex min-h-[40px] items-center justify-center gap-1.5 px-3 text-xs font-extrabold disabled:opacity-40"
                  >
                    <RefreshCw className={`h-3.5 w-3.5 ${cloudSyncBusy ? 'animate-spin' : ''}`} />
                    Merge Sync Now
                  </button>
                  <button
                    type="button"
                    disabled={cloudSyncBusy}
                    onClick={() => void onManualCloudSync('pull')}
                    className="fh-btn-tonal inline-flex min-h-[40px] items-center justify-center gap-1.5 px-3 text-xs font-bold disabled:opacity-40"
                  >
                    Pull Cloud → Device
                  </button>
                  <button
                    type="button"
                    disabled={cloudSyncBusy}
                    onClick={() => void onManualCloudSync('push')}
                    className="fh-btn-tonal inline-flex min-h-[40px] items-center justify-center gap-1.5 px-3 text-xs font-bold disabled:opacity-40"
                  >
                    Push Device → Cloud
                  </button>
                </div>
              )}
            </div>
          ) : (
            <div className="space-y-2">
              <button
                id="google-signin-btn"
                type="button"
                onClick={onSignInGoogle}
                className="fh-btn-primary inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs"
              >
                <LogIn className="h-4 w-4" />
                Sign in with Google (Safe Merge)
              </button>

              {(isInIframe || authFallbackNeeded) && (
                <a
                  href={standaloneUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="fh-btn-tonal inline-flex w-full min-h-[42px] items-center justify-center gap-1.5 px-3 text-xs"
                >
                  <ExternalLink className="h-3.5 w-3.5" />
                  Open in Browser to Sign In
                </a>
              )}
            </div>
          )}
        </div>

        {/* 5-Slot Offline Snapshot Vault */}
        <SnapshotVaultSection
          state={state}
          onRestoreState={onImportState}
          onToast={onToast}
        />

        <div className="fieldhouse-subcard p-4 space-y-3">
          <h3 className="text-xs font-extrabold uppercase tracking-wider">
            Gmail &amp; Google Calendar Sync, Reports &amp; JSON Backup
          </h3>
          {onOpenGmailCalendarSync && (
            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenGmailCalendarSync();
              }}
              className="fh-btn-primary inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs font-extrabold"
            >
              Sync from Gmail &amp; Google Calendar (Read-Only)
            </button>
          )}
          {onOpenMonthlyReport && (
            <button
              type="button"
              onClick={onOpenMonthlyReport}
              className="fh-btn-tonal inline-flex w-full min-h-[44px] items-center justify-center gap-2 px-4 text-xs"
            >
              Monthly Frontier District Report (Google Docs / PDF / .MD)
            </button>
          )}
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            <button
              id="export-json-backup-btn"
              type="button"
              onClick={handleExportJson}
              className="fh-btn-tonal inline-flex min-h-[44px] items-center justify-center gap-2 px-4 text-xs"
            >
              <Download className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
              Export My Backup
            </button>

            <button
              id="import-json-backup-btn"
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="fh-btn-tonal inline-flex min-h-[44px] items-center justify-center gap-2 px-4 text-xs"
            >
              <Upload className="h-4 w-4" style={{ color: 'var(--fh-secondary)' }} />
              Import JSON Backup
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept="application/json,.json"
              onChange={handleFileChange}
              className="hidden"
            />
          </div>

          <button
            type="button"
            onClick={() => {
              triggerHaptic(8);
              const sanitized = buildSanitizedStarterTemplate(state);
              const blob = new Blob([JSON.stringify(sanitized, null, 2)], {
                type: 'application/json',
              });
              const url = URL.createObjectURL(blob);
              const link = document.createElement('a');
              link.href = url;
              link.download = 'frontier-fieldhouse-blank-scouter-template.json';
              document.body.appendChild(link);
              link.click();
              link.remove();
              URL.revokeObjectURL(url);
              onToast('Exported sanitized starter template (zero private unit notes)!');
            }}
            className="fh-btn-tonal inline-flex w-full min-h-[42px] items-center justify-center gap-2 px-4 text-xs"
          >
            <ShieldCheck className="h-4 w-4 text-emerald-400" />
            Export Sanitized Starter Template (Share w/ Fellow Commissioner or ASM)
          </button>
        </div>

        {/* Wave 1 Item 7: Selective Single-Unit / Single-Org Clear + Full Clean-Slate Reset */}
        <div className="rounded-[22px] bg-rose-500/12 p-4 space-y-3">
          {onOpenSelectiveClear && (
            <div className="flex flex-wrap items-center justify-between gap-2 pb-2 border-b border-rose-400/20">
              <div>
                <div className="text-xs font-extrabold text-amber-300">
                  Selective Section Reset
                </div>
                <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Clear just 1 unit, Frontier RT, or a single Troop 377 campaign without wiping the rest.
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenSelectiveClear();
                }}
                className="fh-btn-tonal px-3 py-1.5 text-xs font-extrabold text-amber-200"
              >
                Clear One Section...
              </button>
            </div>
          )}

          {!confirmReset ? (
            <button
              id="reset-demo-data-btn"
              type="button"
              onClick={() => setConfirmReset(true)}
              className="inline-flex items-center gap-2 text-xs font-bold text-rose-400"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Clear All Data (Start Fresh)
            </button>
          ) : (
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-semibold text-rose-300">
                Wipe all unit rosters, logs, tallies, and events back to a 100% blank clean slate
                (only data you enter or sync from Gmail / Google Calendar will be kept)?
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setConfirmReset(false)}
                  className="fh-btn-tonal px-3 py-1.5 text-xs"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onResetDemoData();
                    setConfirmReset(false);
                    onClose();
                  }}
                  className="rounded-full bg-rose-600 px-4 py-1.5 text-xs font-extrabold text-white"
                >
                  Confirm Clear All Data
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
