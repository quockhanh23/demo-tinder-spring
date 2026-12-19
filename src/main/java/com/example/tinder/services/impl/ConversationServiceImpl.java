package com.example.tinder.services.impl;

import com.example.tinder.constant.MessageConstants;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Conversation;
import com.example.tinder.repositories.ConversationRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.services.ConversationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    /** Tạo cuộc trò chuyện giữa 2 người; nếu đã có thì trả về cái cũ. */
    @Override
    @Transactional
    public Conversation saveConversation(Long senderId, Long recipientId) {
        // Khoá cặp user (cùng khoá với like / unmatch): 2 request cùng lúc chạy lần lượt,
        // request sau thấy cuộc trò chuyện request trước vừa tạo -> không tạo trùng
        userRepository.lockPair(senderId, recipientId);
        return findConversation(senderId, recipientId).orElseGet(() -> {
            Conversation conversation = new Conversation();
            conversation.setSenderId(senderId);
            conversation.setRecipientId(recipientId);
            return conversationRepository.save(conversation);
        });
    }

    @Override
    public Conversation getConversation(Long senderId, Long recipientId) {
        return findConversation(senderId, recipientId)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
    }

    @Override
    public Conversation getConversationById(Long id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
    }

    private Optional<Conversation> findConversation(Long userA, Long userB) {
        return conversationRepository.findFirstBySenderIdAndRecipientId(userA, userB)
                .or(() -> conversationRepository.findFirstBySenderIdAndRecipientId(userB, userA));
    }
}
