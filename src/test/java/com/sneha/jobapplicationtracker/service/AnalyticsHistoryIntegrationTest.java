package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.AnalyticsResponse;
import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.entity.StatusHistory;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.InterviewMode;
import com.sneha.jobapplicationtracker.enums.InterviewRound;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;
import com.sneha.jobapplicationtracker.enums.StatusChangeSource;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.repository.UserRepository;
import com.sneha.jobapplicationtracker.entity.User;
import com.sneha.jobapplicationtracker.repository.StatusHistoryRepository;
import com.sneha.jobapplicationtracker.support.TestSecurity;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Runs the real analytics queries against H2, because mocks cannot prove that
// the JPQL counts the right applications.
@SpringBootTest
class AnalyticsHistoryIntegrationTest {

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private UserRepository userRepository;

    // Every application below belongs to this user, who is also the logged-in
    // user while the test runs.
    private User owner;

    @Autowired
    private StatusHistoryRepository statusHistoryRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    private final List<Long> createdApplicationIds = new ArrayList<>();

    @BeforeEach
    void setUpOwner() {
        owner = TestSecurity.createUser(userRepository, "owner");
        TestSecurity.loginAs(owner);
    }

    @AfterEach
    void cleanUp() {
        // Deleting an application also deletes its interviews and history.
        createdApplicationIds.forEach(jobApplicationRepository::deleteById);
        jobApplicationRepository.flush();
        userRepository.delete(owner);
        userRepository.flush();
        TestSecurity.logout();
    }

    @Test
    void funnelCountsEachApplicationOnceUsingStatusHistory() {
        // Went Applied -> Interview -> Rejected. Reached interview, no offer.
        JobApplication rejectedAfterInterview =
                application("Rejected after interview", ApplicationStatus.REJECTED);
        history(rejectedAfterInterview, null, ApplicationStatus.APPLIED);
        history(rejectedAfterInterview, ApplicationStatus.APPLIED, ApplicationStatus.INTERVIEW);
        history(rejectedAfterInterview, ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED);

        // Offer later withdrawn. Reached interview AND received an offer.
        JobApplication withdrawnAfterOffer =
                application("Withdrawn after offer", ApplicationStatus.WITHDRAWN);
        history(withdrawnAfterOffer, null, ApplicationStatus.APPLIED);
        history(withdrawnAfterOffer, ApplicationStatus.APPLIED, ApplicationStatus.OFFERED);
        history(withdrawnAfterOffer, ApplicationStatus.OFFERED, ApplicationStatus.WITHDRAWN);

        // Never got past Applied.
        JobApplication stillApplied =
                application("Still applied", ApplicationStatus.APPLIED);
        history(stillApplied, null, ApplicationStatus.APPLIED);

        // Currently in the Interview stage, no history rows at all.
        application("Interview, no history", ApplicationStatus.INTERVIEW);

        // Rejected, with an interview record but no history rows.
        JobApplication rejectedWithInterview =
                application("Rejected with interview", ApplicationStatus.REJECTED);
        interview(rejectedWithInterview, LocalDateTime.now().minusDays(3), InterviewStatus.COMPLETED);

        // Several history rows must never count one application twice.
        history(stillApplied, ApplicationStatus.APPLIED, ApplicationStatus.ASSESSMENT);
        history(stillApplied, ApplicationStatus.ASSESSMENT, ApplicationStatus.APPLIED);

        AnalyticsResponse.Funnel funnel =
                analyticsService.getAnalytics().funnel();

        assertEquals(5, funnel.totalApplications());
        assertEquals(4, funnel.reachedInterviewStage());
        assertEquals(1, funnel.offersReceived());
        assertEquals(80.0, funnel.interviewRate(), 0.001);
        assertEquals(20.0, funnel.offerRate(), 0.001);
    }

    @Test
    void timeToFirstInterviewIgnoresCancelledMissedAndPostponedInterviews() {
        JobApplication application = application(
                "Time to interview",
                ApplicationStatus.INTERVIEW,
                LocalDate.now().minusDays(20)
        );

        // These do not count as the first interview.
        interview(application, LocalDateTime.now().minusDays(18), InterviewStatus.CANCELLED);
        interview(application, LocalDateTime.now().minusDays(17), InterviewStatus.MISSED);
        interview(application, LocalDateTime.now().minusDays(16), InterviewStatus.POSTPONED);

        // This is the first interview that counts: 5 days after applying.
        interview(application, LocalDateTime.now().minusDays(15), InterviewStatus.COMPLETED);

        Double average = analyticsService.getAnalytics()
                .insights()
                .avgDaysToFirstInterview();

        assertEquals(5.0, average, 0.001);
    }

    private JobApplication application(String company, ApplicationStatus status) {
        return application(company, status, LocalDate.now());
    }

    private JobApplication application(
            String company,
            ApplicationStatus status,
            LocalDate appliedDate
    ) {
        JobApplication application = new JobApplication();
        application.setUser(owner);

        application.setCompanyName(company);
        application.setJobTitle("Developer");
        application.setStatus(status);
        application.setAppliedDate(appliedDate);

        JobApplication saved = jobApplicationRepository.saveAndFlush(application);

        createdApplicationIds.add(saved.getId());

        return saved;
    }

    private void history(
            JobApplication application,
            ApplicationStatus from,
            ApplicationStatus to
    ) {
        statusHistoryRepository.saveAndFlush(new StatusHistory(
                application,
                from,
                to,
                LocalDateTime.now(),
                StatusChangeSource.RECORDED
        ));
    }

    private void interview(
            JobApplication application,
            LocalDateTime scheduledAt,
            InterviewStatus status
    ) {
        Interview interview = new Interview();

        interview.setApplication(application);
        interview.setRound(InterviewRound.TECHNICAL);
        interview.setMode(InterviewMode.ONLINE);
        interview.setScheduledAt(scheduledAt);
        interview.setStatus(status);

        interviewRepository.saveAndFlush(interview);
    }
}
