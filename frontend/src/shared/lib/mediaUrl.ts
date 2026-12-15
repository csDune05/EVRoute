import { API_BASE_URL } from '@/shared/api/httpClient';

/**
 * Chuẩn hóa đường dẫn ảnh công khai (MinIO qua API Gateway `/media/...`).
 * Nếu backend trả về đường dẫn tương đối bắt đầu bằng `/`, tự động ghép với `API_BASE_URL`.
 */
export function resolveMediaUrl(url: string | null | undefined): string | null {
  if (!url) {
    return null;
  }

  const trimmed = url.trim();
  if (trimmed.length === 0) {
    return null;
  }

  if (
    trimmed.startsWith('http://') ||
    trimmed.startsWith('https://') ||
    trimmed.startsWith('blob:') ||
    trimmed.startsWith('data:')
  ) {
    return trimmed;
  }

  if (trimmed.startsWith('/')) {
    return `${API_BASE_URL}${trimmed}`;
  }

  return `${API_BASE_URL}/${trimmed}`;
}
