package com.sneha.jobapplicationtracker.controller;

import com.sneha.jobapplicationtracker.dto.MarketAnalyticsResponse;
import com.sneha.jobapplicationtracker.service.MarketAnalyticsService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics/market")
public class MarketAnalyticsController {

    private final MarketAnalyticsService marketAnalyticsService;

    public MarketAnalyticsController(
            MarketAnalyticsService marketAnalyticsService
    ) {
        this.marketAnalyticsService = marketAnalyticsService;
    }

    // LOCATIONS, SALARY RANGES AND PROGRESS PER LOCATION
    @GetMapping
    public MarketAnalyticsResponse getMarketAnalytics() {
        return marketAnalyticsService.getMarketAnalytics();
    }
}
