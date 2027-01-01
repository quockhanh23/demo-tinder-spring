package com.example.tinder.repositories;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.models.Block;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface BlockRepository extends JpaRepository<Block, Long> {

    boolean existsByIdUserActionAndIdUserAffected(Long idUserAction, Long idUserAffected);

    boolean existsByIdUserActionAndIdUserAffectedAndStatus(Long idUserAction, Long idUserAffected, BlockStatus status);

    List<Block> getAllByIdUserActionAndStatus(Long idUser, BlockStatus status);

    /**
     * Đổi trạng thái MỌI bản ghi block idUserAction -> idUserAffected (dữ liệu cũ có thể bị trùng
     * do bấm block 2 lần cùng lúc; chỉ sửa 1 bản ghi thì bản còn lại vẫn chặn). Trả về số dòng đã sửa.
     */
    @Modifying
    @Query("UPDATE Block b SET b.status = :status, b.updatedAt = :now " +
            "WHERE b.idUserAction = :idUserAction AND b.idUserAffected = :idUserAffected")
    int updateStatus(@Param("idUserAction") Long idUserAction, @Param("idUserAffected") Long idUserAffected,
                     @Param("status") BlockStatus status, @Param("now") Date now);

    /** Giữa 2 user có ai đang block ai không. */
    @Query("SELECT COUNT(b) > 0 FROM Block b WHERE b.status = :status " +
            "AND ((b.idUserAction = :a AND b.idUserAffected = :b) OR (b.idUserAction = :b AND b.idUserAffected = :a))")
    boolean existsBlockBetween(@Param("a") Long a, @Param("b") Long b, @Param("status") BlockStatus status);
}
