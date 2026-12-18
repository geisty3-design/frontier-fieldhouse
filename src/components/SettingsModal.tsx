import React, { useRef, useState } from 'react';
import {
  Cloud,
  Download,
  ExternalLink,
  LogIn,
  LogOut,
  RotateCcw,
  ShieldCheck,
  Smartphone,
  Upload,
  X,
} from 'lucide-react';
import { USER_PROFILE } from '../seedData';
import { FieldhouseState } from '../types';

interface SettingsModalProps {
  isOpen: boolean;
  state: FieldhouseState;
  userEmail: string | null;
  authFallbackNeeded: boolean;
  onSignInGoogle: () => Promise<void>;
  onSignOutGoogle: () => Promise<void>;
  onImportState: (imported: FieldhouseState) => void;
  onResetDemoData: () => void;
  canInstallPwa: boolean;
  onTriggerInstallPwa: () => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}

export const SettingsModal: React.FC<SettingsModalProps> = ({
  isOpen,
  state,
  userEmail,
  authFallbackNeeded,
  onSignInGoogle,
  onSignOutGoogle,
  onImportState,
  onResetDemoData,
  canInstallPwa,
  onTriggerInstallPwa,
  onClose,
  onToast,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [confirmReset, setConfirmReset] = useState(false);

  if (!isOpen) return null;

  const isInIframe = typeof window !== 'undefined' && window.self !== window.top;
  const standaloneUrl = typeof window !== 'undefined' ? window.location.href : '/';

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
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 backdrop-blur-xs sm:items-center p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="settings-modal-title"
    >
      <div className="fieldhouse-card w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-t-2xl sm:rounded-2xl p-4 sm:p-5 space-y-4">
        <div className="flex items-start justify-between border-b border-[#2a473a] pb-3">
          <div>
            <span className="text-[11px] font-bold uppercase tracking-wider text-[#f59e0b]">
              Profile, Backup &amp; Device Install
            </span>
            <h2 id="settings-modal-title" className="text-lg font-extrabold text-[#f3f6f1]">
              Frontier Fieldhouse Settings
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-[#2a473a] bg-[#0f1f18] p-1.5 text-[#9cb3a5] hover:text-white"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* User Profile & Guardrails */}
        <div className="fieldhouse-subcard rounded-xl p-3.5 space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-sm font-extrabold text-[#f3f6f1]">{USER_PROFILE.name}</span>
            <span className="rounded bg-[#234235] px-2 py-0.5 font-mono text-xs font-bold text-[#f59e0b]">
              BSA ID: {USER_PROFILE.bsaId}
            </span>
          </div>
          <p className="text-xs font-semibold text-[#84a98c]">
            {USER_PROFILE.district} • {USER_PROFILE.council}
          </p>
          <ul className="space-y-1 text-xs text-[#cbd5ce]">
            {USER_PROFILE.roles.map((r, i) => (
              <li key={i} className="flex items-start gap-1.5">
                <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-[#d97706]" />
                <span>{r}</span>
              </li>
            ))}
          </ul>
          <p className="flex items-start gap-1.5 rounded-lg border border-emerald-500/25 bg-emerald-950/40 p-2 text-[11px] text-emerald-200">
            <ShieldCheck className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400" />
            <span>{USER_PROFILE.guardrailNote}</span>
          </p>
        </div>

        {/* Optional Google Sign-In Cloud Sync */}
        <div className="fieldhouse-subcard rounded-xl p-3.5 space-y-2.5">
          <div className="flex items-center gap-2">
            <Cloud className="h-4 w-4 text-[#f59e0b]" />
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#f3f6f1]">
              Cross-Device Cloud Backup
            </h3>
          </div>
          <p className="text-xs text-[#b7c7bd]">
            All field changes save immediately on this device for offline church basements &amp;
            campouts. Sign in with Google anytime to mirror your workspace across devices.
          </p>

          {userEmail ? (
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-emerald-500/35 bg-emerald-950/50 px-3 py-2">
              <span className="text-xs font-semibold text-emerald-200">
                Signed in as <strong>{userEmail}</strong>
              </span>
              <button
                type="button"
                onClick={onSignOutGoogle}
                className="inline-flex items-center gap-1 rounded-lg border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1 text-xs font-bold text-[#cbd5ce] hover:text-white"
              >
                <LogOut className="h-3.5 w-3.5" />
                Sign Out
              </button>
            </div>
          ) : (
            <div className="space-y-2">
              <button
                id="google-signin-btn"
                type="button"
                onClick={onSignInGoogle}
                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#d97706] px-4 py-2.5 text-xs font-extrabold text-[#0f1f18] transition hover:bg-[#f59e0b]"
              >
                <LogIn className="h-4 w-4" />
                Sign in with Google
              </button>

              {(isInIframe || authFallbackNeeded) && (
                <a
                  href={standaloneUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-[#84a98c]/50 bg-[#234235] px-3 py-2 text-xs font-bold text-[#e6f4ea]"
                >
                  <ExternalLink className="h-3.5 w-3.5" />
                  Open in Browser to Sign In
                </a>
              )}
            </div>
          )}
        </div>

        {/* One-Tap JSON Export / Import */}
        <div className="fieldhouse-subcard rounded-xl p-3.5 space-y-2.5">
          <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#f3f6f1]">
            One-Tap JSON Backup &amp; Restore
          </h3>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <button
              id="export-json-backup-btn"
              type="button"
              onClick={handleExportJson}
              className="inline-flex items-center justify-center gap-2 rounded-xl border border-[#84a98c]/45 bg-[#234235] px-3.5 py-2.5 text-xs font-bold text-[#e6f4ea] hover:bg-[#2c5242]"
            >
              <Download className="h-4 w-4 text-[#f59e0b]" />
              Export JSON Backup
            </button>

            <button
              id="import-json-backup-btn"
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="inline-flex items-center justify-center gap-2 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3.5 py-2.5 text-xs font-bold text-[#dce6df] hover:border-[#84a98c]"
            >
              <Upload className="h-4 w-4 text-[#84a98c]" />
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
        </div>

        {/* Android Install & Native APK */}
        <div className="fieldhouse-subcard rounded-xl p-3.5 space-y-2">
          <div className="flex items-center gap-2">
            <Smartphone className="h-4 w-4 text-[#84a98c]" />
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#f3f6f1]">
              Android Home Screen &amp; Native Pixel APK
            </h3>
          </div>
          <p className="text-xs text-[#b7c7bd]">
            Long-press the app icon on Android for quick-jump shortcuts to{' '}
            <strong>Log Unit Contact</strong> and <strong>Outing Rule Checker</strong>.
          </p>
          <div className="flex flex-col gap-2 sm:flex-row">
            {canInstallPwa && (
              <button
                type="button"
                onClick={onTriggerInstallPwa}
                className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[#d97706] px-3 py-2 text-xs font-extrabold text-[#0f1f18]"
              >
                <Smartphone className="h-4 w-4" />
                Install PWA to Home Screen
              </button>
            )}
            <a
              href="https://github.com/geisty3-design/frontier-fieldhouse/releases/latest"
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[#84a98c]/45 bg-[#234235] px-3 py-2 text-xs font-bold text-[#e6f4ea]"
            >
              <Download className="h-3.5 w-3.5 text-[#f59e0b]" />
              Download Native Android APK (GitHub)
            </a>
          </div>
        </div>

        {/* Reset Demo Data */}
        <div className="rounded-xl border border-rose-500/30 bg-rose-950/20 p-3.5">
          {!confirmReset ? (
            <button
              id="reset-demo-data-btn"
              type="button"
              onClick={() => setConfirmReset(true)}
              className="inline-flex items-center gap-2 text-xs font-bold text-rose-300 hover:text-rose-200"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Reset Demo Data to Pre-Seeded Defaults
            </button>
          ) : (
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-semibold text-rose-200">
                Restore pre-seeded Frontier District &amp; Troop 377 demo data?
              </span>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() => setConfirmReset(false)}
                  className="rounded-lg border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1 text-xs text-[#cbd5ce]"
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
                  className="rounded-lg bg-rose-600 px-3 py-1 text-xs font-extrabold text-white"
                >
                  Confirm Reset
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
