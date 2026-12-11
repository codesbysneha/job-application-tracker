package com.sneha.jobapplicationtracker.dto;

import com.sneha.jobapplicationtracker.enums.InterviewMode;
import com.sneha.jobapplicationtracker.enums.InterviewRound;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;

import java.time.LocalDateTime;

public class InterviewResponse {

    private Long id;
    private Long applicationId;
    private String companyName;
    private String jobTitle;
    private InterviewRound round;
    private InterviewMode mode;
    private LocalDateTime scheduledAt;
    private InterviewStatus status;
    private String notes;

    public InterviewResponse(
            Long id,
            Long applicationId,
            String companyName,
            String jobTitle,
            InterviewRound round,
            InterviewMode mode,
            LocalDateTime scheduledAt,
            InterviewStatus status,
            String notes
    ) {
        this.id = id;
        this.applicationId = applicationId;
        this.companyName = companyName;
        this.jobTitle = jobTitle;
        this.round = round;
        this.mode = mode;
        this.scheduledAt = scheduledAt;
        this.status = status;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public InterviewRound getRound() {
        return round;
    }

    public InterviewMode getMode() {
        return mode;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public InterviewStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }
}