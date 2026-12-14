package com.sneha.jobapplicationtracker.dto;

import java.math.BigDecimal;
import java.util.List;

// Location and salary analytics. Salaries are in rupees per year, exactly as
// the user entered them (expected salary, not confirmed offers).
public record MarketAnalyticsResponse(
        long totalApplications,
        long applicationsWithoutLocation,
        List<LocationStat> locations,
        List<SalaryBucket> salaryBuckets,
        SalarySummary salary
) {

    public record LocationStat(
            String location,
            long applications,
            long reachedInterview,
            long offers,
            double interviewRate,
            long withSalary,
            BigDecimal medianSalary // null when no application here has a salary
    ) {}

    public record SalaryBucket(
            String label,
            BigDecimal min,         // inclusive
            BigDecimal max,         // exclusive; null = no upper limit
            long count
    ) {}

    public record SalarySummary(
            long withSalary,
            long withoutSalary,
            BigDecimal min,
            BigDecimal median,
            BigDecimal average,
            BigDecimal max
    ) {}
}
