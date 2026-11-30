package com.andycknight.joblog.tag;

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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class DeleteTagTest {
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
    void deleteTagDeletesTagSuccessfully() throws Exception {
        mockMvc.perform(
                        delete("/tags/" + this.tag1.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tags"));

        Optional<Tag> reloadedTag = tagRepository.findById(tag1.getId());

        assertThat(reloadedTag).isEmpty();
    }

    @Test
    void deleteTagReturnsHttp404WhenTagBelongsToAnotherUser() throws Exception {
        mockMvc.perform(
                        delete("/tags/" + this.anotherUsersTag.getId())
                                .with(user("existinguser"))
                                .with(csrf())
                )
                .andExpect(status().isNotFound());

        Tag reloadedTag = tagRepository.findById(this.anotherUsersTag.getId())
                .orElseThrow(() -> new AssertionError("Tag " + this.anotherUsersTag.getId() + " no longer exists"));

        assertThat(reloadedTag.getName()).isEqualTo("AnotherTag");
        assertThat(reloadedTag.getDescription()).isEqualTo("Another user's tag");
    }
}