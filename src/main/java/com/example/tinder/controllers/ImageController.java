package com.example.tinder.controllers;

import com.example.tinder.models.Image;
import com.example.tinder.services.ImageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;

    @GetMapping("/getAllImage")
    public Page<Image> getAllImagePage(
            @RequestParam Long idUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return imageService.getAllImagePage(PageRequest.of(page, size), idUser);
    }

    @PostMapping("/addNewImage")
    public Image addNewImage(@Valid @RequestBody Image image) {
        return imageService.createImage(image);
    }

    // Giữ nguyên tên endpoint cũ (sortDeleteImage = xoá mềm)
    @DeleteMapping("/sortDeleteImage")
    public ResponseEntity<Void> sortDeleteImage(@RequestParam Long idImage) {
        imageService.deleteImage(idImage);
        return ResponseEntity.ok().build();
    }
}
