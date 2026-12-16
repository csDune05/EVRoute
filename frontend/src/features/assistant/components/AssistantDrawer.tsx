import {
  AlertCircle,
  ChevronDown,
  History,
  Loader2,
  Send,
  Sparkles,
  SquarePen,
  X,
} from 'lucide-react';
import { useCallback, useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';

import { AssistantHistoryPanel } from '@/features/assistant/components/AssistantHistoryPanel';
import { AssistantMessageBubble } from '@/features/assistant/components/AssistantMessageBubble';
import { useAssistantChat } from '@/features/assistant/hooks/useAssistantChat';
import { useMapActionDispatcher } from '@/features/assistant/hooks/useMapActionDispatcher';
import type {
  ActiveRouteContextPayload,
  ClientMapContext,
  MapActionResponse,
  RecentStationReferencePayload,
} from '@/features/assistant/types/assistant.types';
import { extractInteractiveStationsFromActions } from '@/features/assistant/utils/mapActionHelpers';
import { useAuth } from '@/features/auth';
import { useRoutingSession } from '@/features/routing';
import type { StationFilterState } from '@/features/stations';
import { useMediaQuery } from '@/shared/hooks';
import { cn } from '@/shared/lib/cn';
import { useMapState } from '@/shared/map';
import type { AiHighlightedStation } from '@/shared/map';

const STARTER_PROMPTS = [
  'Tìm trạm sạc gần quán cafe quanh Cầu Giấy đang mở cửa',
  'Đi từ Hoàn Kiếm lên Sân bay Nội Bài bằng VinFast VF e34 còn 20% pin',
  'Tìm trạm sạc giá tốt và nhiều chỗ trống quanh tôi',
  'Tìm trạm sạc xe máy điện gần khu vực Mỹ Đình',
];

export interface AssistantDrawerProps {
  isOpen: boolean;
  activeBbox: string | null;
  onApplyStationFilters: (filters: StationFilterState) => void;
  onClose: () => void;
}

export function AssistantDrawer({
  isOpen,
  activeBbox,
  onApplyStationFilters,
  onClose,
}: AssistantDrawerProps) {
  const { isAuthenticated, openAuthModal } = useAuth();
  const {
    userLocation,
    selectedStationId,
    setSelectedStationId,
    setIsNearbySheetOpen,
    getViewportCenter,
    routingOrigin,
    routingDestination,
    routingTab,
    aiHighlight,
    flyToPoint,
  } = useMapState();
  const { pointToPointDraft, tripPlannerDraft } = useRoutingSession();
  const isDesktop = useMediaQuery('(min-width: 1024px)');

  const [inputValue, setInputValue] = useState('');
  const [isHistoryOpen, setIsHistoryOpen] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement | null>(null);
  const latestRecentStationsRef = useRef<RecentStationReferencePayload[]>([]);

  const { dispatchAction, dispatchActions } = useMapActionDispatcher({
    onApplyStationFilters,
  });

  const buildClientContext = useCallback((): ClientMapContext => {
    let activeRoute: ActiveRouteContextPayload | null = null;
    if (routingOrigin && routingDestination) {
      const isTripTab = routingTab === 'trip-planner';
      activeRoute = {
        origin: {
          latitude: routingOrigin.latitude,
          longitude: routingOrigin.longitude,
        },
        originLabel: routingOrigin.label,
        destination: {
          latitude: routingDestination.latitude,
          longitude: routingDestination.longitude,
        },
        destinationLabel: routingDestination.label,
        vehicleProfile: isTripTab
          ? tripPlannerDraft.vehicleProfile
          : pointToPointDraft.vehicleProfile,
        routeObjective: isTripTab ? tripPlannerDraft.routeObjective : pointToPointDraft.objective,
        batteryCapacityKwh: tripPlannerDraft.batteryCapacityKwh,
        currentSocPercent: tripPlannerDraft.currentSocPercent,
        minArrivalSocPercent: tripPlannerDraft.minArrivalSocPercent,
        targetChargeSocPercent: tripPlannerDraft.targetChargeSocPercent,
        consumptionKwhPer100Km: tripPlannerDraft.consumptionKwhPer100Km,
        maxVehicleChargePowerKw: tripPlannerDraft.maxVehicleChargePowerKw,
      };
    }

    const recentStations: RecentStationReferencePayload[] =
      aiHighlight && aiHighlight.stations.length > 0
        ? aiHighlight.stations.slice(0, 8).map((st) => ({
            displayIndex: st.rank,
            stationId: st.stationId,
            name: st.name,
            address: st.address ?? null,
            latitude: st.location.latitude,
            longitude: st.location.longitude,
          }))
        : latestRecentStationsRef.current;

    return {
      userLocation,
      viewportCenter: getViewportCenter(),
      viewportBbox: activeBbox,
      selectedStationId,
      activeRoute,
      recentStations,
    };
  }, [
    activeBbox,
    aiHighlight,
    getViewportCenter,
    pointToPointDraft.objective,
    pointToPointDraft.vehicleProfile,
    routingDestination,
    routingOrigin,
    routingTab,
    selectedStationId,
    tripPlannerDraft.batteryCapacityKwh,
    tripPlannerDraft.consumptionKwhPer100Km,
    tripPlannerDraft.currentSocPercent,
    tripPlannerDraft.maxVehicleChargePowerKw,
    tripPlannerDraft.minArrivalSocPercent,
    tripPlannerDraft.routeObjective,
    tripPlannerDraft.targetChargeSocPercent,
    tripPlannerDraft.vehicleProfile,
    userLocation,
  ]);

  const handleMapActionsReceived = useCallback(
    (actions: MapActionResponse[]) => {
      const extracted = extractInteractiveStationsFromActions(actions);
      if (extracted.length > 0) {
        latestRecentStationsRef.current = extracted.slice(0, 8).map((st) => ({
          displayIndex: st.rank,
          stationId: st.stationId,
          name: st.name,
          address: st.address ?? null,
          latitude: st.location.latitude,
          longitude: st.location.longitude,
        }));
      }
      dispatchActions(actions);
    },
    [dispatchActions],
  );

  const {
    conversationId,
    messages,
    errorMessage,
    isSending,
    isLoadingConversation,
    conversations,
    isLoadingConversations,
    sendMessage,
    startNewConversation,
    openConversation,
    removeConversation,
    clearError,
  } = useAssistantChat({
    buildClientContext,
    onMapActionsReceived: handleMapActionsReceived,
  });

  useEffect(() => {
    if (isOpen && !isHistoryOpen) {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [isHistoryOpen, isOpen, isSending, messages.length]);

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();
    if (!inputValue.trim() || isSending) {
      return;
    }
    const text = inputValue;
    setInputValue('');
    sendMessage(text);
  };

  const handleReplayAction = (action: MapActionResponse) => {
    dispatchAction(action, false);
    if (!isDesktop) {
      onClose();
    }
  };

  const handleQuickPrompt = (prompt: string) => {
    setIsHistoryOpen(false);
    sendMessage(prompt);
  };

  const handleSelectStationFromChat = (station: AiHighlightedStation) => {
    setIsNearbySheetOpen(false);
    setSelectedStationId(station.stationId);
    flyToPoint(station.location, { zoom: 16, offsetY: isDesktop ? 0 : 80 });
    if (!isDesktop) {
      onClose();
    }
  };

  const handleRouteViaStationFromChat = (station: AiHighlightedStation) => {
    if (isSending) {
      return;
    }
    setIsHistoryOpen(false);
    sendMessage(
      `Lập hành trình đi qua trạm số ${station.rank} (${station.name}) trên tuyến hiện tại và kiểm tra khả thi theo mức pin.`,
    );
  };

  if (!isOpen) {
    return null;
  }

  return (
    <section
      aria-label="Trợ lý thông minh EVRoute AI"
      className={cn(
        'fixed z-35 flex flex-col border border-border/90 bg-surface shadow-2xl overflow-hidden',
        'inset-x-0 bottom-0 max-h-[82dvh] rounded-t-3xl pb-[env(safe-area-inset-bottom)]',
        'lg:inset-x-auto lg:top-[76px] lg:bottom-4 lg:right-4 lg:w-[390px] lg:max-h-none lg:rounded-2xl lg:pb-0',
      )}
    >
      {/* Header */}
      <header className="flex items-center justify-between gap-2 border-b border-border bg-surface px-3.5 py-2.5 shrink-0">
        <div className="flex items-center gap-2 min-w-0">
          <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-brand text-white shadow-xs">
            <Sparkles className="h-4 w-4" aria-hidden="true" />
          </span>
          <div className="min-w-0">
            <h2 className="text-sm font-bold text-ink-primary leading-tight">EVRoute AI</h2>
            <p className="text-[11px] text-ink-muted truncate">
              Trợ lý tìm trạm & lập hành trình Hà Nội
            </p>
          </div>
        </div>

        <div className="flex items-center gap-1 shrink-0">
          {messages.length > 0 && (
            <button
              type="button"
              onClick={() => {
                setIsHistoryOpen(false);
                startNewConversation();
              }}
              title="Cuộc trò chuyện mới"
              aria-label="Cuộc trò chuyện mới"
              className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <SquarePen className="h-4 w-4" aria-hidden="true" />
            </button>
          )}

          {isAuthenticated && (
            <button
              type="button"
              onClick={() => setIsHistoryOpen((prev) => !prev)}
              title="Lịch sử hội thoại"
              aria-label="Lịch sử hội thoại"
              className={cn(
                'inline-flex h-8 w-8 items-center justify-center rounded-lg transition-colors cursor-pointer',
                isHistoryOpen
                  ? 'bg-brand-soft text-brand'
                  : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
              )}
            >
              <History className="h-4 w-4" aria-hidden="true" />
            </button>
          )}

          <button
            type="button"
            onClick={onClose}
            aria-label={isDesktop ? 'Đóng EVRoute AI' : 'Thu gọn để xem bản đồ'}
            className="inline-flex h-8 items-center justify-center gap-1 rounded-lg px-2 text-xs font-medium text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
          >
            {isDesktop ? (
              <X className="h-4 w-4" aria-hidden="true" />
            ) : (
              <>
                <span>Bản đồ</span>
                <ChevronDown className="h-4 w-4" aria-hidden="true" />
              </>
            )}
          </button>
        </div>
      </header>

      {/* Body */}
      {isHistoryOpen && isAuthenticated ? (
        <AssistantHistoryPanel
          conversations={conversations}
          activeConversationId={conversationId}
          isLoading={isLoadingConversations}
          onSelect={(id) => {
            setIsHistoryOpen(false);
            void openConversation(id);
          }}
          onDelete={removeConversation}
          onStartNew={() => {
            setIsHistoryOpen(false);
            startNewConversation();
          }}
          onBack={() => setIsHistoryOpen(false)}
        />
      ) : (
        <>
          <div className="flex-1 overflow-y-auto px-3.5 py-3 space-y-3.5 min-h-[240px]">
            {isLoadingConversation ? (
              <div className="flex items-center justify-center gap-2 py-12 text-xs text-ink-muted">
                <Loader2 className="h-4 w-4 animate-spin text-brand" aria-hidden="true" />
                <span>Đang tải lịch sử hội thoại...</span>
              </div>
            ) : messages.length === 0 ? (
              <div className="space-y-3 py-2">
                <div className="rounded-2xl border border-brand/20 bg-brand-soft/40 p-3.5">
                  <p className="text-xs font-semibold text-ink-primary">
                    Xin chào! Tôi có thể giúp gì cho chuyến đi xe điện của bạn?
                  </p>
                  <p className="mt-1 text-[11px] leading-relaxed text-ink-secondary">
                    Hỏi tôi về trạm sạc quanh bạn, so sánh giá/công suất hoặc lập lộ trình dừng sạc
                    theo % pin — kết quả sẽ tự động đồng bộ lên bản đồ.
                  </p>
                  {!isAuthenticated && (
                    <button
                      type="button"
                      onClick={() => openAuthModal({ tab: 'login' })}
                      className="mt-2 text-[11px] font-semibold text-brand hover:underline cursor-pointer"
                    >
                      Đăng nhập để lưu lịch sử trò chuyện và dùng xe cá nhân →
                    </button>
                  )}
                </div>

                <div className="space-y-1.5">
                  <p className="text-[11px] font-semibold uppercase tracking-wide text-ink-muted px-0.5">
                    Gợi ý hỏi nhanh
                  </p>
                  {STARTER_PROMPTS.map((prompt) => (
                    <button
                      key={prompt}
                      type="button"
                      onClick={() => handleQuickPrompt(prompt)}
                      className="block w-full rounded-xl border border-border bg-canvas px-3 py-2 text-left text-xs font-medium text-ink-primary hover:border-brand/40 hover:bg-brand-soft/30 transition-colors cursor-pointer"
                    >
                      {prompt}
                    </button>
                  ))}
                </div>
              </div>
            ) : (
              messages.map((msg, idx) => (
                <AssistantMessageBubble
                  key={msg.id}
                  message={msg}
                  isLatestAssistant={
                    msg.role === 'ASSISTANT' && idx === messages.length - 1
                  }
                  hasActiveRoute={Boolean(routingOrigin && routingDestination)}
                  disabled={isSending}
                  onReplayMapAction={handleReplayAction}
                  onSelectStation={handleSelectStationFromChat}
                  onRouteViaStation={handleRouteViaStationFromChat}
                  onSelectFollowUp={handleQuickPrompt}
                />
              ))
            )}

            {isSending && (
              <div className="flex items-center gap-2 rounded-2xl border border-border bg-canvas px-3.5 py-2.5 text-xs text-ink-secondary">
                <Loader2 className="h-4 w-4 shrink-0 animate-spin text-brand" aria-hidden="true" />
                <span>EVRoute AI đang tra cứu trạm sạc và tính toán lộ trình...</span>
              </div>
            )}

            {errorMessage && (
              <div className="flex items-start justify-between gap-2 rounded-xl border border-status-danger/30 bg-status-danger-bg px-3 py-2.5 text-xs text-status-danger">
                <span className="flex items-start gap-2">
                  <AlertCircle className="mt-0.5 h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                  <span>{errorMessage}</span>
                </span>
                <button
                  type="button"
                  onClick={clearError}
                  aria-label="Đóng thông báo lỗi"
                  className="shrink-0 opacity-70 hover:opacity-100 cursor-pointer"
                >
                  <X className="h-3.5 w-3.5" aria-hidden="true" />
                </button>
              </div>
            )}

            <div ref={messagesEndRef} />
          </div>

          {/* Input composer */}
          <form
            onSubmit={handleSubmit}
            className="flex items-center gap-2 border-t border-border bg-surface p-2.5 shrink-0"
          >
            <input
              type="text"
              value={inputValue}
              onChange={(event) => setInputValue(event.target.value)}
              placeholder="Hỏi về trạm sạc, đường đi, pin xe..."
              maxLength={1500}
              disabled={isSending}
              aria-label="Nhập câu hỏi cho EVRoute AI"
              className="h-10 flex-1 rounded-xl border border-border bg-canvas px-3 text-[13px] text-ink-primary placeholder:text-ink-muted focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20 disabled:opacity-60"
            />
            <button
              type="submit"
              disabled={isSending || !inputValue.trim()}
              aria-label="Gửi câu hỏi"
              className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand text-white shadow-xs hover:bg-brand-hover transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {isSending ? (
                <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
              ) : (
                <Send className="h-4 w-4" aria-hidden="true" />
              )}
            </button>
          </form>
        </>
      )}
    </section>
  );
}
