package com.sneha.jobapplicationtracker.dto;

import java.time.LocalDate;
import java.util.List;

public record AnalyticsResponse(
        List<WeeklyCount> applicationsPerWeek,
        List<StatusCount> statusDistribution,
        Funnel funnel,
        Insights insights
) {
    public record WeeklyCount(LocalDate weekStart, long count) {}

    public record StatusCount(String status, long count) {}

    public record Funnel(
            long totalApplications,
            long reachedInterviewStage,
            long offersReceived,
            double interviewRate,
            double offerRate
    ) {}

    public record Insights(
            Double avgDaysToFirstInterview, // null when there are no interviews yet
            long totalInterviews
    ) {}
}