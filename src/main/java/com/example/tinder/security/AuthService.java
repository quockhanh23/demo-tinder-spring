package com.example.tinder.security;

import com.example.tinder.common.UserStatus;
import com.example.tinder.models.AuthToken;
import com.example.tinder.models.User;
import com.example.tinder.repositories.AuthTokenRepository;
import com.example.tinder.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Date;
import java.util.HexFormat;

/**
 * Tạo / kiểm tra token đăng nhập.
 * Token hết hạn khi không dùng quá auth.token.idle-days ngày, hoặc đã tạo quá auth.token.max-days ngày.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    // Không ghi lastUsedAt ở mọi request, chỉ khi lần ghi trước đã cách quá 10 phút
    private static final Duration TOUCH_INTERVAL = Duration.ofMinutes(10);

    @Value("${auth.token.idle-days:7}")
    private int idleDays;
    @Value("${auth.token.max-days:30}")
    private int maxDays;

    private final AuthTokenRepository authTokenRepository;
    private final UserRepository userRepository;

    public String createToken(Long idUser) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes); // 64 ký tự, chỉ trả cho client
        AuthToken authToken = new AuthToken();
        authToken.setTokenHash(hash(token));
        authToken.setIdUser(idUser);
        authTokenRepository.save(authToken);
        return token;
    }

    public void logout(String token) {
        if (token != null) authTokenRepository.deleteByTokenHash(hash(token));
    }

    public void logoutAll(Long idUser) {
        authTokenRepository.deleteByIdUser(idUser);
    }

    /** Đăng xuất idUser khỏi mọi thiết bị khác, giữ lại phiên keepToken (người đang thao tác). */
    public void logoutOthers(Long idUser, String keepToken) {
        authTokenRepository.deleteOtherTokens(idUser, keepToken == null ? "" : hash(keepToken));
    }

    /**
     * Kiểm tra token còn hiệu lực mà KHÔNG gia hạn (dùng cho job kiểm tra kết nối WebSocket đang mở).
     * Trả về lý do nếu không còn hiệu lực, null nếu vẫn dùng được.
     */
    public String invalidReason(String token) {
        if (token == null) return "Bạn chưa đăng nhập";
        AuthToken authToken = authTokenRepository.findByTokenHash(hash(token)).orElse(null);
        Date now = new Date();
        if (authToken == null) return "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại";
        Date lastUsed = authToken.getLastUsedAt() != null ? authToken.getLastUsedAt() : authToken.getCreatedAt();
        if (lastUsed.before(idleCutoff(now)) || authToken.getCreatedAt().before(maxCutoff(now))) {
            return "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại";
        }
        // Cùng điều kiện với authenticate(): status null (dữ liệu cũ) vẫn là đang hoạt động
        User user = userRepository.findById(authToken.getIdUser()).orElse(null);
        if (user == null || user.getStatus() == UserStatus.BANED || user.getStatus() == UserStatus.DELETED) {
            return "Tài khoản đã bị khoá";
        }
        return null;
    }

    /**
     * Trả về id user của token, kiểm tra luôn tài khoản còn được dùng không
     * (admin khoá / xoá tài khoản -> request kế tiếp của người đó bị từ chối, token bị huỷ).
     * Token sai / hết hiệu lực -> UnauthorizedException.
     */
    public Long authenticate(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Bạn chưa đăng nhập");
        }
        AuthToken authToken = authTokenRepository.findByTokenHash(hash(token))
                .orElseThrow(() -> new UnauthorizedException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"));
        Date now = new Date();
        Date lastUsed = authToken.getLastUsedAt() != null ? authToken.getLastUsedAt() : authToken.getCreatedAt();
        if (lastUsed.before(idleCutoff(now)) || authToken.getCreatedAt().before(maxCutoff(now))) {
            // Xoá bằng câu DELETE: nhiều request cùng lúc cùng xoá 1 token cũng không lỗi (delete(entity) thì lỗi 500)
            authTokenRepository.deleteByTokenHash(authToken.getTokenHash());
            throw new UnauthorizedException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
        }
        User user = userRepository.findById(authToken.getIdUser()).orElse(null);
        if (user == null || user.getStatus() == UserStatus.BANED || user.getStatus() == UserStatus.DELETED) {
            logoutAll(authToken.getIdUser());
            throw new UnauthorizedException("Tài khoản đã bị khoá");
        }
        // Còn dùng thì gia hạn (thời hạn "không dùng" tính lại từ bây giờ)
        if (now.getTime() - lastUsed.getTime() > TOUCH_INTERVAL.toMillis()) {
            authTokenRepository.touch(authToken.getId(), now); // token vừa bị xoá (đăng xuất) thì bỏ qua, không lỗi
        }
        return user.getId();
    }

    /** Định kỳ (mặc định 3h sáng mỗi ngày) xoá các token đã hết hạn cho bảng auth_token khỏi phình to. */
    @Scheduled(cron = "${auth.token.cleanup-cron:0 0 3 * * *}")
    public void deleteExpiredTokens() {
        Date now = new Date();
        int deleted = authTokenRepository.deleteExpired(idleCutoff(now), maxCutoff(now));
        if (deleted > 0) log.info("Đã xoá {} token hết hạn", deleted);
    }

    private Date idleCutoff(Date now) {
        return new Date(now.getTime() - Duration.ofDays(idleDays).toMillis());
    }

    private Date maxCutoff(Date now) {
        return new Date(now.getTime() - Duration.ofDays(maxDays).toMillis());
    }

    /** SHA-256 dạng hex chữ thường (giống hàm SHA2(x, 256) của MySQL, dùng khi chuyển dữ liệu cũ). */
    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // JDK luôn có SHA-256
        }
    }

    /** Lấy token từ header "Bearer xxx". */
    public static String extractToken(String header) {
        if (header == null || !header.startsWith("Bearer ")) return null;
        return header.substring(7).trim();
    }
}
