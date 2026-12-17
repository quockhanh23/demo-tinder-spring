package com.example.tinder.controllers;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.Block;
import com.example.tinder.services.BlockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/blocks")
@RequiredArgsConstructor
public class BlockController {

    private final BlockService blockService;

    @GetMapping("/getAllBlocked")
    public Page<UserInfo> getAllBlockedPage(
            @RequestParam Long idUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return blockService.getAllBlockedPage(idUser, PageRequest.of(page, size));
    }

    @PostMapping("/addNewBlock")
    public ResponseEntity<Void> addNewBlock(@Valid @RequestBody Block block) {
        blockService.createBlock(block);
        return ResponseEntity.ok().build();
    }

    /** Bỏ block: truyền id người block và id người bị block (lấy từ danh sách getAllBlocked). */
    @PutMapping("/unBlock")
    public ResponseEntity<Void> unBlock(@RequestParam Long idUserAction, @RequestParam Long idUserAffected) {
        blockService.unBlock(idUserAction, idUserAffected);
        return ResponseEntity.ok().build();
    }
}
