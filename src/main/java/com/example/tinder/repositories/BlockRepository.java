package com.example.tinder.repositories;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.models.Block;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BlockRepository extends JpaRepository<Block, Long> {

    List<Block> getAllByIdUserActionAndStatus(Long idUser, BlockStatus status);

    Optional<Block> findFirstByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    /** Giữa 2 user có ai đang block ai không. */
    @Query("SELECT COUNT(b) > 0 FROM Block b WHERE b.status = :status " +
            "AND ((b.idUserAction = :a AND b.idUserAffected = :b) OR (b.idUserAction = :b AND b.idUserAffected = :a))")
    boolean existsBlockBetween(@Param("a") Long a, @Param("b") Long b, @Param("status") BlockStatus status);
}
