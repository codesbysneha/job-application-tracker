package com.sneha.jobapplicationtracker.repository;

import com.sneha.jobapplicationtracker.entity.StatusHistory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusHistoryRepository
        extends JpaRepository<StatusHistory, Long> {

    // Oldest first; the ID breaks ties between changes in the same instant.
    List<StatusHistory> findByApplicationIdOrderByChangedAtAscIdAsc(
            Long applicationId
    );
}
