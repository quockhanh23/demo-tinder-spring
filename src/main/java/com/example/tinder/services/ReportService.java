package com.example.tinder.services;

import com.example.tinder.dto.ReportInfo;
import com.example.tinder.models.Report;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReportService {

    void createReport(Report report);

    Page<ReportInfo> getAllReportPage(Pageable pageable, String status);

    /** Admin xử lý báo cáo: ban = true -> khoá người bị báo cáo, false -> bỏ qua báo cáo. */
    void handleReport(Long idReport, boolean ban);
}
