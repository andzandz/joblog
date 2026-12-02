package com.andycknight.joblog.jobapplication;

public record JobApplicationFilter(boolean closedByNull, boolean closedByNotNull, JobApplicationStatus[] statuses, Long tagId) {}