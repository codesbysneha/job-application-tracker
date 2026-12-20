
package com.sneha.jobapplicationtracker.service;

import com.sneha.jobapplicationtracker.dto.InterviewRequest;
import com.sneha.jobapplicationtracker.security.CurrentUser;
import com.sneha.jobapplicationtracker.dto.InterviewResponse;
import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;
import com.sneha.jobapplicationtracker.enums.InterviewMode;
import com.sneha.jobapplicationtracker.enums.InterviewRound;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;
import com.sneha.jobapplicationtracker.exception.BadRequestException;
import com.sneha.jobapplicationtracker.exception.ResourceNotFoundException;
import com.sneha.jobapplicationtracker.repository.InterviewRepository;
import com.sneha.jobapplicationtracker.repository.JobApplicationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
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

    @Mock
    private StatusHistoryService statusHistoryService;

    @Mock
    private CurrentUser currentUser;

    private static final Long USER_ID = 7L;

    @InjectMocks
    private InterviewService interviewService;

    private JobApplication application;

    @BeforeEach
    void setUp() {
        lenient().when(currentUser.id()).thenReturn(USER_ID);

        application = new JobApplication();

        ReflectionTestUtils.setField(application, "id", 2L);

        application.setCompanyName("Microsoft");
        application.setJobTitle("Backend Developer");
        application.setStatus(ApplicationStatus.APPLIED);
    }

    // TEST 1: GET ALL INTERVIEWS, INCLUDING CLOSED APPLICATION HISTORY
    @Test
    void getAllInterviewsReturnsInterviewList() {

        application.setStatus(ApplicationStatus.REJECTED);

        Interview interview = createInterview(1L);

        when(interviewRepository.findAllByApplicationUserIdOrderByScheduledAtAsc(USER_ID))
                .thenReturn(List.of(interview));

        List<InterviewResponse> result =
                interviewService.getAllInterviews();

        assertEquals(1, result.size());
        assertEquals("Microsoft", result.get(0).getCompanyName());

        verify(interviewRepository).findAllByApplicationUserIdOrderByScheduledAtAsc(USER_ID);
    }

    // TEST 2: CREATE INTERVIEW AND MOVE APPLIED TO INTERVIEW
    @Test
    void createInterviewSuccessfully() {

        InterviewRequest request = createRequest();

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> {
                    Interview saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", 1L);
                    return saved;
                });

        InterviewResponse result =
                interviewService.createInterview(request);

        assertEquals(1L, result.getId());
        assertEquals("Microsoft", result.getCompanyName());
        assertEquals(InterviewRound.TECHNICAL, result.getRound());
        assertEquals(InterviewStatus.SCHEDULED, result.getStatus());
        assertEquals(ApplicationStatus.INTERVIEW, application.getStatus());

        verify(interviewRepository).save(any(Interview.class));
    }

    // TEST 2A: CREATE ALWAYS STARTS AS SCHEDULED, EVEN IF A STATUS IS SENT
    @Test
    void createInterviewAlwaysStartsAsScheduled() {

        InterviewRequest request = createRequest();
        request.setStatus(InterviewStatus.CANCELLED);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result = interviewService.createInterview(request);

        assertEquals(InterviewStatus.SCHEDULED, result.getStatus());
        assertEquals(ApplicationStatus.INTERVIEW, application.getStatus());
    }

    // STATUS HISTORY: APPLIED -> INTERVIEW IS RECORDED
    @Test
    void createInterviewRecordsStatusHistoryWhenStatusChanges() {

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        interviewService.createInterview(createRequest());

        verify(statusHistoryService).recordChange(
                application,
                ApplicationStatus.APPLIED,
                ApplicationStatus.INTERVIEW
        );
    }

    // STATUS HISTORY: NOTHING IS RECORDED WHEN THE STATUS DOES NOT CHANGE
    @Test
    void createInterviewDoesNotRecordHistoryWhenAlreadyInterview() {

        application.setStatus(ApplicationStatus.INTERVIEW);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        interviewService.createInterview(createRequest());

        verifyNoInteractions(statusHistoryService);
    }

    // TEST 3: ASSESSMENT MOVES TO INTERVIEW
    @Test
    void createInterviewMovesAssessmentToInterview() {

        application.setStatus(ApplicationStatus.ASSESSMENT);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        interviewService.createInterview(createRequest());

        assertEquals(ApplicationStatus.INTERVIEW, application.getStatus());
        verify(interviewRepository).save(any(Interview.class));
    }

    // TEST 4: INTERVIEW STATUS REMAINS UNCHANGED
    @Test
    void createInterviewKeepsInterviewStatusUnchanged() {

        application.setStatus(ApplicationStatus.INTERVIEW);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        interviewService.createInterview(createRequest());

        assertEquals(ApplicationStatus.INTERVIEW, application.getStatus());
    }

    // TEST 5: OFFERED STATUS IS NOT DOWNGRADED
    @Test
    void createInterviewRejectsOfferedApplication() {

        application.setStatus(ApplicationStatus.OFFERED);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> interviewService.createInterview(createRequest())
        );

        assertEquals(
                "Cannot schedule an interview for an offered application.",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
    }
    // TEST 6: REJECTED APPLICATION CANNOT RECEIVE AN INTERVIEW
    @Test
    void createInterviewRejectsRejectedApplication() {

        application.setStatus(ApplicationStatus.REJECTED);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> interviewService.createInterview(createRequest())
        );

        assertEquals(
                "Cannot schedule an interview for a rejected application.",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
    }

    // TEST 7: WITHDRAWN APPLICATION CANNOT RECEIVE AN INTERVIEW
    @Test
    void createInterviewRejectsWithdrawnApplication() {

        application.setStatus(ApplicationStatus.WITHDRAWN);

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> interviewService.createInterview(createRequest())
        );

        assertEquals(
                "Cannot schedule an interview for a withdrawn application.",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
    }

    // TEST 8: CREATE INTERVIEW WITH MISSING APPLICATION
    @Test
    void createInterviewThrowsWhenApplicationDoesNotExist() {

        InterviewRequest request = createRequest();

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> interviewService.createInterview(request)
        );

        assertEquals(
                "Job application not found with ID: 2",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
    }

    // TEST 9: UPDATE INTERVIEW WITHOUT CHANGING APPLICATION
    @Test
    void updateInterviewSuccessfully() {

        Interview interview = createInterview(1L);
        InterviewRequest request = createRequest();

        request.setRound(InterviewRound.FINAL);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result =
                interviewService.updateInterview(1L, request);

        assertEquals(InterviewRound.FINAL, result.getRound());
        assertEquals("Microsoft", result.getCompanyName());

        verify(interviewRepository).save(interview);
        verifyNoInteractions(jobApplicationRepository);
    }

    // TEST 9A: UPDATE INTERVIEW STATUS
    @Test
    void updateInterviewChangesStatusWithoutChangingApplicationStatus() {

        application.setStatus(ApplicationStatus.INTERVIEW);
        Interview interview = createInterview(1L);
        InterviewRequest request = createRequest();
        request.setStatus(InterviewStatus.COMPLETED);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result = interviewService.updateInterview(1L, request);

        assertEquals(InterviewStatus.COMPLETED, result.getStatus());
        assertEquals(ApplicationStatus.INTERVIEW, application.getStatus());
        verifyNoInteractions(jobApplicationRepository);
    }

    // TEST 9B: OMITTED STATUS PRESERVES THE EXISTING STATUS
    @Test
    void updateInterviewPreservesStatusWhenRequestOmitsIt() {

        Interview interview = createInterview(1L);
        interview.setStatus(InterviewStatus.POSTPONED);
        InterviewRequest request = createRequest();

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result = interviewService.updateInterview(1L, request);

        assertEquals(InterviewStatus.POSTPONED, result.getStatus());
    }

    // TEST 10: EDIT EXISTING INTERVIEW FOR REJECTED APPLICATION
    @Test
    void updateInterviewAllowsEditingRejectedApplication() {

        application.setStatus(ApplicationStatus.REJECTED);

        Interview interview = createInterview(1L);
        InterviewRequest request = createRequest();

        request.setNotes("Updated interview notes");

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result =
                interviewService.updateInterview(1L, request);

        assertEquals("Updated interview notes", result.getNotes());
        assertEquals(ApplicationStatus.REJECTED, application.getStatus());

        verify(interviewRepository).save(interview);
        verifyNoInteractions(jobApplicationRepository);
    }

    // TEST 11: EDIT EXISTING INTERVIEW FOR WITHDRAWN APPLICATION
    @Test
    void updateInterviewAllowsEditingWithdrawnApplication() {

        application.setStatus(ApplicationStatus.WITHDRAWN);

        Interview interview = createInterview(1L);
        InterviewRequest request = createRequest();

        request.setNotes("Updated interview notes");

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result =
                interviewService.updateInterview(1L, request);

        assertEquals("Updated interview notes", result.getNotes());
        assertEquals(ApplicationStatus.WITHDRAWN, application.getStatus());

        verify(interviewRepository).save(interview);
        verifyNoInteractions(jobApplicationRepository);
    }

    // TEST 12: UPDATE MISSING INTERVIEW
    @Test
    void updateInterviewThrowsWhenInterviewDoesNotExist() {

        InterviewRequest request = createRequest();

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        assertEquals(
                "Interview not found with ID: 1",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
    }

    // TEST 13: UPDATE INTERVIEW WITH MISSING NEW APPLICATION
    @Test
    void updateInterviewThrowsWhenApplicationDoesNotExist() {

        Interview interview = createInterview(1L);
        InterviewRequest request = createRequest();

        request.setApplicationId(99L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(jobApplicationRepository.findByIdAndUserId(99L, USER_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        assertEquals(
                "Job application not found with ID: 99",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
    }

    // TEST 14: CHANGE INTERVIEW TO ANOTHER ELIGIBLE APPLICATION
    @Test
    void updateInterviewCanChangeAssociatedApplication() {

        Interview interview = createInterview(1L);

        JobApplication anotherApplication = new JobApplication();

        ReflectionTestUtils.setField(anotherApplication, "id", 3L);

        anotherApplication.setCompanyName("Google");
        anotherApplication.setJobTitle("Java Developer");
        anotherApplication.setStatus(ApplicationStatus.APPLIED);

        InterviewRequest request = createRequest();
        request.setApplicationId(3L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(jobApplicationRepository.findByIdAndUserId(3L, USER_ID))
                .thenReturn(Optional.of(anotherApplication));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InterviewResponse result =
                interviewService.updateInterview(1L, request);

        assertEquals(3L, result.getApplicationId());
        assertEquals("Google", result.getCompanyName());
        assertEquals("Java Developer", result.getJobTitle());

        assertEquals(ApplicationStatus.APPLIED, application.getStatus());
        assertEquals(ApplicationStatus.INTERVIEW, anotherApplication.getStatus());

        verify(interviewRepository).save(interview);
    }

    // TEST 15: CHANGING TO A REJECTED APPLICATION IS BLOCKED
    @Test
    void updateInterviewRejectsNewRejectedApplication() {

        Interview interview = createInterview(1L);

        JobApplication rejectedApplication = createAnotherApplication(
                3L,
                ApplicationStatus.REJECTED
        );

        InterviewRequest request = createRequest();
        request.setApplicationId(3L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(jobApplicationRepository.findByIdAndUserId(3L, USER_ID))
                .thenReturn(Optional.of(rejectedApplication));

        assertThrows(
                BadRequestException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        verify(interviewRepository, never()).save(any());
        assertEquals(ApplicationStatus.APPLIED, application.getStatus());
    }

    // TEST 16: CHANGING TO A WITHDRAWN APPLICATION IS BLOCKED
    @Test
    void updateInterviewRejectsNewWithdrawnApplication() {

        Interview interview = createInterview(1L);

        JobApplication withdrawnApplication = createAnotherApplication(
                3L,
                ApplicationStatus.WITHDRAWN
        );

        InterviewRequest request = createRequest();
        request.setApplicationId(3L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(jobApplicationRepository.findByIdAndUserId(3L, USER_ID))
                .thenReturn(Optional.of(withdrawnApplication));

        assertThrows(
                BadRequestException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        verify(interviewRepository, never()).save(any());
        assertEquals(ApplicationStatus.APPLIED, application.getStatus());
    }


    // TEST 17: CHANGING TO AN OFFERED APPLICATION IS BLOCKED
    @Test
    void updateInterviewRejectsNewOfferedApplication() {

        Interview interview = createInterview(1L);

        JobApplication offeredApplication = createAnotherApplication(
                3L,
                ApplicationStatus.OFFERED
        );

        InterviewRequest request = createRequest();
        request.setApplicationId(3L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        when(jobApplicationRepository.findByIdAndUserId(3L, USER_ID))
                .thenReturn(Optional.of(offeredApplication));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        assertEquals(
                "Cannot schedule an interview for an offered application.",
                exception.getMessage()
        );

        verify(interviewRepository, never()).save(any());
        assertEquals(ApplicationStatus.APPLIED, application.getStatus());
    }


    // TEST 17: DELETE INTERVIEW
    @Test
    void deleteInterviewSuccessfully() {

        Interview interview = createInterview(1L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        assertDoesNotThrow(
                () -> interviewService.deleteInterview(1L)
        );

        verify(interviewRepository).delete(interview);
    }

    // TEST 18: DELETING INTERVIEW DOES NOT REVERT APPLICATION STATUS
    @Test
    void deleteInterviewDoesNotRevertApplicationStatus() {

        application.setStatus(ApplicationStatus.INTERVIEW);

        Interview interview = createInterview(1L);

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.of(interview));

        interviewService.deleteInterview(1L);

        assertEquals(ApplicationStatus.INTERVIEW, application.getStatus());
        verify(interviewRepository).delete(interview);
    }

    // TEST 19: DELETE MISSING INTERVIEW
    @Test
    void deleteInterviewThrowsWhenInterviewDoesNotExist() {

        when(interviewRepository.findByIdAndApplicationUserId(1L, USER_ID))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> interviewService.deleteInterview(1L)
        );

        assertEquals(
                "Interview not found with ID: 1",
                exception.getMessage()
        );

        verify(interviewRepository, never()).delete(any());
    }

    // TEST 20: EARLIEST ALLOWED DATE IS ACCEPTED
    @Test
    void createInterviewAcceptsDateExactlyOneYearInPast() {

        InterviewRequest request = createRequest();

        request.setScheduledAt(
                LocalDate.now().minusYears(1).atStartOfDay()
        );

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(
                () -> interviewService.createInterview(request)
        );

        verify(interviewRepository).save(any(Interview.class));
    }

    // TEST 21: LATEST ALLOWED DATE IS ACCEPTED
    @Test
    void createInterviewAcceptsDateExactlyFiveYearsInFuture() {

        InterviewRequest request = createRequest();

        request.setScheduledAt(
                LocalDate.now().plusYears(5).atTime(23, 59)
        );

        when(jobApplicationRepository.findByIdAndUserId(2L, USER_ID))
                .thenReturn(Optional.of(application));

        when(interviewRepository.save(any(Interview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(
                () -> interviewService.createInterview(request)
        );

        verify(interviewRepository).save(any(Interview.class));
    }

    // TEST 22: DATE OLDER THAN ONE YEAR IS REJECTED
    @Test
    void createInterviewRejectsDateOlderThanOneYear() {

        InterviewRequest request = createRequest();

        request.setScheduledAt(
                LocalDate.now().minusYears(1).minusDays(1).atStartOfDay()
        );

        assertThrows(
                BadRequestException.class,
                () -> interviewService.createInterview(request)
        );

        verifyNoInteractions(
                interviewRepository,
                jobApplicationRepository
        );
    }

    // TEST 23: DATE MORE THAN FIVE YEARS AHEAD IS REJECTED
    @Test
    void createInterviewRejectsDateMoreThanFiveYearsAhead() {

        InterviewRequest request = createRequest();

        request.setScheduledAt(
                LocalDate.now().plusYears(5).plusDays(1).atStartOfDay()
        );

        assertThrows(
                BadRequestException.class,
                () -> interviewService.createInterview(request)
        );

        verifyNoInteractions(
                interviewRepository,
                jobApplicationRepository
        );
    }

    // TEST 24: INVALID DATE IS REJECTED WHEN UPDATING
    @Test
    void updateInterviewRejectsDateOutsideAllowedRange() {

        InterviewRequest request = createRequest();

        request.setScheduledAt(
                LocalDate.now().plusYears(5).plusDays(1).atStartOfDay()
        );

        assertThrows(
                BadRequestException.class,
                () -> interviewService.updateInterview(1L, request)
        );

        verifyNoInteractions(
                interviewRepository,
                jobApplicationRepository
        );
    }

    // HELPER: CREATE ANOTHER APPLICATION
    private JobApplication createAnotherApplication(
            Long id,
            ApplicationStatus status
    ) {
        JobApplication anotherApplication = new JobApplication();

        ReflectionTestUtils.setField(anotherApplication, "id", id);

        anotherApplication.setCompanyName("Google");
        anotherApplication.setJobTitle("Java Developer");
        anotherApplication.setStatus(status);

        return anotherApplication;
    }

    // HELPER: CREATE INTERVIEW ENTITY
    private Interview createInterview(Long id) {

        Interview interview = new Interview();

        interview.setApplication(application);
        interview.setRound(InterviewRound.TECHNICAL);
        interview.setMode(InterviewMode.ONLINE);
        interview.setScheduledAt(
                LocalDate.now().plusDays(2).atTime(14, 30)
        );
        interview.setNotes("Technical interview test");
        interview.setStatus(InterviewStatus.SCHEDULED);

        if (id != null) {
            ReflectionTestUtils.setField(interview, "id", id);
        }

        return interview;
    }

    // HELPER: CREATE INTERVIEW REQUEST
    private InterviewRequest createRequest() {

        InterviewRequest request = new InterviewRequest();

        request.setApplicationId(2L);
        request.setRound(InterviewRound.TECHNICAL);
        request.setMode(InterviewMode.ONLINE);
        request.setScheduledAt(
                LocalDate.now().plusDays(2).atTime(14, 30)
        );
        request.setNotes("Technical interview test");

        return request;
    }
}
