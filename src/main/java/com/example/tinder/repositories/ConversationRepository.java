package com.example.tinder.repositories;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import com.example.tinder.models.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findFirstBySenderIdAndRecipientId(Long senderId, Long recipientId);

    /** Mọi cuộc trò chuyện của idUser. */
    @Query("SELECT c FROM Conversation c WHERE c.senderId = :idUser OR c.recipientId = :idUser ORDER BY c.id")
    List<Conversation> findAllOfUser(@Param("idUser") Long idUser);
}
