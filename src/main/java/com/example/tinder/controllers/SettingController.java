package com.example.tinder.controllers;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Setting;
import com.example.tinder.repositories.SettingRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import com.example.tinder.constant.MessageConstants;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingController {

    private static final int MIN_AGE = MessageConstants.MIN_AGE;

    private final SettingRepository settingRepository;

    @GetMapping("/getSetting")
    public Setting getSetting() {
        return settingRepository.findFirstByIdUser(CurrentUser.id());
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
        request.setIdUser(CurrentUser.id()); // chỉ sửa setting của chính mình
        if (request.getStartAge() < MIN_AGE) {
            throw new InvalidException("Tuổi bắt đầu tối thiểu là " + MIN_AGE);
        }
        if (request.getEndAge() > 0 && request.getStartAge() > request.getEndAge()) {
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
