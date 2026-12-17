package com.example.tinder.repositories;

import com.example.tinder.models.LikeUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LikeUserRepository extends JpaRepository<LikeUser, Long> {

    boolean existsByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    void deleteByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);
}
