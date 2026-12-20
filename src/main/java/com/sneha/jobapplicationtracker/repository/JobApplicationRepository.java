
package com.sneha.jobapplicationtracker.repository;

import com.sneha.jobapplicationtracker.entity.JobApplication;
import com.sneha.jobapplicationtracker.enums.ApplicationStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository
        extends JpaRepository<JobApplication, Long> {

    // Every method takes the owner's ID, so a user can only ever reach
    // their own applications.

    // ONE APPLICATION OF THIS USER (empty when it belongs to someone else)
    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    // ALL APPLICATIONS OF THIS USER
    List<JobApplication> findAllByUserId(Long userId);

    Page<JobApplication> findAllByUserId(Long userId, Pageable pageable);

    // SEARCH BY COMPANY NAME
    List<JobApplication> findByUserIdAndCompanyNameContainingIgnoreCase(
            Long userId,
            String companyName
    );

    // PAGINATED SEARCH BY COMPANY NAME
    Page<JobApplication> findByUserIdAndCompanyNameContainingIgnoreCase(
            Long userId,
            String companyName,
            Pageable pageable
    );

    // FILTER BY STATUS
    List<JobApplication> findByUserIdAndStatus(
            Long userId,
            ApplicationStatus status
    );

    // PAGINATED FILTER BY STATUS
    Page<JobApplication> findByUserIdAndStatus(
            Long userId,
            ApplicationStatus status,
            Pageable pageable
    );

    // COUNTS
    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, ApplicationStatus status);

    // FIND APPLICATION DATES FROM A GIVEN DAY (WEEKLY ANALYTICS)
    @Query("""
            SELECT a.appliedDate FROM JobApplication a
            WHERE a.user.id = :userId
              AND a.appliedDate >= :from
            """)
    List<LocalDate> findAppliedDatesFrom(
            @Param("userId") Long userId,
            @Param("from") LocalDate from
    );

    // APPLICATIONS THAT REACHED THE INTERVIEW STAGE (each counted once):
    // the current status is one of the given statuses, OR the status history
    // shows one of them at some point, OR the application has an interview.
    @Query("""
            SELECT COUNT(a) FROM JobApplication a
            WHERE a.user.id = :userId
              AND (
                   a.status IN :statuses
                   OR EXISTS (
                       SELECT 1 FROM StatusHistory h
                       WHERE h.application = a
                         AND h.toStatus IN :statuses
                   )
                   OR EXISTS (
                       SELECT 1 FROM Interview i
                       WHERE i.application = a
                   )
              )
            """)
    long countReachedInterviewStage(
            @Param("userId") Long userId,
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // ID, LOCATION AND SALARY OF EVERY APPLICATION (for location/salary analytics)
    @Query("""
            SELECT a.id, a.location, a.salary FROM JobApplication a
            WHERE a.user.id = :userId
            """)
    List<Object[]> findIdLocationAndSalary(@Param("userId") Long userId);

    // SAME RULE AS countReachedInterviewStage, BUT RETURNS THE IDS
    @Query("""
            SELECT a.id FROM JobApplication a
            WHERE a.user.id = :userId
              AND (
                   a.status IN :statuses
                   OR EXISTS (
                       SELECT 1 FROM StatusHistory h
                       WHERE h.application = a
                         AND h.toStatus IN :statuses
                   )
                   OR EXISTS (
                       SELECT 1 FROM Interview i
                       WHERE i.application = a
                   )
              )
            """)
    List<Long> findIdsReachedInterviewStage(
            @Param("userId") Long userId,
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // SAME RULE AS countEverReachedStatus, BUT RETURNS THE IDS
    @Query("""
            SELECT a.id FROM JobApplication a
            WHERE a.user.id = :userId
              AND (
                   a.status IN :statuses
                   OR EXISTS (
                       SELECT 1 FROM StatusHistory h
                       WHERE h.application = a
                         AND h.toStatus IN :statuses
                   )
              )
            """)
    List<Long> findIdsEverReachedStatus(
            @Param("userId") Long userId,
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // APPLICATIONS THAT EVER HAD ONE OF THE GIVEN STATUSES (each counted once):
    // currently in one of them, or the status history shows it. An offer that
    // was later withdrawn or declined still counts as an offer received.
    @Query("""
            SELECT COUNT(a) FROM JobApplication a
            WHERE a.user.id = :userId
              AND (
                   a.status IN :statuses
                   OR EXISTS (
                       SELECT 1 FROM StatusHistory h
                       WHERE h.application = a
                         AND h.toStatus IN :statuses
                   )
              )
            """)
    long countEverReachedStatus(
            @Param("userId") Long userId,
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // STATUS DISTRIBUTION: rows of [ApplicationStatus, Long]
    @Query("""
            SELECT a.status, COUNT(a)
            FROM JobApplication a
            WHERE a.user.id = :userId
            GROUP BY a.status
            """)
    List<Object[]> countGroupedByStatus(@Param("userId") Long userId);
}
