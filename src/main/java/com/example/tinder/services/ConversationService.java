package com.example.tinder.services;

import com.example.tinder.models.Conversation;

public interface ConversationService {

    Conversation saveConversation(String senderId, String recipientId);

    Conversation getConversation(String senderId, String recipientId);

    Conversation getConversationById(Long id);
}
