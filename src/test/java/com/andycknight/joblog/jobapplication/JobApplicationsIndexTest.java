package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.tag.Tag;
import com.andycknight.joblog.tag.TagRepository;
import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class JobApplicationsIndexTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private TagRepository tagRepository;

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
    void jobApplicationsIndexReturnsHttp302WhenNotLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/applications/")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void jobApplicationsIndexDisplaysListOfUserOwnedJobApplicationsOnly() throws Exception {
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
    void jobApplicationsIndexRedirectsWithoutParametersWhenBadParametersProvided() throws Exception {
        mockMvc.perform(
                        get("/applications")
                                .with(user("existinguser"))
                                .param("active", "foo")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/applications"));
    }

    @Test
    void jobApplicationsIndexWithClosedTrueDisplaysListOfUserOwnedClosedJobApplicationsOnly() throws Exception {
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

    private JobApplication seedJobApplication(String companyName, JobApplicationStatus status, JobApplicationClosedBy closedBy) {
        return seedJobApplication(companyName, status, closedBy, null);
    }

    private JobApplication seedJobApplication(String companyName, JobApplicationStatus status, JobApplicationClosedBy closedBy, Tag[] tags) {
        JobApplication jobApplication = new JobApplication(
                this.user.getId(),
                companyName,
                "Example Seeded Recruitment",
                "Example Seeded Engineer",
                null, null, null, null
        );
        jobApplication.setStatus(status);
        jobApplication.setClosedBy(closedBy);

        if(tags != null) {
            for (Tag tag : tags) {
                jobApplication.getAppliedTags().add(tag);
            }
        }

        jobApplicationRepository.save(jobApplication);

        return jobApplication;
    }

    @Test
    void jobApplicationsIndexWithStatusSavedDisplaysListOfUserOwnedSavedJobApplicationsOnly() throws Exception {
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
    void jobApplicationsIndexWithStatusAppliedDisplaysListOfUserOwnedAppliedJobApplicationsOnly() throws Exception {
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
    void jobApplicationsIndexWithActiveTrueDisplaysListOfActiveJobApplicationsOnly() throws Exception {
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

    @Test
    void jobApplicationsIndexWithTagIdDisplaysListOfJobApplicationsWithThatTagIdOnly() throws Exception {
        Tag tag1 = new Tag(this.user.getId(), "tag1", "Tag 1");
        tagRepository.save(tag1);
        Tag tag2 = new Tag(this.user.getId(), "tag2", "Tag 2");
        tagRepository.save(tag2);

        JobApplication jaSavedNone = this.seedJobApplication("Example Saved Ltd None", JobApplicationStatus.SAVED, null);
        JobApplication jaSaved1 = this.seedJobApplication("Example Saved Ltd 1", JobApplicationStatus.SAVED, null, new Tag[] {tag1});
        JobApplication jaSaved2 = this.seedJobApplication("Example Saved Ltd 2", JobApplicationStatus.SAVED, null, new Tag[] {tag2});
        JobApplication jaSavedBoth = this.seedJobApplication("Example Saved Ltd Both", JobApplicationStatus.SAVED, null, new Tag[] {tag1, tag2});

        JobApplication jaAppliedNone = this.seedJobApplication("Example Applied Ltd None", JobApplicationStatus.APPLIED, null);
        JobApplication jaApplied1 = this.seedJobApplication("Example Applied Ltd 1", JobApplicationStatus.APPLIED, null, new Tag[] {tag1});
        JobApplication jaApplied2 = this.seedJobApplication("Example Applied Ltd 2", JobApplicationStatus.APPLIED, null, new Tag[] {tag2});
        JobApplication jaAppliedBoth = this.seedJobApplication("Example Applied Ltd Both", JobApplicationStatus.APPLIED, null, new Tag[] {tag1,tag2});

        String body = mockMvc.perform(
                        get("/applications")
                                .param("tag", tag2.getId() + "")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Saved Ltd 2")))
                .andExpect(content().string(containsString("Example Saved Ltd Both")))
                .andExpect(content().string(containsString("Example Applied Ltd 2")))
                .andExpect(content().string(containsString("Example Applied Ltd Both")))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain(
                "Example Saved Ltd None",
                "Example Saved Ltd 1",
                "Example Applied Ltd None",
                "Example Applied Ltd 1"
        );
    }
}