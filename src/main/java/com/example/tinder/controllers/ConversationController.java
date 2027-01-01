package com.example.tinder.controllers;

import com.example.tinder.dto.ChatItem;
import com.example.tinder.common.Paging;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.ChatMessage;
import com.example.tinder.models.Conversation;
import com.example.tinder.models.User;
import com.example.tinder.repositories.BlockRepository;
import com.example.tinder.repositories.MatchesRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.security.CurrentUser;
import com.example.tinder.security.WebSocketAuthInterceptor;
import com.example.tinder.services.ChatMessageService;
import com.example.tinder.services.ConversationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;
    private final ChatMessageService chatMessageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final BlockRepository blockRepository;
    private final UserRepository userRepository;
    private final MatchesRepository matchesRepository;
    private final TransactionTemplate transactionTemplate;

    /** Cuộc trò chuyện giữa người đang đăng nhập và recipientId. */
    @GetMapping("/getConversation")
    public Conversation getConversation(@RequestParam Long recipientId) {
        return conversationService.getConversation(CurrentUser.id(), recipientId);
    }

    /** Danh sách chat: mọi người đã match kèm id cuộc trò chuyện và số tin chưa đọc, lấy trong 1 lần gọi. */
    @GetMapping("/getChatList")
    public List<ChatItem> getChatList() {
        return chatMessageService.getChatList(CurrentUser.id());
    }

    @PostMapping("/addConversation")
    public Conversation addConversation(@RequestParam Long recipientId) {
        Long me = CurrentUser.id();
        if (me.equals(recipientId) || !userRepository.existsById(recipientId)) {
            throw new InvalidException("User không hợp lệ");
        }
        if (!matchesRepository.existsMatch(me, recipientId)) {
            throw new InvalidException("Hai bạn chưa match nên chưa thể nhắn tin");
        }
        return conversationService.saveConversation(me, recipientId);
    }

    /**
     * Client gửi tin tới "/app/chat".
     * Tin nhắn được lưu rồi đẩy tới cả 2 người qua kênh "/user/{idUser}/queue/messages".
     */
    @MessageMapping("/chat")
    public void processMessage(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headers) {
        // Người gửi lấy từ phiên WebSocket đã xác thực, không tin senderId client gửi lên
        Long sender = WebSocketAuthInterceptor.userId(headers);
        // Giữ lại nội dung client gửi để báo lỗi kèm theo (FE biết đúng tin nào bị từ chối)
        Long idConversation = chatMessage.getIdConversation();
        String content = chatMessage.getContent();
        try {
            sendMessage(chatMessage, sender);
        } catch (RuntimeException e) {
            sendError(sender, e, idConversation, content);
        }
    }

    private void sendMessage(ChatMessage chatMessage, Long sender) {
        chatMessage.setSenderId(sender);
        if (chatMessage.getIdConversation() == null) {
            throw new InvalidException("Thiếu idConversation");
        }
        if (StringUtils.isBlank(chatMessage.getContent()) || chatMessage.getContent().length() > 500) {
            throw new InvalidException("Nội dung tin nhắn trống hoặc quá 500 ký tự");
        }
        // Đọc ngoài transaction, chỉ để biết cặp user cần khoá
        Conversation pair = conversationService.getConversationById(chatMessage.getIdConversation());
        checkMember(pair, sender);
        // Kiểm tra + lưu trong 1 transaction có khoá cặp user (giống like / bỏ match / block):
        // người kia bỏ match hoặc block đúng lúc này thì 1 trong 2 phải chờ, tin không lọt qua
        ChatMessage saved = transactionTemplate.execute(status ->
                checkAndSave(chatMessage, pair.getSenderId(), pair.getRecipientId()));
        // Đã commit xong mới đẩy tin tới 2 người
        messagingTemplate.convertAndSend("/user/" + pair.getRecipientId() + "/queue/messages", saved);
        messagingTemplate.convertAndSend("/user/" + pair.getSenderId() + "/queue/messages", saved);
    }

    private ChatMessage checkAndSave(ChatMessage chatMessage, Long userA, Long userB) {
        userRepository.lockPair(userA, userB); // khoá trước mọi câu đọc khác
        // Đọc lại sau khi khoá để thấy thay đổi vừa commit (bỏ match...)
        Conversation conversation = conversationService.getConversationById(chatMessage.getIdConversation());
        // Đã bỏ match thì không nhắn được nữa
        if (MessageConstants.CONVERSATION_UNMATCHED.equals(conversation.getStatus())) {
            throw new InvalidException("Hai bạn đã bỏ match");
        }
        // Phải đang match mới nhắn được
        if (!matchesRepository.existsMatch(userA, userB)) {
            throw new InvalidException("Hai bạn chưa match nên chưa thể nhắn tin");
        }
        // Người gửi đang tạm ẩn: người nhận không thấy cuộc trò chuyện này nên không cho gửi
        UserStatus senderStatus = userRepository.findById(chatMessage.getSenderId()).map(User::getStatus).orElse(null);
        if (senderStatus != null && senderStatus != UserStatus.ACTIVE) {
            throw new InvalidException(MessageConstants.SELF_INACTIVE);
        }
        // Người nhận bị khoá / xoá / tạm ẩn thì không nhắn được
        Long recipient = chatMessage.getSenderId().equals(userA) ? userB : userA;
        UserStatus recipientStatus = userRepository.findById(recipient).map(User::getStatus).orElse(null);
        if (recipientStatus != null && recipientStatus != UserStatus.ACTIVE) {
            throw new InvalidException("Người dùng này hiện không hoạt động");
        }
        // Đã block nhau thì không nhắn được
        if (blockRepository.existsBlockBetween(userA, userB, BlockStatus.BLOCKED)) {
            throw new InvalidException("Không thể nhắn tin vì đã bị block");
        }

        chatMessage.setId(null);
        chatMessage.setCreatedAt(new Date());
        chatMessage.setStatus(MessageConstants.MESSAGE_SENT);
        return chatMessageService.saveChatMessage(chatMessage);
    }

    /** Lỗi xảy ra trước khi vào processMessage (vd: JSON hỏng): không biết tin nào nên không kèm nội dung. */
    @MessageExceptionHandler
    public void handleMessageError(Exception e, SimpMessageHeaderAccessor headers) {
        Long idUser;
        try {
            idUser = WebSocketAuthInterceptor.userId(headers);
        } catch (RuntimeException ignored) {
            log.warn("Gửi tin nhắn thất bại: {}", e.getMessage());
            return; // không biết người gửi là ai thì không có chỗ để báo
        }
        sendError(idUser, e, null, null);
    }

    /**
     * Gửi tin nhắn thất bại (bị block, đã bỏ match, quá dài...): báo cho người gửi
     * qua kênh riêng "/user/{idUser}/queue/errors" để FE hiện lỗi thay vì im lặng.
     * Kèm idConversation + content để tab đã gửi tin đó nhận ra (mọi tab của user đều nghe kênh này).
     */
    private void sendError(Long idUser, Exception e, Long idConversation, String content) {
        log.warn("Gửi tin nhắn thất bại: {}", e.getMessage());
        // Lỗi nghiệp vụ thì báo đúng lý do, lỗi khác không để lộ chi tiết nội bộ
        String message = e instanceof InvalidException ? e.getMessage() : "Gửi tin nhắn thất bại, vui lòng thử lại";
        Map<String, Object> event = new HashMap<>(); // HashMap vì idConversation / content có thể null
        event.put("message", message);
        event.put("idConversation", idConversation);
        event.put("content", content);
        messagingTemplate.convertAndSend("/user/" + idUser + "/queue/errors", event);
    }

    /** Tổng số tin chưa đọc của người đang đăng nhập (hiện trên menu). */
    @GetMapping("/countAllUnread")
    public Map<String, Long> countAllUnread() {
        return Map.of("unread", chatMessageService.countAllUnread(CurrentUser.id()));
    }

    /** Số tin chưa đọc của người đang đăng nhập trong 1 cuộc trò chuyện. */
    @GetMapping("/countUnread")
    public Map<String, Long> countUnread(@RequestParam Long idConversation) {
        Long idUser = CurrentUser.id();
        checkMember(conversationService.getConversationById(idConversation), idUser);
        return Map.of("unread", chatMessageService.countUnread(idConversation, idUser));
    }

    /**
     * idUser mở cuộc trò chuyện -> đánh dấu đã xem các tin người kia gửi.
     * Người kia nhận sự kiện qua "/user/{idNguoiKia}/queue/seen" để hiện "Đã xem",
     * các tab khác của idUser cũng nhận để xoá số tin chưa đọc.
     */
    @PutMapping("/markSeen")
    public Map<String, Integer> markSeen(@RequestParam Long idConversation) {
        Long idUser = CurrentUser.id();
        Conversation conversation = conversationService.getConversationById(idConversation);
        checkMember(conversation, idUser);
        int updated = chatMessageService.markSeen(idConversation, idUser);
        if (updated > 0) {
            // Báo cho người còn lại trong cuộc trò chuyện và các tab khác của mình
            Long other = idUser.equals(conversation.getSenderId())
                    ? conversation.getRecipientId() : conversation.getSenderId();
            Map<String, Long> event = Map.of("idConversation", idConversation, "seenBy", idUser);
            messagingTemplate.convertAndSend("/user/" + other + "/queue/seen", event);
            messagingTemplate.convertAndSend("/user/" + idUser + "/queue/seen", event);
        }
        return Map.of("updated", updated);
    }

    /** Lịch sử chat, tin MỚI NHẤT trước (trang 0 = các tin gần nhất). */
    @GetMapping("/getChatByConversation")
    public Page<ChatMessage> getChatByConversation(@RequestParam Long idConversation,
                                                   @RequestParam(defaultValue = "") String searchText,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        // Chỉ 2 người trong cuộc trò chuyện mới xem được lịch sử chat
        checkMember(conversationService.getConversationById(idConversation), CurrentUser.id());
        return chatMessageService.getAllChatMessagePage(Paging.of(page, size), searchText, idConversation);
    }

    // idUser phải là 1 trong 2 người của cuộc trò chuyện
    private void checkMember(Conversation conversation, Long idUser) {
        if (!idUser.equals(conversation.getSenderId()) && !idUser.equals(conversation.getRecipientId())) {
            throw new InvalidException("Bạn không thuộc cuộc trò chuyện này");
        }
    }
}
