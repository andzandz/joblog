package com.andycknight.joblog.jobapplication;

<<<<<<< Updated upstream
=======
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
>>>>>>> Stashed changes
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>, JpaSpecificationExecutor<JobApplication>
{
    Optional<JobApplication> findById(long id);
<<<<<<< Updated upstream
=======

    @Override
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findAll(Specification<JobApplication> spec, Sort sort);

>>>>>>> Stashed changes
    @EntityGraph(attributePaths = "appliedTags")
    Optional<JobApplication> findWithAppliedTagsById(long id);

    @EntityGraph(attributePaths = "appliedTags")
    Optional<JobApplication> findWithAppliedTagsByIdAndUserId(long id, Long userId);
<<<<<<< Updated upstream

    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdOrderByCreatedAtDesc(Long userId);
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdAndClosedByInOrderByCreatedAtDesc(Long userId, JobApplicationClosedBy[] closedBy);
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdAndStatusInOrderByCreatedAtDesc(Long userId, JobApplicationStatus[] closedBy);
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findWithAppliedTagsByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(Long userId, JobApplicationStatus[] closedBy);
=======
>>>>>>> Stashed changes
}