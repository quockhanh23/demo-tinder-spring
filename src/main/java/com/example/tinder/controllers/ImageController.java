package com.example.tinder.controllers;

import com.example.tinder.common.Paging;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.models.Image;
import com.example.tinder.services.ImageService;
import com.example.tinder.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;
    private final UserService userService;

    @GetMapping("/getAllImage")
    public Page<Image> getAllImagePage(
            @RequestParam Long idUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        userService.checkCanView(CurrentUser.id(), idUser);
        return imageService.getAllImagePage(Paging.of(page, size), idUser);
    }

    @PostMapping("/addNewImage")
    public Image addNewImage(@Valid @RequestBody Image image) {
        image.setIdUser(CurrentUser.id()); // chỉ thêm ảnh vào album của chính mình
        return imageService.createImage(image);
    }

    @DeleteMapping("/sortDeleteImage")
    public ResponseEntity<Void> sortDeleteImage(@RequestParam Long idImage) {
        imageService.deleteImage(idImage, CurrentUser.id());
        return ResponseEntity.ok().build();
    }
}
