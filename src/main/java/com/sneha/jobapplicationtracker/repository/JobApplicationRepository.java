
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

    // APPLICATIONS THAT REACHED THE INTERVIEW STAGE:
    // Current status is one of the given statuses,
    // OR they have at least one interview record.
    @Query("""
            SELECT COUNT(a) FROM JobApplication a
            WHERE a.status IN :statuses
               OR EXISTS (
                   SELECT 1 FROM Interview i
                   WHERE i.application = a
               )
            """)
    long countReachedInterviewStage(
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
