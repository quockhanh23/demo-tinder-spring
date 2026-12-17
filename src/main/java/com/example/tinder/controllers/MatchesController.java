package com.example.tinder.controllers;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.services.MatchesService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchesController {

    private final UserService userService;
    private final MatchesService matchesService;

    /** Danh sách người đã match (match được tạo tự động khi 2 người like nhau, xem /api/actions/like). */
    @GetMapping("/getAllMatch")
    public Page<UserInfo> getAllMatchPage(
            @RequestParam Long idUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userService.getAllMatchPage(PageRequest.of(page, size), idUser);
    }

    /** idUser bỏ match với idUserUnmatch. */
    @DeleteMapping("/unmatch")
    public ResponseEntity<Void> unmatch(@RequestParam Long idUser, @RequestParam Long idUserUnmatch) {
        matchesService.unmatch(idUser, idUserUnmatch);
        return ResponseEntity.ok().build();
    }
}
