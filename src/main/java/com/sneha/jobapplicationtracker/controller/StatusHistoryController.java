package com.sneha.jobapplicationtracker.controller;

import com.sneha.jobapplicationtracker.dto.StatusHistoryResponse;
import com.sneha.jobapplicationtracker.service.StatusHistoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class StatusHistoryController {

    private final StatusHistoryService statusHistoryService;

    public StatusHistoryController(StatusHistoryService statusHistoryService) {
        this.statusHistoryService = statusHistoryService;
    }

    // STATUS TIMELINE, OLDEST FIRST
    @GetMapping("/{id}/history")
    public ResponseEntity<List<StatusHistoryResponse>> getHistory(
            @PathVariable Long id) {
        return ResponseEntity.ok(statusHistoryService.getTimeline(id));
    }
}
