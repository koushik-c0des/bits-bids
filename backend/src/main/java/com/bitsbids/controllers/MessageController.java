package com.bitsbids.controllers;

import com.bitsbids.dto.MessageResponse;
import com.bitsbids.dto.SendMessageRequest;
import com.bitsbids.services.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Messaging", description = "Private messaging between buyers and sellers")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/api/listings/{id}/messages")
    @Operation(summary = "Send a message in a listing's thread")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable UUID id,
            @RequestBody SendMessageRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        MessageResponse response = messageService.sendMessage(userId, id, request.getContent());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/listings/{id}/messages")
    @Operation(summary = "Get message thread for a listing")
    public ResponseEntity<List<MessageResponse>> getMessages(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        List<MessageResponse> messages = messageService.getMessagesForListing(id, userId);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/api/messages/threads")
    @Operation(summary = "Get all message threads for the current user")
    public ResponseEntity<List<UUID>> getThreads(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        List<UUID> threads = messageService.getThreadsForUser(userId);
        return ResponseEntity.ok(threads);
    }
}
