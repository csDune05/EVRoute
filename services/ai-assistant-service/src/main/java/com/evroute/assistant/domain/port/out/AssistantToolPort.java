package com.evroute.assistant.domain.port.out;

import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.domain.model.ToolExecutionContext;
import com.evroute.assistant.domain.model.ToolExecutionOutcome;

import java.util.List;

public interface AssistantToolPort {

    List<LlmToolDefinition> definitions(boolean includeAuthenticatedTools);

    ToolExecutionOutcome execute(LlmToolCall toolCall, ToolExecutionContext context);
}

