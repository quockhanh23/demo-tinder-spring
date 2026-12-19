package com.example.tinder.controllers;

import com.example.tinder.common.Paging;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.Block;
import com.example.tinder.services.BlockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/blocks")
@RequiredArgsConstructor
public class BlockController {

    private final BlockService blockService;

    @GetMapping("/getAllBlocked")
    public Page<UserInfo> getAllBlockedPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return blockService.getAllBlockedPage(CurrentUser.id(), Paging.of(page, size));
    }

    @PostMapping("/addNewBlock")
    public ResponseEntity<Void> addNewBlock(@Valid @RequestBody Block block) {
        block.setIdUserAction(CurrentUser.id()); // người block luôn là người đang đăng nhập
        blockService.createBlock(block);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/unBlock")
    public ResponseEntity<Void> unBlock(@RequestParam Long idUserAffected) {
        blockService.unBlock(CurrentUser.id(), idUserAffected);
        return ResponseEntity.ok().build();
    }
}
