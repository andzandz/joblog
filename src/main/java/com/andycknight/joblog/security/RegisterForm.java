package com.andycknight.joblog.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

public class RegisterForm {
    @Setter
    @Getter
    @NotNull
    @NotBlank(message = "Username is required")
    @Size(max=50, message = "Username cannot exceed {max} characters")
    private String username;

    @Setter
    @Getter
    @Size(min=8, max=50, message="Password must be between {min} and {max} characters")
    private String password;

    public String toString() {
        return "RegisterForm(Username: " + this.username + ")";
    }
}