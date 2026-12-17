package com.example.tinder.services.impl;

import com.example.tinder.constant.MessageConstants;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Image;
import com.example.tinder.repositories.ImageRepository;
import com.example.tinder.services.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class ImageServiceImpl implements ImageService {

    private final ImageRepository imageRepository;

    @Override
    public Image createImage(Image image) {
        image.setId(null);
        image.setStatus(MessageConstants.STATUS_ACTIVE);
        return imageRepository.save(image);
    }

    /** Xoá mềm: chỉ đổi trạng thái sang DELETED. */
    @Override
    public void deleteImage(Long idImage) {
        Image image = imageRepository.findById(idImage)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
        image.setStatus(MessageConstants.STATUS_DELETED);
        image.setUpdatedAt(new Date());
        imageRepository.save(image);
    }

    @Override
    public Page<Image> getAllImagePage(Pageable pageable, Long idUser) {
        return imageRepository.findAllByUser(idUser, pageable);
    }
}
