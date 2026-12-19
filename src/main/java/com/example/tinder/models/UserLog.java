package com.example.tinder.models;

import com.example.tinder.common.UserStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 60)
    private String username;
    @Column(length = 60)
    private String password;
    @Column(length = 60)
    private String confirmPassword;
    @Column(length = 200)
    private String fullName;
    private Date dateOfBird;
    @Lob
    private String avatar;
    @Lob
    private String coverImage;
    private Date createdAt;
    private Date updatedAt;
    @Enumerated(EnumType.STRING)          // lưu tên (ACTIVE...), không lưu số thứ tự
    @JdbcTypeCode(SqlTypes.VARCHAR)       // cột varchar (không dùng kiểu enum riêng của MySQL)
    @Column(length = 20)
    private UserStatus status;
    @Column(length = 10)
    private String gender;
}
