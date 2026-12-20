package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.StatusHistoryResponse;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.entity.StatusHistory;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.StatusChangeSource;
import com.sneha.jobapplicationtracker.exception.ResourceNotFoundException;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.repository.StatusHistoryRepository;
import com.sneha.jobapplicationtracker.security.CurrentUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StatusHistoryService {

    private final StatusHistoryRepository statusHistoryRepository;
    private final JobApplicationRepository jobApplicationRepository;

    private final CurrentUser currentUser;

    public StatusHistoryService(
            StatusHistoryRepository statusHistoryRepository,
            JobApplicationRepository jobApplicationRepository,
            CurrentUser currentUser
    ) {
        this.statusHistoryRepository = statusHistoryRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.currentUser = currentUser;
    }

    // Records a status change. It joins the caller's transaction, so the
    // history row is saved or rolled back together with the status itself.
    // Nothing is recorded when the status did not actually change.
    @Transactional
    public void recordChange(
            JobApplication application,
            ApplicationStatus from,
            ApplicationStatus to
    ) {
        if (to == null || to == from) {
            return;
        }

        statusHistoryRepository.save(new StatusHistory(
                application,
                from,
                to,
                LocalDateTime.now(),
                StatusChangeSource.RECORDED
        ));
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getTimeline(Long applicationId) {
        // Another user's application looks exactly like a missing one.
        if (!jobApplicationRepository.existsByIdAndUserId(
                applicationId, currentUser.id()
        )) {
            throw new ResourceNotFoundException(
                    "Application not found with ID: " + applicationId
            );
        }

        return statusHistoryRepository
                .findByApplicationIdOrderByChangedAtAscIdAsc(applicationId)
                .stream()
                .map(entry -> new StatusHistoryResponse(
                        entry.getId(),
                        entry.getFromStatus(),
                        entry.getToStatus(),
                        entry.getChangedAt(),
                        entry.getSource()
                ))
                .toList();
    }
}
