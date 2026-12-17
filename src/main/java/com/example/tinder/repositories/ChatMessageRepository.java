package com.example.tinder.repositories;

import com.example.tinder.models.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    Page<ChatMessage> findByIdConversationOrderByIdDesc(Long idConversation, Pageable pageable);

    Page<ChatMessage> findByIdConversationAndContentContainingOrderByIdDesc(Long idConversation, String searchText, Pageable pageable);

    /** Số tin chưa đọc của idUser trong cuộc trò chuyện (tin do người kia gửi, chưa SEEN). */
    @Query("SELECT COUNT(c) FROM ChatMessage c WHERE c.idConversation = :idConversation " +
            "AND c.senderId <> :idUser AND (c.status IS NULL OR c.status <> 'SEEN')")
    long countUnread(@Param("idConversation") Long idConversation, @Param("idUser") Long idUser);

    /** Đánh dấu đã xem tất cả tin người kia gửi cho idUser. Trả về số tin được cập nhật. */
    @Modifying
    @Query("UPDATE ChatMessage c SET c.status = 'SEEN', c.updatedAt = :now " +
            "WHERE c.idConversation = :idConversation AND c.senderId <> :idUser " +
            "AND (c.status IS NULL OR c.status <> 'SEEN')")
    int markSeen(@Param("idConversation") Long idConversation, @Param("idUser") Long idUser, @Param("now") Date now);
}
