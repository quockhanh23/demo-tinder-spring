package com.example.tinder.repositories;

import com.example.tinder.dto.ReportInfo;
import com.example.tinder.models.Report;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.Optional;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

    /** Đọc báo cáo và khoá dòng tới hết transaction: 2 admin xử lý cùng lúc thì người sau phải chờ. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Report r WHERE r.id = :id")
    Optional<Report> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT r.idUserReported FROM Report r WHERE r.id = :id")
    Optional<Long> findReportedUserId(@Param("id") Long id);

    long countByStatus(String status);

    boolean existsByIdUserReportAndIdUserReportedAndStatus(Long idUserReport, Long idUserReported, String status);

    /** Danh sách báo cáo cho admin, mới nhất trước. status null = tất cả. */
    @Query("""
            SELECT new com.example.tinder.dto.ReportInfo(r.id, r.idUserReport, u1.username,
                   r.idUserReported, u2.username, r.reason, r.status, r.createdAt)
            FROM Report r, User u1, User u2
            WHERE u1.id = r.idUserReport AND u2.id = r.idUserReported
              AND (:status IS NULL OR r.status = :status)
            ORDER BY r.id DESC
            """)
    Page<ReportInfo> getAllReportPage(Pageable pageable, @Param("status") String status);

    /** Khi khoá 1 user: đóng tất cả báo cáo đang chờ về user đó. */
    @Modifying
    @Query("UPDATE Report r SET r.status = :newStatus, r.updatedAt = :now " +
            "WHERE r.idUserReported = :idUser AND r.status = :oldStatus")
    int updateStatusByReportedUser(@Param("idUser") Long idUser,
                                   @Param("oldStatus") String oldStatus,
                                   @Param("newStatus") String newStatus,
                                   @Param("now") Date now);
}
