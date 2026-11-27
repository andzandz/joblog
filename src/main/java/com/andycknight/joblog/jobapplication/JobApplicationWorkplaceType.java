package com.andycknight.joblog.jobapplication;

import lombok.Getter;

@Getter
public enum JobApplicationWorkplaceType {
    ON_SITE("On-site"),
    HYBRID("Hybrid"),
    REMOTE("Remote");

    private final String label;

    JobApplicationWorkplaceType(String label) {
        this.label = label;
    }
}
