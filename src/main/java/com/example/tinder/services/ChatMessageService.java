package com.example.tinder.services;

import com.example.tinder.models.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ChatMessageService {

    ChatMessage saveChatMessage(ChatMessage chatMessage);

    Page<ChatMessage> getAllChatMessagePage(Pageable pageable, String searchText, Long idConversation);

    long countAllUnread(Long idUser);

    long countUnread(Long idConversation, Long idUser);

    int markSeen(Long idConversation, Long idUser);
}
