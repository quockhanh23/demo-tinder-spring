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
        @Index(name = "idx_setting_user", columnList = "id_user")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Setting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private int startAge;
    private int endAge;
    // Giới tính muốn tìm (để trống = tất cả)
    @Column(length = 10)
    private String gender;
    // true = chỉ tìm người cùng tỉnh/thành với mình
    private boolean sameProvince;
    // Các tiêu chí dưới đây để trống = không lọc
    @Column(length = 50)
    private String educationLevel;
    @Column(length = 20)
    private String smoke;
    @Column(length = 20)
    private String drinkAlcohol;
    // Server tự điền từ token (CurrentUser), client không cần gửi -> không đặt @NotNull (validate chạy trước khi điền)
    @Column(nullable = false)
    private Long idUser;
    private boolean defaultSetting;
    private Date createdAt = new Date();
    private Date updatedAt;
}
