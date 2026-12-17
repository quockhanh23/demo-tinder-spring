package com.example.tinder.controllers;

import com.example.tinder.models.Report;
import com.example.tinder.services.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /** User báo cáo vi phạm. Body: {"idUserReport":1, "idUserReported":2, "reason":"..."} */
    @PostMapping("/addNewReport")
    public ResponseEntity<Void> addNewReport(@Valid @RequestBody Report report) {
        reportService.createReport(report);
        return ResponseEntity.ok().build();
    }
}
