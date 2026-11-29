package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ListJobApplicationsTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    private User user;
    private JobApplication jobApplication;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest");

    @BeforeEach
    void clearDatabaseAndCreateUser() {
        userRepository.deleteAllInBatch();
        jobApplicationRepository.deleteAllInBatch();
        user = userRepository.save(new User("existinguser", passwordEncoder.encode("existingpassword"), true));
        jobApplication = jobApplicationRepository.save(new JobApplication(
                user.getId(),
                "Example Ltd",
                "Example Recruitment",
                "Example Engineer",
                null, null, null, null
        ));

        User user2 = userRepository.save(new User("existinguser2", passwordEncoder.encode("existingpassword"), true));
        jobApplicationRepository.save(new JobApplication(
                user2.getId(),
                "Example 2 Ltd",
                "Example 2 Recruitment",
                "Example 2 Engineer",
                null, null, null, null
        ));
    }


    @Test
    void listJobApplicationsReturnsHttp302WhenNotLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/applications/")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void listJobApplicationsDisplaysListOfUserOwnedJobApplicationsOnly() throws Exception {
        String body = mockMvc.perform(
                        get("/applications")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "Example Ltd",
                        "Example Recruitment",
                        "Example Engineer"
                )))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("Example 2 Ltd", "Example 2 Recruitment", "Example 2 Engineer");
    }

    @Test
    void listJobApplicationsRedirectsWithoutParametersWhenBadParametersProvided() throws Exception {
        mockMvc.perform(
                        get("/applications")
                                .with(user("existinguser"))
                                .param("active", "foo")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/applications"));
    }

    @Test
    void listJobApplicationsWithClosedTrueDisplaysListOfUserOwnedClosedJobApplicationsOnly() throws Exception {
        JobApplication jobApplication1 = new JobApplication(
                this.user.getId(),
                "Example Company Closed Ltd",
                "Example Company Closed Recruitment",
                "Example Company Closed Engineer",
                null, null, null, null
        );
        jobApplication1.setClosedBy(JobApplicationClosedBy.COMPANY);
        jobApplicationRepository.save(jobApplication1);

        JobApplication jobApplication2 = new JobApplication(
                this.user.getId(),
                "Example Candidate Closed Ltd",
                "Example Candidate Closed Recruitment",
                "Example Candidate Closed Engineer",
                null, null, null, null
        );
        jobApplication2.setClosedBy(JobApplicationClosedBy.CANDIDATE);
        jobApplicationRepository.save(jobApplication2);

        String body = mockMvc.perform(
                        get("/applications")
                                .param("closed", "true")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "Example Company Closed Ltd",
                        "Example Company Closed Recruitment",
                        "Example Company Closed Engineer"
                )))
                .andExpect(content().string(stringContainsInOrder(
                        "Example Candidate Closed Ltd",
                        "Example Candidate Closed Recruitment",
                        "Example Candidate Closed Engineer"
                )))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("Example Ltd", "Example Recruitment", "Example Engineer");
    }

    private void seedJobApplication(String companyName, JobApplicationStatus status, JobApplicationClosedBy closedBy) {
        JobApplication jobApplication = new JobApplication(
                this.user.getId(),
                companyName,
                "Example Seeded Recruitment",
                "Example Seeded Engineer",
                null, null, null, null
        );
        jobApplication.setStatus(status);
        jobApplication.setClosedBy(closedBy);
        jobApplicationRepository.save(jobApplication);
    }

    @Test
    void listJobApplicationsWithStatusSavedDisplaysListOfUserOwnedSavedJobApplicationsOnly() throws Exception {
        this.seedJobApplication("Example Saved Ltd", JobApplicationStatus.SAVED, null);
        this.seedJobApplication("Example Saved Unavailable Ltd", JobApplicationStatus.SAVED_UNAVAILABLE, null);
        this.seedJobApplication("Example Applied Ltd", JobApplicationStatus.APPLIED, null);
        this.seedJobApplication("Example Screened Ltd", JobApplicationStatus.SCREENED, null);
        this.seedJobApplication("Example Screened Closed Ltd", JobApplicationStatus.SCREENED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Interview booked Ltd", JobApplicationStatus.INTERVIEW_BOOKED, null);
        this.seedJobApplication("Example Interviewed Ltd", JobApplicationStatus.INTERVIEWED, null);
        this.seedJobApplication("Example Interviewed Closed Ltd", JobApplicationStatus.INTERVIEWED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Job offered Ltd", JobApplicationStatus.JOB_OFFERED, null);
        this.seedJobApplication("Example Offer accepted Ltd", JobApplicationStatus.OFFER_ACCEPTED, null);

        String body = mockMvc.perform(
                        get("/applications")
                                .param("status", "saved")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Saved Ltd")))
                .andExpect(content().string(containsString("Example Saved Unavailable Ltd")))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain(
                "Example Applied Ltd",
                "Example Screened Ltd",
                "Example Screened Closed Ltd",
                "Example Interview booked Ltd",
                "Example Interviewed Ltd",
                "Example Interviewed Closed Ltd",
                "Example Job offered Ltd",
                "Example Offer accepted Ltd"
        );
    }

    @Test
    void listJobApplicationsWithStatusAppliedDisplaysListOfUserOwnedAppliedJobApplicationsOnly() throws Exception {
        this.seedJobApplication("Example Saved Ltd", JobApplicationStatus.SAVED, null);
        this.seedJobApplication("Example Saved Unavailable Ltd", JobApplicationStatus.SAVED_UNAVAILABLE, null);
        this.seedJobApplication("Example Applied Ltd", JobApplicationStatus.APPLIED, null);
        this.seedJobApplication("Example Applied Closed Ltd", JobApplicationStatus.APPLIED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Screened Ltd", JobApplicationStatus.SCREENED, null);
        this.seedJobApplication("Example Screened Closed Ltd", JobApplicationStatus.SCREENED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Interview booked Ltd", JobApplicationStatus.INTERVIEW_BOOKED, null);
        this.seedJobApplication("Example Interviewed Ltd", JobApplicationStatus.INTERVIEWED, null);
        this.seedJobApplication("Example Interviewed Closed Ltd", JobApplicationStatus.INTERVIEWED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Job offered Ltd", JobApplicationStatus.JOB_OFFERED, null);
        this.seedJobApplication("Example Offer accepted Ltd", JobApplicationStatus.OFFER_ACCEPTED, null);

        String body = mockMvc.perform(
                        get("/applications")
                                .param("status", "applied")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Applied Ltd")))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain(
                "Example Saved Ltd",
                "Example Saved Unavailable Ltd",
                "Example Applied Closed Ltd",
                "Example Screened Ltd",
                "Example Screened Closed Ltd",
                "Example Interview booked Ltd",
                "Example Interviewed Ltd",
                "Example Interviewed Closed Ltd",
                "Example Job offered Ltd",
                "Example Offer accepted Ltd"
        );
    }

    @Test
    void listJobApplicationsWithActiveTrueDisplaysListOfActiveJobApplicationsOnly() throws Exception {
        this.seedJobApplication("Example Saved Ltd", JobApplicationStatus.SAVED, null);
        this.seedJobApplication("Example Saved Unavailable Ltd", JobApplicationStatus.SAVED_UNAVAILABLE, null);
        this.seedJobApplication("Example Applied Ltd", JobApplicationStatus.APPLIED, null);
        this.seedJobApplication("Example Applied Closed Ltd", JobApplicationStatus.APPLIED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Screened Ltd", JobApplicationStatus.SCREENED, null);
        this.seedJobApplication("Example Screened Closed Ltd", JobApplicationStatus.SCREENED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Interview booked Ltd", JobApplicationStatus.INTERVIEW_BOOKED, null);
        this.seedJobApplication("Example Interviewed Ltd", JobApplicationStatus.INTERVIEWED, null);
        this.seedJobApplication("Example Interviewed Closed Ltd", JobApplicationStatus.INTERVIEWED, JobApplicationClosedBy.COMPANY);
        this.seedJobApplication("Example Interviewed Withdrawn Ltd", JobApplicationStatus.INTERVIEWED, JobApplicationClosedBy.CANDIDATE);
        this.seedJobApplication("Example Job offered Ltd", JobApplicationStatus.JOB_OFFERED, null);
        this.seedJobApplication("Example Job offered Rejected Ltd", JobApplicationStatus.JOB_OFFERED, JobApplicationClosedBy.CANDIDATE);
        this.seedJobApplication("Example Offer accepted Ltd", JobApplicationStatus.OFFER_ACCEPTED, null);

        String body = mockMvc.perform(
                        get("/applications")
                                .param("active", "true")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Screened Ltd")))
                .andExpect(content().string(containsString("Example Interview booked Ltd")))
                .andExpect(content().string(containsString("Example Interviewed Ltd")))
                .andExpect(content().string(containsString("Example Job offered Ltd")))
                .andExpect(content().string(containsString("Example Offer accepted Ltd")))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain(
                "Example Saved Ltd",
                "Example Saved Unavailable Ltd",
                "Example Applied Ltd",
                "Example Applied Closed Ltd",
                "Example Screened Closed Ltd",
                "Example Interviewed Closed Ltd",
                "Example Interviewed Withdrawn Ltd",
                "Example Job offered Rejected Ltd"
        );
    }
}