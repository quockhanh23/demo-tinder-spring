package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.dto.ChatItem;
import com.example.tinder.dto.UnreadCount;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.ChatMessage;
import com.example.tinder.models.Conversation;
import com.example.tinder.repositories.ChatMessageRepository;
import com.example.tinder.repositories.ConversationRepository;
import com.example.tinder.services.ChatMessageService;
import com.example.tinder.services.ConversationService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatMessageServiceImpl implements ChatMessageService {

    private final ChatMessageRepository chatMessageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationService conversationService;
    private final UserService userService;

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
    public List<ChatItem> getChatList(Long idUser) {
        List<UserInfo> matches = userService.getAllMatchPage(Pageable.unpaged(), idUser).getContent();
        if (matches.isEmpty()) return List.of();
        // Lấy hết trong vài câu query thay vì hỏi riêng từng người
        Map<Long, Long> conversationByUser = new HashMap<>();
        for (Conversation c : conversationRepository.findAllOfUser(idUser)) {
            Long other = idUser.equals(c.getSenderId()) ? c.getRecipientId() : c.getSenderId();
            conversationByUser.putIfAbsent(other, c.getId());
        }
        // Dữ liệu cũ có thể match rồi mà chưa có cuộc trò chuyện -> tạo luôn
        for (UserInfo user : matches) {
            conversationByUser.computeIfAbsent(user.getId(),
                    id -> conversationService.saveConversation(idUser, id).getId());
        }
        Map<Long, Long> unread = chatMessageRepository
                .countUnreadByConversation(conversationByUser.values(), idUser).stream()
                .collect(Collectors.toMap(UnreadCount::idConversation, UnreadCount::unread));
        return matches.stream().map(user -> {
            Long idConversation = conversationByUser.get(user.getId());
            return new ChatItem(user, idConversation, unread.getOrDefault(idConversation, 0L));
        }).toList();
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
