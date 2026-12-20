
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.JobApplicationRequest;
import com.sneha.jobapplicationtracker.dto.JobApplicationResponse;
import com.sneha.jobapplicationtracker.dto.PageResponse;

import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.exception.BadRequestException;
import com.sneha.jobapplicationtracker.exception.ResourceNotFoundException;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.security.CurrentUser;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@Transactional(readOnly = true)
public class JobApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final StatusHistoryService statusHistoryService;
    private final CurrentUser currentUser;

    public JobApplicationService(
            JobApplicationRepository jobApplicationRepository,
            StatusHistoryService statusHistoryService,
            CurrentUser currentUser
    ) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.statusHistoryService = statusHistoryService;
        this.currentUser = currentUser;
    }

    // CREATE
    @Transactional
    public JobApplicationResponse saveJobApplication(
            JobApplicationRequest request) {

        JobApplication application = toEntity(request);

        JobApplication savedApplication =
                jobApplicationRepository.save(application);

        // First history entry: the status the application started with.
        statusHistoryService.recordChange(
                savedApplication,
                null,
                savedApplication.getStatus()
        );

        return toResponse(savedApplication);
    }

    // READ ALL
    public List<JobApplicationResponse> getAllApplications() {

        return jobApplicationRepository.findAllByUserId(currentUser.id())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // READ ALL WITH PAGINATION AND SORTING
    public PageResponse<JobApplicationResponse> getApplicationsPage(
            Pageable pageable) {

        Page<JobApplicationResponse> page =
                jobApplicationRepository.findAllByUserId(
                                currentUser.id(), pageable
                        )
                        .map(this::toResponse);

        return new PageResponse<>(page);
    }

    // READ BY ID
    public JobApplicationResponse getApplicationById(Long id) {

        return jobApplicationRepository
                .findByIdAndUserId(id, currentUser.id())
                .map(this::toResponse)
                .orElseThrow(() -> notFound(id));
    }

    // UPDATE
    @Transactional
    public JobApplicationResponse updateJobApplication(
            Long id, JobApplicationRequest request) {

        JobApplication application =
                jobApplicationRepository
                        .findByIdAndUserId(id, currentUser.id())
                        .orElseThrow(() -> notFound(id));

        ApplicationStatus previousStatus = application.getStatus();

        copyFields(request, application);

        statusHistoryService.recordChange(
                application,
                previousStatus,
                application.getStatus()
        );

        return toResponse(application);
    }

    // SEARCH BY COMPANY NAME
    public List<JobApplicationResponse> searchApplicationsByCompanyName(
            String companyName) {

        return jobApplicationRepository
                .findByUserIdAndCompanyNameContainingIgnoreCase(
                        currentUser.id(), companyName
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // PAGINATED SEARCH BY COMPANY NAME
    public PageResponse<JobApplicationResponse> searchApplicationsPage(
            String companyName, Pageable pageable) {

        Page<JobApplicationResponse> page =
                jobApplicationRepository
                        .findByUserIdAndCompanyNameContainingIgnoreCase(
                                currentUser.id(), companyName, pageable
                        )
                        .map(this::toResponse);

        return new PageResponse<>(page);
    }

    // FILTER BY STATUS
    public List<JobApplicationResponse> filterApplicationsByStatus(
            ApplicationStatus status) {

        return jobApplicationRepository
                .findByUserIdAndStatus(currentUser.id(), status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // PAGINATED FILTER BY STATUS
    public PageResponse<JobApplicationResponse> filterApplicationsPage(
            ApplicationStatus status, Pageable pageable) {

        Page<JobApplicationResponse> page =
                jobApplicationRepository
                        .findByUserIdAndStatus(currentUser.id(), status, pageable)
                        .map(this::toResponse);

        return new PageResponse<>(page);
    }

    // GET TOTAL APPLICATIONS
    public long getTotalApplications() {
        return jobApplicationRepository.countByUserId(currentUser.id());
    }

    // GET APPLICATION COUNT BY STATUS
    public long getApplicationsCountByStatus(ApplicationStatus status) {
        return jobApplicationRepository
                .countByUserIdAndStatus(currentUser.id(), status);
    }

    // DASHBOARD STATISTICS
    public Map<String, Long> getDashboardStatistics() {

        Map<String, Long> statistics = new LinkedHashMap<>();

        statistics.put("totalApplications", getTotalApplications());

        statistics.put(
                "applied",
                getApplicationsCountByStatus(ApplicationStatus.APPLIED)
        );
        statistics.put(
                "assessment",
                getApplicationsCountByStatus(ApplicationStatus.ASSESSMENT)
        );

        statistics.put(
                "interviews",
                getApplicationsCountByStatus(ApplicationStatus.INTERVIEW)
        );

        statistics.put(
                "offers",
                getApplicationsCountByStatus(ApplicationStatus.OFFERED)
        );

        statistics.put(
                "rejected",
                getApplicationsCountByStatus(ApplicationStatus.REJECTED)
        );

        statistics.put(
                "withdrawn",
                getApplicationsCountByStatus(ApplicationStatus.WITHDRAWN)
        );

        return statistics;
    }

    // DELETE
    @Transactional
    public void deleteApplication(Long id) {

        JobApplication application =
                jobApplicationRepository
                        .findByIdAndUserId(id, currentUser.id())
                        .orElseThrow(() -> notFound(id));

        jobApplicationRepository.delete(application);
    }

    // HELPER: THROW NOT FOUND EXCEPTION
    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException(
                "Application not found with ID: " + id
        );
    }

    // COPY REQUEST FIELDS TO ENTITY
    private void copyFields(
            JobApplicationRequest request,
            JobApplication application) {

        validateFollowUpDate(request);

        application.setCompanyName(request.getCompanyName());
        application.setJobTitle(request.getJobTitle());
        application.setLocation(request.getLocation());
        application.setJobType(request.getJobType());
        application.setStatus(request.getStatus());
        application.setAppliedDate(request.getAppliedDate());
        application.setJobUrl(request.getJobUrl());
        application.setSalary(request.getSalary());
        application.setNotes(request.getNotes());
        application.setFollowUpDate(request.getFollowUpDate());
    }

    // A follow-up cannot come before the application, or be years away.
    private void validateFollowUpDate(JobApplicationRequest request) {

        LocalDate followUpDate = request.getFollowUpDate();

        if (followUpDate == null) {
            return;
        }

        if (request.getAppliedDate() != null
                && followUpDate.isBefore(request.getAppliedDate())) {
            throw new BadRequestException(
                    "Follow-up date cannot be before the applied date."
            );
        }

        if (followUpDate.isAfter(LocalDate.now().plusYears(2))) {
            throw new BadRequestException(
                    "Follow-up date cannot be more than 2 years away."
            );
        }
    }

    // CONVERT REQUEST DTO TO ENTITY
    private JobApplication toEntity(JobApplicationRequest request) {

        JobApplication application = new JobApplication();

        copyFields(request, application);

        // The owner is always the logged-in user, never a value from the request.
        application.setUser(currentUser.reference());

        return application;
    }

    // CONVERT ENTITY TO RESPONSE DTO
    private JobApplicationResponse toResponse(JobApplication application) {

        return new JobApplicationResponse(
                application.getId(),
                application.getCompanyName(),
                application.getJobTitle(),
                application.getLocation(),
                application.getJobType(),
                application.getStatus(),
                application.getAppliedDate(),
                application.getJobUrl(),
                application.getSalary(),
                application.getNotes(),
                application.getFollowUpDate()
        );
    }
}
