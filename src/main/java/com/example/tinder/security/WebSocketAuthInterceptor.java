package com.example.tinder.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Kiểm tra mọi frame STOMP client gửi lên:
 * - CONNECT: phải có header "Authorization: Bearer {token}" hợp lệ.
 * - SUBSCRIBE: chỉ được nghe kênh của chính mình "/user/{idMình}/...".
 * - SEND: chỉ được gửi tới "/app/..." (không gửi thẳng vào kênh của người khác),
 *         và tài khoản phải còn hoạt động (bị khoá giữa chừng thì chặn ngay).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    static final String SESSION_USER = "idUser";
    static final String SESSION_TOKEN = "token";

    private final AuthService authService;
    private final WebSocketSessionRegistry webSocketSessionRegistry;

    /** Id user của phiên WebSocket (dùng trong @MessageMapping). */
    public static Long userId(SimpMessageHeaderAccessor accessor) {
        Map<String, Object> session = accessor.getSessionAttributes();
        Object id = session == null ? null : session.get(SESSION_USER);
        if (id == null) throw new UnauthorizedException("Bạn chưa đăng nhập");
        return (Long) id;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;
        Map<String, Object> session = accessor.getSessionAttributes();
        if (session == null) throw new MessagingException("Không có phiên WebSocket");
        try {
            switch (accessor.getCommand()) {
                case CONNECT -> {
                    String token = AuthService.extractToken(accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION));
                    session.put(SESSION_USER, authService.authenticate(token));
                    session.put(SESSION_TOKEN, token);
                }
                case SUBSCRIBE -> {
                    String destination = accessor.getDestination();
                    if (destination == null || !destination.startsWith("/user/" + userId(accessor) + "/")) {
                        throw new MessagingException("Không được nghe kênh của người khác");
                    }
                }
                case SEND -> {
                    String destination = accessor.getDestination();
                    if (destination == null || !destination.startsWith("/app/")) {
                        throw new MessagingException("Đích gửi không hợp lệ");
                    }
                    authService.authenticate((String) session.get(SESSION_TOKEN));
                }
                default -> {
                }
            }
        } catch (UnauthorizedException | MessagingException e) {
            // Đang bật setPreserveReceiveOrder nên Spring chỉ ghi log lỗi ném ra ở đây, không báo cho client:
            // phải tự đóng kết nối, nếu không client chờ mãi mà không biết đã bị từ chối
            webSocketSessionRegistry.closeSession(accessor.getSessionId(), e.getMessage());
            return null; // bỏ frame này
        } catch (RuntimeException e) {
            // Lỗi hệ thống (vd: DB trục trặc): cũng phải đóng để client biết mà tự kết nối lại
            log.error("Lỗi khi kiểm tra frame WebSocket {}", accessor.getCommand(), e);
            webSocketSessionRegistry.closeSession(accessor.getSessionId(), "Lỗi hệ thống, vui lòng thử lại");
            return null;
        }
        return message;
    }
}
