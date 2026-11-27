package com.andycknight.joblog.jobapplication;

public enum JobApplicationEmploymentType {
    PERMANENT("Permanent"),
    CONTRACT("Contract"),
    FIXED_TERM("FTC");

    private final String label;

    JobApplicationEmploymentType(String label) {
        this.label = label;
    }
}
