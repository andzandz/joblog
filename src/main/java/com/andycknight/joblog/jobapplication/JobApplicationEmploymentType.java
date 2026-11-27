package com.andycknight.joblog.jobapplication;

import lombok.Getter;

@Getter
public enum JobApplicationEmploymentType {
    PERMANENT("Permanent"),
    FIXED_TERM("FTC"),
    CONTRACT("Contract");

    private final String label;

    JobApplicationEmploymentType(String label) {
        this.label = label;
    }
}
