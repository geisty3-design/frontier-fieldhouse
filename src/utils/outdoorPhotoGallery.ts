import { DistrictActivityCard, FrontierUnit, PolicyCategory } from '../types';

export interface CuratedOutdoorPhotoPreset {
  id: string;
  label: string;
  seasonTag: string;
  webSrc: string;
  alt: string;
}

export const CURATED_PA_OUTDOOR_PHOTOS: CuratedOutdoorPhotoPreset[] = [
  {
    id: 'oley-covered-bridge',
    label: 'Oley Covered Bridge',
    seasonTag: 'Berks Trail',
    webSrc: './images/oley-covered-bridge.jpg',
    alt: 'Historic red wooden covered bridge spanning a creek in Oley Valley, Pennsylvania',
  },
  {
    id: 'blue-mountain-vista',
    label: 'Hawk Mountain Vista',
    seasonTag: 'Appalachian Ridge',
    webSrc: './images/blue-mountain-vista.jpg',
    alt: 'Hawk Mountain sandstone ridge overlook above forested Pennsylvania valleys at sunrise',
  },
  {
    id: 'pinewood-track',
    label: 'Pinewood Track Hall',
    seasonTag: 'Pack Fellowship',
    webSrc: './images/pinewood-track.jpg',
    alt: 'Natural wood multi-lane Pinewood Derby track inside a timber fellowship hall',
  },
  {
    id: 'campfire-embers',
    label: 'Twilight Campfire Ring',
    seasonTag: 'Campout & Dutch Oven',
    webSrc: './images/campfire-embers.jpg',
    alt: 'Glowing stone-ring campfire with cast-iron Dutch oven in a Pennsylvania pine clearing',
  },
  {
    id: 'hmsr-camp',
    label: 'HMSR Summer Camp',
    seasonTag: 'Summer Reservation',
    webSrc: './images/hmsr-camp.jpg',
    alt: 'Canvas camp tents glowing softly under Pennsylvania pines at dusk',
  },
  {
    id: 'frontier-ridge',
    label: 'Frontier Dawn Ridge',
    seasonTag: 'Morning Trail',
    webSrc: './images/frontier-ridge.jpg',
    alt: 'Golden morning sunlight over eastern Pennsylvania mountain ridge trail',
  },
  {
    id: 'klondike-sled',
    label: 'Klondike Snow Trail',
    seasonTag: 'Winter Derby',
    webSrc: './images/klondike-sled.jpg',
    alt: 'Wooden Klondike patrol sled along a snowy hemlock forest trail',
  },
  {
    id: 'trail-bridge',
    label: 'Crossover Footbridge',
    seasonTag: 'Woodland Creek',
    webSrc: './images/trail-bridge.jpg',
    alt: 'Wooden trail footbridge crossing a mossy forest stream',
  },
  {
    id: 'camp-coffee',
    label: 'Morning Camp Coffee',
    seasonTag: 'Adult Patrol',
    webSrc: './images/camp-coffee.jpg',
    alt: 'Warm enamel camp coffee mug beside morning campfire coals',
  },
  {
    id: 'compass-topo',
    label: 'Compass & Topo Map',
    seasonTag: 'Navigation & Rules',
    webSrc: './images/compass-topo.jpg',
    alt: 'Brass orienteering baseplate compass resting on a topographic trail map',
  },
];

const PRESET_BY_ID: Record<string, CuratedOutdoorPhotoPreset> = Object.fromEntries(
  CURATED_PA_OUTDOOR_PHOTOS.map((p) => [p.id, p])
);

export function resolveStoredCoverToSrc(
  storedValue: string | undefined,
  fallbackPresetId: string
): string {
  if (storedValue) {
    if (storedValue.startsWith('data:image/')) {
      return storedValue;
    }
    const cleanPreset = storedValue.replace(/^preset:/, '').trim();
    if (PRESET_BY_ID[cleanPreset]) {
      return PRESET_BY_ID[cleanPreset].webSrc;
    }
  }
  return PRESET_BY_ID[fallbackPresetId]?.webSrc || './images/frontier-ridge.jpg';
}

