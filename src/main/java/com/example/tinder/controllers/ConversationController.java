package com.example.tinder.controllers;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.ChatMessage;
import com.example.tinder.models.Conversation;
import com.example.tinder.repositories.BlockRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.services.ChatMessageService;
import com.example.tinder.services.ConversationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.Map;

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;
    private final ChatMessageService chatMessageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final BlockRepository blockRepository;
    private final UserRepository userRepository;

    @GetMapping("/getConversation")
    public Conversation getConversation(@RequestParam String senderId, @RequestParam String recipientId) {
        return conversationService.getConversation(senderId, recipientId);
    }

    @PostMapping("/addConversation")
    public Conversation addConversation(@RequestParam Long senderId, @RequestParam Long recipientId) {
        if (senderId.equals(recipientId) || !userRepository.existsById(senderId) || !userRepository.existsById(recipientId)) {
            throw new InvalidException("User không hợp lệ");
        }
        return conversationService.saveConversation(String.valueOf(senderId), String.valueOf(recipientId));
    }

    /**
     * Client gửi tin tới "/app/chat".
     * Tin nhắn được lưu rồi đẩy tới cả 2 người qua kênh "/user/{idUser}/queue/messages".
     */
    @MessageMapping("/chat")
    public void processMessage(@Payload ChatMessage chatMessage) {
        if (chatMessage.getIdConversation() == null || chatMessage.getSenderId() == null) {
            throw new InvalidException("Thiếu idConversation hoặc senderId");
        }
        if (StringUtils.isBlank(chatMessage.getContent()) || chatMessage.getContent().length() > 500) {
            throw new InvalidException("Nội dung tin nhắn trống hoặc quá 500 ký tự");
        }
        Conversation conversation = conversationService.getConversationById(chatMessage.getIdConversation());

        checkMember(conversation, chatMessage.getSenderId());
        // Đã bỏ match thì không nhắn được nữa
        if (MessageConstants.CONVERSATION_UNMATCHED.equals(conversation.getStatus())) {
            throw new InvalidException("Hai bạn đã bỏ match");
        }
        // Đã block nhau thì không nhắn được
        if (blockRepository.existsBlockBetween(Long.valueOf(conversation.getSenderId()),
                Long.valueOf(conversation.getRecipientId()), BlockStatus.BLOCKED)) {
            throw new InvalidException("Không thể nhắn tin vì đã bị block");
        }

        chatMessage.setId(null);
        chatMessage.setCreatedAt(new Date());
        chatMessage.setStatus(MessageConstants.MESSAGE_SENT);
        ChatMessage saved = chatMessageService.saveChatMessage(chatMessage);

        messagingTemplate.convertAndSend("/user/" + conversation.getRecipientId() + "/queue/messages", saved);
        messagingTemplate.convertAndSend("/user/" + conversation.getSenderId() + "/queue/messages", saved);
    }

    // Lỗi khi xử lý tin nhắn WebSocket: chỉ ghi log (app chưa có kênh báo lỗi riêng cho từng user)
    @MessageExceptionHandler
    public void handleMessageError(Exception e) {
        log.warn("Gửi tin nhắn thất bại: {}", e.getMessage());
    }

    /** Số tin chưa đọc của idUser trong 1 cuộc trò chuyện. */
    @GetMapping("/countUnread")
    public Map<String, Long> countUnread(@RequestParam Long idConversation, @RequestParam Long idUser) {
        return Map.of("unread", chatMessageService.countUnread(idConversation, idUser));
    }

    /**
     * idUser mở cuộc trò chuyện -> đánh dấu đã xem các tin người kia gửi.
     * Người kia nhận sự kiện qua "/user/{idNguoiKia}/queue/seen" để hiện "Đã xem".
     */
    @PutMapping("/markSeen")
    public Map<String, Integer> markSeen(@RequestParam Long idConversation, @RequestParam Long idUser) {
        Conversation conversation = conversationService.getConversationById(idConversation);
        checkMember(conversation, idUser);
        int updated = chatMessageService.markSeen(idConversation, idUser);
        if (updated > 0) {
            // Báo cho người còn lại trong cuộc trò chuyện
            String other = String.valueOf(idUser).equals(conversation.getSenderId())
                    ? conversation.getRecipientId() : conversation.getSenderId();
            messagingTemplate.convertAndSend("/user/" + other + "/queue/seen",
                    Map.of("idConversation", idConversation, "seenBy", idUser));
        }
        return Map.of("updated", updated);
    }

    /** Lịch sử chat, tin MỚI NHẤT trước (trang 0 = các tin gần nhất). */
    @GetMapping("/getChatByConversation")
    public Page<ChatMessage> getChatByConversation(@RequestParam Long idConversation,
                                                   @RequestParam(defaultValue = "") String searchText,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return chatMessageService.getAllChatMessagePage(PageRequest.of(page, size), searchText, idConversation);
    }

    // idUser phải là 1 trong 2 người của cuộc trò chuyện
    private void checkMember(Conversation conversation, Long idUser) {
        String me = String.valueOf(idUser);
        if (!me.equals(conversation.getSenderId()) && !me.equals(conversation.getRecipientId())) {
            throw new InvalidException("Bạn không thuộc cuộc trò chuyện này");
        }
    }
}
