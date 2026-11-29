package com.andycknight.joblog.jobapplication;

import lombok.Getter;

@Getter
public enum JobApplicationClosedBy {
    CANDIDATE("Candidate"),
    COMPANY("Company");

    private final String label;

    JobApplicationClosedBy(String label) {
        this.label = label;
    }
}
