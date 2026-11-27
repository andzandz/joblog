package com.andycknight.joblog.jobapplication;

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
    PasswordEncoder passwordEncoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest");

    @BeforeEach
    void clearDatabaseAndCreateUser() {
        userRepository.deleteAllInBatch();
        jobApplicationRepository.deleteAllInBatch();
        userRepository.save(new User("existinguser", passwordEncoder.encode("existingpassword"), true));
    }


    @Test
    void createJobApplicationDisplaysValidationForMissingRole() throws Exception {
        mockMvc.perform(
                        post("/applications/create")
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
    void createJobApplicationDisplaysValidationForMissingCompanyAndRecruiter() throws Exception {
        mockMvc.perform(
                        post("/applications/create")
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
    void createJobApplicationStoresNewJobApplicationWithCompanyAndRecruiterSuccessfully() throws Exception {
        mockMvc.perform(
                        post("/applications/create")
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
    void createJobApplicationStoresNewJobApplicationWithCompanyButRecruiterBlankSuccessfully() throws Exception {
        mockMvc.perform(
                        post("/applications/create")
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
    void createJobApplicationStoresNewJobApplicationWithRecruiterButCompanyBlankSuccessfully() throws Exception {
        mockMvc.perform(
                        post("/applications/create")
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
    void createJobApplicationStoresNewJobApplicationWithAllFields() throws Exception {
        mockMvc.perform(
                        post("/applications/create")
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

}