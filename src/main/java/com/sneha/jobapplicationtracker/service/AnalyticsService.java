
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.AnalyticsResponse;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.security.CurrentUser;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private static final int WEEKS = 8;

    // An interview that was cancelled, missed or moved to another date is not
    // the applicant's first interview.
    private static final List<InterviewStatus> NOT_A_FIRST_INTERVIEW = List.of(
            InterviewStatus.CANCELLED,
            InterviewStatus.MISSED,
            InterviewStatus.POSTPONED
    );

    private final JobApplicationRepository applicationRepository;
    private final InterviewRepository interviewRepository;
    private final CurrentUser currentUser;

    public AnalyticsService(
            JobApplicationRepository applicationRepository,
            InterviewRepository interviewRepository,
            CurrentUser currentUser
    ) {
        this.applicationRepository = applicationRepository;
        this.interviewRepository = interviewRepository;
        this.currentUser = currentUser;
    }

    public AnalyticsResponse getAnalytics() {
        return buildAnalytics(LocalDate.now());
    }

    AnalyticsResponse buildAnalytics(LocalDate today) {
        // Every number below is calculated from this user's data only.
        Long userId = currentUser.id();

        return new AnalyticsResponse(
                buildWeeklyCounts(userId, today),
                buildStatusDistribution(userId),
                buildFunnel(userId),
                buildInsights(userId, today)
        );
    }

    private List<AnalyticsResponse.WeeklyCount> buildWeeklyCounts(
            Long userId,
            LocalDate today
    ) {
        LocalDate currentWeekStart = today.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        );
        LocalDate firstWeekStart = currentWeekStart.minusWeeks(WEEKS - 1);

        List<LocalDate> appliedDates =
                applicationRepository.findAppliedDatesFrom(userId, firstWeekStart);

        Map<LocalDate, Long> weeklyCounts = new HashMap<>();

        for (LocalDate appliedDate : appliedDates) {
            LocalDate weekStart = appliedDate.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
            );
            weeklyCounts.merge(weekStart, 1L, Long::sum);
        }

        List<AnalyticsResponse.WeeklyCount> result = new ArrayList<>();

        for (int i = 0; i < WEEKS; i++) {
            LocalDate weekStart = firstWeekStart.plusWeeks(i);
            result.add(new AnalyticsResponse.WeeklyCount(
                    weekStart,
                    weeklyCounts.getOrDefault(weekStart, 0L)
            ));
        }

        return result;
    }

    private List<AnalyticsResponse.StatusCount> buildStatusDistribution(
            Long userId
    ) {
        Map<ApplicationStatus, Long> counts =
                new EnumMap<>(ApplicationStatus.class);

        for (Object[] row : applicationRepository.countGroupedByStatus(userId)) {
            counts.put((ApplicationStatus) row[0], (Long) row[1]);
        }

        // Every status, in enum order, including zero counts.
        List<AnalyticsResponse.StatusCount> result = new ArrayList<>();

        for (ApplicationStatus status : ApplicationStatus.values()) {
            result.add(new AnalyticsResponse.StatusCount(
                    status.getDisplayName(),
                    counts.getOrDefault(status, 0L)
            ));
        }

        return result;
    }

    private AnalyticsResponse.Funnel buildFunnel(Long userId) {
        long total = applicationRepository.countByUserId(userId);

        // Offers received = currently Offered, or the status history shows an
        // offer at some point (for example, an offer that was later withdrawn).
        long offers = applicationRepository.countEverReachedStatus(
                userId,
                List.of(ApplicationStatus.OFFERED)
        );

        // Reached interview = has any interview record, is currently
        // Interview/Offered, or the status history shows Interview/Offered at
        // some point. Each application is counted once, so an application
        // that went Interview -> Rejected still counts.
        long reachedInterview = applicationRepository.countReachedInterviewStage(
                userId,
                List.of(
                        ApplicationStatus.INTERVIEW,
                        ApplicationStatus.OFFERED
                )
        );

        double interviewRate = total == 0
                ? 0.0 : (double) reachedInterview / total * 100;

        double offerRate = total == 0
                ? 0.0 : (double) offers / total * 100;

        return new AnalyticsResponse.Funnel(
                total, reachedInterview, offers, interviewRate, offerRate
        );
    }

    private AnalyticsResponse.Insights buildInsights(
            Long userId,
            LocalDate today
    ) {
        return new AnalyticsResponse.Insights(
                averageDaysToFirstInterview(userId, today),
                interviewRepository.countByApplicationUserId(userId)
        );
    }

    private Double averageDaysToFirstInterview(Long userId, LocalDate today) {
        long totalDays = 0;
        int counted = 0;

        for (Object[] row : interviewRepository.findAppliedDateAndFirstInterview(
                userId,
                NOT_A_FIRST_INTERVIEW
        )) {
            LocalDate applied = (LocalDate) row[0];
            LocalDate firstInterview =
                    ((LocalDateTime) row[1]).toLocalDate();

            long days = ChronoUnit.DAYS.between(applied, firstInterview);

            // Count only valid interviews that have already happened.
            if (days >= 0 && !firstInterview.isAfter(today)) {
                totalDays += days;
                counted++;
            }
        }

        return counted == 0 ? null : (double) totalDays / counted;
    }
}
