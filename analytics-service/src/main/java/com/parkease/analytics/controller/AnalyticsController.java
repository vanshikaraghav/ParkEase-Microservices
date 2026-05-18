package com.parkease.analytics.controller;

import com.parkease.analytics.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics API", description = "Platform analytics and reporting (ADMIN)")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get platform-wide dashboard stats (ADMIN)",
               security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(analyticsService.getDashboardStats());
    }

    @GetMapping("/manager")
    @Operation(summary = "Get aggregate stats for multiple lots (LOT_MANAGER)",
               security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, Object>> getManagerStats(@RequestParam("lotIds") List<Long> lotIds) {
        return ResponseEntity.ok(analyticsService.getAggregateStats(lotIds));
    }

    @GetMapping("/lots/{lotId}")
    @Operation(summary = "Get stats for a specific lot (ADMIN/LOT_MANAGER)",
               security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, Object>> getLotStats(@PathVariable("lotId") Long lotId) {
        return ResponseEntity.ok(analyticsService.getLotStats(lotId));
    }

    @GetMapping("/lots/top")
    @Operation(summary = "Get top 10 busiest lots",
               security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getTopLots() {
        return ResponseEntity.ok(analyticsService.getTopLots());
    }

    @GetMapping("/revenue/total")
    @Operation(summary = "Get total platform revenue (ADMIN)",
               security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, BigDecimal>> getTotalRevenue() {
        return ResponseEntity.ok(Map.of("totalRevenue", analyticsService.getTotalRevenue()));
    }
}
