package com.example.tinder.controllers;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Setting;
import com.example.tinder.repositories.SettingRepository;
import com.example.tinder.repositories.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import com.example.tinder.constant.MessageConstants;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingController {

    private static final int MIN_AGE = MessageConstants.MIN_AGE;
    private static final int MAX_AGE = MessageConstants.MAX_AGE;

    private final SettingRepository settingRepository;
    private final UserRepository userRepository;

    @GetMapping("/getSetting")
    public Setting getSetting() {
        return settingRepository.findFirstByIdUser(CurrentUser.id());
    }

    @PostMapping("/addNewSetting")
    @Transactional
    public Setting addNewSetting(@Valid @RequestBody Setting setting) {
        return saveSetting(setting);
    }

    @PutMapping("/updateSetting")
    @Transactional
    public Setting updateSetting(@Valid @RequestBody Setting setting) {
        return saveSetting(setting);
    }

    // Mỗi user chỉ có 1 setting: đã có thì cập nhật, chưa có thì tạo mới
    private Setting saveSetting(Setting request) {
        request.setIdUser(CurrentUser.id()); // chỉ sửa setting của chính mình
        if (request.getStartAge() < MIN_AGE) {
            throw new InvalidException("Tuổi bắt đầu tối thiểu là " + MIN_AGE);
        }
        if (request.getStartAge() > MAX_AGE || request.getEndAge() > MAX_AGE) {
            throw new InvalidException("Tuổi tối đa là " + MAX_AGE);
        }
        if (request.getEndAge() > 0 && request.getStartAge() > request.getEndAge()) {
            throw new InvalidException("Khoảng tuổi không hợp lệ");
        }
        // Khoá dòng user tới hết transaction: lưu 2 lần cùng lúc thì request sau chờ,
        // thấy setting request trước vừa tạo -> cập nhật chứ không tạo setting thứ 2
        userRepository.lockPair(request.getIdUser(), request.getIdUser());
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
