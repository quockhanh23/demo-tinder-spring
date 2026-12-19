package com.example.tinder.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/** Token đăng nhập: client gửi "Authorization: Bearer {token}", backend biết đang là user nào. */
@Entity
@Table(indexes = {
        @Index(name = "idx_auth_token_user", columnList = "id_user")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_auth_token_hash", columnNames = "token_hash")
})
@Getter
@Setter
@NoArgsConstructor
public class AuthToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // Chỉ lưu SHA-256 của token (hex 64 ký tự), không lưu token gốc:
    // lộ dữ liệu DB cũng không dùng được để đăng nhập thay người khác
    @Column(name = "token_hash", length = 64, nullable = false)
    private String tokenHash;
    @Column(nullable = false)
    private Long idUser;
    private Date createdAt = new Date();
    // Lần cuối token được dùng: không dùng quá lâu thì hết hạn (null = chưa dùng lần nào, tính từ createdAt)
    private Date lastUsedAt;
}
