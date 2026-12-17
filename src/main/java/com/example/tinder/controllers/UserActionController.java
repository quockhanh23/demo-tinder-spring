package com.example.tinder.controllers;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.services.MatchesService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/actions")
@RequiredArgsConstructor
public class UserActionController {

    private final MatchesService matchesService;
    private final UserService userService;

    /** Like (quẹt phải). Trả về {"matched": true} nếu người kia cũng đã like mình. */
    @PostMapping("/like")
    public Map<String, Boolean> actionLike(@RequestParam Long idUserAction, @RequestParam Long idUserAffected) {
        return Map.of("matched", matchesService.like(idUserAction, idUserAffected));
    }

    /** Dislike (quẹt trái). */
    @PostMapping("/dislike")
    public ResponseEntity<Void> actionDislike(@RequestParam Long idUserAction, @RequestParam Long idUserAffected) {
        matchesService.dislike(idUserAction, idUserAffected);
        return ResponseEntity.ok().build();
    }

    /** Thả tim cho 1 người. */
    @PostMapping("/dropHeartMessage")
    public ResponseEntity<Void> actionDropHeart(@RequestParam Long idUserAction, @RequestParam Long idUserAffected) {
        matchesService.dropHeart(idUserAction, idUserAffected);
        return ResponseEntity.ok().build();
    }

    /** Danh sách những người đã thả tim cho idUser. */
    @GetMapping("/getAllDropHeart")
    public Page<UserInfo> getAllDropHeart(@RequestParam Long idUser,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return userService.getAllDropHeartPage(PageRequest.of(page, size), idUser);
    }
}
