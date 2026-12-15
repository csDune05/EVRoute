import { ImagePlus, RotateCcw, Trash2, Upload } from 'lucide-react';
import { useEffect, useId, useMemo, useRef, useState } from 'react';
import type { ChangeEvent, DragEvent } from 'react';

import {
  formatFileSizeLabel,
  STATION_IMAGE_ACCEPT_ATTR,
  validateStationImageFile,
} from '@/features/admin/utils/stationImageValidation';
import { Button } from '@/shared/components/ui';
import { cn } from '@/shared/lib/cn';
import { resolveMediaUrl } from '@/shared/lib/mediaUrl';

export interface StationImageUploadFieldProps {
  existingImageUrl: string | null;
  pendingFile: File | null;
  markedForDelete: boolean;
  onSelectFile: (file: File | null) => void;
  onToggleDeleteExisting: (shouldDelete: boolean) => void;
  disabled?: boolean;
}

export function StationImageUploadField({
  existingImageUrl,
  pendingFile,
  markedForDelete,
  onSelectFile,
  onToggleDeleteExisting,
  disabled = false,
}: StationImageUploadFieldProps) {
  const inputId = useId();
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [isDragOver, setIsDragOver] = useState(false);
  const [fileError, setFileError] = useState<string | null>(null);

  const localPreviewUrl = useMemo(
    () => (pendingFile ? URL.createObjectURL(pendingFile) : null),
    [pendingFile],
  );

  useEffect(() => {
    return () => {
      if (localPreviewUrl) {
        URL.revokeObjectURL(localPreviewUrl);
      }
    };
  }, [localPreviewUrl]);

  const resolvedExistingUrl = resolveMediaUrl(existingImageUrl);
  const activePreviewUrl = localPreviewUrl ?? (markedForDelete ? null : resolvedExistingUrl);

  const processCandidateFile = (candidate: File | null | undefined) => {
    if (!candidate) {
      return;
    }

    const validationError = validateStationImageFile(candidate);
    if (validationError) {
      setFileError(validationError);

      return;
    }

    setFileError(null);
    onToggleDeleteExisting(false);
    onSelectFile(candidate);
  };

  const handleFileInputChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    processCandidateFile(file);
    // Reset value so re-picking the same file still fires onChange.
    event.target.value = '';
  };

  const handleDragOver = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    if (!disabled) {
      setIsDragOver(true);
    }
  };

  const handleDragLeave = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragOver(false);
  };

  const handleDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragOver(false);
    if (disabled) {
      return;
    }

    const droppedFile = event.dataTransfer.files?.[0];
    processCandidateFile(droppedFile);
  };

  const triggerPicker = () => {
    if (!disabled) {
      fileInputRef.current?.click();
    }
  };

  return (
    <div className="space-y-1.5 sm:col-span-2">
      <div className="flex items-center justify-between gap-2">
        <label htmlFor={inputId} className="ev-label">
          Ảnh đại diện trạm sạc (lưu trên MinIO)
        </label>
        <span className="ev-caption">JPEG, PNG, WEBP · Tối đa 5 MB</span>
      </div>

      <input
        id={inputId}
        ref={fileInputRef}
        type="file"
        accept={STATION_IMAGE_ACCEPT_ATTR}
        disabled={disabled}
        onChange={handleFileInputChange}
        className="sr-only"
      />

      {activePreviewUrl ? (
        <div
          onDragOver={handleDragOver}
          onDragLeave={handleDragLeave}
          onDrop={handleDrop}
          className={cn(
            'flex flex-col sm:flex-row items-stretch sm:items-center gap-3 rounded-xl border bg-canvas p-2.5 transition-colors',
            isDragOver ? 'border-brand bg-brand-soft/30' : 'border-border',
          )}
        >
          <div className="relative h-28 sm:h-24 w-full sm:w-36 shrink-0 overflow-hidden rounded-lg border border-border/70 bg-surface-subtle">
            <img
              src={activePreviewUrl}
              alt="Xem trước ảnh trạm sạc"
              className="h-full w-full object-cover"
            />
          </div>

          <div className="min-w-0 flex-1 space-y-2">
            {pendingFile ? (
              <div className="space-y-0.5">
                <p className="ev-title-card truncate">{pendingFile.name}</p>
                <p className="ev-caption text-brand font-medium tabular-nums">
                  Ảnh mới đã chọn ({formatFileSizeLabel(pendingFile.size)}) · Sẽ tải lên MinIO khi
                  bấm lưu
                </p>
              </div>
            ) : (
              <div className="space-y-0.5">
                <p className="ev-title-card">Ảnh trạm hiện tại</p>
                <p className="ev-caption">
                  Kéo thả tệp ảnh mới vào khung này hoặc bấm nút bên dưới để thay đổi.
                </p>
              </div>
            )}

            <div className="flex flex-wrap items-center gap-1.5">
              <Button
                type="button"
                variant="secondary"
                size="sm"
                disabled={disabled}
                leftIcon={<Upload className="h-3.5 w-3.5" />}
                onClick={triggerPicker}
              >
                {pendingFile ? 'Chọn ảnh khác' : 'Thay ảnh'}
              </Button>

              {pendingFile && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  disabled={disabled}
                  leftIcon={<RotateCcw className="h-3.5 w-3.5" />}
                  onClick={() => {
                    setFileError(null);
                    onSelectFile(null);
                  }}
                >
                  {resolvedExistingUrl ? 'Giữ ảnh cũ' : 'Bỏ chọn'}
                </Button>
              )}

              {!pendingFile && resolvedExistingUrl && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  disabled={disabled}
                  leftIcon={<Trash2 className="h-3.5 w-3.5 text-status-danger" />}
                  onClick={() => {
                    setFileError(null);
                    onToggleDeleteExisting(true);
                  }}
                  className="text-status-danger hover:bg-status-danger-bg"
                >
                  Xóa ảnh
                </Button>
              )}
            </div>
          </div>
        </div>
      ) : (
        <div
          onDragOver={handleDragOver}
          onDragLeave={handleDragLeave}
          onDrop={handleDrop}
          onClick={triggerPicker}
          role="button"
          tabIndex={disabled ? -1 : 0}
          onKeyDown={(event) => {
            if (event.key === 'Enter' || event.key === ' ') {
              event.preventDefault();
              triggerPicker();
            }
          }}
          className={cn(
            'flex flex-col items-center justify-center gap-2 rounded-xl border border-dashed px-4 py-5 text-center transition-colors',
            disabled ? 'opacity-60 cursor-not-allowed' : 'cursor-pointer',
            isDragOver
              ? 'border-brand bg-brand-soft/40'
              : 'border-border-strong bg-canvas hover:border-brand/60 hover:bg-brand-soft/15',
          )}
        >
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-soft text-brand">
            <ImagePlus className="h-5 w-5" aria-hidden="true" />
          </span>

          <div className="space-y-0.5">
            <p className="text-xs font-semibold text-ink-primary">
              Bấm để chọn ảnh hoặc kéo thả ảnh vào đây
            </p>
            <p className="ev-caption">Hỗ trợ JPEG, PNG, WEBP · Dung lượng tối đa 5 MB</p>
          </div>

          {markedForDelete && resolvedExistingUrl && (
            <div
              onClick={(event) => event.stopPropagation()}
              className="mt-1 flex items-center gap-2 rounded-lg border border-status-warn/30 bg-status-warn-bg/60 px-2.5 py-1 text-[11px] text-ink-primary"
            >
              <span>Ảnh hiện tại sẽ bị xóa khỏi MinIO khi bấm lưu.</span>
              <button
                type="button"
                onClick={() => onToggleDeleteExisting(false)}
                className="font-semibold text-brand underline cursor-pointer"
              >
                Hoàn tác
              </button>
            </div>
          )}
        </div>
      )}

      {fileError && (
        <p role="alert" className="text-xs font-medium text-status-danger">
          {fileError}
        </p>
      )}
    </div>
  );
}
