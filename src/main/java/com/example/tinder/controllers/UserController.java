package com.example.tinder.controllers;

import com.example.tinder.common.Paging;

import com.example.tinder.dto.ChangePassword;
import com.example.tinder.dto.LoginResponse;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.User;
import com.example.tinder.security.AuthService;
import com.example.tinder.security.CurrentUser;
import com.example.tinder.security.WebSocketSessionRegistry;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final WebSocketSessionRegistry webSocketSessionRegistry;

    @GetMapping("/getAllUserByCondition")
    public Page<UserInfo> getAllUserByCondition(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userService.getAllUserByCondition(Paging.of(page, size), CurrentUser.id());
    }

    @GetMapping("/isAdmin")
    public Map<String, Boolean> isAdmin() {
        return Map.of("admin", userService.isAdmin(CurrentUser.id()));
    }

    @GetMapping("/getDetailUser")
    public UserInfo getDetailUser(@RequestParam Long idUser) {
        userService.checkCanView(CurrentUser.id(), idUser);
        return UserInfo.from(userService.findById(idUser));
    }

    /** Người kia có đang online không (đang mở kết nối WebSocket). */
    @GetMapping("/isOnline")
    public Map<String, Boolean> isOnline(@RequestParam Long idUser) {
        userService.checkCanView(CurrentUser.id(), idUser);
        return Map.of("online", webSocketSessionRegistry.isOnline(idUser));
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@RequestBody User user) {
        userService.createUser(user);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/changePassword")
    public UserInfo changePassword(@RequestBody ChangePassword changePassword,
                                   @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        Long me = CurrentUser.id();
        changePassword.setIdUser(me);
        UserInfo info = userService.changePassword(changePassword);
        // Đổi mật khẩu xong: đăng xuất mọi thiết bị khác (kể cả người đang giữ token bị lộ),
        // giữ lại phiên hiện tại để người dùng không bị đá ra
        String token = AuthService.extractToken(authorization);
        authService.logoutOthers(me, token);
        webSocketSessionRegistry.closeUserSessionsExcept(me, token);
        return info;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody User user) {
        UserInfo info = userService.login(user.getUsername(), user.getPassword());
        return new LoginResponse(authService.createToken(info.getId()), userService.isAdmin(info.getId()), info);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        String token = AuthService.extractToken(authorization);
        authService.logout(token);
        webSocketSessionRegistry.closeTokenSessions(token); // ngắt luôn kết nối realtime của phiên này
        return ResponseEntity.ok().build();
    }

    @PutMapping("/updateUser")
    public UserInfo updateUser(@RequestBody User user) {
        return userService.updateUser(CurrentUser.id(), user);
    }
}
