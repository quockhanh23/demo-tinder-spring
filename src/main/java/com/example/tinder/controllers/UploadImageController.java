package com.example.tinder.controllers;

import com.example.tinder.common.ImageSignature;
import com.example.tinder.dto.imgbb.ImgbbResponse;
import com.example.tinder.exception.InvalidException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class UploadImageController {

    private final RestTemplate restTemplate;

    @Value("${imgbb.api-key:}")
    private String apiKey;

    /** Upload ảnh lên imgbb, trả về link ảnh. */
    @PostMapping("/uploadImageToImgbb")
    public String uploadImageToImgbb(@RequestParam("file") MultipartFile image) throws IOException {
        if (image.isEmpty()) throw new InvalidException("File ảnh trống");
        byte[] bytes = image.getBytes();
        // Không tin Content-Type / đuôi file client gửi lên: kiểm tra chữ ký đầu file
        if (!ImageSignature.isImage(bytes)) {
            throw new InvalidException("Chỉ được upload ảnh JPG, PNG, GIF, WEBP hoặc BMP");
        }

        // Gửi thẳng bytes của file (không cần ghi ra file tạm)
        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return image.getOriginalFilename();
            }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("image", resource);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        if (apiKey == null || apiKey.isBlank()) {
            throw new InvalidException("Server chưa cấu hình imgbb.api-key (xem secrets.properties.example)");
        }
        // Không gửi "expiration": có tham số này thì imgbb tự xoá ảnh khi hết hạn
        String url = "https://api.imgbb.com/1/upload?key=" + apiKey;
        ImgbbResponse response;
        try {
            response = restTemplate.postForObject(url, new HttpEntity<>(body, headers), ImgbbResponse.class);
        } catch (RestClientException e) {
            // imgbb trả lỗi 4xx/5xx, quá thời gian chờ hoặc không kết nối được
            log.warn("Upload ảnh lên imgbb thất bại: {}", e.getMessage());
            throw new InvalidException("Upload ảnh thất bại, vui lòng thử lại");
        }
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new InvalidException("Upload ảnh thất bại");
        }
        return response.getData().getDisplay_url();
    }

}
