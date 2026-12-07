
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.InterviewRequest;
import com.sneha.jobapplicationtracker.dto.InterviewResponse;
import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final JobApplicationRepository jobApplicationRepository;

    public InterviewService(
            InterviewRepository interviewRepository,
            JobApplicationRepository jobApplicationRepository
    ) {
        this.interviewRepository = interviewRepository;
        this.jobApplicationRepository = jobApplicationRepository;
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getAllInterviews() {
        return interviewRepository.findAllByOrderByScheduledAtAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public InterviewResponse createInterview(InterviewRequest request) {
        JobApplication application = findApplication(request.getApplicationId());

        Interview interview = new Interview();
        interview.setApplication(application);
        interview.setRound(request.getRound());
        interview.setMode(request.getMode());
        interview.setScheduledAt(request.getScheduledAt());
        interview.setNotes(request.getNotes());

        return mapToResponse(interviewRepository.save(interview));
    }

    @Transactional
    public InterviewResponse updateInterview(
            Long id,
            InterviewRequest request
    ) {
        Interview interview = findInterview(id);
        JobApplication application = findApplication(request.getApplicationId());

        interview.setApplication(application);
        interview.setRound(request.getRound());
        interview.setMode(request.getMode());
        interview.setScheduledAt(request.getScheduledAt());
        interview.setNotes(request.getNotes());

        return mapToResponse(interviewRepository.save(interview));
    }

    @Transactional
    public void deleteInterview(Long id) {
        Interview interview = findInterview(id);
        interviewRepository.delete(interview);
    }

    private Interview findInterview(Long id) {
        return interviewRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Interview not found with ID: " + id
                ));
    }

    private JobApplication findApplication(Long applicationId) {
        return jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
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
                interview.getNotes()
        );
    }
}
