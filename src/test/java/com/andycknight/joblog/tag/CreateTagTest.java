package com.andycknight.joblog.tag;

import com.andycknight.joblog.jobapplication.JobApplication;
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
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CreateTagTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest");

    private void seedTag(Long userId, String name, String description) {
        Tag tag = new Tag(
                userId,
                name,
                description
        );
        tagRepository.save(tag);
    }

    @BeforeEach
    void clearDatabaseAndCreateUser() {
        userRepository.deleteAllInBatch();
        tagRepository.deleteAllInBatch();
        User user = userRepository.save(new User("existinguser", passwordEncoder.encode("existingpassword"), true));
        User user2 = userRepository.save(new User("existinguser2", passwordEncoder.encode("existingpassword"), true));

        seedTag(user.getId(), "Tag1", "The first tag");
        seedTag(user.getId(), "Tag2", "The second tag");
        seedTag(user2.getId(), "AnotherTag", "Another user's tag");
    }


    @Test
    void createTagReturnsHttp302WhenNotLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/tags/create")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void storeTagReturnsHttp302WhenNotLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/tags/create")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void storeTagRedirectsToTagIndexWhenLoggedInAndStoresTheNewTag() throws Exception {
        mockMvc.perform(
                        post("/tags")
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("name", "Example Name")
                                .param("description", "Example Description")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tags"));

        Tag tag = tagRepository.findAll().stream()
                .filter(t -> t.getName().equals("Example Name"))
                .findFirst()
                .orElseThrow();

        assertThat(tag.getDescription()).isEqualTo("Example Description");
    }
}