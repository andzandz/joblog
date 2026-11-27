package com.andycknight.joblog.jobapplication;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>
{
    Optional<JobApplication> findById(long id);
    List<JobApplication> findByUserIdOrderByCreatedAtDesc(Long userId);
}