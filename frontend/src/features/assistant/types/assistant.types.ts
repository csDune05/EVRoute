import type { GeoPoint } from '@/shared/types/common.types';

export type AssistantMessageRole = 'USER' | 'ASSISTANT';

export type MapActionType =
  | 'FOCUS_STATION'
  | 'APPLY_STATION_FILTERS'
  | 'SHOW_POINT_TO_POINT_ROUTE'
  | 'SHOW_BEST_STATIONS'
  | 'SHOW_EV_TRIP_PLAN';

export interface ClientMapContext {
  userLocation?: GeoPoint | null;
  viewportCenter?: GeoPoint | null;
  viewportBbox?: string | null;
  selectedStationId?: string | null;
}

export interface GuestHistoryTurn {
  role: AssistantMessageRole;
  content: string;
}

export interface AssistantChatRequest {
  conversationId?: string | null;
  message: string;
  clientContext?: ClientMapContext;
  recentHistory?: GuestHistoryTurn[];
}

export interface ToolTraceResponse {
  toolName: string;
  summary: string;
  succeeded: boolean;
}

export interface MapActionResponse {
  type: MapActionType;
  label: string;
  payload: Record<string, unknown>;
}

export interface AssistantChatResponse {
  conversationId: string | null;
  messageId: string;
  reply: string;
  toolTraces: ToolTraceResponse[];
  mapActions: MapActionResponse[];
  suggestedFollowUps: string[];
  providerUsed: string | null;
  latencyMs: number;
  createdAt: string;
}

export interface ConversationSummaryResponse {
  id: string;
  title: string;
  lastMessagePreview: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ConversationMessageResponse {
  id: string;
  role: AssistantMessageRole;
  content: string;
  toolTraces: ToolTraceResponse[];
  mapActions: MapActionResponse[];
  suggestedFollowUps: string[];
  providerUsed: string | null;
  latencyMs: number | null;
  createdAt: string;
}

export interface ConversationDetailResponse {
  id: string;
  title: string;
  messages: ConversationMessageResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface UiChatMessage {
  id: string;
  role: AssistantMessageRole;
  content: string;
  toolTraces: ToolTraceResponse[];
  mapActions: MapActionResponse[];
  suggestedFollowUps: string[];
  providerUsed?: string | null;
  latencyMs?: number | null;
  createdAt: string;
}
