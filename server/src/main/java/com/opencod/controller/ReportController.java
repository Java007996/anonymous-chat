package com.opencod.controller;

import com.opencod.model.dto.Result;
import com.opencod.service.AuthService;
import com.opencod.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/report")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private AuthService authService;

    @PostMapping
    public Result<Void> createReport(@RequestBody ReportRequest request, HttpServletRequest httpRequest) {
        Long reporterId = getUserIdFromRequest(httpRequest);
        reportService.createReport(reporterId, request.getReportedId(), request.getSessionId(), request.getReason());
        return Result.success();
    }

    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return authService.getUserIdFromToken(token);
        }
        return null;
    }

    public static class ReportRequest {
        private Long reportedId;
        private Long sessionId;
        private String reason;

        public Long getReportedId() { return reportedId; }
        public void setReportedId(Long reportedId) { this.reportedId = reportedId; }
        public Long getSessionId() { return sessionId; }
        public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
