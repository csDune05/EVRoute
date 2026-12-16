package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.MessageRole;

import java.util.List;

public record LlmMessage(
        MessageRole role,
        String content,
        List<LlmToolCall> toolCalls,
        String toolCallId,
        String toolName
) {

    public LlmMessage {
        toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls);
    }

    public static LlmMessage user(String content) {
        return new LlmMessage(MessageRole.USER, content, List.of(), null, null);
    }

    public static LlmMessage assistantText(String content) {
        return new LlmMessage(MessageRole.ASSISTANT, content, List.of(), null, null);
    }

    public static LlmMessage assistantToolCalls(String content, List<LlmToolCall> toolCalls) {
        return new LlmMessage(MessageRole.ASSISTANT, content, toolCalls, null, null);
    }

    public static LlmMessage toolResult(String toolCallId, String toolName, String serializedResult) {
        return new LlmMessage(MessageRole.TOOL, serializedResult, List.of(), toolCallId, toolName);
    }
}
