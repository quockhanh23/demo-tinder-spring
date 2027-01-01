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
import com.example.tinder.repositories.BlockRepository;
import com.example.tinder.repositories.HistoryLoginRepository;
import com.example.tinder.repositories.MatchesRepository;
import com.example.tinder.repositories.ReportRepository;
import com.example.tinder.repositories.RoleRepository;
import com.example.tinder.repositories.SettingRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.security.WebSocketSessionRegistry;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    // Tuổi tối thiểu được hiện ở trang Khám phá
    private static final int MIN_AGE = MessageConstants.MIN_AGE;
    private static final int MAX_AGE = MessageConstants.MAX_AGE;
    // Giới hạn của BCrypt
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final HistoryLoginRepository historyLoginRepository;
    private final SettingRepository settingRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final WebSocketSessionRegistry webSocketSessionRegistry;
    private final BlockRepository blockRepository;
    private final ReportRepository reportRepository;
    private final MatchesRepository matchesRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void createUser(User user) {
        if (StringUtils.isAnyBlank(user.getUsername(), user.getPassword())) {
            throw new InvalidException("Tên đăng nhập và mật khẩu không được để trống");
        }
        // Bỏ dấu cách ở 2 đầu: "minhanh" và "minhanh " nhìn giống hệt nhau, không được là 2 tài khoản
        user.setUsername(user.getUsername().strip());
        user.setFullName(StringUtils.stripToNull(user.getFullName())); // toàn dấu cách = chưa nhập -> FE hiện username
        checkFullName(user.getFullName());
        if (!user.getPassword().equals(user.getConfirmPassword())) {
            throw new InvalidException("Mật khẩu xác nhận không khớp");
        }
        checkPasswordLength(user.getPassword());
        if (user.getUsername().length() > 60) {
            throw new InvalidException("Tên đăng nhập tối đa 60 ký tự");
        }
        if (user.getBio() != null && user.getBio().length() > 500) {
            throw new InvalidException("Giới thiệu tối đa 500 ký tự");
        }
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new InvalidException("Tên đăng nhập đã tồn tại");
        }
        if (user.getDateOfBird() == null) {
            throw new InvalidException("Vui lòng nhập ngày sinh");
        }
        checkDateOfBirth(user.getDateOfBird());
        user.setId(null);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(new Date());
        Role roleUser = roleRepository.findByName(MessageConstants.ROLE_USER);
        user.setRoles(new HashSet<>());
        if (roleUser != null) user.getRoles().add(roleUser);
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // 2 người đăng ký cùng tên cùng lúc: cả 2 qua được existsByUsername, DB chặn người sau.
            // Chỉ báo trùng tên khi đúng là vi phạm unique username; lỗi khác (vd: chuỗi quá dài)
            // để ControllerExceptionHandler trả "Dữ liệu không hợp lệ"
            String cause = String.valueOf(e.getMostSpecificCause().getMessage());
            if (cause.contains("uk_user_username")) {
                throw new InvalidException("Tên đăng nhập đã tồn tại");
            }
            throw e;
        }
    }

    @Override
    public User findById(Long idUser) {
        if (idUser == null) throw new InvalidException("Thiếu idUser");
        return userRepository.findById(idUser)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
    }

    @Override
    @Transactional
    public UserInfo changePassword(ChangePassword request) {
        User user = findById(request.getIdUser());
        if (request.getOldPassword() == null || isPasswordTooLong(request.getOldPassword())
                || !passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new InvalidException("Mật khẩu cũ không đúng");
        }
        if (StringUtils.isBlank(request.getNewPassword())
                || !request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new InvalidException("Mật khẩu mới không hợp lệ hoặc xác nhận không khớp");
        }
        checkPasswordLength(request.getNewPassword());
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(new Date());
        return UserInfo.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserInfo updateUser(Long idUser, User user) {
        // Chỉ cập nhật các field client có gửi lên (khác null)
        User userUpdate = findById(idUser);
        if (user.getFullName() != null) {
            userUpdate.setFullName(user.getFullName().strip());
            checkFullName(userUpdate.getFullName());
        }
        if (user.getGender() != null) userUpdate.setGender(user.getGender());
        if (user.getAvatar() != null) userUpdate.setAvatar(user.getAvatar());
        if (user.getCoverImage() != null) userUpdate.setCoverImage(user.getCoverImage());
        if (user.getDateOfBird() != null) {
            checkDateOfBirth(user.getDateOfBird());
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
        // So sánh bằng BCrypt trong Java (phân biệt hoa thường), không so trong SQL
        User user = username == null ? null : userRepository.findByUsername(username);
        // Gõ thừa dấu cách ở 2 đầu vẫn đăng nhập được (tìm đúng tên trước vì tài khoản cũ có thể có dấu cách)
        if (user == null && username != null) user = userRepository.findByUsername(username.strip());
        // Mật khẩu quá giới hạn BCrypt thì không thể là mật khẩu đúng (lúc đăng ký đã chặn)
        if (user == null || password == null || isPasswordTooLong(password)
                || !passwordEncoder.matches(password, user.getPassword())) {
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
    @Transactional
    public void actionsUser(Long idUser, UserStatus action) {
        userRepository.lockPair(idUser, idUser); // khoá user trước rồi mới tới báo cáo (cùng thứ tự với handleReport)
        User user = findById(idUser);
        boolean changed = user.getStatus() != action;
        user.setStatus(action);
        user.setUpdatedAt(new Date());
        userRepository.save(user);
        if (action == UserStatus.BANED || action == UserStatus.DELETED) {
            // Khoá / xoá (từ trang quản lý user hay từ xử lý báo cáo đều vậy):
            // đóng mọi báo cáo đang chờ về người này, admin không phải xử lý từng cái
            reportRepository.updateStatusByReportedUser(idUser,
                    MessageConstants.REPORT_PENDING, MessageConstants.REPORT_RESOLVED, new Date());
            // Ngắt kết nối realtime SAU khi lưu xong: ngắt trước thì client kết nối lại kịp lúc
            // trạng thái chưa lưu vẫn là ACTIVE -> lọt vào
            runAfterCommit(() -> webSocketSessionRegistry.closeUserSessions(idUser));
        }
        if (changed) runAfterCommit(() -> notifyMatchedUsers(idUser));
    }

    /**
     * Khoá / tạm ẩn / mở lại tài khoản làm người này biến mất hoặc hiện lại trong danh sách match, chat của người khác:
     * báo qua cùng kênh với bỏ match "/user/{idUser}/queue/unmatches" để FE của họ tải lại.
     */
    private void notifyMatchedUsers(Long idUser) {
        // Trạng thái đã lưu xong: gửi thông báo lỗi thì chỉ ghi log, không biến request thành lỗi 500
        try {
            for (Long other : matchesRepository.findMatchedUserIds(idUser)) {
                messagingTemplate.convertAndSend("/user/" + other + "/queue/unmatches", Map.of("idUser", idUser));
            }
        } catch (RuntimeException e) {
            log.warn("Gửi thông báo đổi trạng thái của user {} thất bại: {}", idUser, e.getMessage());
        }
    }

    private static void runAfterCommit(Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }

    @Override
    public Page<UserInfo> getAllUserPage(Pageable pageable, String searchText) {
        return userRepository.getAllUserPage(pageable, escapeLike(StringUtils.stripToEmpty(searchText)));
    }

    /** Escape ký tự đại diện của LIKE ('%', '_') và chính ký tự escape '!'. */
    private static String escapeLike(String text) {
        return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    @Override
    public Page<UserInfo> getAllUserByCondition(Pageable pageable, Long idUser) {
        // Đổi khoảng tuổi trong Setting thành khoảng ngày sinh để lọc
        Date minDob = null;
        Date maxDob = null;
        Setting setting = settingRepository.findFirstByIdUser(idUser);
        LocalDate today = LocalDate.now();
        if (setting != null && setting.getEndAge() > 0) {
            // (chặn ở MAX_AGE: cài đặt cũ có thể đã lưu số quá lớn, vượt giới hạn ngày của DB)
            // tuổi <= endAge  <=>  sinh từ ngày (today - (endAge + 1) năm + 1 ngày)
            minDob = toDate(today.minusYears(Math.min(setting.getEndAge(), MAX_AGE) + 1L).plusDays(1));
        }
        // Luôn chỉ gợi ý người từ 18 tuổi (kể cả khi chưa lưu setting hoặc để tuổi nhỏ hơn)
        int startAge = Math.max(MIN_AGE, setting != null ? Math.min(setting.getStartAge(), MAX_AGE) : 0);
        // tuổi >= startAge <=>  sinh trước ngày (today - startAge năm + 1 ngày)
        maxDob = toDate(today.minusYears(startAge).plusDays(1));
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

    @Override
    public void checkCanView(Long viewerId, Long targetId) {
        if (Objects.equals(viewerId, targetId) || isAdmin(viewerId)) return; // chính mình / admin xem được hết
        User target = findById(targetId);
        // Đang tạm ẩn cũng coi như không xem được (giống trang Khám phá / danh sách match)
        boolean unavailable = target.getStatus() == UserStatus.BANED || target.getStatus() == UserStatus.DELETED
                || target.getStatus() == UserStatus.INACTIVE;
        // Báo chung "không tìm thấy" để không lộ việc mình bị người kia block
        if (unavailable || blockRepository.existsBlockBetween(viewerId, targetId, BlockStatus.BLOCKED)) {
            throw new InvalidException(MessageConstants.NOT_FOUND);
        }
    }

    /**
     * BCrypt chỉ dùng được tối đa 72 byte (UTF-8); dài hơn thì Spring Security ném lỗi tiếng Anh
     * "password cannot be more than 72 bytes". Tiếng Việt có dấu tốn 2-3 byte/ký tự nên báo rõ cho người dùng.
     */
    private static void checkPasswordLength(String password) {
        if (isPasswordTooLong(password)) {
            throw new InvalidException("Mật khẩu quá dài (tối đa " + MAX_PASSWORD_BYTES
                    + " byte, chữ có dấu tính 2-3 byte mỗi ký tự)");
        }
    }

    private static void checkFullName(String fullName) {
        if (fullName != null && fullName.length() > 200) throw new InvalidException("Họ tên tối đa 200 ký tự");
    }

    private static boolean isPasswordTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }

    /** Ngày sinh phải đủ MIN_AGE tuổi tính đến hôm nay (và không vô lý, quá MAX_AGE tuổi). */
    private static void checkDateOfBirth(Date dateOfBirth) {
        // Jackson đọc "yyyy-MM-dd" thành 00:00 UTC -> lấy ngày theo UTC để không lệch 1 ngày
        LocalDate dob = dateOfBirth.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate today = LocalDate.now();
        if (dob.isAfter(today) || dob.isBefore(today.minusYears(MAX_AGE))) {
            throw new InvalidException("Ngày sinh không hợp lệ");
        }
        if (dob.isAfter(today.minusYears(MIN_AGE))) {
            throw new InvalidException("Bạn phải đủ " + MIN_AGE + " tuổi");
        }
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
