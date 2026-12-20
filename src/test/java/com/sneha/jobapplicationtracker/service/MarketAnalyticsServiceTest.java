package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse;
import com.sneha.jobapplicationtracker.security.CurrentUser;
import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse.LocationStat;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarketAnalyticsServiceTest {

    @Mock
    private JobApplicationRepository applicationRepository;

    @Mock
    private CurrentUser currentUser;

    private static final Long USER_ID = 7L;

    @InjectMocks
    private MarketAnalyticsService service;

    @BeforeEach
    void setUpCurrentUser() {
        lenient().when(currentUser.id()).thenReturn(USER_ID);
    }

    private static Object[] row(long id, String location, String salary) {
        return new Object[]{
                id,
                location,
                salary == null ? null : new BigDecimal(salary)
        };
    }

    private void rows(Object[]... rows) {
        when(applicationRepository.findIdLocationAndSalary(USER_ID))
                .thenReturn(List.of(rows));
    }

    @Test
    void groupsTheSameCityIgnoringCaseSpacesAndStateSuffix() {
        rows(
                row(1, "Hyderabad", null),
                row(2, "hyderabad, Telangana", null),
                row(3, "  HYDERABAD ", null)
        );

        MarketAnalyticsResponse result = service.getMarketAnalytics();

        assertEquals(1, result.locations().size());
        assertEquals("Hyderabad", result.locations().get(0).location());
        assertEquals(3, result.locations().get(0).applications());
    }

    @Test
    void treatsBangaloreAndBengaluruAsOneCity() {
        rows(
                row(1, "Bangalore", null),
                row(2, "Bengaluru, Karnataka", null)
        );

        List<LocationStat> locations = service.getMarketAnalytics().locations();

        assertEquals(1, locations.size());
        assertEquals("Bengaluru", locations.get(0).location());
        assertEquals(2, locations.get(0).applications());
    }

    @Test
    void countsBlankLocationsSeparatelyAndLeavesThemOutOfTheList() {
        rows(
                row(1, null, null),
                row(2, "   ", null),
                row(3, ",", null),
                row(4, "Pune", null)
        );

        MarketAnalyticsResponse result = service.getMarketAnalytics();

        assertEquals(4, result.totalApplications());
        assertEquals(3, result.applicationsWithoutLocation());
        assertEquals(1, result.locations().size());
        assertEquals("Pune", result.locations().get(0).location());
    }

    @Test
    void sortsLocationsByApplicationsThenName() {
        rows(
                row(1, "Pune", null),
                row(2, "Mumbai", null),
                row(3, "Mumbai", null),
                row(4, "Chennai", null)
        );

        List<LocationStat> locations = service.getMarketAnalytics().locations();

        assertEquals(
                List.of("Mumbai", "Chennai", "Pune"),
                locations.stream().map(LocationStat::location).toList()
        );
    }

    @Test
    void countsInterviewsAndOffersPerLocation() {
        rows(
                row(1, "Hyderabad", null),
                row(2, "Hyderabad", null),
                row(3, "Hyderabad", null),
                row(4, "Pune", null)
        );

        when(applicationRepository.findIdsReachedInterviewStage(eq(USER_ID), any()))
                .thenReturn(List.of(1L, 2L, 4L));
        when(applicationRepository.findIdsEverReachedStatus(eq(USER_ID), any()))
                .thenReturn(List.of(2L));

        List<LocationStat> locations = service.getMarketAnalytics().locations();

        LocationStat hyderabad = locations.get(0);

        assertEquals("Hyderabad", hyderabad.location());
        assertEquals(3, hyderabad.applications());
        assertEquals(2, hyderabad.reachedInterview());
        assertEquals(1, hyderabad.offers());
        assertEquals(66.666, hyderabad.interviewRate(), 0.01);

        LocationStat pune = locations.get(1);

        assertEquals(1, pune.reachedInterview());
        assertEquals(0, pune.offers());
        assertEquals(100.0, pune.interviewRate(), 0.001);
    }

    @Test
    void putsSalariesInTheRightRangeAtEachBoundary() {
        rows(
                row(1, "A", "499999"),   // under 5 LPA
                row(2, "A", "500000"),   // 5 to 10
                row(3, "A", "999999"),   // 5 to 10
                row(4, "A", "1000000"),  // 10 to 15
                row(5, "A", "2500000"),  // 25 and above
                row(6, "A", null),       // no salary
                row(7, "A", "0")         // zero is not a salary
        );

        MarketAnalyticsResponse result = service.getMarketAnalytics();

        assertEquals(
                List.of(1L, 2L, 1L, 0L, 1L),
                result.salaryBuckets().stream()
                        .map(MarketAnalyticsResponse.SalaryBucket::count)
                        .toList()
        );

        assertEquals(5, result.salary().withSalary());
        assertEquals(2, result.salary().withoutSalary());
    }

    @Test
    void calculatesMinMedianAverageAndMax() {
        rows(
                row(1, "A", "600000"),
                row(2, "A", "1000000"),
                row(3, "A", "1400000"),
                row(4, "A", "2000000")
        );

        MarketAnalyticsResponse.SalarySummary salary =
                service.getMarketAnalytics().salary();

        assertEquals(0, new BigDecimal("600000").compareTo(salary.min()));
        assertEquals(0, new BigDecimal("1200000").compareTo(salary.median()));
        assertEquals(0, new BigDecimal("1250000").compareTo(salary.average()));
        assertEquals(0, new BigDecimal("2000000").compareTo(salary.max()));
    }

    @Test
    void usesTheMiddleSalaryWhenTheCountIsOdd() {
        rows(
                row(1, "Pune", "500000"),
                row(2, "Pune", "900000"),
                row(3, "Pune", "3000000")
        );

        LocationStat pune = service.getMarketAnalytics().locations().get(0);

        assertEquals(3, pune.withSalary());
        assertEquals(0, new BigDecimal("900000").compareTo(pune.medianSalary()));
    }

    @Test
    void leavesTheMedianEmptyWhenNoApplicationHereHasASalary() {
        rows(row(1, "Pune", null));

        LocationStat pune = service.getMarketAnalytics().locations().get(0);

        assertEquals(0, pune.withSalary());
        assertNull(pune.medianSalary());
    }

    @Test
    void rollsUpLocationsBeyondTheLimitIntoOther() {
        List<Object[]> data = new ArrayList<>();
        String[] cities = {
                "City A", "City B", "City C", "City D", "City E",
                "City F", "City G", "City H", "City I", "City J"
        };

        for (int i = 0; i < cities.length; i++) {
            data.add(row(i + 1, cities[i], null));
        }

        when(applicationRepository.findIdLocationAndSalary(USER_ID)).thenReturn(data);

        List<LocationStat> locations = service.getMarketAnalytics().locations();

        assertEquals(MarketAnalyticsService.MAX_LOCATIONS + 1, locations.size());

        LocationStat other = locations.get(locations.size() - 1);

        assertEquals(MarketAnalyticsService.OTHER_LOCATIONS, other.location());
        assertEquals(2, other.applications());
    }

    @Test
    void handlesNoApplicationsWithoutErrors() {
        MarketAnalyticsResponse result = service.getMarketAnalytics();

        assertEquals(0, result.totalApplications());
        assertEquals(0, result.applicationsWithoutLocation());
        assertTrue(result.locations().isEmpty());
        assertEquals(5, result.salaryBuckets().size());
        assertTrue(result.salaryBuckets().stream()
                .allMatch(bucket -> bucket.count() == 0));
        assertEquals(0, result.salary().withSalary());
        assertNull(result.salary().median());
    }
}
