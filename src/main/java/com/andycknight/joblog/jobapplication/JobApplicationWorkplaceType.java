package com.andycknight.joblog.jobapplication;

public enum JobApplicationWorkplaceType {
    ON_SITE("On-site"),
    HYBRID("Hybrid"),
    REMOTE("Remote");

    private final String label;

    JobApplicationWorkplaceType(String label) {
        this.label = label;
    }
}
