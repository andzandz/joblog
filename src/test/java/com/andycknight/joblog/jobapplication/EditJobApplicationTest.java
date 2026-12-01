package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.tag.Tag;
import com.andycknight.joblog.tag.TagRepository;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class EditJobApplicationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private TagRepository tagRepository;

    private JobApplication jobApplication;
    private Tag tag1;
    private Tag tag2;
    private Tag tag3;
    private Tag anotherUsersTag;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest");

    @BeforeEach
    void clearDatabaseAndCreateUser() {
        userRepository.deleteAllInBatch();
        jobApplicationRepository.deleteAllInBatch();
        User user = userRepository.save(new User("existinguser", passwordEncoder.encode("existingpassword"), true));
        User user2 = userRepository.save(new User("existinguser2", passwordEncoder.encode("existingpassword"), true));
        jobApplication = jobApplicationRepository.save(new JobApplication(
                user.getId(),
                "Example Ltd",
                "Example Recruitment",
                "Example Engineer",
                null, null, null, null
        ));

        tag1 = tagRepository.save(
                new Tag(user.getId(), "Tag 1", null)
        );
        tag2 = tagRepository.save(
                new Tag(user.getId(), "Tag 2", null)
        );
        tag3 = tagRepository.save(
                new Tag(user.getId(), "Tag 3", null)
        );
        anotherUsersTag = tagRepository.save(
                new Tag(user2.getId(), "Another User's Tag", null)
        );
    }


    @Test
    void editJobApplicationReturnsHttp302WhenNotLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/applications/" + jobApplication.getId() + "/edit")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void editJobApplicationReturnsHttp404WhenApplicationBelongsToAnotherUser() throws Exception {
        mockMvc.perform(
                        get("/applications/" + jobApplication.getId() + "/edit")
                                .with(user("existinguser2"))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void editJobApplicationDisplaysEditFormForValidJobApplication() throws Exception {
        mockMvc.perform(
                        get("/applications/" + jobApplication.getId() + "/edit")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "<form ",
                        "Company:",
                        "Example Ltd",
                        "Recruiter:",
                        "Example Recruitment",
                        "Role:",
                        "Example Engineer",
                        "</form>"
                )));
    }

    @Test
    void updateJobApplicationShowsValidationErrorWhenRoleMissing() throws Exception {
        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("applications/edit"))
                .andExpect(model().attributeHasFieldErrorCode("updateJobApplicationForm", "role", "NotBlank"))
                .andExpect(content().string(containsString("Role is required")));

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
    }

    @Test
    void updateJobApplicationShowsValidationErrorWhenCompanyAndRecruiterMissing() throws Exception {
        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("role", "Example Engineer updated")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("applications/edit"))
                .andExpect(model().attributeHasFieldErrorCode("updateJobApplicationForm", "companyOrRecruiterPresent", "AssertTrue"))
                .andExpect(content().string(containsString("Company or recruiter is required")));

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
    }

    @Test
    void updateJobApplicationUpdatesMinimalFieldsSuccessfully() throws Exception {
        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "SAVED_UNAVAILABLE")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd updated");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment updated");
        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer updated");
        assertThat(reloadedJobApplication.getCreatedAt()).isEqualTo(this.jobApplication.getCreatedAt());
        assertThat(reloadedJobApplication.getLocation()).isNull();
        assertThat(reloadedJobApplication.getWorkplaceType()).isNull();
        assertThat(reloadedJobApplication.getEmploymentType()).isNull();
        assertThat(reloadedJobApplication.getListingUrl()).isNull();
        assertThat(reloadedJobApplication.getStatus()).isEqualTo(JobApplicationStatus.SAVED_UNAVAILABLE);
    }

    @ParameterizedTest
    @MethodSource("appliedAtStatusProvider")
    void jobApplicationAppliedAtUpdatedCorrectly(JobApplicationStatus existingStatus, Instant existingAppliedAt, JobApplicationStatus updatedStatus, Instant expectedAppliedAt) throws Exception {
        jobApplication.setStatus(existingStatus);
        jobApplication.setAppliedAt(existingAppliedAt);
        jobApplicationRepository.save(jobApplication);

        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", updatedStatus.name())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getCreatedAt()).isEqualTo(this.jobApplication.getCreatedAt());
        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd updated");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment updated");
        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer updated");
        assertThat(reloadedJobApplication.getStatus()).isEqualTo(updatedStatus);
        if (expectedAppliedAt == null) {
            assertThat(reloadedJobApplication.getAppliedAt()).isNull();
        } else {
            assertThat(reloadedJobApplication.getAppliedAt()).isCloseTo(expectedAppliedAt, within(3, ChronoUnit.SECONDS));
        }
    }

    static Stream<Arguments> closedAtStatusProvider() {
        return Stream.of(
                arguments(JobApplicationClosedBy.CANDIDATE, null, JobApplicationClosedBy.CANDIDATE, null),
                arguments(JobApplicationClosedBy.CANDIDATE, null, JobApplicationClosedBy.COMPANY, null),
                arguments(JobApplicationClosedBy.COMPANY, null, JobApplicationClosedBy.COMPANY, null),
                arguments(JobApplicationClosedBy.COMPANY, null, JobApplicationClosedBy.CANDIDATE, null),

                arguments(null, null, JobApplicationClosedBy.CANDIDATE, Instant.now()),
                arguments(null, null, JobApplicationClosedBy.COMPANY, Instant.now()),

                arguments(JobApplicationClosedBy.CANDIDATE, Instant.parse("2026-11-01T12:00:00Z"), JobApplicationClosedBy.CANDIDATE, Instant.parse("2026-11-01T12:00:00Z")),
                arguments(JobApplicationClosedBy.CANDIDATE, Instant.parse("2026-11-01T12:00:00Z"), JobApplicationClosedBy.COMPANY, Instant.parse("2026-11-01T12:00:00Z")),
                arguments(JobApplicationClosedBy.COMPANY, Instant.parse("2026-11-01T12:00:00Z"), JobApplicationClosedBy.COMPANY, Instant.parse("2026-11-01T12:00:00Z")),
                arguments(JobApplicationClosedBy.COMPANY, Instant.parse("2026-11-01T12:00:00Z"), JobApplicationClosedBy.CANDIDATE, Instant.parse("2026-11-01T12:00:00Z")),

                arguments(JobApplicationClosedBy.CANDIDATE, Instant.parse("2026-11-01T12:00:00Z"), null, null),
                arguments(JobApplicationClosedBy.CANDIDATE, Instant.parse("2026-11-01T12:00:00Z"), null, null),
                arguments(JobApplicationClosedBy.COMPANY, Instant.parse("2026-11-01T12:00:00Z"), null, null),
                arguments(JobApplicationClosedBy.COMPANY, Instant.parse("2026-11-01T12:00:00Z"), null, null)
        );
    }

    @ParameterizedTest
    @MethodSource("closedAtStatusProvider")
    void jobApplicationClosedAtUpdatedCorrectly(JobApplicationClosedBy existingClosedBy, Instant existingClosedAt, JobApplicationClosedBy updatedClosedBy, Instant expectedClosedAt) throws Exception {
        jobApplication.setClosedBy(existingClosedBy);
        jobApplication.setClosedAt(existingClosedAt);
        jobApplicationRepository.save(jobApplication);

        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "APPLIED")
                                .param("closedBy", updatedClosedBy == null ? "" : updatedClosedBy.name())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getCreatedAt()).isEqualTo(this.jobApplication.getCreatedAt());
        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd updated");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment updated");
        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer updated");
        assertThat(reloadedJobApplication.getStatus()).isEqualTo(JobApplicationStatus.APPLIED);
        assertThat(reloadedJobApplication.getClosedBy()).isEqualTo(updatedClosedBy);
        if (expectedClosedAt == null) {
            assertThat(reloadedJobApplication.getClosedAt()).isNull();
        } else {
            assertThat(reloadedJobApplication.getClosedAt()).isCloseTo(expectedClosedAt, within(3, ChronoUnit.SECONDS));
        }
    }

    static Stream<Arguments> appliedAtStatusProvider() {
        return Stream.of(
                arguments(JobApplicationStatus.SAVED, null, JobApplicationStatus.SAVED, null),
                arguments(JobApplicationStatus.SAVED, null, JobApplicationStatus.SAVED_UNAVAILABLE, null),
                arguments(JobApplicationStatus.SAVED, null, JobApplicationStatus.INTERVIEW_BOOKED, null),
                arguments(JobApplicationStatus.SAVED, null, JobApplicationStatus.INTERVIEWED, null),
                arguments(JobApplicationStatus.SAVED, null, JobApplicationStatus.APPLIED, Instant.now()),
                arguments(JobApplicationStatus.SAVED, Instant.parse("2026-11-01T12:00:00Z"), JobApplicationStatus.APPLIED, Instant.parse("2026-11-01T12:00:00Z")),
                arguments(JobApplicationStatus.APPLIED, Instant.parse("2026-11-01T12:00:00Z"), JobApplicationStatus.SAVED, Instant.parse("2026-11-01T12:00:00Z"))
        );
    }

    @Test
    void updateJobApplicationReturnsHttp404WhenJobApplicationBelongsToAnotherUser() throws Exception {
        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser2"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "SAVED_UNAVAILABLE")
                )
                .andExpect(status().isNotFound());

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(reloadedJobApplication.getCreatedAt()).isEqualTo(this.jobApplication.getCreatedAt());
        assertThat(reloadedJobApplication.getLocation()).isNull();
        assertThat(reloadedJobApplication.getWorkplaceType()).isNull();
        assertThat(reloadedJobApplication.getEmploymentType()).isNull();
        assertThat(reloadedJobApplication.getListingUrl()).isNull();
        assertThat(reloadedJobApplication.getStatus()).isEqualTo(JobApplicationStatus.SAVED);
    }

    @Test
    void updateJobApplicationUpdatesAllFieldsSuccessfully() throws Exception {
        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("location", "Example Location updated")
                                .param("workplaceType", "REMOTE")
                                .param("employmentType", "CONTRACT")
                                .param("listingUrl", "https://example.andycknight.com/job-updated")
                                .param("status", "INTERVIEWED")
                                .param("closedBy", "COMPANY")
                                .param("interviewStage", "1")
                                .param("interviewStageCount", "3")
                                // applied at
                                .param("nextInterviewAt", "2026-07-06T12:00") // A summer date, to ensure timezone conversion to UTC works
                                // closed at
                                .param("notes", "example notes updated")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getCreatedAt()).isEqualTo(this.jobApplication.getCreatedAt());
        assertThat(reloadedJobApplication.getCompanyName()).isEqualTo("Example Ltd updated");
        assertThat(reloadedJobApplication.getRecruiterName()).isEqualTo("Example Recruitment updated");
        assertThat(reloadedJobApplication.getRole()).isEqualTo("Example Engineer updated");
        assertThat(reloadedJobApplication.getLocation()).isEqualTo("Example Location updated");
        assertThat(reloadedJobApplication.getWorkplaceType()).isEqualTo(JobApplicationWorkplaceType.REMOTE);
        assertThat(reloadedJobApplication.getEmploymentType()).isEqualTo(JobApplicationEmploymentType.CONTRACT);
        assertThat(reloadedJobApplication.getListingUrl()).isEqualTo("https://example.andycknight.com/job-updated");
        assertThat(reloadedJobApplication.getStatus()).isEqualTo(JobApplicationStatus.INTERVIEWED);
        assertThat(reloadedJobApplication.getClosedBy()).isEqualTo(JobApplicationClosedBy.COMPANY);
        assertThat(reloadedJobApplication.getInterviewStage()).isEqualTo(1);
        assertThat(reloadedJobApplication.getInterviewStageCount()).isEqualTo(3);
        assertThat(reloadedJobApplication.getAppliedAt()).isNull();
        assertThat(reloadedJobApplication.getNextInterviewAt()).isEqualTo(Instant.parse("2026-07-06T11:00:00Z"));
        assertThat(reloadedJobApplication.getNotes()).isEqualTo("example notes updated");
    }

    @Test
    void updateJobApplicationAddsNewTagsCorrectly() throws Exception {
        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "INTERVIEWED")
                                .param("_tagIds", "on")
                                .param(
                                        "tagIds",
                                        Long.toString(tag1.getId()),
                                        Long.toString(tag3.getId())
                                )
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag1);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag2);
        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag3);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(anotherUsersTag);
    }

    @Test
    void updateJobApplicationRemovesTagsCorrectly() throws Exception {
        jobApplication.getAppliedTags().add(tag1);
        jobApplication.getAppliedTags().add(tag2);
        jobApplicationRepository.save(jobApplication);

        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "INTERVIEWED")
                                .param("_tagIds", "on")
                                .param(
                                        "tagIds",
                                        Long.toString(tag1.getId())
                                )
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag1);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag2);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag3);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(anotherUsersTag);
    }

    @Test
    void updateJobApplicationRemovesAllTagsCorrectly() throws Exception {
        jobApplication.getAppliedTags().add(tag1);
        jobApplication.getAppliedTags().add(tag2);
        jobApplicationRepository.save(jobApplication);

        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "INTERVIEWED")
                                .param("_tagIds", "on")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).isEmpty();
    }

    @Test
    void updateJobApplicationAddsAndRemovesTagsCorrectly() throws Exception {
        jobApplication.getAppliedTags().add(tag1);
        jobApplication.getAppliedTags().add(tag2);
        jobApplicationRepository.save(jobApplication);

        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "INTERVIEWED")
                                .param("_tagIds", "on")
                                .param(
                                        "tagIds",
                                        Long.toString(tag1.getId()),
                                        Long.toString(tag3.getId())
                                )
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag1);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag2);
        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag3);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(anotherUsersTag);
    }

    @Test
    void updateJobApplicationIgnoresAnotherUsersTags() throws Exception {
        jobApplication.getAppliedTags().add(tag1);
        jobApplication.getAppliedTags().add(tag2);
        jobApplicationRepository.save(jobApplication);

        mockMvc.perform(
                        patch("/applications/" + jobApplication.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd updated")
                                .param("recruiterName", "Example Recruitment updated")
                                .param("role", "Example Engineer updated")
                                .param("status", "INTERVIEWED")
                                .param("_tagIds", "on")
                                .param(
                                        "tagIds",
                                        Long.toString(tag1.getId()),
                                        Long.toString(anotherUsersTag.getId())
                                )
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications"));

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag1);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag2);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag3);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(anotherUsersTag);
    }
}