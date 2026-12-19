package com.example.tinder.controllers;

import com.example.tinder.security.CurrentUser;

import com.example.tinder.models.Report;
import com.example.tinder.services.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/addNewReport")
    public ResponseEntity<Void> addNewReport(@Valid @RequestBody Report report) {
        report.setIdUserReport(CurrentUser.id());
        reportService.createReport(report);
        return ResponseEntity.ok().build();
    }
}
