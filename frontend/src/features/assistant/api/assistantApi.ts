import type {
  AssistantChatRequest,
  AssistantChatResponse,
  ConversationDetailResponse,
  ConversationSummaryResponse,
} from '@/features/assistant/types/assistant.types';
import { API_PREFIX, httpClient } from '@/shared/api/httpClient';

const ASSISTANT_CHAT_TIMEOUT_MS = 45_000;

export async function sendAssistantChat(
  payload: AssistantChatRequest,
  signal?: AbortSignal,
): Promise<AssistantChatResponse> {
  const response = await httpClient.post<AssistantChatResponse>(
    `${API_PREFIX.ASSISTANT}/chat`,
    payload,
    {
      signal,
      timeout: ASSISTANT_CHAT_TIMEOUT_MS,
    },
  );

  return response.data;
}

export async function listConversations(
  limit = 20,
  signal?: AbortSignal,
): Promise<ConversationSummaryResponse[]> {
  const response = await httpClient.get<ConversationSummaryResponse[]>(
    `${API_PREFIX.ASSISTANT}/conversations`,
    {
      params: { limit },
      signal,
    },
  );

  return response.data;
}

export async function getConversationDetail(
  conversationId: string,
  signal?: AbortSignal,
): Promise<ConversationDetailResponse> {
  const response = await httpClient.get<ConversationDetailResponse>(
    `${API_PREFIX.ASSISTANT}/conversations/${conversationId}`,
    { signal },
  );

  return response.data;
}

export async function deleteConversation(conversationId: string): Promise<void> {
  await httpClient.delete(`${API_PREFIX.ASSISTANT}/conversations/${conversationId}`);
}
