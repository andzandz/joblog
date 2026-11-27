package com.andycknight.joblog.security;

import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.userdetails.UserDetails;

@Controller
public class AuthController {

    final PasswordEncoder passwordEncoder;
    final UserRepository userRepository;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
    }

    @GetMapping("/register")
    public String registerForm(@AuthenticationPrincipal UserDetails user, RegisterForm registerForm) {
        return user != null ? "redirect:/" : "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam(name = "username") String username,
            @RequestParam(name = "password") String password,
            RedirectAttributes attributes,
            @Valid RegisterForm registerForm,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return "register";
        }

        User user = new User(
                username.toLowerCase(),
                this.passwordEncoder.encode(password),
                true
        );
        userRepository.save(user);

        // RedirectAttributes attributes
        attributes.addFlashAttribute("registered", true);

        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal UserDetails user) {
        return user != null ? "redirect:/" : "login";
    }
}
