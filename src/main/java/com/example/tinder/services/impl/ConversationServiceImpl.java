package com.example.tinder.services.impl;

import com.example.tinder.constant.MessageConstants;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Conversation;
import com.example.tinder.repositories.ConversationRepository;
import com.example.tinder.services.ConversationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;

    /** Tạo cuộc trò chuyện giữa 2 người; nếu đã có thì trả về cái cũ. */
    @Override
    public Conversation saveConversation(String senderId, String recipientId) {
        return findConversation(senderId, recipientId).orElseGet(() -> {
            Conversation conversation = new Conversation();
            conversation.setSenderId(senderId);
            conversation.setRecipientId(recipientId);
            return conversationRepository.save(conversation);
        });
    }

    @Override
    public Conversation getConversation(String senderId, String recipientId) {
        return findConversation(senderId, recipientId)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
    }

    @Override
    public Conversation getConversationById(Long id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
    }

    // Tìm theo cả 2 chiều (A-B hoặc B-A)
    private Optional<Conversation> findConversation(String userA, String userB) {
        return conversationRepository.findFirstBySenderIdAndRecipientId(userA, userB)
                .or(() -> conversationRepository.findFirstBySenderIdAndRecipientId(userB, userA));
    }
}
