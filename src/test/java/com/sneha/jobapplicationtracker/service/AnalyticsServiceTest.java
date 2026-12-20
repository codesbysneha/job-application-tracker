
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.AnalyticsResponse;
import com.sneha.jobapplicationtracker.security.CurrentUser;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private JobApplicationRepository applicationRepository;

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private CurrentUser currentUser;

    private static final Long USER_ID = 7L;

    @InjectMocks
    private AnalyticsService service;

    @BeforeEach
    void setUpCurrentUser() {
        lenient().when(currentUser.id()).thenReturn(USER_ID);
    }

    private final LocalDate today = LocalDate.of(2026, 12, 12);

    @Test
    void buildsFunnelDistributionAndInsights() {

        when(applicationRepository.findAppliedDatesFrom(eq(USER_ID), any()))
                .thenReturn(List.of(today));

        when(applicationRepository.countByUserId(USER_ID)).thenReturn(10L);

        when(applicationRepository.countEverReachedStatus(eq(USER_ID), any()))
                .thenReturn(1L);

        when(applicationRepository.countReachedInterviewStage(eq(USER_ID), any()))
                .thenReturn(4L);

        when(applicationRepository.countGroupedByStatus(USER_ID)).thenReturn(List.of(
                new Object[]{ApplicationStatus.APPLIED, 6L},
                new Object[]{ApplicationStatus.INTERVIEW, 3L},
                new Object[]{ApplicationStatus.OFFERED, 1L}
        ));

        when(interviewRepository.countByApplicationUserId(USER_ID)).thenReturn(5L);

        when(interviewRepository.findAppliedDateAndFirstInterview(eq(USER_ID), any()))
                .thenReturn(List.of(
                        new Object[]{
                                LocalDate.of(2026, 12, 1),
                                LocalDateTime.of(2026, 12, 6, 10, 0)
                        },
                        new Object[]{
                                LocalDate.of(2026, 12, 2),
                                LocalDateTime.of(2026, 12, 9, 10, 0)
                        }
                ));

        AnalyticsResponse response = service.buildAnalytics(today);

        assertEquals(8, response.applicationsPerWeek().size());

        assertEquals(
                1,
                response.applicationsPerWeek().get(7).count()
        );

        assertEquals(
                ApplicationStatus.values().length,
                response.statusDistribution().size()
        );

        assertEquals(40.0, response.funnel().interviewRate(), 0.001);

        assertEquals(10.0, response.funnel().offerRate(), 0.001);

        assertEquals(
                6.0,
                response.insights().avgDaysToFirstInterview(),
                0.001
        );

        assertEquals(5L, response.insights().totalInterviews());
    }

    @Test
    void handlesNoDataWithoutErrors() {

        AnalyticsResponse response = service.buildAnalytics(today);

        assertEquals(0.0, response.funnel().interviewRate());

        assertEquals(0.0, response.funnel().offerRate());

        assertNull(response.insights().avgDaysToFirstInterview());

        assertEquals(0L, response.insights().totalInterviews());
    }
}
