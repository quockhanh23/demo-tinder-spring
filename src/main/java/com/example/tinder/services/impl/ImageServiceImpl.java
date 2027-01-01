package com.example.tinder.services.impl;

import com.example.tinder.constant.MessageConstants;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Image;
import com.example.tinder.repositories.ImageRepository;
import com.example.tinder.services.ImageService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ImageServiceImpl implements ImageService {

    private final ImageRepository imageRepository;

    @Override
    public Image createImage(Image image) {
        // Kiểm tra ở đây chứ không đặt @NotBlank trên entity: Hibernate cũng validate entity khi update,
        // ảnh cũ có link rỗng sẽ không xoá (đổi status) được nữa
        if (StringUtils.isBlank(image.getImageUrl())) {
            throw new InvalidException("Thiếu link ảnh");
        }
        image.setImageUrl(image.getImageUrl().trim());
        if (image.getImageUrl().length() > 255) {
            throw new InvalidException("Link ảnh tối đa 255 ký tự");
        }
        image.setId(null);
        image.setStatus(MessageConstants.STATUS_ACTIVE);
        return imageRepository.save(image);
    }

    /** Xoá mềm: chỉ đổi trạng thái sang DELETED. */
    @Override
    public void deleteImage(Long idImage, Long idUser) {
        Image image = imageRepository.findById(idImage)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
        if (!Objects.equals(image.getIdUser(), idUser)) {
            throw new InvalidException("Bạn chỉ được xoá ảnh của mình");
        }
        image.setStatus(MessageConstants.STATUS_DELETED);
        image.setUpdatedAt(new Date());
        imageRepository.save(image);
    }

    @Override
    public Page<Image> getAllImagePage(Pageable pageable, Long idUser) {
        return imageRepository.findAllByUser(idUser, pageable);
    }
}
