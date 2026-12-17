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
        @Index(name = "idx_heart_receive", columnList = "id_user_receive, id_user_drop_heart")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DropHeartMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    private Long idUserDropHeart;
    @NotNull
    private Long idUserReceive;
    private Date createdAt = new Date();
}
