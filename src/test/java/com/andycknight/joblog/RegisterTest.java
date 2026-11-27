package com.andycknight.joblog;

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
class RegisterTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository repository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest");

    @BeforeEach
    void clearDatabaseAndCreateUser() {
        repository.deleteAllInBatch();
        repository.save(new User("existinguser", passwordEncoder.encode("existingpassword"), true));
    }

    @Test
    void registerFormRedirectsHomeWhenAlreadyLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/register")
                                .with(user("existinguser"))
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void loginFormRedirectsHomeWhenAlreadyLoggedIn() throws Exception {
        mockMvc.perform(
                        get("/login")
                                .with(user("existinguser"))
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void registerMissingUsernameAndPasswordDisplaysValidation() throws Exception {
        mockMvc.perform(
                        post("/register")
                                .param("username", "")
                                .param("password", "")
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "NotBlank"))
                .andExpect(content().string(containsString("Username is required")))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "password", "Size"))
                .andExpect(content().string(containsString("Password must be between 8 and 50 characters")));

        assertThat(repository.findAll()).size().isEqualTo(1);
    }

    @Test
    void registerShortPasswordDisplaysValidation() throws Exception {
        mockMvc.perform(
                        post("/register")
                                .param("username", "person1")
                                .param("password", "abc")
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "password", "Size"))
                .andExpect(content().string(containsString("Password must be between 8 and 50 characters")));

        assertThat(repository.findAll()).size().isEqualTo(1);
    }

    @Test
    void registerTooLongUsernameAndPasswordDisplaysValidation() throws Exception {
        mockMvc.perform(
                        post("/register")
                                .param("username", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                                .param("password", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "Size"))
                .andExpect(content().string(containsString("Username cannot exceed 50 characters")))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "password", "Size"))
                .andExpect(content().string(containsString("Password must be between 8 and 50 characters")));

        assertThat(repository.findAll()).size().isEqualTo(1);
    }

    @Test
    void registerStoresNewUserCorrectly() throws Exception {
        mockMvc.perform(
                        post("/register")
                                .param("username", "JohnSmith")
                                .param("password", "thepassword")
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("registered", true));

        assertThat(repository.findAll())
                .extracting(User::getUsername)
                .contains("johnsmith");

        User user = repository.findAll().stream()
                .filter(u -> u.getUsername().equals("johnsmith"))
                .findFirst()
                .orElseThrow();

        assertThat(user.getPassword())
                .isNotEqualTo("thepassword");
        assertThat(passwordEncoder.matches("thepassword", user.getPassword()))
                .isTrue();
    }

}