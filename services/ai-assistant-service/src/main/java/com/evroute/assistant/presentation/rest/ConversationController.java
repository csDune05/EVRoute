package com.evroute.assistant.presentation.rest;

import com.evroute.assistant.application.dto.DeleteConversationCommand;
import com.evroute.assistant.application.dto.GetConversationQuery;
import com.evroute.assistant.application.dto.ListConversationsQuery;
import com.evroute.assistant.application.usecase.DeleteConversationUseCase;
import com.evroute.assistant.application.usecase.GetConversationUseCase;
import com.evroute.assistant.application.usecase.ListConversationsUseCase;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.presentation.rest.dto.response.ConversationDetailResponse;
import com.evroute.assistant.presentation.rest.dto.response.ConversationSummaryResponse;
import com.evroute.assistant.presentation.rest.mapper.AssistantRestMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ListConversationsUseCase listConversationsUseCase;
    private final GetConversationUseCase getConversationUseCase;
    private final DeleteConversationUseCase deleteConversationUseCase;
    private final AssistantRestMapper mapper;
    private final IdentityContextExtractor identityExtractor;

    @GetMapping
    public ResponseEntity<List<ConversationSummaryResponse>> listConversations(
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(50) int limit,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedUser user = identityExtractor.requireUser(httpRequest);
        List<ConversationSummaryResponse> responses = listConversationsUseCase
                .execute(new ListConversationsQuery(user.userId(), limit))
                .stream()
                .map(mapper::toConversationSummary)
                .toList();

        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{conversationId}")
    public ResponseEntity<ConversationDetailResponse> getConversation(
            @PathVariable UUID conversationId,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedUser user = identityExtractor.requireUser(httpRequest);
        ConversationDetailResponse detail = mapper.toConversationDetail(
                getConversationUseCase.execute(new GetConversationQuery(conversationId, user.userId()))
        );

        return ResponseEntity.ok(detail);
    }

    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteConversation(
            @PathVariable UUID conversationId,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedUser user = identityExtractor.requireUser(httpRequest);
        deleteConversationUseCase.execute(new DeleteConversationCommand(conversationId, user.userId()));
        return ResponseEntity.noContent().build();
    }
}

