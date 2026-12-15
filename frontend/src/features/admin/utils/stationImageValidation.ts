export const MAX_STATION_IMAGE_SIZE_BYTES = 5_242_880; // 5 MB (khớp StationImageUploadSpec.java)

export const ALLOWED_STATION_IMAGE_MIME_TYPES = [
  'image/jpeg',
  'image/jpg',
  'image/png',
  'image/webp',
] as const;

export const STATION_IMAGE_ACCEPT_ATTR = 'image/jpeg,image/png,image/webp';

export interface ImageFileLike {
  size: number;
  type: string;
}

export function validateStationImageFile(file: ImageFileLike): string | null {
  if (!file || file.size <= 0) {
    return 'Tệp ảnh không được để trống.';
  }

  if (file.size > MAX_STATION_IMAGE_SIZE_BYTES) {
    return 'Dung lượng ảnh tối đa là 5 MB. Vui lòng chọn ảnh nhẹ hơn.';
  }

  const normalizedType = file.type.trim().toLowerCase().split(';')[0]?.trim() ?? '';
  const isAllowed = (ALLOWED_STATION_IMAGE_MIME_TYPES as readonly string[]).includes(
    normalizedType,
  );

  if (!isAllowed) {
    return 'Chỉ hỗ trợ định dạng ảnh JPEG, PNG hoặc WEBP.';
  }

  return null;
}

export function formatFileSizeLabel(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes < 0) {
    return '—';
  }

  if (bytes < 1024) {
    return `${bytes} B`;
  }

  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(0)} KB`;
  }

  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}
