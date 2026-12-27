package com.example.tinder.services;

import com.example.tinder.dto.ChatItem;
import com.example.tinder.models.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ChatMessageService {

    ChatMessage saveChatMessage(ChatMessage chatMessage);

    Page<ChatMessage> getAllChatMessagePage(Pageable pageable, String searchText, Long idConversation);

    /** Danh sách chat của idUser: mọi người đã match, kèm id cuộc trò chuyện và số tin chưa đọc. */
    List<ChatItem> getChatList(Long idUser);

    long countAllUnread(Long idUser);

    long countUnread(Long idConversation, Long idUser);

    int markSeen(Long idConversation, Long idUser);
}
