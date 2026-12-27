package com.example.tinder.repositories;

import com.example.tinder.models.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Optional;

@Repository
public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    Optional<AuthToken> findByTokenHash(String tokenHash);

    @Modifying
    @Transactional
    @Query("DELETE FROM AuthToken t WHERE t.tokenHash = :tokenHash")
    int deleteByTokenHash(@Param("tokenHash") String tokenHash);

    /** Ghi lại lần cuối token được dùng. */
    @Modifying
    @Transactional
    @Query("UPDATE AuthToken t SET t.lastUsedAt = :now WHERE t.id = :id")
    int touch(@Param("id") Long id, @Param("now") Date now);

    /** Đăng xuất user khỏi mọi thiết bị (dùng khi bị khoá / xoá tài khoản). */
    @Modifying
    @Transactional
    @Query("DELETE FROM AuthToken t WHERE t.idUser = :idUser")
    int deleteByIdUser(@Param("idUser") Long idUser);

    /** Huỷ mọi phiên của idUser trừ token đang dùng (dùng khi đổi mật khẩu). */
    @Modifying
    @Transactional
    @Query("DELETE FROM AuthToken t WHERE t.idUser = :idUser AND t.tokenHash <> :keepHash")
    int deleteOtherTokens(@Param("idUser") Long idUser, @Param("keepHash") String keepHash);

    /** Xoá token hết hạn: không dùng từ trước idleCutoff, hoặc tạo từ trước maxCutoff. */
    @Modifying
    @Transactional
    @Query("DELETE FROM AuthToken t WHERE COALESCE(t.lastUsedAt, t.createdAt) < :idleCutoff OR t.createdAt < :maxCutoff")
    int deleteExpired(@Param("idleCutoff") Date idleCutoff, @Param("maxCutoff") Date maxCutoff);
}
