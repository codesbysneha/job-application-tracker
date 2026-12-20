package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse;
import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse.LocationStat;
import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse.SalaryBucket;
import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse.SalarySummary;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.security.CurrentUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class MarketAnalyticsService {

    static final int MAX_LOCATIONS = 8;
    static final String OTHER_LOCATIONS = "Other locations";

    // Different names for the same city.
    private static final Map<String, String> CITY_ALIASES = Map.of(
            "bangalore", "Bengaluru",
            "bengaluru", "Bengaluru",
            "gurgaon", "Gurugram",
            "gurugram", "Gurugram",
            "bombay", "Mumbai",
            "madras", "Chennai",
            "calcutta", "Kolkata"
    );

    private record SalaryRange(String label, long min, Long max) {}

    // Rupees per year; the minimum is inclusive and the maximum exclusive.
    private static final List<SalaryRange> SALARY_RANGES = List.of(
            new SalaryRange("Under 5 LPA", 0, 500_000L),
            new SalaryRange("5 to 10 LPA", 500_000, 1_000_000L),
            new SalaryRange("10 to 15 LPA", 1_000_000, 1_500_000L),
            new SalaryRange("15 to 25 LPA", 1_500_000, 2_500_000L),
            new SalaryRange("25 LPA and above", 2_500_000, null)
    );

    private record Item(long id, BigDecimal salary) {}

    // All applications that share one (normalised) location.
    private static class Group {
        private final String fixedLabel;
        private final Map<String, Integer> spellings = new LinkedHashMap<>();
        private final List<Item> items = new ArrayList<>();

        Group(String fixedLabel) {
            this.fixedLabel = fixedLabel;
        }

        void add(String spelling, Item item) {
            spellings.merge(spelling, 1, Integer::sum);
            items.add(item);
        }

        // The spelling used most often; the first one wins a tie.
        String label() {
            if (fixedLabel != null) {
                return fixedLabel;
            }

            String best = null;
            int bestCount = 0;

            for (Map.Entry<String, Integer> entry : spellings.entrySet()) {
                if (entry.getValue() > bestCount) {
                    best = entry.getKey();
                    bestCount = entry.getValue();
                }
            }

            return best;
        }
    }

    private final JobApplicationRepository applicationRepository;
    private final CurrentUser currentUser;

    public MarketAnalyticsService(
            JobApplicationRepository applicationRepository,
            CurrentUser currentUser
    ) {
        this.applicationRepository = applicationRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public MarketAnalyticsResponse getMarketAnalytics() {

        Long userId = currentUser.id();

        List<Object[]> rows = applicationRepository.findIdLocationAndSalary(userId);

        Set<Long> reachedInterview = new HashSet<>(
                applicationRepository.findIdsReachedInterviewStage(userId, List.of(
                        ApplicationStatus.INTERVIEW,
                        ApplicationStatus.OFFERED
                ))
        );

        Set<Long> receivedOffer = new HashSet<>(
                applicationRepository.findIdsEverReachedStatus(
                        userId,
                        List.of(ApplicationStatus.OFFERED)
                )
        );

        Map<String, Group> groups = new LinkedHashMap<>();
        List<BigDecimal> allSalaries = new ArrayList<>();
        long withoutLocation = 0;

        for (Object[] row : rows) {
            long id = (Long) row[0];
            String rawLocation = (String) row[1];
            BigDecimal salary = positiveOrNull((BigDecimal) row[2]);

            if (salary != null) {
                allSalaries.add(salary);
            }

            String city = firstPart(rawLocation);

            if (city == null) {
                withoutLocation++;
                continue;
            }

            String key = city.toLowerCase(Locale.ROOT);
            String canonical = CITY_ALIASES.get(key);

            if (canonical != null) {
                key = canonical.toLowerCase(Locale.ROOT);
            }

            groups.computeIfAbsent(key, k -> new Group(canonical))
                    .add(city, new Item(id, salary));
        }

        List<Group> sorted = new ArrayList<>(groups.values());

        sorted.sort(
                Comparator.<Group>comparingInt(group -> -group.items.size())
                        .thenComparing(
                                Group::label,
                                String.CASE_INSENSITIVE_ORDER
                        )
        );

        List<LocationStat> locations = new ArrayList<>();

        for (int i = 0; i < sorted.size() && i < MAX_LOCATIONS; i++) {
            Group group = sorted.get(i);

            locations.add(toStat(
                    group.label(), group.items, reachedInterview, receivedOffer
            ));
        }

        if (sorted.size() > MAX_LOCATIONS) {
            List<Item> rest = new ArrayList<>();

            for (int i = MAX_LOCATIONS; i < sorted.size(); i++) {
                rest.addAll(sorted.get(i).items);
            }

            locations.add(toStat(
                    OTHER_LOCATIONS, rest, reachedInterview, receivedOffer
            ));
        }

        return new MarketAnalyticsResponse(
                rows.size(),
                withoutLocation,
                locations,
                buildBuckets(allSalaries),
                buildSummary(allSalaries, rows.size())
        );
    }

    private LocationStat toStat(
            String label,
            List<Item> items,
            Set<Long> reachedInterview,
            Set<Long> receivedOffer
    ) {
        long reached = items.stream()
                .filter(item -> reachedInterview.contains(item.id()))
                .count();

        long offers = items.stream()
                .filter(item -> receivedOffer.contains(item.id()))
                .count();

        List<BigDecimal> salaries = items.stream()
                .map(Item::salary)
                .filter(salary -> salary != null)
                .toList();

        double interviewRate = items.isEmpty()
                ? 0.0
                : (double) reached / items.size() * 100;

        return new LocationStat(
                label,
                items.size(),
                reached,
                offers,
                interviewRate,
                salaries.size(),
                median(salaries)
        );
    }

    private List<SalaryBucket> buildBuckets(List<BigDecimal> salaries) {
        List<SalaryBucket> buckets = new ArrayList<>();

        for (SalaryRange range : SALARY_RANGES) {
            BigDecimal min = BigDecimal.valueOf(range.min());
            BigDecimal max = range.max() == null
                    ? null
                    : BigDecimal.valueOf(range.max());

            long count = salaries.stream()
                    .filter(salary -> salary.compareTo(min) >= 0
                            && (max == null || salary.compareTo(max) < 0))
                    .count();

            buckets.add(new SalaryBucket(range.label(), min, max, count));
        }

        return buckets;
    }

    private SalarySummary buildSummary(
            List<BigDecimal> salaries,
            long totalApplications
    ) {
        long withSalary = salaries.size();
        long withoutSalary = totalApplications - withSalary;

        if (salaries.isEmpty()) {
            return new SalarySummary(0, withoutSalary, null, null, null, null);
        }

        List<BigDecimal> sorted = salaries.stream().sorted().toList();

        BigDecimal sum = sorted.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new SalarySummary(
                withSalary,
                withoutSalary,
                sorted.get(0),
                median(sorted),
                sum.divide(
                        BigDecimal.valueOf(withSalary), 0, RoundingMode.HALF_UP
                ),
                sorted.get(sorted.size() - 1)
        );
    }

    private BigDecimal median(List<BigDecimal> salaries) {
        if (salaries.isEmpty()) {
            return null;
        }

        List<BigDecimal> sorted = salaries.stream().sorted().toList();
        int middle = sorted.size() / 2;

        if (sorted.size() % 2 == 1) {
            return sorted.get(middle).setScale(0, RoundingMode.HALF_UP);
        }

        return sorted.get(middle - 1)
                .add(sorted.get(middle))
                .divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);
    }

    private BigDecimal positiveOrNull(BigDecimal salary) {
        return salary != null && salary.signum() > 0 ? salary : null;
    }

    // "Hyderabad, Telangana" and "hyderabad" are the same place: use the part
    // before the first comma, with tidy spacing. Blank means no location.
    private String firstPart(String location) {
        if (location == null) {
            return null;
        }

        String city = location.split(",", 2)[0]
                .trim()
                .replaceAll("\\s+", " ");

        return city.isEmpty() ? null : city;
    }
}
