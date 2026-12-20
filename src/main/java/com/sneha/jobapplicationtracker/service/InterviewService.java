
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.InterviewRequest;
import com.sneha.jobapplicationtracker.dto.InterviewResponse;
import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;
import com.sneha.jobapplicationtracker.exception.BadRequestException;
import com.sneha.jobapplicationtracker.exception.ResourceNotFoundException;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.security.CurrentUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final StatusHistoryService statusHistoryService;

    private final CurrentUser currentUser;

    public InterviewService(
            InterviewRepository interviewRepository,
            JobApplicationRepository jobApplicationRepository,
            StatusHistoryService statusHistoryService,
            CurrentUser currentUser
    ) {
        this.interviewRepository = interviewRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.statusHistoryService = statusHistoryService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getAllInterviews() {
        return interviewRepository
                .findAllByApplicationUserIdOrderByScheduledAtAsc(currentUser.id())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public InterviewResponse createInterview(InterviewRequest request) {
        validateScheduledAt(request.getScheduledAt());

        JobApplication application = findApplication(request.getApplicationId());

        markInterviewStage(application);

        Interview interview = new Interview();
        interview.setApplication(application);
        interview.setRound(request.getRound());
        interview.setMode(request.getMode());
        interview.setScheduledAt(request.getScheduledAt());
        interview.setNotes(request.getNotes());
        // New interviews always begin as Scheduled; clients cannot override this.
        interview.setStatus(InterviewStatus.SCHEDULED);

        return mapToResponse(interviewRepository.save(interview));
    }

    @Transactional
    public InterviewResponse updateInterview(
            Long id,
            InterviewRequest request
    ) {
        validateScheduledAt(request.getScheduledAt());

        Interview interview = findInterview(id);

        JobApplication currentApplication = interview.getApplication();

        if (!currentApplication.getId().equals(request.getApplicationId())) {
            JobApplication newApplication =
                    findApplication(request.getApplicationId());

            markInterviewStage(newApplication);

            interview.setApplication(newApplication);
        }

        interview.setRound(request.getRound());
        interview.setMode(request.getMode());
        interview.setScheduledAt(request.getScheduledAt());
        interview.setNotes(request.getNotes());

        // Status is editable independently of the linked application.
        // A missing status keeps the existing value for older API clients.
        if (request.getStatus() != null) {
            interview.setStatus(request.getStatus());
        }

        return mapToResponse(interviewRepository.save(interview));
    }

    @Transactional
    public void deleteInterview(Long id) {
        Interview interview = findInterview(id);
        interviewRepository.delete(interview);
    }


    private void markInterviewStage(JobApplication application) {

        ApplicationStatus currentStatus = application.getStatus();

        if (currentStatus == ApplicationStatus.OFFERED) {
            throw new BadRequestException(
                    "Cannot schedule an interview for an offered application."
            );
        }

        if (currentStatus == ApplicationStatus.REJECTED) {
            throw new BadRequestException(
                    "Cannot schedule an interview for a rejected application."
            );
        }

        if (currentStatus == ApplicationStatus.WITHDRAWN) {
            throw new BadRequestException(
                    "Cannot schedule an interview for a withdrawn application."
            );
        }

        if (currentStatus == ApplicationStatus.APPLIED
                || currentStatus == ApplicationStatus.ASSESSMENT) {
            application.setStatus(ApplicationStatus.INTERVIEW);

            statusHistoryService.recordChange(
                    application,
                    currentStatus,
                    ApplicationStatus.INTERVIEW
            );
        }
    }


    private void validateScheduledAt(LocalDateTime scheduledAt) {
        LocalDate today = LocalDate.now();

        LocalDateTime earliestAllowed =
                today.minusYears(1).atStartOfDay();

        LocalDateTime latestAllowed =
                today.plusYears(5).atTime(LocalTime.MAX);

        if (scheduledAt.isBefore(earliestAllowed)
                || scheduledAt.isAfter(latestAllowed)) {
            throw new BadRequestException(
                    "Interview date must be within the past year and next five years."
            );
        }
    }

    private Interview findInterview(Long id) {
        return interviewRepository
                .findByIdAndApplicationUserId(id, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Interview not found with ID: " + id
                ));
    }

    private JobApplication findApplication(Long applicationId) {
        return jobApplicationRepository
                .findByIdAndUserId(applicationId, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Job application not found with ID: " + applicationId
                ));
    }

    private InterviewResponse mapToResponse(Interview interview) {
        JobApplication application = interview.getApplication();

        return new InterviewResponse(
                interview.getId(),
                application.getId(),
                application.getCompanyName(),
                application.getJobTitle(),
                interview.getRound(),
                interview.getMode(),
                interview.getScheduledAt(),
                interview.getStatus(),
                interview.getNotes()
        );
    }
}
