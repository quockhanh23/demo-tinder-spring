package com.example.tinder.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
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
    @Column(length = 10)
    private String gender;
    private boolean sameProvince;
    @Column(length = 50)
    private String educationLevel;
    @Column(length = 20)
    private String smoke;
    @Column(length = 20)
    private String drinkAlcohol;
    @Column(nullable = false)
    private Long idUser;
    private boolean defaultSetting;
    private Date createdAt = new Date();
    private Date updatedAt;
}
