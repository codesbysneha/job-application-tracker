package com.sneha.jobapplicationtracker.controller;

import com.sneha.jobapplicationtracker.dto.InterviewRequest;
import com.sneha.jobapplicationtracker.dto.InterviewResponse;
import com.sneha.jobapplicationtracker.service.InterviewService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @GetMapping
    public List<InterviewResponse> getAllInterviews() {
        return interviewService.getAllInterviews();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewResponse createInterview(
            @Valid @RequestBody InterviewRequest request
    ) {
        return interviewService.createInterview(request);
    }

    @PutMapping("/{id}")
    public InterviewResponse updateInterview(
            @PathVariable Long id,
            @Valid @RequestBody InterviewRequest request
    ) {
        return interviewService.updateInterview(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInterview(@PathVariable Long id) {
        interviewService.deleteInterview(id);
    }
}