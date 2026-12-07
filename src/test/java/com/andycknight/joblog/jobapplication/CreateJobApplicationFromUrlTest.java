package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.ArgumentMatchers.anyString;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CreateJobApplicationFromUrlTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @MockitoBean
    JobAdvertDetailsExtractor jobAdvertDetailsExtractor;

    @MockitoBean
    CreateJobApplicationFromUrlRateLimiter createJobApplicationFromUrlRateLimiter;

    @Autowired
    PasswordEncoder passwordEncoder;

    private static final String LISTING_URL = "https://example.andycknight.com/jobs/123";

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
    void createJobApplicationFromUrlDisplaysValidationForMissingListingUrl() throws Exception {
        mockMvc.perform(post("/applications/create-from-url")
                                .with(user("existinguser"))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("applications/index"))
                .andExpect(model().attributeHasFieldErrorCode("createJobApplicationFromUrlForm", "listingUrl", "NotBlank"))
                .andExpect(content().string(containsString("Listing URL is required")));

        assertThat(jobApplicationRepository.findAll()).size().isEqualTo(0);

        verifyNoInteractions(jobAdvertDetailsExtractor);
        verifyNoInteractions(createJobApplicationFromUrlRateLimiter);
    }

    @Test
    void createJobApplicationFromUrlStoresJobApplicationWhenSuccessful() throws Exception {
        when(createJobApplicationFromUrlRateLimiter.tryConsume()).thenReturn(true);

        when(jobAdvertDetailsExtractor.extract(LISTING_URL)).thenReturn(
                new JobAdvertDetails("Example Ltd", null, "Example Engineer", "London",
                JobApplicationWorkplaceType.HYBRID, JobApplicationEmploymentType.PERMANENT)
        );

        mockMvc.perform(post("/applications/create-from-url")
                        .with(user("existinguser"))
                        .with(csrf())
                        .param("listingUrl", LISTING_URL)
                ).andExpect(redirectedUrl("/applications"));

        verify(jobAdvertDetailsExtractor).extract(LISTING_URL);

        assertThat(jobApplicationRepository.findAll())
                .singleElement()
                .satisfies(saved -> {
                    assertThat(saved.getCompanyName()).isEqualTo("Example Ltd");
                    assertThat(saved.getRole()).isEqualTo("Example Engineer");
                    assertThat(saved.getListingUrl()).isEqualTo(LISTING_URL);
                });
    }

    @Test
    void createJobApplicationFromUrlRedirectsWithStatusCodeWhenSiteReturnsHttpError() throws Exception {
        when(createJobApplicationFromUrlRateLimiter.tryConsume()).thenReturn(true);

        when(jobAdvertDetailsExtractor.extract(anyString()))
                .thenThrow(new HttpStatusException("Fetch failed", 403, LISTING_URL));

        mockMvc.perform(post("/applications/create-from-url")
                        .with(user("existinguser"))
                        .with(csrf())
                        .param("listingUrl", LISTING_URL))
                .andExpect(redirectedUrl("/applications/create"))
                .andExpect(flash().attribute("createFromUrlError", "HTTP 403"));

        assertThat(jobApplicationRepository.findAll()).isEmpty();
    }

    @Test
    void createFromUrlRedirectsWithErrorFlagWhenExtractionFails() throws Exception {
        when(createJobApplicationFromUrlRateLimiter.tryConsume()).thenReturn(true);

        when(jobAdvertDetailsExtractor.extract(anyString()))
                .thenThrow(new RuntimeException("401: Missing Authentication header"));

        mockMvc.perform(post("/applications/create-from-url")
                        .with(user("existinguser"))
                        .with(csrf())
                        .param("listingUrl", LISTING_URL))
                .andExpect(redirectedUrl("/applications/create"))
                .andExpect(flash().attribute("createFromUrlOtherError", true));

        assertThat(jobApplicationRepository.findAll()).isEmpty();
    }

    @Test
    void createFromUrlRedirectsWithErrorFlagWhenRateLimitExceeded() throws Exception {
        when(createJobApplicationFromUrlRateLimiter.tryConsume()).thenReturn(false);

        mockMvc.perform(post("/applications/create-from-url")
                        .with(user("existinguser"))
                        .with(csrf())
                        .param("listingUrl", LISTING_URL))
                .andExpect(redirectedUrl("/applications/create"))
                .andExpect(flash().attribute("createFromUrlError", "Create From Url Rate Limit exceeded"));

        assertThat(jobApplicationRepository.findAll()).isEmpty();

        verifyNoInteractions(jobAdvertDetailsExtractor);
    }
}