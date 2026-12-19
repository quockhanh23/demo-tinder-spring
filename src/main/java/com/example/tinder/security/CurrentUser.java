package com.example.tinder.security;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * Id của user đang đăng nhập (do AuthInterceptor gắn vào request từ token).
 * Controller dùng giá trị này thay cho id client tự gửi lên -> không giả mạo được người khác.
 */
public final class CurrentUser {

    static final String ATTRIBUTE = "currentUserId";

    private CurrentUser() {
    }

    public static Long id() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        Object id = attributes == null ? null
                : attributes.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        if (id == null) throw new UnauthorizedException("Bạn chưa đăng nhập");
        return (Long) id;
    }
}
