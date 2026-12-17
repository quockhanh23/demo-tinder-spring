package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.dto.ChangePassword;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.HistoryLogin;
import com.example.tinder.models.Role;
import com.example.tinder.models.Setting;
import com.example.tinder.models.User;
import com.example.tinder.repositories.HistoryLoginRepository;
import com.example.tinder.repositories.RoleRepository;
import com.example.tinder.repositories.SettingRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashSet;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final HistoryLoginRepository historyLoginRepository;
    private final SettingRepository settingRepository;
    private final RoleRepository roleRepository;

    @Override
    public void createUser(User user) {
        if (StringUtils.isAnyBlank(user.getUsername(), user.getPassword())) {
            throw new InvalidException("Tên đăng nhập và mật khẩu không được để trống");
        }
        if (!user.getPassword().equals(user.getConfirmPassword())) {
            throw new InvalidException("Mật khẩu xác nhận không khớp");
        }
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new InvalidException("Tên đăng nhập đã tồn tại");
        }
        if (user.getDateOfBird() != null && user.getDateOfBird().after(new Date())) {
            throw new InvalidException("Ngày sinh không hợp lệ");
        }
        user.setId(null);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(new Date());
        Role roleUser = roleRepository.findByName(MessageConstants.ROLE_USER);
        user.setRoles(new HashSet<>());
        if (roleUser != null) user.getRoles().add(roleUser);
        userRepository.save(user);
    }

    @Override
    public User findById(Long idUser) {
        if (idUser == null) throw new InvalidException("Thiếu idUser");
        return userRepository.findById(idUser)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
    }

    @Override
    public UserInfo changePassword(ChangePassword request) {
        User user = findById(request.getIdUser());
        if (!Objects.equals(user.getPassword(), request.getOldPassword())) {
            throw new InvalidException("Mật khẩu cũ không đúng");
        }
        if (StringUtils.isBlank(request.getNewPassword())
                || !request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new InvalidException("Mật khẩu mới không hợp lệ hoặc xác nhận không khớp");
        }
        user.setPassword(request.getNewPassword());
        user.setUpdatedAt(new Date());
        return UserInfo.from(userRepository.save(user));
    }

    @Override
    public UserInfo updateUser(Long idUser, User user) {
        // Chỉ cập nhật các field client có gửi lên (khác null)
        User userUpdate = findById(idUser);
        if (user.getFullName() != null) userUpdate.setFullName(user.getFullName());
        if (user.getGender() != null) userUpdate.setGender(user.getGender());
        if (user.getAvatar() != null) userUpdate.setAvatar(user.getAvatar());
        if (user.getCoverImage() != null) userUpdate.setCoverImage(user.getCoverImage());
        if (user.getDateOfBird() != null) {
            if (user.getDateOfBird().after(new Date())) throw new InvalidException("Ngày sinh không hợp lệ");
            userUpdate.setDateOfBird(user.getDateOfBird());
        }
        if (user.getProvinceId() != null) userUpdate.setProvinceId(user.getProvinceId());
        if (user.getDistrictId() != null) userUpdate.setDistrictId(user.getDistrictId());
        if (user.getWardId() != null) userUpdate.setWardId(user.getWardId());
        if (user.getAddress() != null) userUpdate.setAddress(user.getAddress());
        if (user.getEducationLevel() != null) userUpdate.setEducationLevel(user.getEducationLevel());
        if (user.getSmoke() != null) userUpdate.setSmoke(user.getSmoke());
        if (user.getDrinkAlcohol() != null) userUpdate.setDrinkAlcohol(user.getDrinkAlcohol());
        if (user.getBio() != null) {
            if (user.getBio().length() > 500) throw new InvalidException("Giới thiệu tối đa 500 ký tự");
            userUpdate.setBio(user.getBio());
        }
        userUpdate.setUpdatedAt(new Date());
        return UserInfo.from(userRepository.save(userUpdate));
    }

    @Override
    public UserInfo login(String username, String password) {
        User user = userRepository.findByUsernameAndPassword(username, password);
        if (user == null) {
            throw new InvalidException("Sai tên đăng nhập hoặc mật khẩu");
        }
        if (user.getStatus() == UserStatus.BANED || user.getStatus() == UserStatus.DELETED) {
            throw new InvalidException("Tài khoản đã bị khoá");
        }
        HistoryLogin historyLogin = new HistoryLogin();
        historyLogin.setIdUserLogin(user.getId());
        historyLoginRepository.save(historyLogin);
        return UserInfo.from(user);
    }

    @Override
    public void actionsUser(Long idUser, UserStatus action) {
        User user = findById(idUser);
        user.setStatus(action);
        user.setUpdatedAt(new Date());
        userRepository.save(user);
    }

    @Override
    public Page<UserInfo> getAllUserPage(Pageable pageable, String searchText) {
        return userRepository.getAllUserPage(pageable, StringUtils.defaultString(searchText));
    }

    @Override
    public Page<UserInfo> getAllUserByCondition(Pageable pageable, Long idUser) {
        // Đổi khoảng tuổi trong Setting thành khoảng ngày sinh để lọc
        Date minDob = null;
        Date maxDob = null;
        Setting setting = settingRepository.findFirstByIdUser(idUser);
        LocalDate today = LocalDate.now();
        if (setting != null && setting.getEndAge() > 0) {
            // tuổi <= endAge  <=>  sinh từ ngày (today - (endAge + 1) năm + 1 ngày)
            minDob = toDate(today.minusYears(setting.getEndAge() + 1L).plusDays(1));
        }
        if (setting != null && setting.getStartAge() > 0) {
            // tuổi >= startAge <=>  sinh trước ngày (today - startAge năm + 1 ngày)
            maxDob = toDate(today.minusYears(setting.getStartAge()).plusDays(1));
        }
        // Các tiêu chí còn lại: để trống = không lọc
        String gender = null, education = null, smoke = null, drink = null, provinceId = null;
        if (setting != null) {
            if (setting.isSameProvince()) {
                // Mình chưa khai báo tỉnh thì không lọc được
                provinceId = StringUtils.trimToNull(findById(idUser).getProvinceId());
            }
            gender = StringUtils.trimToNull(setting.getGender());
            education = StringUtils.trimToNull(setting.getEducationLevel());
            smoke = StringUtils.trimToNull(setting.getSmoke());
            drink = StringUtils.trimToNull(setting.getDrinkAlcohol());
        }
        return userRepository.getAllUserByCondition(pageable, idUser, minDob, maxDob,
                gender, education, smoke, drink, provinceId, UserStatus.ACTIVE, BlockStatus.BLOCKED);
    }

    @Override
    public Page<UserInfo> getAllMatchPage(Pageable pageable, Long idUser) {
        return userRepository.getAllMatchPage(pageable, idUser, UserStatus.ACTIVE, BlockStatus.BLOCKED);
    }

    @Override
    public Page<UserInfo> getAllDropHeartPage(Pageable pageable, Long idUser) {
        return userRepository.getAllDropHeartPage(pageable, idUser, UserStatus.ACTIVE, BlockStatus.BLOCKED);
    }

    @Override
    public void checkAdmin(Long idUser) {
        if (!isAdmin(idUser)) throw new InvalidException("Bạn không phải Admin");
    }

    @Override
    public boolean isAdmin(Long idUser) {
        User user = findById(idUser);
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> MessageConstants.ROLE_ADMIN.equals(role.getName()));
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
