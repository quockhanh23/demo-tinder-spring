package com.example.tinder.models;

import com.example.tinder.common.UserStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Date;
import java.util.Set;

@Entity
// Chỉ UPDATE các cột thực sự đổi: người dùng lưu hồ sơ / đổi mật khẩu không ghi đè trạng thái admin vừa đổi.
// Muốn có tác dụng thì phải đọc và sửa entity trong cùng 1 transaction.
@DynamicUpdate
@Table(uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_username", columnNames = "username")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 60)
    private String username;
    @Column(length = 60)
    private String password;
    @Transient
    private String confirmPassword;
    @Column(length = 200)
    private String fullName;
    private Date dateOfBird;
    @Lob
    private String avatar;
    @Lob
    private String coverImage;
    private Date createdAt = new Date();
    private Date updatedAt;
    @Enumerated(EnumType.STRING)          // lưu tên (ACTIVE...), không lưu số thứ tự
    @JdbcTypeCode(SqlTypes.VARCHAR)       // cột varchar (không dùng kiểu enum riêng của MySQL)
    @Column(length = 20)
    private UserStatus status;
    @Column(length = 10)
    private String gender;
    @Column(length = 500)
    private String bio;

    // Địa chỉ: id lấy từ API /api/address, address là địa chỉ đầy đủ để hiển thị
    @Column(length = 20)
    private String provinceId;
    @Column(length = 20)
    private String districtId;
    @Column(length = 20)
    private String wardId;
    @Column(length = 255)
    private String address;

    @Column(length = 50)
    private String educationLevel;
    @Column(length = 20)
    private String smoke;
    @Column(length = 20)
    private String drinkAlcohol;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_role",
            joinColumns = {@JoinColumn(name = "user_id")},
            inverseJoinColumns = {@JoinColumn(name = "role_id")})
    private Set<Role> roles;
}