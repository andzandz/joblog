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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CreateJobApplicationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private TagRepository tagRepository;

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
        User user = userRepository.save(
                new User("existinguser", passwordEncoder.encode("existingpassword"), true));
        User user2 = userRepository.save(
                new User("anotheruser", passwordEncoder.encode("anotherpassword"), true));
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
    void storeJobApplicationDisplaysValidationForMissingRole() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd")
                                .param("recruiterName", "Example Recruitment")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("applications/create"))
                .andExpect(model().attributeHasFieldErrorCode("createJobApplicationForm", "role", "NotBlank"))
                .andExpect(content().string(containsString("Role is required")));

        assertThat(jobApplicationRepository.findAll()).size().isEqualTo(0);
    }

    @Test
    void storeJobApplicationDisplaysValidationForMissingCompanyAndRecruiter() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("role", "Example Engineer")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("applications/create"))
                .andExpect(model().attributeHasFieldErrorCode("createJobApplicationForm", "companyOrRecruiterPresent", "AssertTrue"))
                .andExpect(content().string(containsString("Company or recruiter is required")));

        assertThat(jobApplicationRepository.findAll()).size().isEqualTo(0);
    }

    @Test
    void storeJobApplicationStoresNewJobApplicationWithCompanyAndRecruiterSuccessfully() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd")
                                .param("recruiterName", "Example Recruitment")
                                .param("role", "Example Engineer")
                                .param("workplaceType", "")
                )
                .andExpect(redirectedUrl("/applications"));

        assertThat(jobApplicationRepository.findAll())
                .extracting(JobApplication::getRole)
                .contains("Example Engineer");

        assertThat(jobApplicationRepository.count()).isEqualTo(1);

        JobApplication jobApplication = jobApplicationRepository.findAll().stream()
                .filter(ja -> ja.getRole().equals("Example Engineer"))
                .findFirst()
                .orElseThrow();

        assertThat(jobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(jobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
        assertThat(jobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(jobApplication.getLocation()).isNull();
        assertThat(jobApplication.getEmploymentType()).isNull();
        assertThat(jobApplication.getWorkplaceType()).isNull();
        assertThat(jobApplication.getListingUrl()).isNull();
    }

    @Test
    void storeJobApplicationStoresNewJobApplicationWithCompanyButRecruiterBlankSuccessfully() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd")
                                .param("role", "Example Engineer")
                                .param("workplaceType", "")
                )
                .andExpect(redirectedUrl("/applications"));

        assertThat(jobApplicationRepository.findAll())
                .extracting(JobApplication::getRole)
                .contains("Example Engineer");

        assertThat(jobApplicationRepository.count()).isEqualTo(1);

        JobApplication jobApplication = jobApplicationRepository.findAll().stream()
                .filter(ja -> ja.getRole().equals("Example Engineer"))
                .findFirst()
                .orElseThrow();

        assertThat(jobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(jobApplication.getRecruiterName()).isNull();
        assertThat(jobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(jobApplication.getLocation()).isNull();
        assertThat(jobApplication.getEmploymentType()).isNull();
        assertThat(jobApplication.getWorkplaceType()).isNull();
        assertThat(jobApplication.getListingUrl()).isNull();
    }

    @Test
    void storeJobApplicationStoresNewJobApplicationWithRecruiterButCompanyBlankSuccessfully() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("recruiterName", "Example Recruitment")
                                .param("role", "Example Engineer")
                                .param("workplaceType", "")
                )
                .andExpect(redirectedUrl("/applications"));

        assertThat(jobApplicationRepository.findAll())
                .extracting(JobApplication::getRole)
                .contains("Example Engineer");

        assertThat(jobApplicationRepository.count()).isEqualTo(1);

        JobApplication jobApplication = jobApplicationRepository.findAll().stream()
                .filter(ja -> ja.getRole().equals("Example Engineer"))
                .findFirst()
                .orElseThrow();

        assertThat(jobApplication.getCompanyName()).isNull();
        assertThat(jobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
        assertThat(jobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(jobApplication.getLocation()).isNull();
        assertThat(jobApplication.getEmploymentType()).isNull();
        assertThat(jobApplication.getWorkplaceType()).isNull();
        assertThat(jobApplication.getListingUrl()).isNull();
    }

    @Test
    void storeJobApplicationStoresNewJobApplicationWithAllFields() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd")
                                .param("recruiterName", "Example Recruitment")
                                .param("role", "Example Engineer")
                                .param("location", "Exampleville")
                                .param("workplaceType", "HYBRID")
                                .param("employmentType", "PERMANENT")
                                .param("listingUrl", "example-test.andycknight.com/jobs/example-engineer")
                )
                .andExpect(redirectedUrl("/applications"));

        assertThat(jobApplicationRepository.findAll())
                .extracting(JobApplication::getRole)
                .contains("Example Engineer");

        assertThat(jobApplicationRepository.count()).isEqualTo(1);

        JobApplication jobApplication = jobApplicationRepository.findAll().stream()
                .filter(ja -> ja.getRole().equals("Example Engineer"))
                .findFirst()
                .orElseThrow();

        assertThat(jobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(jobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
        assertThat(jobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(jobApplication.getLocation()).isEqualTo("Exampleville");
        assertThat(jobApplication.getEmploymentType()).isEqualTo(JobApplicationEmploymentType.PERMANENT);
        assertThat(jobApplication.getWorkplaceType()).isEqualTo(JobApplicationWorkplaceType.HYBRID);
        assertThat(jobApplication.getListingUrl()).isEqualTo("example-test.andycknight.com/jobs/example-engineer");
    }

    @Test
    void storeJobApplicationStoresNewJobApplicationWithAllFieldsAndTags() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd")
                                .param("recruiterName", "Example Recruitment")
                                .param("role", "Example Engineer")
                                .param("location", "Exampleville")
                                .param("workplaceType", "HYBRID")
                                .param("employmentType", "PERMANENT")
                                .param("listingUrl", "example-test.andycknight.com/jobs/example-engineer")
                                .param("_tagIds", "on")
                                .param(
                                        "tagIds",
                                        Long.toString(tag1.getId()),
                                        Long.toString(tag3.getId())
                                )
                )
                .andExpect(redirectedUrl("/applications"));

        assertThat(jobApplicationRepository.findAll())
                .extracting(JobApplication::getRole)
                .contains("Example Engineer");

        assertThat(jobApplicationRepository.count()).isEqualTo(1);

        JobApplication jobApplication = jobApplicationRepository.findAll().stream()
                .filter(ja -> ja.getRole().equals("Example Engineer"))
                .findFirst()
                .orElseThrow();

        assertThat(jobApplication.getCompanyName()).isEqualTo("Example Ltd");
        assertThat(jobApplication.getRecruiterName()).isEqualTo("Example Recruitment");
        assertThat(jobApplication.getRole()).isEqualTo("Example Engineer");
        assertThat(jobApplication.getLocation()).isEqualTo("Exampleville");
        assertThat(jobApplication.getEmploymentType()).isEqualTo(JobApplicationEmploymentType.PERMANENT);
        assertThat(jobApplication.getWorkplaceType()).isEqualTo(JobApplicationWorkplaceType.HYBRID);
        assertThat(jobApplication.getListingUrl()).isEqualTo("example-test.andycknight.com/jobs/example-engineer");

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag1);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag2);
        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag3);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(anotherUsersTag);
    }

    @Test
    void storeJobApplicationStoresNewJobApplicationWithAllFieldsAndTagsButExcludesAnotherUsersTags() throws Exception {
        mockMvc.perform(
                        post("/applications")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("companyName", "Example Ltd")
                                .param("recruiterName", "Example Recruitment")
                                .param("role", "Example Engineer")
                                .param("location", "Exampleville")
                                .param("workplaceType", "HYBRID")
                                .param("employmentType", "PERMANENT")
                                .param("listingUrl", "example-test.andycknight.com/jobs/example-engineer")
                                .param("_tagIds", "on")
                                .param(
                                        "tagIds",
                                        Long.toString(tag1.getId()),
                                        Long.toString(anotherUsersTag.getId())
                                )
                )
                .andExpect(redirectedUrl("/applications"));

        assertThat(jobApplicationRepository.findAll())
                .extracting(JobApplication::getRole)
                .contains("Example Engineer");

        assertThat(jobApplicationRepository.count()).isEqualTo(1);

        JobApplication jobApplication = jobApplicationRepository.findAll().stream()
                .filter(ja -> ja.getRole().equals("Example Engineer"))
                .findFirst()
                .orElseThrow();

        JobApplication reloadedJobApplication = jobApplicationRepository.findWithAppliedTagsById(jobApplication.getId())
                .orElseThrow(() -> new AssertionError("Job application " + jobApplication.getId() + " no longer exists"));

        assertThat(reloadedJobApplication.getAppliedTags()).contains(tag1);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag2);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(tag3);
        assertThat(reloadedJobApplication.getAppliedTags()).doesNotContain(anotherUsersTag);
    }

}