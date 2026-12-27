package com.example.tinder.controllers;

import com.example.tinder.common.Paging;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.repositories.LikeUserRepository;
import com.example.tinder.services.MatchesService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/actions")
@RequiredArgsConstructor
public class UserActionController {

    private final MatchesService matchesService;
    private final UserService userService;
    private final LikeUserRepository likeUserRepository;

    @PostMapping("/like")
    public Map<String, Boolean> actionLike(@RequestParam Long idUserAffected) {
        return Map.of("matched", matchesService.like(CurrentUser.id(), idUserAffected));
    }

    @PostMapping("/dislike")
    public ResponseEntity<Void> actionDislike(@RequestParam Long idUserAffected) {
        matchesService.dislike(CurrentUser.id(), idUserAffected);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/dropHeartMessage")
    public ResponseEntity<Void> actionDropHeart(@RequestParam Long idUserAffected) {
        matchesService.dropHeart(CurrentUser.id(), idUserAffected);
        return ResponseEntity.ok().build();
    }

    /** Hoàn tác lượt quẹt gần nhất: người đó sẽ hiện lại ở trang Khám phá. */
    @PostMapping("/undo")
    public Map<String, Long> undoLastSwipe() {
        return Map.of("idUserAffected", matchesService.undoLastSwipe(CurrentUser.id()));
    }

    @GetMapping("/getAllDropHeart")
    public Page<UserInfo> getAllDropHeart(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return userService.getAllDropHeartPage(Paging.of(page, size), CurrentUser.id());
    }

    /** Id những người đã thả tim cho mình mà mình đã thích lại (để FE hiện "Đã thích"). */
    @GetMapping("/getLikedBackIds")
    public List<Long> getLikedBackIds() {
        return likeUserRepository.findLikedBackIds(CurrentUser.id());
    }
}
