package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class JobApplicationTest {

    @Test
    void contextLoads() {
    }

    @ParameterizedTest
    @MethodSource("formattedStatusLabels")
    void formattedStatus(JobApplicationStatus status, JobApplicationClosedBy closedBy, String expectedString) {
        JobApplication jobApplication = new JobApplication(1L, "Example Ltd", "Example Recruitment", "Example Engineer");
        jobApplication.setStatus(status);
        jobApplication.setClosedBy(closedBy);
        assertEquals(expectedString, jobApplication.formattedStatus());
    }

    static Stream<Arguments> formattedStatusLabels() {
        return Stream.of(
                arguments(JobApplicationStatus.SAVED,               null,                               "Saved"),
                arguments(JobApplicationStatus.SAVED_UNAVAILABLE,   null,                               "Saved (unavailable)"),
                arguments(JobApplicationStatus.APPLIED,             null,                               "Applied"),
                arguments(JobApplicationStatus.APPLIED,             JobApplicationClosedBy.COMPANY,     "Applied (rejected)"),
                arguments(JobApplicationStatus.APPLIED,             JobApplicationClosedBy.CANDIDATE,   "Applied (withdrawn)"),
                arguments(JobApplicationStatus.SCREENED,            null,                               "Screened"),
                arguments(JobApplicationStatus.SCREENED,            JobApplicationClosedBy.COMPANY,     "Screened (rejected)"),
                arguments(JobApplicationStatus.SCREENED,            JobApplicationClosedBy.CANDIDATE,   "Screened (withdrawn)"),
                arguments(JobApplicationStatus.INTERVIEWED,         null,                               "Interviewed"),
                arguments(JobApplicationStatus.INTERVIEWED,         JobApplicationClosedBy.COMPANY,     "Interviewed (rejected)"),
                arguments(JobApplicationStatus.INTERVIEWED,         JobApplicationClosedBy.CANDIDATE,   "Interviewed (withdrawn)"),
                arguments(JobApplicationStatus.INTERVIEW_BOOKED,    null,                               "Interview booked"),
                arguments(JobApplicationStatus.INTERVIEW_BOOKED,    JobApplicationClosedBy.COMPANY,     "Interview booked (rejected)"),
                arguments(JobApplicationStatus.INTERVIEW_BOOKED,    JobApplicationClosedBy.CANDIDATE,   "Interview booked (withdrawn)"),
                arguments(JobApplicationStatus.JOB_OFFERED,         null,                               "Job offered"),
                arguments(JobApplicationStatus.JOB_OFFERED,         JobApplicationClosedBy.COMPANY,     "Job offered (withdrawn)"),
                arguments(JobApplicationStatus.JOB_OFFERED,         JobApplicationClosedBy.CANDIDATE,   "Job offered (rejected)")
        );
    }
}
