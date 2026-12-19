package com.example.tinder.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/** Mọi API (trừ đăng nhập / đăng ký / địa chỉ) phải có token hợp lệ. */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Request "preflight" của CORS không mang token
        if (CorsUtils.isPreFlightRequest(request)) return true;
        String token = AuthService.extractToken(request.getHeader(HttpHeaders.AUTHORIZATION));
        // Lỗi được ControllerExceptionHandler trả về dạng 401
        request.setAttribute(CurrentUser.ATTRIBUTE, authService.authenticate(token));
        return true;
    }
}
