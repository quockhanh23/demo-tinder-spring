package com.example.tinder.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Client subscribe "/user/{idUser}/queue/messages" -> simple broker xử lý trực tiếp.
        registry.enableSimpleBroker("/user");
        registry.setApplicationDestinationPrefixes("/app");
        // App không có đăng nhập (Principal) nên không dùng cơ chế user-destination của Spring.
        // Đổi prefix của nó sang "/private" để không chặn kênh "/user/..." ở trên.
        registry.setUserDestinationPrefix("/private");
    }
}
