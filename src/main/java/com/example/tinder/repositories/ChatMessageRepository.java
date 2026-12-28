package com.example.tinder.repositories;

import com.example.tinder.dto.LastMessage;
import com.example.tinder.dto.UnreadCount;
import java.util.Collection;
import java.util.List;
import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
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

    /** Số tin chưa đọc của idUser theo từng cuộc trò chuyện (cuộc không có tin chưa đọc thì không trả về). */
    @Query("SELECT new com.example.tinder.dto.UnreadCount(c.idConversation, COUNT(c)) FROM ChatMessage c " +
            "WHERE c.idConversation IN :ids AND c.senderId <> :idUser AND (c.status IS NULL OR c.status <> 'SEEN') " +
            "GROUP BY c.idConversation")
    List<UnreadCount> countUnreadByConversation(@Param("ids") Collection<Long> ids, @Param("idUser") Long idUser);

    /** Thời điểm tin mới nhất của từng cuộc trò chuyện (cuộc chưa có tin nào thì không trả về). */
    @Query("SELECT new com.example.tinder.dto.LastMessage(c.idConversation, MAX(c.createdAt)) FROM ChatMessage c " +
            "WHERE c.idConversation IN :ids AND c.createdAt IS NOT NULL GROUP BY c.idConversation")
    List<LastMessage> findLastMessageTimes(@Param("ids") Collection<Long> ids);

    /**
     * Tổng số tin chưa đọc của idUser, chỉ tính các cuộc trò chuyện đang hiện ở trang chat
     * (còn match, người kia còn hoạt động, không ai chặn ai) để số trên menu luôn xoá được bằng cách mở chat.
     */
    @Query("SELECT COUNT(c) FROM ChatMessage c, Conversation v, User u WHERE c.idConversation = v.id " +
            "AND ((v.senderId = :idUser AND v.recipientId = u.id) OR (v.senderId = u.id AND v.recipientId = :idUser)) " +
            "AND c.senderId = u.id AND (c.status IS NULL OR c.status <> 'SEEN') AND" +
            UserRepository.MATCHED + UserRepository.IS_ACTIVE + UserRepository.NOT_BLOCKED)
    long countAllUnread(@Param("idUser") Long idUser, @Param("active") UserStatus active,
                        @Param("blocked") BlockStatus blocked);

    /** Đánh dấu đã xem tất cả tin người kia gửi cho idUser. Trả về số tin được cập nhật. */
    @Modifying
    @Query("UPDATE ChatMessage c SET c.status = 'SEEN', c.updatedAt = :now " +
            "WHERE c.idConversation = :idConversation AND c.senderId <> :idUser " +
            "AND (c.status IS NULL OR c.status <> 'SEEN')")
    int markSeen(@Param("idConversation") Long idConversation, @Param("idUser") Long idUser, @Param("now") Date now);
}
