import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  CalendarPlus,
  CloudSun,
  RefreshCw,
  Sunset,
  Upload,
  Wind,
  X,
} from 'lucide-react';
import { DistrictMilestone } from '../types';
import {
  computeLocalSunsetLabel,
  fetchNwsTrailWeather,
  loadCachedTrailWeather,
  parseIcsCalendarEvents,
  TRAIL_LOCATIONS,
  TrailLocationId,
  TrailWeatherSnapshot,
} from '../utils/v340Features';
import { triggerHaptic } from './HeaderMilestones';

// ============================================================================
// 1. SLEEK 1-ROW LIVE NWS TRAIL WEATHER, WIND-CHILL & SUNSET STRIP
// ============================================================================

export const TrailWeatherStrip: React.FC<{
  defaultLocation?: TrailLocationId;
}> = ({ defaultLocation = 'hmsr' }) => {
  const [locId, setLocId] = useState<TrailLocationId>(defaultLocation);
  const [weather, setWeather] = useState<TrailWeatherSnapshot | null>(() =>
    loadCachedTrailWeather(defaultLocation)
  );
  const [loading, setLoading] = useState(false);

  const loadForLocation = useCallback(async (target: TrailLocationId, force = false) => {
    const cached = loadCachedTrailWeather(target);
    if (cached && !force) {
      setWeather(cached);
      // Refresh quietly if cached data is > 45 minutes old
      const ageMs = Date.now() - new Date(cached.fetchedAtIso).getTime();
      if (ageMs < 45 * 60 * 1000) return;
    }
    setLoading(true);
    try {
      const live = await fetchNwsTrailWeather(target);
      setWeather(live);
    } catch {
      if (cached) setWeather(cached);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadForLocation(locId, false);
  }, [locId, loadForLocation]);

  const spec = TRAIL_LOCATIONS[locId];
  const sunsetText = weather?.sunsetLabel || computeLocalSunsetLabel(spec.lat, spec.lon);

  return (
    <div
      aria-label="Live Trailhead Weather and Astronomical Sunset"
      className="fieldhouse-card px-5 py-3.5 flex flex-wrap items-center justify-between gap-3 text-xs"
    >
      <div className="flex items-center gap-2.5">
        <div
          className="inline-flex items-center rounded-full p-0.5"
          style={{ backgroundColor: 'var(--fh-surface)' }}
        >
          {(['hmsr', 'frontier'] as TrailLocationId[]).map((id) => (
            <button
              key={id}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setLocId(id);
              }}
              className={`rounded-full px-3 py-1 text-[11px] font-extrabold transition ${
                locId === id ? 'fh-btn-primary' : 'opacity-70 hover:opacity-100'
              }`}
            >
              {TRAIL_LOCATIONS[id].shortName}
            </button>
          ))}
        </div>

        {weather ? (
          <div className="flex flex-wrap items-center gap-3 tabular-nums">
            <span className="inline-flex items-center gap-1.5 font-extrabold">
              <CloudSun className="h-4 w-4 text-amber-300" />
              <span className="font-mono text-sm">{weather.temperatureF}°F</span>
              <span className="hidden sm:inline font-semibold opacity-80">
                · {weather.shortForecast}
              </span>
            </span>

            {weather.windChillF < weather.temperatureF && (
              <span className="rounded-full bg-sky-500/20 px-2.5 py-0.5 font-mono text-[11px] font-bold text-sky-200">
                Feels {weather.windChillF}°F
              </span>
            )}

            <span
              className="hidden md:inline-flex items-center gap-1 opacity-75"
              title="NWS Wind"
            >
              <Wind className="h-3.5 w-3.5" />
              {weather.windLabel}
            </span>
          </div>
        ) : (
          <span className="opacity-70">
            {loading ? 'Fetching NWS trail forecast...' : 'Offline NOAA Sunset Ready'}
          </span>
        )}
      </div>

      <div className="flex items-center gap-2.5">
        {weather?.activeAlertHeadline && (
          <span className="inline-flex items-center gap-1 rounded-full bg-rose-500/25 px-3 py-1 text-[11px] font-extrabold text-rose-200">
            <AlertTriangle className="h-3.5 w-3.5" />
            {weather.activeAlertHeadline}
          </span>
        )}

        <span
          className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 font-mono text-[11px] font-bold"
          style={{ backgroundColor: 'var(--fh-surface)' }}
          title={`Astronomical sunset at ${spec.fullName}`}
        >
          <Sunset className="h-3.5 w-3.5 text-amber-300" />
          Sunset {sunsetText}
        </span>

        <button
          type="button"
          onClick={() => {
            triggerHaptic(6);
            void loadForLocation(locId, true);
          }}
          aria-label="Refresh NWS trail forecast"
          className="fh-btn-tonal inline-flex h-7 w-7 items-center justify-center"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
        </button>
      </div>
    </div>
  );
};

