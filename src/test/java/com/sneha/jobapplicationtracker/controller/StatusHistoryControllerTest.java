package com.sneha.jobapplicationtracker.controller;

import com.sneha.jobapplicationtracker.dto.StatusHistoryResponse;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.StatusChangeSource;
import com.sneha.jobapplicationtracker.exception.GlobalExceptionHandler;
import com.sneha.jobapplicationtracker.exception.ResourceNotFoundException;
import com.sneha.jobapplicationtracker.service.StatusHistoryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StatusHistoryControllerTest {

    @Mock
    private StatusHistoryService statusHistoryService;

    @InjectMocks
    private StatusHistoryController statusHistoryController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(statusHistoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnTheTimeline() throws Exception {
        when(statusHistoryService.getTimeline(1L)).thenReturn(List.of(
                new StatusHistoryResponse(
                        10L,
                        null,
                        ApplicationStatus.APPLIED,
                        LocalDateTime.of(2026, 12, 1, 9, 0),
                        StatusChangeSource.BACKFILLED
                ),
                new StatusHistoryResponse(
                        11L,
                        ApplicationStatus.APPLIED,
                        ApplicationStatus.INTERVIEW,
                        LocalDateTime.of(2026, 12, 8, 15, 30),
                        StatusChangeSource.RECORDED
                )
        ));

        mockMvc.perform(get("/api/applications/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].toStatus").value("Applied"))
                .andExpect(jsonPath("$[0].source").value("BACKFILLED"))
                .andExpect(jsonPath("$[1].fromStatus").value("Applied"))
                .andExpect(jsonPath("$[1].toStatus").value("Interview"))
                .andExpect(jsonPath("$[1].source").value("RECORDED"));
    }

    @Test
    void shouldReturn404ForAMissingApplication() throws Exception {
        when(statusHistoryService.getTimeline(99L))
                .thenThrow(new ResourceNotFoundException(
                        "Application not found with ID: 99"
                ));

        mockMvc.perform(get("/api/applications/99/history"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Application not found with ID: 99"));
    }
}
