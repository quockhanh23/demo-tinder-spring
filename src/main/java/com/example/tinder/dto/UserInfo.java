package com.example.tinder.dto;

import com.example.tinder.common.UserStatus;
import com.example.tinder.models.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * Thông tin user trả về cho client (không chứa mật khẩu).
 * Thứ tự field phải khớp với các câu "SELECT new UserInfo(...)" trong UserRepository.
 */
@Getter
@Setter
@AllArgsConstructor
public class UserInfo {
    private Long id;
    private String username;
    private String fullName;
    private Date dateOfBird;
    private String avatar;
    private String coverImage;
    private Date createdAt;
    private Date updatedAt;
    private UserStatus status;
    private String gender;
    private String provinceId;
    private String districtId;
    private String wardId;
    private String address;
    private String educationLevel;
    private String smoke;
    private String drinkAlcohol;
    private String bio;

    public static UserInfo from(User u) {
        return new UserInfo(u.getId(), u.getUsername(), u.getFullName(), u.getDateOfBird(), u.getAvatar(),
                u.getCoverImage(), u.getCreatedAt(), u.getUpdatedAt(), u.getStatus(), u.getGender(),
                u.getProvinceId(), u.getDistrictId(), u.getWardId(), u.getAddress(),
                u.getEducationLevel(), u.getSmoke(), u.getDrinkAlcohol(), u.getBio());
    }
}
