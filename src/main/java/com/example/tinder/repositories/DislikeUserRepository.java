package com.example.tinder.repositories;

import com.example.tinder.models.DislikeUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DislikeUserRepository extends JpaRepository<DislikeUser, Long> {

    boolean existsByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    void deleteByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);
}
