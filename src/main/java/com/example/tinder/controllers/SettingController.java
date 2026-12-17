package com.example.tinder.controllers;

import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Setting;
import com.example.tinder.repositories.SettingRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingController {

    private final SettingRepository settingRepository;

    @GetMapping("/getSetting")
    public Setting getSetting(@RequestParam Long idUser) {
        return settingRepository.findFirstByIdUser(idUser);
    }

    @PostMapping("/addNewSetting")
    public Setting addNewSetting(@Valid @RequestBody Setting setting) {
        return saveSetting(setting);
    }

    @PutMapping("/updateSetting")
    public Setting updateSetting(@Valid @RequestBody Setting setting) {
        return saveSetting(setting);
    }

    // Mỗi user chỉ có 1 setting: đã có thì cập nhật, chưa có thì tạo mới
    private Setting saveSetting(Setting request) {
        if (request.getStartAge() < 0 || (request.getEndAge() > 0 && request.getStartAge() > request.getEndAge())) {
            throw new InvalidException("Khoảng tuổi không hợp lệ");
        }
        Setting old = settingRepository.findFirstByIdUser(request.getIdUser());
        if (old != null) {
            request.setId(old.getId());
            request.setCreatedAt(old.getCreatedAt());
            request.setUpdatedAt(new Date());
        } else {
            request.setId(null);
        }
        return settingRepository.save(request);
    }
}
