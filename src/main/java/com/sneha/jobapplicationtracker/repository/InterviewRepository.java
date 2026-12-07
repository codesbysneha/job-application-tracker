package com.sneha.jobapplicationtracker.repository;

import com.sneha.jobapplicationtracker.entity.Interview;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findAllByOrderByScheduledAtAsc();
}