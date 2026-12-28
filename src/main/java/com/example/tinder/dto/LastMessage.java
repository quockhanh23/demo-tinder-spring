package com.example.tinder.dto;

import java.util.Date;

/** Thời điểm của tin nhắn mới nhất trong 1 cuộc trò chuyện. */
public record LastMessage(Long idConversation, Date createdAt) {
}
