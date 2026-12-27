package com.example.tinder.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.handler.WebSocketHandlerDecoratorFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giữ danh sách kết nối WebSocket đang mở.
 * Khi admin khoá / xoá tài khoản, đăng xuất hoặc token hết hạn thì ngắt các kết nối tương ứng
 * (FE kết nối lại sẽ bị từ chối ở frame CONNECT và tự đăng xuất).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketSessionRegistry implements WebSocketHandlerDecoratorFactory {

    private final AuthService authService;

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    @Override
    public WebSocketHandler decorate(WebSocketHandler handler) {
        return new WebSocketHandlerDecorator(handler) {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                sessions.add(session);
                super.afterConnectionEstablished(session);
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
                sessions.remove(session);
                super.afterConnectionClosed(session, closeStatus);
            }
        };
    }

    /** User đang online = còn ít nhất 1 kết nối WebSocket đã CONNECT xong. */
    public boolean isOnline(Long idUser) {
        for (WebSocketSession session : sessions) {
            if (idUser.equals(session.getAttributes().get(WebSocketAuthInterceptor.SESSION_USER))) return true;
        }
        return false;
    }

    /** Ngắt mọi kết nối của idUser (id được gắn vào phiên ở frame CONNECT). */
    public void closeUserSessions(Long idUser) {
        closeUserSessionsExcept(idUser, null);
    }

    /** Ngắt các kết nối của idUser, trừ kết nối dùng keepToken (null = ngắt hết). */
    public void closeUserSessionsExcept(Long idUser, String keepToken) {
        for (WebSocketSession session : sessions) {
            Object token = session.getAttributes().get(WebSocketAuthInterceptor.SESSION_TOKEN);
            if (keepToken != null && keepToken.equals(token)) continue;
            if (idUser.equals(session.getAttributes().get(WebSocketAuthInterceptor.SESSION_USER))) {
                close(session, "Tài khoản đã bị khoá hoặc đã đăng xuất ở nơi khác");
            }
        }
    }

    /** Ngắt 1 kết nối theo id (frame bị từ chối, xem WebSocketAuthInterceptor). */
    public void closeSession(String sessionId, String reason) {
        for (WebSocketSession session : sessions) {
            if (session.getId().equals(sessionId)) close(session, reason);
        }
    }

    /** Đăng xuất: ngắt các kết nối đang dùng token này. */
    public void closeTokenSessions(String token) {
        if (token == null) return;
        for (WebSocketSession session : sessions) {
            if (token.equals(session.getAttributes().get(WebSocketAuthInterceptor.SESSION_TOKEN))) {
                close(session, "Đã đăng xuất");
            }
        }
    }

    /**
     * Định kỳ (mặc định mỗi phút) ngắt các kết nối có token đã hết hạn / bị huỷ.
     * Token chỉ được kiểm tra lại khi SEND, nên nếu không có job này thì kết nối chỉ nghe
     * (SUBSCRIBE) vẫn nhận tin mãi sau khi phiên hết hạn.
     */
    @Scheduled(fixedDelayString = "${auth.token.ws-check-ms:60000}", initialDelayString = "${auth.token.ws-check-ms:60000}")
    public void closeExpiredSessions() {
        Map<String, String> checked = new HashMap<>(); // nhiều kết nối cùng token chỉ kiểm tra 1 lần
        for (WebSocketSession session : sessions) {
            Object token = session.getAttributes().get(WebSocketAuthInterceptor.SESSION_TOKEN);
            if (token == null) continue; // chưa CONNECT xong
            String reason = checked.computeIfAbsent((String) token, t -> {
                String r = authService.invalidReason(t);
                return r == null ? "" : r;
            });
            if (!reason.isEmpty()) close(session, reason);
        }
    }

    private void close(WebSocketSession session, String reason) {
        try {
            session.close(CloseStatus.POLICY_VIOLATION.withReason(reason));
        } catch (IOException e) {
            log.warn("Không ngắt được kết nối WebSocket {}: {}", session.getId(), e.getMessage());
        }
    }
}
