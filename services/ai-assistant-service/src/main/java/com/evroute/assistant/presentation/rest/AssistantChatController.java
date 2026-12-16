package com.evroute.assistant.presentation.rest;

import com.evroute.assistant.application.dto.SendChatMessageCommand;
import com.evroute.assistant.application.usecase.SendChatMessageUseCase;
import com.evroute.assistant.domain.model.AssistantReply;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.presentation.rest.dto.request.AssistantChatRequest;
import com.evroute.assistant.presentation.rest.dto.response.AssistantChatResponse;
import com.evroute.assistant.presentation.rest.mapper.AssistantRestMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class AssistantChatController {

    private final SendChatMessageUseCase sendChatMessageUseCase;
    private final AssistantRestMapper mapper;
    private final IdentityContextExtractor identityExtractor;

    @PostMapping
    public ResponseEntity<AssistantChatResponse> sendMessage(
            @Valid @RequestBody AssistantChatRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedUser user = identityExtractor.extractOptionalUser(httpRequest).orElse(null);

        SendChatMessageCommand command = new SendChatMessageCommand(
                request.conversationId(),
                request.message(),
                mapper.toClientMapContext(request.clientContext()),
                mapper.toGuestHistory(request.recentHistory()),
                user,
                identityExtractor.resolveClientIp(httpRequest),
                identityExtractor.resolveTraceId(httpRequest)
        );

        AssistantReply reply = sendChatMessageUseCase.execute(command);
        return ResponseEntity.ok(mapper.toChatResponse(reply));
    }
}

