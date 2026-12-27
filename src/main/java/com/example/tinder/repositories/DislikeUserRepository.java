package com.example.tinder.repositories;

import com.example.tinder.models.DislikeUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DislikeUserRepository extends JpaRepository<DislikeUser, Long> {

    boolean existsByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    void deleteByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    /** Lượt quẹt gần nhất của idUserAction (dùng cho hoàn tác). */
    Optional<DislikeUser> findFirstByIdUserActionOrderByIdDesc(Long idUserAction);
}
