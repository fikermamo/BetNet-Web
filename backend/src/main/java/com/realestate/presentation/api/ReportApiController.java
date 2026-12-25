package com.realestate.presentation.api;

import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.EngagementDtos.CreateReportRequest;
import com.realestate.presentation.dto.EngagementDtos.ReportView;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.moderation.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportApiController {

    private final ReportService reportService;

    public ReportApiController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReportView>> submitReport(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Report submitted for moderation review",
                        reportService.submitReport(user.getUserId(), request)));
    }
}
