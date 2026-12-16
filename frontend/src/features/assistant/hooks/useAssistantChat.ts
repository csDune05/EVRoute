import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useRef, useState } from 'react';

import {
  deleteConversation,
  getConversationDetail,
  listConversations,
  sendAssistantChat,
} from '@/features/assistant/api/assistantApi';
import type {
  ClientMapContext,
  GuestHistoryTurn,
  MapActionResponse,
  UiChatMessage,
} from '@/features/assistant/types/assistant.types';
import { useAuth } from '@/features/auth';
import { ApiProblemError } from '@/shared/api/problemDetails';

const CONVERSATIONS_QUERY_KEY = ['assistant', 'conversations'] as const;
const MAX_GUEST_HISTORY_TURNS = 8;

export interface UseAssistantChatOptions {
  buildClientContext: () => ClientMapContext;
  onMapActionsReceived?: (actions: MapActionResponse[]) => void;
}

export function useAssistantChat({
  buildClientContext,
  onMapActionsReceived,
}: UseAssistantChatOptions) {
  const { isAuthenticated, user } = useAuth();
  const queryClient = useQueryClient();

  const [conversationId, setConversationId] = useState<string | null>(null);
  const [messages, setMessages] = useState<UiChatMessage[]>([]);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [isLoadingConversation, setIsLoadingConversation] = useState(false);

  const prevUserIdRef = useRef<string | null>(user?.id ?? null);

  useEffect(() => {
    const currentUserId = user?.id ?? null;
    if (prevUserIdRef.current !== currentUserId) {
      prevUserIdRef.current = currentUserId;
      setConversationId(null);
      setMessages([]);
      setErrorMessage(null);
    }
  }, [user?.id]);

  const conversationsQuery = useQuery({
    queryKey: CONVERSATIONS_QUERY_KEY,
    queryFn: ({ signal }) => listConversations(20, signal),
    enabled: isAuthenticated,
    staleTime: 30_000,
  });

  const chatMutation = useMutation({
    mutationFn: (payload: {
      message: string;
      conversationId: string | null;
      clientContext: ClientMapContext;
      recentHistory?: GuestHistoryTurn[];
    }) => sendAssistantChat(payload),
    onSuccess: (response) => {
      if (response.conversationId) {
        setConversationId(response.conversationId);
        void queryClient.invalidateQueries({ queryKey: CONVERSATIONS_QUERY_KEY });
      }

      const assistantMsg: UiChatMessage = {
        id: response.messageId,
        role: 'ASSISTANT',
        content: response.reply,
        toolTraces: response.toolTraces,
        mapActions: response.mapActions,
        suggestedFollowUps: response.suggestedFollowUps,
        providerUsed: response.providerUsed,
        latencyMs: response.latencyMs,
        createdAt: response.createdAt,
      };

      setMessages((prev) => [...prev, assistantMsg]);
      setErrorMessage(null);

      if (response.mapActions.length > 0) {
        onMapActionsReceived?.(response.mapActions);
      }
    },
    onError: (err: unknown) => {
      if (err instanceof ApiProblemError) {
        setErrorMessage(err.detail || err.message);
      } else {
        setErrorMessage('Không thể kết nối tới EVRoute AI lúc này. Vui lòng thử lại sau.');
      }
    },
  });

  const sendMessage = useCallback(
    (rawText: string) => {
      const trimmed = rawText.trim();
      if (!trimmed || chatMutation.isPending) {
        return;
      }

      setErrorMessage(null);

      const recentHistory: GuestHistoryTurn[] | undefined = isAuthenticated
        ? undefined
        : messages.slice(-MAX_GUEST_HISTORY_TURNS).map((item) => ({
            role: item.role,
            content: item.content,
          }));

      const optimisticUserMsg: UiChatMessage = {
        id: `local-user-${Date.now()}`,
        role: 'USER',
        content: trimmed,
        toolTraces: [],
        mapActions: [],
        suggestedFollowUps: [],
        createdAt: new Date().toISOString(),
      };

      setMessages((prev) => [...prev, optimisticUserMsg]);

      chatMutation.mutate({
        conversationId: isAuthenticated ? conversationId : null,
        message: trimmed,
        clientContext: buildClientContext(),
        recentHistory,
      });
    },
    [buildClientContext, chatMutation, conversationId, isAuthenticated, messages],
  );

  const startNewConversation = useCallback(() => {
    setConversationId(null);
    setMessages([]);
    setErrorMessage(null);
  }, []);

  const openConversation = useCallback(async (targetId: string) => {
    setIsLoadingConversation(true);
    setErrorMessage(null);
    try {
      const detail = await getConversationDetail(targetId);
      setConversationId(detail.id);
      setMessages(
        detail.messages.map((msg) => ({
          id: msg.id,
          role: msg.role,
          content: msg.content,
          toolTraces: msg.toolTraces,
          mapActions: msg.mapActions,
          suggestedFollowUps: msg.suggestedFollowUps,
          providerUsed: msg.providerUsed,
          latencyMs: msg.latencyMs,
          createdAt: msg.createdAt,
        })),
      );
    } catch (err: unknown) {
      if (err instanceof ApiProblemError) {
        setErrorMessage(err.detail || err.message);
      } else {
        setErrorMessage('Không thể tải lại cuộc hội thoại này.');
      }
    } finally {
      setIsLoadingConversation(false);
    }
  }, []);

  const removeConversation = useCallback(
    async (targetId: string) => {
      await deleteConversation(targetId);
      if (conversationId === targetId) {
        setConversationId(null);
        setMessages([]);
      }
      await queryClient.invalidateQueries({ queryKey: CONVERSATIONS_QUERY_KEY });
    },
    [conversationId, queryClient],
  );

  return {
    conversationId,
    messages,
    errorMessage,
    isSending: chatMutation.isPending,
    isLoadingConversation,
    conversations: conversationsQuery.data ?? [],
    isLoadingConversations: conversationsQuery.isLoading,
    sendMessage,
    startNewConversation,
    openConversation,
    removeConversation,
    clearError: () => setErrorMessage(null),
  };
}
