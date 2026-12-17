package com.example.tinder.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/** Báo cáo vi phạm kèm username 2 bên, dùng cho màn hình admin. */
@Getter
@Setter
@AllArgsConstructor
public class ReportInfo {
    private Long id;
    private Long idUserReport;
    private String reportUsername;
    private Long idUserReported;
    private String reportedUsername;
    private String reason;
    private String status;
    private Date createdAt;
}
