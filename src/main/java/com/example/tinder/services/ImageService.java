package com.example.tinder.services;

import com.example.tinder.models.Image;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ImageService {

    Image createImage(Image image);

    void deleteImage(Long idImage, Long idUser);

    Page<Image> getAllImagePage(Pageable pageable, Long idUser);
}
