package com.andycknight.joblog.tag;

import com.andycknight.joblog.jobapplication.JobApplication;
import com.andycknight.joblog.jobapplication.JobApplicationStatus;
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
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class EditTagTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TagRepository tagRepository;

    private Tag tag1;
    private Tag anotherUsersTag;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest");

    private Tag seedTag(Long userId, String name, String description) {
        Tag tag = new Tag(
                userId,
                name,
                description
        );
        tagRepository.save(tag);

        return tag;
    }

    @BeforeEach
    void clearDatabaseAndCreateUser() {
        userRepository.deleteAllInBatch();
        tagRepository.deleteAllInBatch();
        User user = userRepository.save(new User("existinguser", passwordEncoder.encode("existingpassword"), true));
        User user2 = userRepository.save(new User("existinguser2", passwordEncoder.encode("existingpassword"), true));

        this.tag1 = seedTag(user.getId(), "Tag1", "The first tag");
        seedTag(user.getId(), "Tag2", "The second tag");
        this.anotherUsersTag = seedTag(user2.getId(), "AnotherTag", "Another user's tag");
    }

    @Test
    void editTagReturnsHttp302WhenNotLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/tags/" + this.tag1.getId() + "/edit")
                )
                .andExpect(status().is(302))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void editTagReturnsHttp404WhenTryingToEditAnotherUsersTag() throws Exception {
        mockMvc.perform(
                        get("/tags/" + this.anotherUsersTag.getId() + "/edit")
                                .with(user("existinguser"))
                )
                .andExpect(status().is(404));
    }

    @Test
    void editTagDisplaysEditFormForValidTag() throws Exception {
        mockMvc.perform(
                        get("/tags/" + this.tag1.getId() + "/edit")
                                .with(user("existinguser"))
                )
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "<form ",
                        "Tag1",
                        "The first tag",
                        "</form>"
                )));
    }

    @Test
    void updateTagShowsValidationErrorWhenNameMissing() throws Exception {
        mockMvc.perform(
                        patch("/tags/" + this.tag1.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("description", "Updated Description")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("tags/edit"))
                .andExpect(model().attributeHasFieldErrorCode("tagForm", "name", "NotBlank"))
                .andExpect(content().string(containsString("Name is required")));

        Tag reloadedTag = tagRepository.findById(tag1.getId())
                .orElseThrow(() -> new AssertionError("Tag " + tag1.getId() + " no longer exists"));

        assertThat(reloadedTag.getName()).isEqualTo("Tag1");
        assertThat(reloadedTag.getDescription()).isEqualTo("The first tag");
    }

    @Test
    void updateTagUpdatesTagSuccessfully() throws Exception {
        mockMvc.perform(
                        patch("/tags/" + this.tag1.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("name", "Updated Name")
                                .param("description", "Updated Description")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tags"));

        Tag reloadedTag = tagRepository.findById(tag1.getId())
                .orElseThrow(() -> new AssertionError("Tag " + tag1.getId() + " no longer exists"));

        assertThat(reloadedTag.getName()).isEqualTo("Updated Name");
        assertThat(reloadedTag.getDescription()).isEqualTo("Updated Description");
    }

    @Test
    void updateTagReturnsHttp404WhenTagBelongsToAnotherUser() throws Exception {
        mockMvc.perform(
                        patch("/tags/" + this.anotherUsersTag.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                                .param("name", "Updated Name")
                                .param("description", "Updated Description")
                )
                .andExpect(status().isNotFound());

        Tag reloadedTag = tagRepository.findById(this.anotherUsersTag.getId())
                .orElseThrow(() -> new AssertionError("Tag " + this.anotherUsersTag.getId() + " no longer exists"));

        assertThat(reloadedTag.getName()).isEqualTo("AnotherTag");
        assertThat(reloadedTag.getDescription()).isEqualTo("Another user's tag");
    }
}