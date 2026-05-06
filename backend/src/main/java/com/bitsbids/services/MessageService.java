package com.bitsbids.services;

import com.bitsbids.dto.MessageResponse;
import com.bitsbids.models.Message;
import com.bitsbids.models.ProductListing;
import com.bitsbids.models.User;
import com.bitsbids.repositories.MessageRepository;
import com.bitsbids.repositories.ProductListingRepository;
import com.bitsbids.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class MessageService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

    private final MessageRepository messageRepository;
    private final ProductListingRepository productListingRepository;
    private final UserRepository userRepository;
    private final AnonymityService anonymityService;

    public MessageService(MessageRepository messageRepository,
                          ProductListingRepository productListingRepository,
                          UserRepository userRepository,
                          AnonymityService anonymityService) {
        this.messageRepository = messageRepository;
        this.productListingRepository = productListingRepository;
        this.userRepository = userRepository;
        this.anonymityService = anonymityService;
    }

    @Transactional
    public MessageResponse sendMessage(UUID senderId, UUID listingId, String content) {
        ProductListing listing = productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found"));

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));

        UUID sellerId = listing.getSeller().getId();
        User recipient;

        if (senderId.equals(sellerId)) {
            // Seller is sending — find the first message sender (buyer who initiated)
            List<Message> existing = messageRepository.findByListingIdOrderByCreatedAtAsc(listingId);
            Message firstFromBuyer = existing.stream()
                    .filter(m -> !m.getSender().getId().equals(sellerId))
                    .findFirst()
                    .orElse(null);
            if (firstFromBuyer != null) {
                recipient = firstFromBuyer.getSender();
            } else {
                throw new RuntimeException("No buyer has initiated a conversation on this listing yet");
            }
        } else {
            // Buyer is sending — recipient is the seller
            recipient = listing.getSeller();
        }

        // Detect personal info
        boolean personalInfoWarning = detectPersonalInfo(content, sender);

        Message message = new Message();
        message.setListing(listing);
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setContent(content);
        message.setPersonalInfoWarning(personalInfoWarning);

        message = messageRepository.save(message);

        String senderAlias = anonymityService.getOrCreateAlias(senderId, listingId);

        return toResponse(message, senderAlias, senderId);
    }

    public List<MessageResponse> getMessagesForListing(UUID listingId, UUID userId) {
        List<Message> messages = messageRepository.findByListingIdAndSenderIdOrRecipientId(listingId, userId);
        return messages.stream()
                .map(m -> {
                    String alias = anonymityService.getOrCreateAlias(m.getSender().getId(), listingId);
                    return toResponse(m, alias, userId);
                })
                .collect(Collectors.toList());
    }

    public List<UUID> getThreadsForUser(UUID userId) {
        List<Message> allMessages = messageRepository.findAll();
        return allMessages.stream()
                .filter(m -> m.getSender().getId().equals(userId) || m.getRecipient().getId().equals(userId))
                .map(m -> m.getListing().getId())
                .distinct()
                .collect(Collectors.toList());
    }

    boolean detectPersonalInfo(String content, User sender) {
        // Check for email pattern
        if (EMAIL_PATTERN.matcher(content).find()) {
            return true;
        }
        // Check if content contains the sender's registered display name
        String displayAlias = sender.getDisplayAlias();
        if (displayAlias != null && !displayAlias.isBlank()
                && content.toLowerCase().contains(displayAlias.toLowerCase())) {
            return true;
        }
        return false;
    }

    private MessageResponse toResponse(Message message, String senderAlias, UUID currentUserId) {
        return new MessageResponse(
                message.getId(),
                senderAlias,
                message.getContent(),
                message.isPersonalInfoWarning(),
                message.getSender().getId().equals(currentUserId),
                message.getCreatedAt()
        );
    }
}
