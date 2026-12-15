import { describe, expect, it } from 'vitest';

import {
  formatFileSizeLabel,
  MAX_STATION_IMAGE_SIZE_BYTES,
  validateStationImageFile,
} from '@/features/admin/utils/stationImageValidation';
import { resolveMediaUrl } from '@/shared/lib/mediaUrl';

describe('stationImageValidation & mediaUrl', () => {
  it('accepts valid JPEG, PNG, and WEBP images within 5 MB', () => {
    expect(validateStationImageFile({ size: 512_000, type: 'image/jpeg' })).toBeNull();
    expect(validateStationImageFile({ size: 1_024_000, type: 'image/png' })).toBeNull();
    expect(validateStationImageFile({ size: MAX_STATION_IMAGE_SIZE_BYTES, type: 'image/webp' })).toBeNull();
  });

  it('rejects empty, oversized, or unsupported file types', () => {
    expect(validateStationImageFile({ size: 0, type: 'image/jpeg' })).not.toBeNull();
    expect(
      validateStationImageFile({ size: MAX_STATION_IMAGE_SIZE_BYTES + 1, type: 'image/jpeg' }),
    ).not.toBeNull();
    expect(validateStationImageFile({ size: 100_000, type: 'image/gif' })).not.toBeNull();
    expect(validateStationImageFile({ size: 100_000, type: 'application/pdf' })).not.toBeNull();
  });

  it('formats file size labels cleanly', () => {
    expect(formatFileSizeLabel(800)).toBe('800 B');
    expect(formatFileSizeLabel(256 * 1024)).toBe('256 KB');
    expect(formatFileSizeLabel(2.5 * 1024 * 1024)).toBe('2.50 MB');
  });

  it('resolves relative /media paths against Gateway API_BASE_URL while keeping absolute URLs', () => {
    expect(resolveMediaUrl(null)).toBeNull();
    expect(resolveMediaUrl('   ')).toBeNull();
    expect(resolveMediaUrl('http://localhost:8080/media/stations/a.jpg')).toBe(
      'http://localhost:8080/media/stations/a.jpg',
    );
    expect(resolveMediaUrl('/media/stations/a.jpg')).toBe(
      'http://localhost:8080/media/stations/a.jpg',
    );
  });
});
