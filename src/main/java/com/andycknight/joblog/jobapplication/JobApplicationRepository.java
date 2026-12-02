package com.andycknight.joblog.jobapplication;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>, JpaSpecificationExecutor<JobApplication>
{
    Optional<JobApplication> findById(long id);

    @Override
    @EntityGraph(attributePaths = "appliedTags")
    List<JobApplication> findAll(Specification<JobApplication> spec, Sort sort);

    @EntityGraph(attributePaths = "appliedTags")
    Optional<JobApplication> findWithAppliedTagsById(long id);

    @EntityGraph(attributePaths = "appliedTags")
    Optional<JobApplication> findWithAppliedTagsByIdAndUserId(long id, Long userId);
}