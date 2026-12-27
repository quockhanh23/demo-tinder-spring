package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.models.ChatMessage;
import com.example.tinder.repositories.ChatMessageRepository;
import com.example.tinder.services.ChatMessageService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class ChatMessageServiceImpl implements ChatMessageService {

    private final ChatMessageRepository chatMessageRepository;

    @Override
    public ChatMessage saveChatMessage(ChatMessage chatMessage) {
        return chatMessageRepository.save(chatMessage);
    }

    @Override
    public Page<ChatMessage> getAllChatMessagePage(Pageable pageable, String searchText, Long idConversation) {
        if (StringUtils.isBlank(searchText)) {
            return chatMessageRepository.findByIdConversationOrderByIdDesc(idConversation, pageable);
        }
        return chatMessageRepository.findByIdConversationAndContentContainingOrderByIdDesc(idConversation, searchText, pageable);
    }

    @Override
    public long countAllUnread(Long idUser) {
        return chatMessageRepository.countAllUnread(idUser, UserStatus.ACTIVE, BlockStatus.BLOCKED);
    }

    @Override
    public long countUnread(Long idConversation, Long idUser) {
        return chatMessageRepository.countUnread(idConversation, idUser);
    }

    @Override
    @Transactional
    public int markSeen(Long idConversation, Long idUser) {
        return chatMessageRepository.markSeen(idConversation, idUser, new Date());
    }
}
