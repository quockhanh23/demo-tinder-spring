package com.example.tinder.services;

import com.example.tinder.models.Conversation;

public interface ConversationService {

    Conversation saveConversation(Long senderId, Long recipientId);

    Conversation getConversation(Long senderId, Long recipientId);

    Conversation getConversationById(Long id);
}
