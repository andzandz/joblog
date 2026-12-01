package com.andycknight.joblog.jobapplication;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>
{
    Optional<JobApplication> findById(long id);
    @EntityGraph(attributePaths = "appliedTags")
    Optional<JobApplication> findWithAppliedTagsById(long id);

    @EntityGraph(attributePaths = "appliedTags")
    Optional<JobApplication> findWithAppliedTagsByIdAndUserId(long id, Long userId);

    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdOrderByCreatedAtDesc(Long userId);
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdAndClosedByInOrderByCreatedAtDesc(Long userId, JobApplicationClosedBy[] closedBy);
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdAndStatusInOrderByCreatedAtDesc(Long userId, JobApplicationStatus[] closedBy);
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(Long userId, JobApplicationStatus[] closedBy);
}