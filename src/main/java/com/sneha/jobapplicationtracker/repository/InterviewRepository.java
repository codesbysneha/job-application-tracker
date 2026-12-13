
package com.sneha.jobapplicationtracker.repository;

import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    // FIND ALL INTERVIEWS ORDERED BY SCHEDULED DATE
    List<Interview> findAllByOrderByScheduledAtAsc();

    // ONE ROW PER APPLICATION WITH INTERVIEWS:
    // [appliedDate, first interview date]
    // Interviews with an excluded status (for example Cancelled or Missed)
    // do not count as the first interview.
    @Query("""
            SELECT a.appliedDate, MIN(i.scheduledAt)
            FROM Interview i
            JOIN i.application a
            WHERE i.status NOT IN :excludedStatuses
            GROUP BY a.id, a.appliedDate
            """)
    List<Object[]> findAppliedDateAndFirstInterview(
            @Param("excludedStatuses") Collection<InterviewStatus> excludedStatuses
    );
}
