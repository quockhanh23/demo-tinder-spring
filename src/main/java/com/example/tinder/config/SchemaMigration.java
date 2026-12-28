package com.example.tinder.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Chuyển dữ liệu của DB cũ sang cấu trúc mới, chạy mỗi lần khởi động nhưng chỉ làm khi cần
 * (Hibernate ddl-auto=update không tự đổi kiểu cột đã có):
 * 1. Cột status lưu số thứ tự enum (0, 1, ...) -> lưu tên (ACTIVE, BLOCKED, ...).
 * 2. conversation.sender_id / recipient_id từ varchar -> bigint.
 * 3. Mật khẩu còn lưu chữ thường -> băm BCrypt.
 * 4. User cũ chưa có trạng thái (NULL) -> ACTIVE.
 */
@Slf4j
@Component
@Order(1) // chạy trước DataInitializer
@RequiredArgsConstructor
public class SchemaMigration implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    // Không bọc @Transactional: lệnh ALTER của MySQL tự commit nên transaction không giúp gì.
    // Thay vào đó mỗi bước đều chạy lại an toàn (đã chuyển rồi thì không làm gì).
    @Override
    public void run(String... args) {
        enumToString("user", "status", "ACTIVE", "INACTIVE", "BANED", "DELETED");   // UserStatus
        enumToString("block", "status", "BLOCKED", "UN_BLOCK");                      // BlockStatus
        activateNullStatus();
        toBigint("conversation", "sender_id");
        toBigint("conversation", "recipient_id");
        hashPlainPasswords();
        hashAuthTokens();
    }

    /** User tạo từ bản cũ chưa có trạng thái: đặt ACTIVE để trang admin hiện và đếm đúng. */
    private void activateNullStatus() {
        if (columnType("user", "status") == null) return;
        int rows = jdbc.update("UPDATE `user` SET status = 'ACTIVE' WHERE status IS NULL");
        if (rows > 0) log.info("Đã đặt trạng thái ACTIVE cho {} user chưa có trạng thái", rows);
    }

    /**
     * Bảng auth_token cũ lưu token gốc ở cột `token`: băm sang cột `token_hash` (SHA2 của MySQL cho kết quả
     * giống AuthService.hash nên người dùng không bị đăng xuất) rồi bỏ cột cũ, đảm bảo có unique index.
     */
    private void hashAuthTokens() {
        if (columnType("auth_token", "token") != null && columnType("auth_token", "token_hash") != null) {
            int rows = jdbc.update("UPDATE auth_token SET token_hash = SHA2(token, 256)");
            jdbc.execute("ALTER TABLE auth_token DROP COLUMN token");
            log.info("Đã băm {} token đăng nhập và bỏ cột token gốc", rows);
        }
        if (columnType("auth_token", "token_hash") == null) return;
        Integer hasIndex = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'auth_token' AND INDEX_NAME = 'uk_auth_token_hash'",
                Integer.class);
        if (hasIndex != null && hasIndex == 0) {
            // Hibernate không tạo được unique lúc thêm cột vào bảng đang có dữ liệu (các dòng cũ đều rỗng)
            jdbc.execute("ALTER TABLE auth_token ADD CONSTRAINT uk_auth_token_hash UNIQUE (token_hash)");
            log.info("Đã tạo unique index uk_auth_token_hash");
        }
    }

    /**
     * Đổi số thứ tự enum (0, 1, ...) thành tên enum theo đúng thứ tự khai báo.
     * Nhận biết theo DỮ LIỆU (còn giá trị là số) chứ không theo kiểu cột, vì Hibernate có thể
     * đã tự đổi cột sang varchar lúc khởi động (dữ liệu vẫn là '0', '1'...).
     */
    private void enumToString(String table, String column, String... names) {
        String type = columnType(table, column);
        if (type == null) return;
        // Hibernate tạo kèm CHECK (status between 0 and n) cho cột số -> bỏ đi, nếu không sẽ chặn giá trị chữ.
        // MySQL < 8.0.16 không có bảng CHECK_CONSTRAINTS (bản cũ cũng không áp dụng CHECK) -> bỏ qua bước này
        List<String> checks = !hasCheckConstraintsTable() ? List.of() : jdbc.queryForList("""
                SELECT cc.CONSTRAINT_NAME FROM information_schema.CHECK_CONSTRAINTS cc
                JOIN information_schema.TABLE_CONSTRAINTS tc
                  ON tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA AND tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME
                WHERE cc.CONSTRAINT_SCHEMA = DATABASE() AND tc.TABLE_NAME = ?
                  AND cc.CHECK_CLAUSE LIKE ? AND cc.CHECK_CLAUSE LIKE '%between%'""",
                String.class, table, "%`" + column + "`%");
        for (String check : checks) {
            jdbc.execute("ALTER TABLE `" + table + "` DROP CHECK `" + check + "`");
            log.info("Đã bỏ CHECK {} của {}.{}", check, table, column);
        }
        if (List.of("tinyint", "smallint", "int", "bigint").contains(type)) {
            jdbc.execute("ALTER TABLE `" + table + "` MODIFY `" + column + "` varchar(20)");
        }
        // Chỉ đổi các số nằm trong khoảng enum; số lạ (ngoài khoảng) giữ nguyên và cảnh báo,
        // không đoán bừa (tránh vd trạng thái user lạ bị thành NULL rồi bị coi như đang hoạt động)
        StringBuilder sql = new StringBuilder("UPDATE `" + table + "` SET `" + column + "` = CASE `" + column + "`");
        StringBuilder known = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            sql.append(" WHEN '").append(i).append("' THEN '").append(names[i]).append("'");
            known.append(i == 0 ? "" : ",").append("'").append(i).append("'");
        }
        sql.append(" END WHERE `").append(column).append("` IN (").append(known).append(")");
        int rows = jdbc.update(sql.toString());
        if (rows > 0) log.info("Đã chuyển {}.{} từ số thứ tự sang tên enum ({} dòng)", table, column, rows);
        Integer unknown = jdbc.queryForObject("SELECT COUNT(*) FROM `" + table + "` WHERE `" + column
                + "` REGEXP '^[0-9]+$'", Integer.class);
        if (unknown != null && unknown > 0) {
            log.warn("{}.{} còn {} dòng là số ngoài khoảng enum {}, cần sửa tay", table, column, unknown, List.of(names));
        }
    }

    private boolean hasCheckConstraintsTable() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = 'information_schema' AND TABLE_NAME = 'CHECK_CONSTRAINTS'", Integer.class);
        return n != null && n > 0;
    }

    private void toBigint(String table, String column) {
        String type = columnType(table, column);
        if (type == null || !List.of("varchar", "char", "text").contains(type)) return;
        // Client cũ gửi id dạng chuỗi tự do ('', 'null', 'undefined'...): MySQL không đổi được sang số
        // và dừng khởi động -> đặt NULL trước (cuộc trò chuyện đó vốn không dùng được)
        int invalid = jdbc.update("UPDATE `" + table + "` SET `" + column + "` = NULL WHERE `" + column
                + "` IS NOT NULL AND `" + column + "` NOT REGEXP '^[0-9]+$'");
        if (invalid > 0) log.warn("{}.{}: {} dòng không phải số, đã đặt NULL", table, column, invalid);
        jdbc.execute("ALTER TABLE `" + table + "` MODIFY `" + column + "` bigint");
        log.info("Đã chuyển {}.{} sang bigint", table, column);
    }

    // Chuỗi băm BCrypt luôn bắt đầu bằng $2a$ / $2b$ / $2y$ và dài đúng 60 ký tự
    private static boolean isBcrypt(String password) {
        return password.length() == 60
                && (password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$"));
    }

    /** Mật khẩu chưa có dạng BCrypt là chữ thường cũ -> băm (kiểm tra trong Java, đã băm thì không băm lại). */
    private void hashPlainPasswords() {
        if (columnType("user", "password") == null) return;
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id, password FROM `user` WHERE password IS NOT NULL");
        int count = 0;
        for (Map<String, Object> row : rows) {
            String password = (String) row.get("password");
            if (isBcrypt(password)) continue;
            // BCrypt không băm được quá 72 byte (ném lỗi -> app không khởi động được): bỏ qua và cảnh báo
            if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
                log.warn("Mật khẩu của user id={} dài quá 72 byte, không băm được: cần đặt lại mật khẩu", row.get("id"));
                continue;
            }
            jdbc.update("UPDATE `user` SET password = ? WHERE id = ?", passwordEncoder.encode(password), row.get("id"));
            count++;
        }
        if (count > 0) log.info("Đã băm BCrypt {} mật khẩu đang lưu dạng chữ thường", count);
    }

    private String columnType(String table, String column) {
        List<String> types = jdbc.queryForList("""
                SELECT DATA_TYPE FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?""", String.class, table, column);
        return types.isEmpty() ? null : types.get(0).toLowerCase();
    }
}
