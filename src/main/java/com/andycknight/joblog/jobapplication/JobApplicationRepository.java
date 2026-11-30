package com.andycknight.joblog.jobapplication;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>
{
    Optional<JobApplication> findById(long id);
    Optional<JobApplication> findByIdAndUserId(long id, Long userId);
    List<JobApplication> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<JobApplication> findByUserIdAndClosedByInOrderByCreatedAtDesc(Long userId, JobApplicationClosedBy[] closedBy);
    List<JobApplication> findByUserIdAndStatusInOrderByCreatedAtDesc(Long userId, JobApplicationStatus[] closedBy);
    List<JobApplication> findByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(Long userId, JobApplicationStatus[] closedBy);
}