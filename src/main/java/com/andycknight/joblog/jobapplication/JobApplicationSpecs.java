package com.andycknight.joblog.jobapplication;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

public final class JobApplicationSpecs {
    private JobApplicationSpecs() {
    }

    public static Specification<JobApplication> matching(Long userId, JobApplicationFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("userId"), userId));

            if (filter.closedByNull()) {
                predicates.add(root.get("closedBy").isNull());
            }
            if (filter.closedByNotNull()) {
                predicates.add(root.get("closedBy").isNotNull());
            }
            if (filter.statuses() != null && filter.statuses().length > 0) {
                predicates.add(root.get("status").in(filter.statuses()));
            }
            if (filter.tagId() != null) {
                predicates.add(cb.equal(root.join("appliedTags").get("id"), filter.tagId()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
