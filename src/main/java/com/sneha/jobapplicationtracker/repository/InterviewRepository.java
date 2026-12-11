
package com.sneha.jobapplicationtracker.repository;

import com.sneha.jobapplicationtracker.entity.Interview;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    // FIND ALL INTERVIEWS ORDERED BY SCHEDULED DATE
    List<Interview> findAllByOrderByScheduledAtAsc();

    // ONE ROW PER APPLICATION WITH INTERVIEWS:
    // [appliedDate, first interview date]
    @Query("""
            SELECT a.appliedDate, MIN(i.scheduledAt)
            FROM Interview i
            JOIN i.application a
            GROUP BY a.id, a.appliedDate
            """)
    List<Object[]> findAppliedDateAndFirstInterview();
}
