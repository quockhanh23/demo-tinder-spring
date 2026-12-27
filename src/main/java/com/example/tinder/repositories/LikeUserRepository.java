package com.example.tinder.repositories;

import com.example.tinder.models.LikeUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LikeUserRepository extends JpaRepository<LikeUser, Long> {

    boolean existsByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    void deleteByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    /** Lượt quẹt gần nhất của idUserAction (dùng cho hoàn tác). */
    Optional<LikeUser> findFirstByIdUserActionOrderByIdDesc(Long idUserAction);

    /** Trong những người đã thả tim cho idUser, id của những người idUser đã thích lại. */
    @Query("SELECT DISTINCT l.idUserAffected FROM LikeUser l WHERE l.idUserAction = :idUser AND EXISTS " +
            "(SELECT 1 FROM DropHeartMessage h WHERE h.idUserDropHeart = l.idUserAffected AND h.idUserReceive = :idUser)")
    List<Long> findLikedBackIds(@Param("idUser") Long idUser);
}
