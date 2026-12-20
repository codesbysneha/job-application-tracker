package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse;
import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse.LocationStat;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.entity.StatusHistory;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.StatusChangeSource;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Runs the real queries against H2: mocks cannot prove that the JPQL returns
// the right ids.
@SpringBootTest
class MarketAnalyticsIntegrationTest {

    @Autowired
    private MarketAnalyticsService marketAnalyticsService;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private UserRepository userRepository;

    // Every application below belongs to this user, who is also the logged-in
    // user while the test runs.
    private User owner;

    @Autowired
    private StatusHistoryRepository statusHistoryRepository;

    private final List<Long> createdIds = new ArrayList<>();

    @BeforeEach
    void setUpOwner() {
        owner = TestSecurity.createUser(userRepository, "owner");
        TestSecurity.loginAs(owner);
    }

    @AfterEach
    void cleanUp() {
        createdIds.forEach(jobApplicationRepository::deleteById);
        jobApplicationRepository.flush();
        userRepository.delete(owner);
        userRepository.flush();
        TestSecurity.logout();
    }

    @Test
    void countsProgressAndSalaryPerLocationFromTheDatabase() {
        // Hyderabad: one in the Interview stage now, one rejected after an
        // interview (known only from the history).
        save("Hyderabad", "1200000", ApplicationStatus.INTERVIEW);

        JobApplication rejected =
                save("hyderabad, Telangana", "800000", ApplicationStatus.REJECTED);
        history(rejected, ApplicationStatus.APPLIED, ApplicationStatus.INTERVIEW);
        history(rejected, ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED);

        // Pune: still applied, and an offer that was later withdrawn.
        save("Pune", null, ApplicationStatus.APPLIED);

        JobApplication withdrawn =
                save("Pune", "2600000", ApplicationStatus.WITHDRAWN);
        history(withdrawn, ApplicationStatus.APPLIED, ApplicationStatus.OFFERED);
        history(withdrawn, ApplicationStatus.OFFERED, ApplicationStatus.WITHDRAWN);

        // No location at all.
        save(null, "700000", ApplicationStatus.APPLIED);

        MarketAnalyticsResponse result = marketAnalyticsService.getMarketAnalytics();

        assertEquals(5, result.totalApplications());
        assertEquals(1, result.applicationsWithoutLocation());
        assertEquals(2, result.locations().size());

        LocationStat hyderabad = result.locations().get(0);

        assertEquals("Hyderabad", hyderabad.location());
        assertEquals(2, hyderabad.applications());
        assertEquals(2, hyderabad.reachedInterview());
        assertEquals(0, hyderabad.offers());
        assertEquals(2, hyderabad.withSalary());
        assertEquals(0, new BigDecimal("1000000").compareTo(hyderabad.medianSalary()));

        LocationStat pune = result.locations().get(1);

        assertEquals("Pune", pune.location());
        assertEquals(2, pune.applications());
        assertEquals(1, pune.reachedInterview());
        assertEquals(1, pune.offers());
        assertEquals(1, pune.withSalary());
        assertEquals(0, new BigDecimal("2600000").compareTo(pune.medianSalary()));

        assertEquals(4, result.salary().withSalary());
        assertEquals(1, result.salary().withoutSalary());
    }

    private JobApplication save(
            String location,
            String salary,
            ApplicationStatus status
    ) {
        JobApplication application = new JobApplication();
        application.setUser(owner);

        application.setCompanyName("Company");
        application.setJobTitle("Developer");
        application.setLocation(location);
        application.setSalary(salary == null ? null : new BigDecimal(salary));
        application.setStatus(status);
        application.setAppliedDate(LocalDate.now());

        JobApplication saved = jobApplicationRepository.saveAndFlush(application);

        createdIds.add(saved.getId());

        return saved;
    }

    private void history(
            JobApplication application,
            ApplicationStatus from,
            ApplicationStatus to
    ) {
        statusHistoryRepository.saveAndFlush(new StatusHistory(
                application, from, to,
                LocalDateTime.now(), StatusChangeSource.RECORDED
        ));
    }
}
