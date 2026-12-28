package com.example.tinder.config;

import com.example.tinder.security.WebSocketAuthInterceptor;
import com.example.tinder.security.WebSocketSessionRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthInterceptor webSocketAuthInterceptor;
    private final WebSocketSessionRegistry webSocketSessionRegistry;

    @Value("${app.cors.allowed-origins}")
    private String[] allowedOrigins;

    // Scheduler có sẵn của Spring WebSocket (@Lazy để không bị phụ thuộc vòng)
    @Lazy
    @Autowired
    @Qualifier("messageBrokerTaskScheduler")
    private TaskScheduler heartbeatScheduler;

    // Ghi nhớ các kết nối đang mở để ngắt khi tài khoản bị khoá
    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        registration.addDecoratorFactory(webSocketSessionRegistry);
    }

    // Kiểm tra token / quyền cho mọi frame client gửi lên
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketAuthInterceptor);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Xử lý lần lượt các tin của cùng 1 kết nối: gửi nhanh liên tiếp không bị đảo thứ tự
        registry.setPreserveReceiveOrder(true);
        registry.addEndpoint("/ws")
                .setAllowedOrigins(allowedOrigins)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Client subscribe "/user/{idUser}/queue/messages" -> simple broker xử lý trực tiếp.
        // Server gửi heartbeat mỗi 10 giây: mất mạng kiểu "treo" (rớt wifi, máy ngủ) thì client không thấy
        // heartbeat sẽ tự ngắt và nối lại. Chiều ngược lại để 0 (không bắt buộc) vì trình duyệt làm chậm
        // timer của tab ẩn -> client gửi heartbeat trễ, server sẽ ngắt nhầm.
        registry.enableSimpleBroker("/user")
                .setHeartbeatValue(new long[]{10000, 0})
                .setTaskScheduler(heartbeatScheduler);
        registry.setPreservePublishOrder(true); // đẩy tin tới client đúng thứ tự
        registry.setApplicationDestinationPrefixes("/app");
        // App không có đăng nhập (Principal) nên không dùng cơ chế user-destination của Spring.
        // Đổi prefix của nó sang "/private" để không chặn kênh "/user/..." ở trên.
        registry.setUserDestinationPrefix("/private");
    }
}
