package com.example.tinder.controllers;

import com.example.tinder.common.UserStatus;
import com.example.tinder.dto.ReportInfo;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.services.ReportService;
import com.example.tinder.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/admins")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final ReportService reportService;

    @GetMapping("/getAllUser")
    public Page<UserInfo> getAllUserPage(
            @RequestParam Long idAdmin,
            @RequestParam(defaultValue = "") String searchText,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        userService.checkAdmin(idAdmin);
        return userService.getAllUserPage(PageRequest.of(page, size), searchText);
    }

    /** Admin đổi trạng thái user: ACTIVE / INACTIVE / BANED / DELETED. */
    @PutMapping("/action")
    public ResponseEntity<Void> actionsUser(@RequestParam Long idAdmin,
                                            @RequestParam Long idUser,
                                            @RequestParam UserStatus action) {
        userService.checkAdmin(idAdmin);
        if (userService.isAdmin(idUser)) throw new InvalidException("Không thể đổi trạng thái tài khoản admin");
        userService.actionsUser(idUser, action);
        return ResponseEntity.ok().build();
    }

    /** Danh sách báo cáo vi phạm. status: PENDING / RESOLVED / REJECTED, để trống = tất cả. */
    @GetMapping("/getAllReport")
    public Page<ReportInfo> getAllReport(
            @RequestParam Long idAdmin,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        userService.checkAdmin(idAdmin);
        return reportService.getAllReportPage(PageRequest.of(page, size), status);
    }

    /** Xử lý báo cáo: ban=true -> khoá người bị báo cáo, ban=false -> bỏ qua báo cáo. */
    @PutMapping("/handleReport")
    public ResponseEntity<Void> handleReport(@RequestParam Long idAdmin,
                                             @RequestParam Long idReport,
                                             @RequestParam boolean ban) {
        userService.checkAdmin(idAdmin);
        reportService.handleReport(idReport, ban);
        return ResponseEntity.ok().build();
    }
}
