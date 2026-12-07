package com.sneha.jobapplicationtracker.dto;

import com.sneha.jobapplicationtracker.enums.InterviewMode;
import com.sneha.jobapplicationtracker.enums.InterviewRound;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class InterviewRequest {

    @NotNull(message = "Application ID is required")
    @Positive(message = "Application ID must be positive")
    private Long applicationId;

    @NotNull(message = "Interview round is required")
    private InterviewRound round;

    @NotNull(message = "Interview mode is required")
    private InterviewMode mode;

    @NotNull(message = "Interview date and time are required")
    private LocalDateTime scheduledAt;

    @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
    private String notes;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public InterviewRound getRound() {
        return round;
    }

    public void setRound(InterviewRound round) {
        this.round = round;
    }

    public InterviewMode getMode() {
        return mode;
    }

    public void setMode(InterviewMode mode) {
        this.mode = mode;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}