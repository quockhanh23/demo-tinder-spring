package com.example.tinder.models;


import com.example.tinder.common.BlockStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;
import java.util.Date;

@Entity
// Index giúp các câu query tìm theo những cột này nhanh hơn
@Table(indexes = {
        @Index(name = "idx_block_action_affected", columnList = "id_user_action, id_user_affected")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Block {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Date createdAt = new Date();
    private Date updatedAt;
    @Enumerated(EnumType.STRING)          // lưu tên (ACTIVE...), không lưu số thứ tự
    @JdbcTypeCode(SqlTypes.VARCHAR)       // cột varchar (không dùng kiểu enum riêng của MySQL)
    @Column(length = 20)
    private BlockStatus status;
    // Server tự điền từ token (CurrentUser), client không cần gửi -> không đặt @NotNull (validate chạy trước khi điền)
    @Column(nullable = false)
    private Long idUserAction;
    @NotNull
    private Long idUserAffected;
}
