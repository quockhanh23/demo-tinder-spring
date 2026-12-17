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
        @Index(name = "idx_matches_user1_user2", columnList = "id_user1, id_user2"),
        @Index(name = "idx_matches_user2", columnList = "id_user2")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Matches {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Date createdAt = new Date();
    private Date updatedAt;
    @Column(length = 20)
    private String status;
    @NotNull
    private Long idUser1;
    @NotNull
    private Long idUser2;
}