// ============================================================================
// 2. .ICS CALENDAR FEED IMPORTER MODAL (SCOUTBOOK PLUS / TROOPWEBHOST / HMC)
// ============================================================================

export const IcsCalendarImportModal: React.FC<{
  isOpen: boolean;
  onClose: () => void;
  onImportEvents: (events: DistrictMilestone[]) => void;
  onToast: (msg: string) => void;
}> = ({ isOpen, onClose, onImportEvents, onToast }) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [rawIcs, setRawIcs] = useState('');

  if (!isOpen) return null;

  const previewEvents = parseIcsCalendarEvents(rawIcs);

  const handleFileSelected = async (file: File) => {
    try {
      const text = await file.text();
      setRawIcs(text);
      const parsed = parseIcsCalendarEvents(text);
      if (parsed.length === 0) {
        onToast('No VEVENT calendar entries found in that .ics file');
      }
    } catch {
      onToast('Could not read .ics file');
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Import Scouting .ics Calendar"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
    >
      <div
        className="w-full max-w-lg rounded-3xl p-6 shadow-2xl space-y-4"
        style={{
          backgroundColor: 'var(--fh-surface-high)',
          border: '1px solid var(--fh-outline)',
        }}
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <span
              className="text-[10px] font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-primary)' }}
            >
              Scoutbook Plus · TroopWebHost · HMC Calendar
            </span>
            <h2 className="font-display text-xl font-bold mt-0.5">
              Import .ics Calendar Feed
            </h2>
            <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
              Auto-tags Frontier District &amp; Troop 377 events and strips any personal email/attendee lines.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close calendar importer"
            className="fh-btn-tonal h-9 w-9 inline-flex items-center justify-center"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <input
          ref={fileInputRef}
          type="file"
          accept=".ics,text/calendar"
          className="hidden"
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) void handleFileSelected(f);
          }}
        />

        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          className="fh-btn-tonal flex h-11 w-full items-center justify-center gap-2 text-xs font-extrabold"
        >
          <Upload className="h-4 w-4" />
          Choose .ics Calendar File
        </button>

        <textarea
          rows={5}
          value={rawIcs}
          onChange={(e) => setRawIcs(e.target.value)}
          placeholder="Or paste raw BEGIN:VCALENDAR ... END:VCALENDAR text here"
          className="fh-input w-full font-mono text-xs"
        />

        {previewEvents.length > 0 && (
          <div className="fieldhouse-subcard max-h-40 overflow-y-auto p-3.5 space-y-1.5 text-xs">
            <span className="block text-[10px] font-extrabold uppercase tracking-wider text-emerald-300">
              Ready to Import ({previewEvents.length} Event{previewEvents.length === 1 ? '' : 's'})
            </span>
            {previewEvents.slice(0, 8).map((ev) => (
              <div key={ev.id} className="flex items-center justify-between gap-2">
                <span className="truncate font-semibold">{ev.title}</span>
                <span className="shrink-0 font-mono text-[11px] opacity-75">
                  {ev.date} · {ev.category}
                </span>
              </div>
            ))}
          </div>
        )}

        <div className="flex items-center justify-end gap-2.5 pt-1">
          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal px-4 py-2 text-xs font-bold"
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={previewEvents.length === 0}
            onClick={() => {
              triggerHaptic(12);
              onImportEvents(previewEvents);
              setRawIcs('');
              onClose();
            }}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-5 py-2 text-xs disabled:opacity-40"
          >
            <CalendarPlus className="h-3.5 w-3.5" />
            Import {previewEvents.length > 0 ? `(${previewEvents.length})` : ''}
          </button>
        </div>
      </div>
    </div>
  );
};
