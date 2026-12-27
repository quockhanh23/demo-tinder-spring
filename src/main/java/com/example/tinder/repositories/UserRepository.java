package com.example.tinder.repositories;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    String USER_INFO = "SELECT new com.example.tinder.dto.UserInfo(u.id, u.username, u.fullName, u.dateOfBird, " +
            "u.avatar, u.coverImage, u.createdAt, u.updatedAt, u.status, u.gender, " +
            "u.provinceId, u.districtId, u.wardId, u.address, u.educationLevel, u.smoke, u.drinkAlcohol, u.bio) FROM User u ";

    // Các điều kiện dùng chung (u = user đang xét, :idUser = user đang đăng nhập)
    String IS_ACTIVE = " AND (u.status IS NULL OR u.status = :active)";
    String NOT_ADMIN = " AND NOT EXISTS (SELECT 1 FROM User a JOIN a.roles r WHERE a.id = u.id AND r.name = 'ADMIN')";
    String NOT_BLOCKED = " AND NOT EXISTS (SELECT 1 FROM Block b WHERE b.status = :blocked" +
            " AND ((b.idUserAction = :idUser AND b.idUserAffected = u.id)" +
            " OR (b.idUserAction = u.id AND b.idUserAffected = :idUser)))";
    String MATCHED = " EXISTS (SELECT 1 FROM Matches m" +
            " WHERE (m.idUser1 = :idUser AND m.idUser2 = u.id) OR (m.idUser1 = u.id AND m.idUser2 = :idUser))";

    User findByUsername(String username);

    boolean existsByUsername(String username);

    long countByStatus(UserStatus status);

    /**
     * Khoá 2 user tới hết transaction (SELECT ... FOR UPDATE, khoá theo thứ tự id).
     * Dùng để like / unmatch giữa 2 người chạy lần lượt, không chồng lên nhau.
     */
    @Query(value = "SELECT id FROM `user` WHERE id IN (:a, :b) ORDER BY id FOR UPDATE", nativeQuery = true)
    List<Long> lockPair(@Param("a") Long a, @Param("b") Long b);

    @Query(USER_INFO + "WHERE u.id IN :listId ORDER BY u.id")
    Page<UserInfo> findAllByIdIn(Pageable pageable, @Param("listId") Set<Long> listId);

    // searchText phải được escape bằng '!' trước khi truyền vào (xem UserServiceImpl.escapeLike),
    // để '%' / '_' người dùng gõ được tìm đúng ký tự chứ không thành ký tự đại diện.
    // Dùng '!' thay '\' vì '\' trong chuỗi SQL của MySQL lại là ký tự escape -> dễ lỗi cú pháp.
    @Query(USER_INFO + "WHERE u.username LIKE CONCAT('%', :searchText, '%') ESCAPE '!'" +
            " OR u.fullName LIKE CONCAT('%', :searchText, '%') ESCAPE '!' ORDER BY u.id")
    Page<UserInfo> getAllUserPage(Pageable pageable, @Param("searchText") String searchText);

    /**
     * Danh sách gợi ý để quẹt: bỏ chính mình, admin, user bị khoá, user đã like/dislike, đã match,
     * user có quan hệ block 2 chiều. Lọc theo Setting: khoảng ngày sinh (tính từ tuổi), giới tính,
     * học vấn, hút thuốc, rượu bia, cùng tỉnh (tham số null = không lọc).
     */
    @Query(USER_INFO + "WHERE u.id <> :idUser" + IS_ACTIVE +
            NOT_ADMIN +
            " AND (:minDob IS NULL OR u.dateOfBird >= :minDob)" +
            " AND (:maxDob IS NULL OR u.dateOfBird < :maxDob)" +
            " AND (:gender IS NULL OR u.gender = :gender)" +
            " AND (:education IS NULL OR u.educationLevel = :education)" +
            " AND (:smoke IS NULL OR u.smoke = :smoke)" +
            " AND (:drink IS NULL OR u.drinkAlcohol = :drink)" +
            " AND (:provinceId IS NULL OR u.provinceId = :provinceId)" +
            NOT_BLOCKED +
            " AND NOT EXISTS (SELECT 1 FROM LikeUser l WHERE l.idUserAction = :idUser AND l.idUserAffected = u.id)" +
            " AND NOT EXISTS (SELECT 1 FROM DislikeUser d WHERE d.idUserAction = :idUser AND d.idUserAffected = u.id)" +
            " AND NOT" + MATCHED +
            " ORDER BY u.id")
    Page<UserInfo> getAllUserByCondition(Pageable pageable,
                                         @Param("idUser") Long idUser,
                                         @Param("minDob") Date minDob,
                                         @Param("maxDob") Date maxDob,
                                         @Param("gender") String gender,
                                         @Param("education") String education,
                                         @Param("smoke") String smoke,
                                         @Param("drink") String drink,
                                         @Param("provinceId") String provinceId,
                                         @Param("active") UserStatus active,
                                         @Param("blocked") BlockStatus blocked);

    /** Danh sách người đã match với idUser (trừ người bị block, tài khoản bị khoá). */
    @Query(USER_INFO + "WHERE" + MATCHED + IS_ACTIVE + NOT_BLOCKED + " ORDER BY u.id")
    Page<UserInfo> getAllMatchPage(Pageable pageable, @Param("idUser") Long idUser,
                                   @Param("active") UserStatus active, @Param("blocked") BlockStatus blocked);

    /** Danh sách người đã thả tim cho idUser (trừ admin, người bị block, tài khoản bị khoá). */
    @Query(USER_INFO + "WHERE EXISTS (SELECT 1 FROM DropHeartMessage h" +
            " WHERE h.idUserDropHeart = u.id AND h.idUserReceive = :idUser)" +
            NOT_ADMIN + IS_ACTIVE + NOT_BLOCKED + " ORDER BY u.id")
    Page<UserInfo> getAllDropHeartPage(Pageable pageable, @Param("idUser") Long idUser,
                                       @Param("active") UserStatus active, @Param("blocked") BlockStatus blocked);
}
