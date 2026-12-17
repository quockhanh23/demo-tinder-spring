package com.example.tinder.repositories;

import com.example.tinder.models.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findFirstBySenderIdAndRecipientId(String senderId, String recipientId);
}
