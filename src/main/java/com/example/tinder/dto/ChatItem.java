package com.example.tinder.dto;

/** 1 dòng trong danh sách chat: người đã match + cuộc trò chuyện + số tin chưa đọc. */
public record ChatItem(UserInfo user, Long idConversation, long unread) {
}
