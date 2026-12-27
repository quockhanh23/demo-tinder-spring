package com.example.tinder.controllers;

import com.example.tinder.common.Paging;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.services.MatchesService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchesController {

    private final UserService userService;
    private final MatchesService matchesService;

    @GetMapping("/getAllMatch")
    public Page<UserInfo> getAllMatchPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userService.getAllMatchPage(Paging.of(page, size), CurrentUser.id());
    }

    /** Mình có đang match với idOther không (trang chi tiết hiện nút nhắn tin hay nút thích). */
    @GetMapping("/isMatched")
    public Map<String, Boolean> isMatched(@RequestParam Long idOther) {
        return Map.of("matched", matchesService.isMatched(CurrentUser.id(), idOther));
    }

    @DeleteMapping("/unmatch")
    public ResponseEntity<Void> unmatch(@RequestParam Long idUserUnmatch) {
        matchesService.unMatch(CurrentUser.id(), idUserUnmatch);
        return ResponseEntity.ok().build();
    }
}
