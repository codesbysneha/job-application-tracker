package com.sneha.jobapplicationtracker.dto;

import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.StatusChangeSource;

import java.time.LocalDateTime;

public class StatusHistoryResponse {

    private final Long id;
    private final ApplicationStatus fromStatus;
    private final ApplicationStatus toStatus;
    private final LocalDateTime changedAt;
    private final StatusChangeSource source;

    public StatusHistoryResponse(
            Long id,
            ApplicationStatus fromStatus,
            ApplicationStatus toStatus,
            LocalDateTime changedAt,
            StatusChangeSource source
    ) {
        this.id = id;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedAt = changedAt;
        this.source = source;
    }

    public Long getId() {
        return id;
    }

    public ApplicationStatus getFromStatus() {
        return fromStatus;
    }

    public ApplicationStatus getToStatus() {
        return toStatus;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public StatusChangeSource getSource() {
        return source;
    }
}
