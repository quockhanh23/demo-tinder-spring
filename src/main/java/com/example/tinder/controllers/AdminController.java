package com.example.tinder.controllers;

import com.example.tinder.common.Paging;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.common.UserStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.repositories.MatchesRepository;
import com.example.tinder.repositories.ReportRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.dto.ReportInfo;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.services.ReportService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admins")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final ReportService reportService;
    private final UserRepository userRepository;
    private final MatchesRepository matchesRepository;
    private final ReportRepository reportRepository;

    /** Số liệu tổng quan cho trang admin. */
    @GetMapping("/statistics")
    public Map<String, Long> statistics() {
        userService.checkAdmin(CurrentUser.id());
        return Map.of(
                "totalUsers", userRepository.count(),
                "activeUsers", userRepository.countByStatus(UserStatus.ACTIVE),
                "bannedUsers", userRepository.countByStatus(UserStatus.BANED),
                "totalMatches", matchesRepository.count(),
                "pendingReports", reportRepository.countByStatus(MessageConstants.REPORT_PENDING));
    }

    @GetMapping("/getAllUser")
    public Page<UserInfo> getAllUserPage(
            @RequestParam(defaultValue = "") String searchText,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        userService.checkAdmin(CurrentUser.id());
        return userService.getAllUserPage(Paging.of(page, size), searchText);
    }

    @PutMapping("/action")
    public ResponseEntity<Void> actionsUser(@RequestParam Long idUser,
                                            @RequestParam UserStatus action) {
        userService.checkAdmin(CurrentUser.id());
        if (userService.isAdmin(idUser)) throw new InvalidException("Không thể đổi trạng thái tài khoản admin");
        userService.actionsUser(idUser, action);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/getAllReport")
    public Page<ReportInfo> getAllReport(
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        userService.checkAdmin(CurrentUser.id());
        return reportService.getAllReportPage(Paging.of(page, size), status);
    }

    @PutMapping("/handleReport")
    public ResponseEntity<Void> handleReport( @RequestParam Long idReport,
                                             @RequestParam boolean ban) {
        userService.checkAdmin(CurrentUser.id());
        reportService.handleReport(idReport, ban);
        return ResponseEntity.ok().build();
    }
}
