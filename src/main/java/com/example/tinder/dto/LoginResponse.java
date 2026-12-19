package com.example.tinder.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Kết quả đăng nhập: token để gửi kèm mọi request + thông tin user + có phải admin không. */
@Getter
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private boolean admin;
    private UserInfo user;
}
