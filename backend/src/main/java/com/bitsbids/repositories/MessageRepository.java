package com.bitsbids.repositories;

import com.bitsbids.models.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByListingIdOrderByCreatedAtAsc(UUID listingId);

    @Query("SELECT m FROM Message m WHERE m.listing.id = :listingId AND (m.sender.id = :userId OR m.recipient.id = :userId) ORDER BY m.createdAt ASC")
    List<Message> findByListingIdAndSenderIdOrRecipientId(@Param("listingId") UUID listingId, @Param("userId") UUID userId);
}
