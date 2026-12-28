package com.example.tinder.repositories;

import com.example.tinder.models.DislikeUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DislikeUserRepository extends JpaRepository<DislikeUser, Long> {

    boolean existsByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    void deleteByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    /** Xoá 1 lượt quẹt, trả về 0 nếu request khác vừa xoá mất (delete(entity) thì ném lỗi). */
    @Modifying
    @Query("DELETE FROM DislikeUser x WHERE x.id = :id")
    int deleteRow(@Param("id") Long id);

    /** Lượt quẹt gần nhất của idUserAction (dùng cho hoàn tác), không tính dislike sinh ra do bỏ match. */
    @Query("SELECT x FROM DislikeUser x WHERE x.idUserAction = :idUserAction " +
            "AND (x.fromUnmatch IS NULL OR x.fromUnmatch = false) ORDER BY x.id DESC LIMIT 1")
    Optional<DislikeUser> findLastSwipe(@Param("idUserAction") Long idUserAction);
}
