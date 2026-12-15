import { useState } from 'react';
import { AlertTriangle, Check, Copy, RefreshCw } from 'lucide-react';

import { isApiProblemError } from '@/shared/api/problemDetails';
import { Button } from '@/shared/components/ui/Button';
import { cn } from '@/shared/lib/cn';

export interface ErrorBannerProps {
  error: unknown;
  title?: string;
  onRetry?: () => void;
  className?: string;
}

export function ErrorBanner({ error, title, onRetry, className }: ErrorBannerProps) {
  const [copiedTrace, setCopiedTrace] = useState(false);

  const problem = isApiProblemError(error) ? error : null;
  const heading = title ?? problem?.title ?? 'Đã xảy ra lỗi';
  const detail =
    problem?.detail ??
    (error instanceof Error ? error.message : 'Không thể tải dữ liệu. Vui lòng thử lại.');
  const code = problem?.code;
  const traceId = problem?.traceId;

  const handleCopyTraceId = async () => {
    if (!traceId || typeof navigator === 'undefined' || !navigator.clipboard) {
      return;
    }

    try {
      await navigator.clipboard.writeText(traceId);
      setCopiedTrace(true);
      window.setTimeout(() => setCopiedTrace(false), 1800);
    } catch {
      // Ignore clipboard rejection in restricted contexts
    }
  };

  return (
    <div
      role="alert"
      className={cn(
        'rounded-xl border border-status-danger/25 bg-status-danger-bg p-3.5 text-ink-primary',
        className,
      )}
    >
      <div className="flex items-start gap-2.5">
        <AlertTriangle className="h-5 w-5 text-status-danger shrink-0 mt-0.5" aria-hidden="true" />

        <div className="min-w-0 flex-1 space-y-1.5">
          <div className="flex flex-wrap items-center gap-2">
            <h3 className="text-sm font-semibold text-status-danger">{heading}</h3>
            {code && (
              <span className="rounded-md bg-surface/80 px-1.5 py-0.5 text-[11px] font-mono text-status-danger border border-status-danger/20">
                {code}
              </span>
            )}
          </div>

          <p className="text-xs text-ink-primary leading-relaxed">{detail}</p>

          {problem && problem.errors.length > 0 && (
            <ul className="list-disc pl-4 space-y-0.5 text-xs text-ink-secondary">
              {problem.errors.map((item, idx) => (
                <li key={`${item.field}-${idx}`}>
                  <span className="font-mono font-medium">{item.field}:</span> {item.message}
                </li>
              ))}
            </ul>
          )}

          <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
            {traceId && (
              <button
                type="button"
                onClick={handleCopyTraceId}
                className="inline-flex items-center gap-1.5 text-[11px] font-mono text-ink-secondary hover:text-ink-primary cursor-pointer"
                title="Sao chép mã truy vết Trace ID"
              >
                <span>Trace: {traceId}</span>
                {copiedTrace ? (
                  <Check className="h-3.5 w-3.5 text-status-ok" aria-hidden="true" />
                ) : (
                  <Copy className="h-3.5 w-3.5" aria-hidden="true" />
                )}
              </button>
            )}

            {onRetry && (
              <Button
                variant="secondary"
                size="sm"
                onClick={onRetry}
                leftIcon={<RefreshCw className="h-3.5 w-3.5" />}
              >
                Thử lại
              </Button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
