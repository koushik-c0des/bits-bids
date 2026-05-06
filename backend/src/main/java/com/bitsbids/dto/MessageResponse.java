package com.bitsbids.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class MessageResponse {

    private UUID messageId;
    private String senderAlias;
    private String content;
    private boolean personalInfoWarning;
    private boolean ownMessage;
    private LocalDateTime createdAt;

    public MessageResponse() {}

    public MessageResponse(UUID messageId, String senderAlias, String content,
                           boolean personalInfoWarning, boolean ownMessage, LocalDateTime createdAt) {
        this.messageId = messageId;
        this.senderAlias = senderAlias;
        this.content = content;
        this.personalInfoWarning = personalInfoWarning;
        this.ownMessage = ownMessage;
        this.createdAt = createdAt;
    }

    public UUID getMessageId() { return messageId; }
    public void setMessageId(UUID messageId) { this.messageId = messageId; }

    public String getSenderAlias() { return senderAlias; }
    public void setSenderAlias(String senderAlias) { this.senderAlias = senderAlias; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public boolean isPersonalInfoWarning() { return personalInfoWarning; }
    public void setPersonalInfoWarning(boolean personalInfoWarning) { this.personalInfoWarning = personalInfoWarning; }

    public boolean isOwnMessage() { return ownMessage; }
    public void setOwnMessage(boolean ownMessage) { this.ownMessage = ownMessage; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
