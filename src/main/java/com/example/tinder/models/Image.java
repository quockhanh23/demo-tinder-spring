package com.example.tinder.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
// Index giúp các câu query tìm theo những cột này nhanh hơn
@Table(indexes = {
        @Index(name = "idx_image_user", columnList = "id_user")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Image {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Date createdAt = new Date();
    private Date updatedAt;
    private String imageUrl;
    // Server tự điền từ token (CurrentUser), client không cần gửi -> không đặt @NotNull (validate chạy trước khi điền)
    @Column(nullable = false)
    private Long idUser;
    @Column(length = 20)
    private String status;
}
