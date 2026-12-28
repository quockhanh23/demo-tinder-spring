package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.dto.ChatItem;
import com.example.tinder.dto.LastMessage;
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

import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
        Map<Long, Conversation> conversationByUser = new HashMap<>();
        for (Conversation c : conversationRepository.findAllOfUser(idUser)) {
            Long other = idUser.equals(c.getSenderId()) ? c.getRecipientId() : c.getSenderId();
            conversationByUser.putIfAbsent(other, c);
        }
        // Dữ liệu cũ có thể match rồi mà chưa có cuộc trò chuyện -> tạo luôn
        for (UserInfo user : matches) {
            conversationByUser.computeIfAbsent(user.getId(),
                    id -> conversationService.saveConversation(idUser, id));
        }
        List<Long> ids = conversationByUser.values().stream().map(Conversation::getId).toList();
        Map<Long, Date> lastMessage = chatMessageRepository.findLastMessageTimes(ids).stream()
                .collect(Collectors.toMap(LastMessage::idConversation, LastMessage::createdAt));
        Map<Long, Long> unread = chatMessageRepository
                .countUnreadByConversation(ids, idUser).stream()
                .collect(Collectors.toMap(UnreadCount::idConversation, UnreadCount::unread));
        // Cuộc trò chuyện có hoạt động gần nhất lên đầu
        Comparator<UserInfo> byActivity = Comparator.comparingLong(user -> {
            Conversation c = conversationByUser.get(user.getId());
            return lastActivity(c, lastMessage.get(c.getId()));
        });
        return matches.stream().sorted(byActivity.reversed()).map(user -> {
            Long idConversation = conversationByUser.get(user.getId()).getId();
            return new ChatItem(user, idConversation, unread.getOrDefault(idConversation, 0L));
        }).toList();
    }

    /** Lần hoạt động cuối: tin nhắn mới nhất, hoặc lúc match / match lại nếu muộn hơn. */
    private static long lastActivity(Conversation conversation, Date lastMessage) {
        return Stream.of(Optional.ofNullable(lastMessage), Optional.ofNullable(conversation.getCreatedAt()),
                        Optional.ofNullable(conversation.getUpdatedAt()))
                .flatMap(Optional::stream).mapToLong(Date::getTime).max().orElse(0);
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
