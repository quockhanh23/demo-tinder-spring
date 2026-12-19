package com.example.tinder.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/** Báo cáo vi phạm: idUserReport báo cáo idUserReported. */
@Entity
// Index giúp các câu query tìm theo những cột này nhanh hơn
@Table(indexes = {
        @Index(name = "idx_report_reported_status", columnList = "id_user_reported, status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // Server tự điền từ token (CurrentUser), client không cần gửi -> không đặt @NotNull (validate chạy trước khi điền)
    @Column(nullable = false)
    private Long idUserReport;
    @NotNull
    private Long idUserReported;
    @Column(length = 500)
    private String reason;
    // PENDING / RESOLVED / REJECTED
    @Column(length = 20)
    private String status;
    private Date createdAt = new Date();
    private Date updatedAt;
}
