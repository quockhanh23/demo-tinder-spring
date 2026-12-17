package com.example.tinder.controllers;

import com.example.tinder.dto.ChangePassword;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.User;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** Danh sách gợi ý để quẹt (đã lọc theo Setting, block, like/dislike, match). */
    @GetMapping("/getAllUserByCondition")
    public Page<UserInfo> getAllUserByCondition(
            @RequestParam Long idUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userService.getAllUserByCondition(PageRequest.of(page, size), idUser);
    }

    /** Kiểm tra user có phải admin không (FE dùng để hiện menu Admin). */
    @GetMapping("/isAdmin")
    public Map<String, Boolean> isAdmin(@RequestParam Long idUser) {
        return Map.of("admin", userService.isAdmin(idUser));
    }

    @GetMapping("/getDetailUser")
    public UserInfo getDetailUser(@RequestParam Long idUser) {
        return UserInfo.from(userService.findById(idUser));
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@RequestBody User user) {
        userService.createUser(user);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/changePassword")
    public UserInfo changePassword(@RequestBody ChangePassword changePassword) {
        return userService.changePassword(changePassword);
    }

    @PostMapping("/login")
    public UserInfo login(@RequestBody User user) {
        return userService.login(user.getUsername(), user.getPassword());
    }

    @PutMapping("/updateUser")
    public UserInfo updateUser(@RequestParam Long idUser, @RequestBody User user) {
        return userService.updateUser(idUser, user);
    }
}
