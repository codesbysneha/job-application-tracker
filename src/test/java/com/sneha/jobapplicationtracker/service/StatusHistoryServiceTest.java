package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.StatusHistoryResponse;
import com.sneha.jobapplicationtracker.security.CurrentUser;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.entity.StatusHistory;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.StatusChangeSource;
import com.sneha.jobapplicationtracker.exception.ResourceNotFoundException;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;
import com.sneha.jobapplicationtracker.repository.StatusHistoryRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatusHistoryServiceTest {

    @Mock
    private StatusHistoryRepository statusHistoryRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private CurrentUser currentUser;

    private static final Long USER_ID = 7L;

    @InjectMocks
    private StatusHistoryService statusHistoryService;

    @BeforeEach
    void setUpCurrentUser() {
        lenient().when(currentUser.id()).thenReturn(USER_ID);
    }

    @Test
    void recordChangeSavesOldAndNewStatus() {
        JobApplication application = new JobApplication();

        statusHistoryService.recordChange(
                application,
                ApplicationStatus.APPLIED,
                ApplicationStatus.INTERVIEW
        );

        ArgumentCaptor<StatusHistory> captor =
                ArgumentCaptor.forClass(StatusHistory.class);

        verify(statusHistoryRepository).save(captor.capture());

        StatusHistory saved = captor.getValue();

        assertSame(application, saved.getApplication());
        assertEquals(ApplicationStatus.APPLIED, saved.getFromStatus());
        assertEquals(ApplicationStatus.INTERVIEW, saved.getToStatus());
        assertEquals(StatusChangeSource.RECORDED, saved.getSource());
        assertNotNull(saved.getChangedAt());
    }

    @Test
    void recordChangeAllowsNoPreviousStatusForTheFirstEntry() {
        statusHistoryService.recordChange(
                new JobApplication(),
                null,
                ApplicationStatus.APPLIED
        );

        ArgumentCaptor<StatusHistory> captor =
                ArgumentCaptor.forClass(StatusHistory.class);

        verify(statusHistoryRepository).save(captor.capture());

        assertNull(captor.getValue().getFromStatus());
        assertEquals(ApplicationStatus.APPLIED, captor.getValue().getToStatus());
    }

    @Test
    void recordChangeIgnoresAnUnchangedStatus() {
        statusHistoryService.recordChange(
                new JobApplication(),
                ApplicationStatus.OFFERED,
                ApplicationStatus.OFFERED
        );

        verifyNoInteractions(statusHistoryRepository);
    }

    @Test
    void recordChangeIgnoresAMissingNewStatus() {
        statusHistoryService.recordChange(
                new JobApplication(),
                ApplicationStatus.APPLIED,
                null
        );

        verifyNoInteractions(statusHistoryRepository);
    }

    @Test
    void getTimelineReturnsEntriesFromTheRepository() {
        LocalDateTime first = LocalDateTime.of(2026, 12, 1, 9, 0);
        LocalDateTime second = LocalDateTime.of(2026, 12, 8, 15, 30);

        JobApplication application = new JobApplication();

        when(jobApplicationRepository.existsByIdAndUserId(5L, USER_ID)).thenReturn(true);
        when(statusHistoryRepository
                .findByApplicationIdOrderByChangedAtAscIdAsc(5L))
                .thenReturn(List.of(
                        new StatusHistory(
                                application, null, ApplicationStatus.APPLIED,
                                first, StatusChangeSource.BACKFILLED
                        ),
                        new StatusHistory(
                                application, ApplicationStatus.APPLIED,
                                ApplicationStatus.INTERVIEW, second,
                                StatusChangeSource.RECORDED
                        )
                ));

        List<StatusHistoryResponse> timeline =
                statusHistoryService.getTimeline(5L);

        assertEquals(2, timeline.size());
        assertNull(timeline.get(0).getFromStatus());
        assertEquals(StatusChangeSource.BACKFILLED, timeline.get(0).getSource());
        assertEquals(ApplicationStatus.INTERVIEW, timeline.get(1).getToStatus());
        assertEquals(second, timeline.get(1).getChangedAt());
    }

    @Test
    void getTimelineThrowsWhenTheApplicationDoesNotExist() {
        when(jobApplicationRepository.existsByIdAndUserId(99L, USER_ID)).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> statusHistoryService.getTimeline(99L)
        );

        assertEquals(
                "Application not found with ID: 99",
                exception.getMessage()
        );

        verify(statusHistoryRepository, never())
                .findByApplicationIdOrderByChangedAtAscIdAsc(any());
    }
}
