package com.example.tinder.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;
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
    @NotNull
    private Long idUser;
    @Column(length = 20)
    private String status;
}
