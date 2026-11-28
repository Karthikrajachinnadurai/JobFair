package com.megajobfair.admin;

import com.megajobfair.admin.dto.DashboardResponse;
import com.megajobfair.common.PageResponse;
import com.megajobfair.shared.ChangeView;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/** Admin: dashboard, change log, exports. Requires role ADMIN. */
@RestController
@RequestMapping("/api/admin")
public class AdminReportController {

    private final AdminReportService reportService;

    public AdminReportController(AdminReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return reportService.dashboard();
    }

    /** Help desk replacements, newest first. */
    @GetMapping("/changes")
    public PageResponse<ChangeView> changes(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "50") int size) {
        return reportService.changes(page, size);
    }

    /** ?type=registrations (default) | companies | eligibility. Downloads a CSV file. */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "registrations") String type) {
        String csv = reportService.exportCsv(type);
        // UTF-8 BOM so Excel shows special characters correctly
        byte[] body = ("﻿" + csv).getBytes(StandardCharsets.UTF_8);
        String filename = "megajobfair-" + type.toLowerCase() + "-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }
}
