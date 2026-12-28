package com.example.tinder.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
@Table(indexes = {
        @Index(name = "idx_dislike_action_affected", columnList = "id_user_action, id_user_affected")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DislikeUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Date createdAt = new Date();
    private Date updatedAt;
    @NotNull
    private Long idUserAction;
    @NotNull
    private Long idUserAffected;
    // true = sinh ra do bỏ match, không phải lượt quẹt nên không hoàn tác được (null = dữ liệu cũ, coi là lượt quẹt)
    private Boolean fromUnmatch;
}
