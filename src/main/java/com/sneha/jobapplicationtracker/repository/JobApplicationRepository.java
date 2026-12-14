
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

public interface JobApplicationRepository
        extends JpaRepository<JobApplication, Long> {

    // SEARCH BY COMPANY NAME
    List<JobApplication> findByCompanyNameContainingIgnoreCase(
            String companyName
    );

    // FILTER BY STATUS
    List<JobApplication> findByStatus(ApplicationStatus status);

    // COUNT APPLICATIONS BY STATUS
    long countByStatus(ApplicationStatus status);

    // PAGINATED SEARCH BY COMPANY NAME
    Page<JobApplication> findByCompanyNameContainingIgnoreCase(
            String companyName,
            Pageable pageable
    );

    // PAGINATED FILTER BY STATUS
    Page<JobApplication> findByStatus(
            ApplicationStatus status,
            Pageable pageable
    );

    // FIND APPLICATION DATES FROM A GIVEN DAY (WEEKLY ANALYTICS)
    @Query("SELECT a.appliedDate FROM JobApplication a WHERE a.appliedDate >= :from")
    List<LocalDate> findAppliedDatesFrom(@Param("from") LocalDate from);

    // APPLICATIONS THAT REACHED THE INTERVIEW STAGE (each counted once):
    // the current status is one of the given statuses, OR the status history
    // shows one of them at some point, OR the application has an interview.
    @Query("""
            SELECT COUNT(a) FROM JobApplication a
            WHERE a.status IN :statuses
               OR EXISTS (
                   SELECT 1 FROM StatusHistory h
                   WHERE h.application = a
                     AND h.toStatus IN :statuses
               )
               OR EXISTS (
                   SELECT 1 FROM Interview i
                   WHERE i.application = a
               )
            """)
    long countReachedInterviewStage(
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // ID, LOCATION AND SALARY OF EVERY APPLICATION (for location/salary analytics)
    @Query("SELECT a.id, a.location, a.salary FROM JobApplication a")
    List<Object[]> findIdLocationAndSalary();

    // SAME RULE AS countReachedInterviewStage, BUT RETURNS THE IDS
    @Query("""
            SELECT a.id FROM JobApplication a
            WHERE a.status IN :statuses
               OR EXISTS (
                   SELECT 1 FROM StatusHistory h
                   WHERE h.application = a
                     AND h.toStatus IN :statuses
               )
               OR EXISTS (
                   SELECT 1 FROM Interview i
                   WHERE i.application = a
               )
            """)
    List<Long> findIdsReachedInterviewStage(
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // SAME RULE AS countEverReachedStatus, BUT RETURNS THE IDS
    @Query("""
            SELECT a.id FROM JobApplication a
            WHERE a.status IN :statuses
               OR EXISTS (
                   SELECT 1 FROM StatusHistory h
                   WHERE h.application = a
                     AND h.toStatus IN :statuses
               )
            """)
    List<Long> findIdsEverReachedStatus(
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // APPLICATIONS THAT EVER HAD ONE OF THE GIVEN STATUSES (each counted once):
    // currently in one of them, or the status history shows it. An offer that
    // was later withdrawn or declined still counts as an offer received.
    @Query("""
            SELECT COUNT(a) FROM JobApplication a
            WHERE a.status IN :statuses
               OR EXISTS (
                   SELECT 1 FROM StatusHistory h
                   WHERE h.application = a
                     AND h.toStatus IN :statuses
               )
            """)
    long countEverReachedStatus(
            @Param("statuses") Collection<ApplicationStatus> statuses
    );

    // STATUS DISTRIBUTION: rows of [ApplicationStatus, Long]
    @Query("""
            SELECT a.status, COUNT(a)
            FROM JobApplication a
            GROUP BY a.status
            """)
    List<Object[]> countGroupedByStatus();
}
