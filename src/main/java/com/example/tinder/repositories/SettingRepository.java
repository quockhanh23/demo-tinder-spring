package com.example.tinder.repositories;

import com.example.tinder.models.Setting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingRepository extends JpaRepository<Setting, Long> {

    Setting findFirstByIdUser(Long idUser);
}
