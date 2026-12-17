package com.example.tinder.controllers;

import com.example.tinder.dto.imgbb.ImgbbResponse;
import com.example.tinder.exception.InvalidException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class UploadImageController {

    private final RestTemplate restTemplate;

    @Value("${imgbb.api-key}")
    private String apiKey;

    /** Upload ảnh lên imgbb, trả về link ảnh. */
    @PostMapping("/uploadImageToImgbb")
    public String uploadImageToImgbb(@RequestParam("file") MultipartFile image) throws IOException {
        if (image.isEmpty()) throw new InvalidException("File ảnh trống");

        // Gửi thẳng bytes của file (không cần ghi ra file tạm)
        ByteArrayResource resource = new ByteArrayResource(image.getBytes()) {
            @Override
            public String getFilename() {
                return image.getOriginalFilename();
            }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("image", resource);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        String url = "https://api.imgbb.com/1/upload?expiration=31536000&key=" + apiKey;
        ImgbbResponse response = restTemplate.postForObject(url, new HttpEntity<>(body, headers), ImgbbResponse.class);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new InvalidException("Upload ảnh thất bại");
        }
        return response.getData().getDisplay_url();
    }
}
