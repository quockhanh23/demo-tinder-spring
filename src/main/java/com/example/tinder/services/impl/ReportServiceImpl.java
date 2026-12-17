package com.example.tinder.services.impl;

import com.example.tinder.common.UserStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.dto.ReportInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Report;
import com.example.tinder.repositories.ReportRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.services.ReportService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    @Override
    public void createReport(Report report) {
        if (Objects.equals(report.getIdUserReport(), report.getIdUserReported())) {
            throw new InvalidException("Không thể tự báo cáo chính mình");
        }
        if (!userRepository.existsById(report.getIdUserReport()) || !userRepository.existsById(report.getIdUserReported())) {
            throw new InvalidException("User không tồn tại");
        }
        if (StringUtils.isBlank(report.getReason()) || report.getReason().length() > 500) {
            throw new InvalidException("Lý do không được trống và tối đa 500 ký tự");
        }
        // Đã có báo cáo đang chờ xử lý thì không gửi trùng
        if (reportRepository.existsByIdUserReportAndIdUserReportedAndStatus(
                report.getIdUserReport(), report.getIdUserReported(), MessageConstants.REPORT_PENDING)) {
            throw new InvalidException("Bạn đã báo cáo người này, đang chờ admin xử lý");
        }
        report.setId(null);
        report.setStatus(MessageConstants.REPORT_PENDING);
        report.setCreatedAt(new Date());
        reportRepository.save(report);
    }

    @Override
    public Page<ReportInfo> getAllReportPage(Pageable pageable, String status) {
        return reportRepository.getAllReportPage(pageable, StringUtils.trimToNull(status));
    }

    @Override
    @Transactional
    public void handleReport(Long idReport, boolean ban) {
        Report report = reportRepository.findById(idReport)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
        if (!MessageConstants.REPORT_PENDING.equals(report.getStatus())) {
            throw new InvalidException("Báo cáo này đã được xử lý");
        }
        if (ban) {
            if (userService.isAdmin(report.getIdUserReported())) {
                throw new InvalidException("Không thể khoá tài khoản admin");
            }
            // Khoá tài khoản + đóng mọi báo cáo đang chờ về người này
            userService.actionsUser(report.getIdUserReported(), UserStatus.BANED);
            reportRepository.updateStatusByReportedUser(report.getIdUserReported(),
                    MessageConstants.REPORT_PENDING, MessageConstants.REPORT_RESOLVED, new Date());
        } else {
            report.setStatus(MessageConstants.REPORT_REJECTED);
            report.setUpdatedAt(new Date());
            reportRepository.save(report);
        }
    }
}
