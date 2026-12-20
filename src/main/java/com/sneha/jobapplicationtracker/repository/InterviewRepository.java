
package com.sneha.jobapplicationtracker.repository;

import com.sneha.jobapplicationtracker.entity.Interview;
import com.sneha.jobapplicationtracker.enums.InterviewStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    // THIS USER'S INTERVIEWS ORDERED BY SCHEDULED DATE
    // (an interview belongs to a user through its application)
    List<Interview> findAllByApplicationUserIdOrderByScheduledAtAsc(Long userId);

    // ONE INTERVIEW OF THIS USER (empty when it belongs to someone else)
    Optional<Interview> findByIdAndApplicationUserId(Long id, Long userId);

    long countByApplicationUserId(Long userId);

    // ONE ROW PER APPLICATION WITH INTERVIEWS:
    // [appliedDate, first interview date]
    // Interviews with an excluded status (for example Cancelled or Missed)
    // do not count as the first interview.
    @Query("""
            SELECT a.appliedDate, MIN(i.scheduledAt)
            FROM Interview i
            JOIN i.application a
            WHERE a.user.id = :userId
              AND i.status NOT IN :excludedStatuses
            GROUP BY a.id, a.appliedDate
            """)
    List<Object[]> findAppliedDateAndFirstInterview(
            @Param("userId") Long userId,
            @Param("excludedStatuses") Collection<InterviewStatus> excludedStatuses
    );
}
