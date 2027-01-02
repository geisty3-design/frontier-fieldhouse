import React, { useRef, useState } from 'react';
import { Camera, Check, ImagePlus, RotateCcw, X } from 'lucide-react';
import {
  compressCoverPhotoFileToDataUri,
  CURATED_PA_OUTDOOR_PHOTOS,
  resolveStoredCoverToSrc,
} from '../utils/outdoorPhotoGallery';
import { triggerHaptic } from './HeaderMilestones';

export interface CoverPhotoPickerTarget {
  coverKey: string;
  title: string;
  fallbackPresetId: string;
}

interface CoverPhotoPickerModalProps {
  target: CoverPhotoPickerTarget | null;
  currentValue?: string;
  onSelectValue: (coverKey: string, nextValue: string | null) => void;
  onClose: () => void;
  onToast: (msg: string) => void;
}

export const CoverPhotoPickerModal: React.FC<CoverPhotoPickerModalProps> = ({
  target,
  currentValue,
  onSelectValue,
  onClose,
  onToast,
}) => {
  const fileRef = useRef<HTMLInputElement | null>(null);
  const [busy, setBusy] = useState(false);

  if (!target) return null;

  const previewSrc = resolveStoredCoverToSrc(currentValue, target.fallbackPresetId);
  const activePresetId = currentValue?.startsWith('preset:')
    ? currentValue.slice(7)
    : !currentValue
      ? target.fallbackPresetId
      : null;

  const handleUploadFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setBusy(true);
    try {
      const compressed = await compressCoverPhotoFileToDataUri(file);
      triggerHaptic(10);
      onSelectValue(target.coverKey, compressed);
      onToast(`Updated cover photo for ${target.title}`);
      onClose();
    } catch {
      onToast('Could not process that photo — try a standard JPEG or PNG.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 backdrop-blur-sm sm:items-center p-0 sm:p-5"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={`Choose cover photo for ${target.title}`}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="fieldhouse-card w-full max-w-xl max-h-[90vh] overflow-y-auto rounded-t-[30px] sm:rounded-[30px] p-5 sm:p-6 space-y-5"
      >
        <div className="flex items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-extrabold tracking-tight">Cover photo</h2>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              {target.title}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal inline-flex h-9 w-9 items-center justify-center"
            aria-label="Close photo picker"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Live Cover Preview */}
        <div className="relative h-36 sm:h-40 w-full overflow-hidden rounded-2xl">
          <img
            src={previewSrc}
            alt={target.title}
            className="h-full w-full object-cover object-center"
          />
          <div className="fh-photo-scrim pointer-events-none absolute inset-0" />
          <div className="absolute inset-x-4 bottom-3 flex items-end justify-between gap-2">
            <span className="text-sm font-bold text-white drop-shadow">{target.title}</span>
            {currentValue && (
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onSelectValue(target.coverKey, null);
                  onToast(`Reset default cover for ${target.title}`);
                  onClose();
                }}
                className="fh-glass-pill inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-semibold text-white"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Reset Default
              </button>
            )}
          </div>
        </div>

        {/* Camera / Gallery Custom Upload */}
        <div className="fieldhouse-subcard p-4 space-y-2.5">
          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            onChange={handleUploadFile}
            className="hidden"
          />
          <button
            type="button"
            disabled={busy}
            onClick={() => fileRef.current?.click()}
            className="fh-btn-primary inline-flex h-11 w-full items-center justify-center gap-2 text-xs shadow-sm"
          >
            <ImagePlus className="h-4 w-4" />
            {busy ? 'Optimizing offline photo...' : 'Choose from Camera or Photo Library'}
          </button>
          <p className="text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
            Tip: Use landscapes, trailheads, campsites, meeting halls, tracks, or gear only (no youth
            faces). Camera GPS/EXIF metadata is stripped automatically offline.
          </p>
        </div>

        {/* 10 Curated PA Outdoor & Field Scenes */}
        <div className="space-y-2.5">
          <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
            Curated Pennsylvania Outdoor &amp; Field Scenes
          </span>
          <div className="grid grid-cols-2 gap-3">
            {CURATED_PA_OUTDOOR_PHOTOS.map((preset) => {
              const selected = activePresetId === preset.id;
              return (
                <button
                  key={preset.id}
                  type="button"
                  onClick={() => {
                    triggerHaptic(8);
                    onSelectValue(target.coverKey, `preset:${preset.id}`);
                    onToast(`Set "${preset.label}" cover for ${target.title}`);
                    onClose();
                  }}
                  className="group relative h-24 overflow-hidden rounded-2xl text-left transition"
                  style={{
                    border: selected
                      ? '2.5px solid var(--fh-primary)'
                      : '1px solid var(--fh-outline)',
                  }}
                >
                  <img
                    src={preset.webSrc}
                    alt={preset.alt}
                    loading="lazy"
                    className="h-full w-full object-cover object-center transition duration-300 group-hover:scale-105"
                  />
                  <div className="fh-photo-scrim pointer-events-none absolute inset-0" />
                  {selected && (
                    <span
                      className="absolute right-2 top-2 inline-flex h-6 w-6 items-center justify-center rounded-full shadow"
                      style={{
                        backgroundColor: 'var(--fh-primary)',
                        color: 'var(--fh-on-primary)',
                      }}
                    >
                      <Check className="h-3.5 w-3.5" />
                    </span>
                  )}
                  <div className="absolute inset-x-2.5 bottom-2">
                    <div className="text-xs font-bold text-white leading-tight drop-shadow">
                      {preset.label}
                    </div>
                    <div className="text-[10px] text-white/80">{preset.seasonTag}</div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};

export const ChangeCoverGlassPill: React.FC<{
  onClick: () => void;
  label?: string;
}> = ({ onClick, label = 'Cover' }) => (
  <button
    type="button"
    onClick={(e) => {
      e.stopPropagation();
      triggerHaptic(6);
      onClick();
    }}
    className="fh-glass-pill inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-semibold text-white transition hover:bg-black/65"
    title="Change cover photo"
  >
    <Camera className="h-3.5 w-3.5" />
    <span>{label}</span>
  </button>
);
