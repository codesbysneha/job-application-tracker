
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.InterviewRequest;
import com.sneha.jobapplicationtracker.dto.InterviewResponse;
import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.InterviewMode;
import com.sneha.jobapplicationtracker.enums.InterviewRound;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.repository.UserRepository;
import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.repository.StatusHistoryRepository;
import com.sneha.jobapplicationtracker.entity.StatusHistory;
import com.sneha.jobapplicationtracker.support.TestSecurity;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class InterviewStatusRollbackTest {

    @Autowired
    private InterviewService interviewService;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private UserRepository userRepository;

    // Every application below belongs to this user, who is also the logged-in
    // user while the test runs.
    private User owner;

    @Autowired
    private StatusHistoryRepository statusHistoryRepository;

    @MockitoSpyBean
    private InterviewRepository interviewRepository;

    private Long createdApplicationId;

    @BeforeEach
    void setUpOwner() {
        owner = TestSecurity.createUser(userRepository, "owner");
        TestSecurity.loginAs(owner);
    }

    @AfterEach
    void cleanUp() {
        if (createdApplicationId != null) {
            jobApplicationRepository.deleteById(createdApplicationId);
            jobApplicationRepository.flush();
        }

        userRepository.delete(owner);
        userRepository.flush();
        TestSecurity.logout();
    }

    @Test
    void createInterviewUpdatesApplicationStatusInDatabase() {
        JobApplication application = createApplication();

        InterviewRequest request = createRequest(application.getId());

        var createdInterview = interviewService.createInterview(request);

        assertEquals(InterviewStatus.SCHEDULED, createdInterview.getStatus());

        JobApplication savedApplication = jobApplicationRepository
                .findById(application.getId())
                .orElseThrow();

        assertEquals(ApplicationStatus.INTERVIEW, savedApplication.getStatus());
        assertEquals(1, interviewRepository.count());
        assertEquals(
                InterviewStatus.SCHEDULED,
                interviewRepository.findAll().get(0).getStatus()
        );

        // The status change was written to the history in the same transaction.
        List<StatusHistory> history = statusHistoryRepository
                .findByApplicationIdOrderByChangedAtAscIdAsc(
                        application.getId()
                );

        assertEquals(1, history.size());
        assertEquals(ApplicationStatus.APPLIED, history.get(0).getFromStatus());
        assertEquals(ApplicationStatus.INTERVIEW, history.get(0).getToStatus());
    }

    @Test
    void updatingInterviewStatusPersistsWithoutChangingApplicationStatus() {
        JobApplication application = createApplication();
        InterviewResponse created = interviewService.createInterview(
                createRequest(application.getId())
        );

        InterviewRequest updateRequest = createRequest(application.getId());
        updateRequest.setStatus(InterviewStatus.COMPLETED);

        interviewService.updateInterview(created.getId(), updateRequest);

        Interview savedInterview = interviewRepository
                .findById(created.getId())
                .orElseThrow();

        JobApplication savedApplication = jobApplicationRepository
                .findById(application.getId())
                .orElseThrow();

        assertEquals(InterviewStatus.COMPLETED, savedInterview.getStatus());
        assertEquals(ApplicationStatus.INTERVIEW, savedApplication.getStatus());
    }

    @Test
    void createInterviewFailureRollsBackApplicationStatus() {
        JobApplication application = createApplication();

        InterviewRequest request = createRequest(application.getId());

        doThrow(new IllegalStateException("Simulated interview save failure"))
                .when(interviewRepository)
                .save(any(Interview.class));

        assertThrows(
                IllegalStateException.class,
                () -> interviewService.createInterview(request)
        );

        JobApplication savedApplication = jobApplicationRepository
                .findById(application.getId())
                .orElseThrow();

        assertEquals(ApplicationStatus.APPLIED, savedApplication.getStatus());
        assertEquals(0, interviewRepository.count());

        // The history row is rolled back together with the status.
        assertTrue(statusHistoryRepository
                .findByApplicationIdOrderByChangedAtAscIdAsc(
                        application.getId()
                ).isEmpty());
    }

    private JobApplication createApplication() {
        JobApplication application = new JobApplication();
        application.setUser(owner);

        application.setCompanyName("Rollback Test Company");
        application.setJobTitle("Backend Developer");
        application.setStatus(ApplicationStatus.APPLIED);
        application.setAppliedDate(LocalDate.now());

        JobApplication savedApplication =
                jobApplicationRepository.saveAndFlush(application);

        createdApplicationId = savedApplication.getId();

        return savedApplication;
    }

    private InterviewRequest createRequest(Long applicationId) {
        InterviewRequest request = new InterviewRequest();

        request.setApplicationId(applicationId);
        request.setRound(InterviewRound.TECHNICAL);
        request.setMode(InterviewMode.ONLINE);
        request.setScheduledAt(LocalDateTime.now().plusDays(7));
        request.setNotes("Rollback integration test");

        return request;
    }
}
