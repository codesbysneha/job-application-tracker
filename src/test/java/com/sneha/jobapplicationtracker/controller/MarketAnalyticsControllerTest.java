package com.sneha.jobapplicationtracker.controller;

import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse;
import com.sneha.jobapplicationtracker.service.MarketAnalyticsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MarketAnalyticsControllerTest {

    @Mock
    private MarketAnalyticsService marketAnalyticsService;

    @InjectMocks
    private MarketAnalyticsController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void shouldReturnLocationAndSalaryAnalytics() throws Exception {
        when(marketAnalyticsService.getMarketAnalytics()).thenReturn(
                new MarketAnalyticsResponse(
                        4,
                        1,
                        List.of(new MarketAnalyticsResponse.LocationStat(
                                "Hyderabad", 3, 2, 1, 66.7, 2,
                                new BigDecimal("1000000")
                        )),
                        List.of(new MarketAnalyticsResponse.SalaryBucket(
                                "5 to 10 LPA",
                                new BigDecimal("500000"),
                                new BigDecimal("1000000"),
                                2
                        )),
                        new MarketAnalyticsResponse.SalarySummary(
                                2, 2,
                                new BigDecimal("800000"),
                                new BigDecimal("1000000"),
                                new BigDecimal("1000000"),
                                new BigDecimal("1200000")
                        )
                )
        );

        mockMvc.perform(get("/api/analytics/market"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(4))
                .andExpect(jsonPath("$.applicationsWithoutLocation").value(1))
                .andExpect(jsonPath("$.locations[0].location")
                        .value("Hyderabad"))
                .andExpect(jsonPath("$.locations[0].reachedInterview").value(2))
                .andExpect(jsonPath("$.locations[0].medianSalary")
                        .value(1000000))
                .andExpect(jsonPath("$.salaryBuckets[0].label")
                        .value("5 to 10 LPA"))
                .andExpect(jsonPath("$.salary.withoutSalary").value(2));
    }
}
