package com.example.tinder.security;

/** Chưa đăng nhập / token không hợp lệ / tài khoản bị khoá -> 401. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