export function defaultUnitPhotoPresetId(unitId: string, unitType?: string): string {
  switch (unitId) {
    case 'pack-307':
      return 'trail-bridge';
    case 'pack-333':
      return 'pinewood-track';
    case 'pack-358':
      return 'frontier-ridge';
    case 'troop-358':
      return 'blue-mountain-vista';
    case 'pack-585':
      return 'oley-covered-bridge';
    case 'troop-585':
      return 'klondike-sled';
    default:
      return unitType === 'Pack' ? 'pinewood-track' : 'hmsr-camp';
  }
}

export function resolveUnitCoverPhoto(
  unit: Pick<FrontierUnit, 'id' | 'unitType'>,
  customCoverPhotos?: Record<string, string>
): string {
  return resolveStoredCoverToSrc(
    customCoverPhotos?.[`unit:${unit.id}`],
    defaultUnitPhotoPresetId(unit.id, unit.unitType)
  );
}

export function defaultActivityPhotoPresetId(act: Pick<DistrictActivityCard, 'title'>): string {
  const lower = act.title.toLowerCase();
  if (lower.includes('klondike') || lower.includes('winter') || lower.includes('sled')) {
    return 'klondike-sled';
  }
  if (lower.includes('pinewood') || lower.includes('cub') || lower.includes('derby')) {
    return 'pinewood-track';
  }
  if (lower.includes('first aid') || lower.includes('triage') || lower.includes('orienteering')) {
    return 'compass-topo';
  }
  if (lower.includes('camporee') || lower.includes('campfire')) {
    return 'campfire-embers';
  }
  return 'blue-mountain-vista';
}

export function resolveActivityCoverPhoto(
  act: Pick<DistrictActivityCard, 'id' | 'title'>,
  customCoverPhotos?: Record<string, string>
): string {
  return resolveStoredCoverToSrc(
    customCoverPhotos?.[`event:${act.id}`],
    defaultActivityPhotoPresetId(act)
  );
}

export function defaultPolicyPhotoPresetId(cat?: PolicyCategory | string): string {
  switch (cat) {
    case 'Early 2027 GTSS':
      return 'campfire-embers';
    case 'Jan 1, 2027 Advancement':
      return 'blue-mountain-vista';
    case 'Membership & Renewal':
      return 'oley-covered-bridge';
    case 'SAFEguarding & Tenting':
      return 'hmsr-camp';
    default:
      return 'compass-topo';
  }
}

/**
 * Resizes and re-encodes an uploaded camera/gallery image on <canvas>,
 * stripping 100% of raw EXIF/GPS metadata and keeping offline storage lean (~45-75 KB).
 */
export function compressCoverPhotoFileToDataUri(
  file: File,
  maxWidth = 960,
  maxHeight = 540,
  quality = 0.78
): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read selected photo.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Selected file is not a valid image.'));
      img.onload = () => {
        const srcW = img.naturalWidth || img.width || maxWidth;
        const srcH = img.naturalHeight || img.height || maxHeight;
        const targetRatio = maxWidth / maxHeight;
        const srcRatio = srcW / srcH;

        let cropW = srcW;
        let cropH = srcH;
        let cropX = 0;
        let cropY = 0;

        if (srcRatio > targetRatio) {
          cropW = Math.round(srcH * targetRatio);
          cropX = Math.round((srcW - cropW) / 2);
        } else if (srcRatio < targetRatio) {
          cropH = Math.round(srcW / targetRatio);
          cropY = Math.round((srcH - cropH) / 2);
        }

        const outW = Math.min(maxWidth, cropW);
        const outH = Math.min(maxHeight, Math.round(outW / targetRatio));
        const canvas = document.createElement('canvas');
        canvas.width = outW;
        canvas.height = outH;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          reject(new Error('Canvas unavailable for photo compression.'));
          return;
        }
        ctx.drawImage(img, cropX, cropY, cropW, cropH, 0, 0, outW, outH);
        const dataUri = canvas.toDataURL('image/jpeg', quality);
        resolve(dataUri);
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  });
}
