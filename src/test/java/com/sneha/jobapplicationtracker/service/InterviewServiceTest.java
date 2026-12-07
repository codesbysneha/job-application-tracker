
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.InterviewRequest;
import com.sneha.jobapplicationtracker.dto.InterviewResponse;
import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.enums.InterviewMode;
import com.sneha.jobapplicationtracker.enums.InterviewRound;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @InjectMocks
    private InterviewService interviewService;

    private JobApplication application;

    @BeforeEach
    void setUp() {
        application = new JobApplication();

        ReflectionTestUtils.setField(application, "id", 2L);

        application.setCompanyName("Microsoft");
        application.setJobTitle("Backend Developer");
    }

    @Test
    void getAllInterviewsReturnsInterviewList() {
        Interview interview = createInterview(1L);

        when(interviewRepository.findAllByOrderByScheduledAtAsc())
                .thenReturn(List.of(interview));

        List<InterviewResponse> result = interviewService.getAllInterviews();

        assertEquals(1, result.size());
        assertEquals("Microsoft", result.get(0).getCompanyName());

        verify(interviewRepository).findAllByOrderByScheduledAtAsc();
    }

    @Test
    void createInterviewSuccessfully() {
        InterviewRequest request = createRequest();

        when(jobApplicationRepository.findById(2L))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> {
                    Interview saved = invocation.getArgument(0);

                    ReflectionTestUtils.setField(saved, "id", 1L);

                    return saved;
                });

        InterviewResponse result = interviewService.createInterview(request);

        assertEquals(1L, result.getId());
        assertEquals("Microsoft", result.getCompanyName());
        assertEquals(InterviewRound.TECHNICAL, result.getRound());

        verify(interviewRepository).save(any(Interview.class));
    }

    @Test
    void createInterviewThrowsWhenApplicationDoesNotExist() {
        InterviewRequest request = createRequest();

        when(jobApplicationRepository.findById(2L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> interviewService.createInterview(request)
        );

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterviewSuccessfully() {
        Interview interview = createInterview(1L);
        InterviewRequest request = createRequest();

        request.setRound(InterviewRound.FINAL);

        when(interviewRepository.findById(1L))
                .thenReturn(Optional.of(interview));

        when(jobApplicationRepository.findById(2L))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result = interviewService.updateInterview(1L, request);

        assertEquals(InterviewRound.FINAL, result.getRound());
        assertEquals("Microsoft", result.getCompanyName());
    }

    @Test
    void updateInterviewThrowsWhenInterviewDoesNotExist() {
        InterviewRequest request = createRequest();

        when(interviewRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void deleteInterviewSuccessfully() {
        Interview interview = createInterview(1L);

        when(interviewRepository.findById(1L))
                .thenReturn(Optional.of(interview));

        interviewService.deleteInterview(1L);

        verify(interviewRepository).delete(interview);
    }

    @Test
    void deleteInterviewThrowsWhenInterviewDoesNotExist() {
        when(interviewRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> interviewService.deleteInterview(1L)
        );

        verify(interviewRepository, never()).delete(any());
    }

    private Interview createInterview(Long id) {
        Interview interview = new Interview();

        interview.setApplication(application);
        interview.setRound(InterviewRound.TECHNICAL);
        interview.setMode(InterviewMode.ONLINE);
        interview.setScheduledAt(
                LocalDateTime.of(2026, 12, 10, 14, 30)
        );
        interview.setNotes("Technical interview test");

        if (id != null) {
            ReflectionTestUtils.setField(interview, "id", id);
        }

        return interview;
    }

    private InterviewRequest createRequest() {
        InterviewRequest request = new InterviewRequest();

        request.setApplicationId(2L);
        request.setRound(InterviewRound.TECHNICAL);
        request.setMode(InterviewMode.ONLINE);
        request.setScheduledAt(
                LocalDateTime.of(2026, 12, 10, 14, 30)
        );
        request.setNotes("Technical interview test");

        return request;
    }
}
