package com.andycknight.joblog.jobapplication;

import lombok.Getter;

@Getter
public enum JobApplicationStatus {
    SAVED("Saved"),
    SAVED_UNAVAILABLE("Saved (unavailable)"),
    APPLIED("Applied"),
    SCREENED("Screened"),
    INTERVIEW_BOOKED("Interview booked"),
    INTERVIEWED("Interviewed"),
    JOB_OFFERED("Job offered"),
    OFFER_ACCEPTED("Offer accepted");

    private final String label;

    JobApplicationStatus(String label) {
        this.label = label;
    }
}
