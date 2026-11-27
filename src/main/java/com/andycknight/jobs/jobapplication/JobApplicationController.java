package com.andycknight.jobs.jobapplication;

import com.andycknight.jobs.security.RegisterForm;
import com.andycknight.jobs.user.User;
import com.andycknight.jobs.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class JobApplicationController {
    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;

    public JobApplicationController(JobApplicationRepository jobApplicationRepository, UserRepository users) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.userRepository = users;
    }

    @GetMapping("/applications")
    public String list(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userRepository.findByUsername(principal.getUsername()).orElseThrow();
        model.addAttribute("jobApplications", jobApplicationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()));
        return "applications/list";
    }

    @GetMapping("/applications/create")
    public String createForm(@AuthenticationPrincipal UserDetails user, CreateJobApplicationForm createJobApplicationForm) {
        return "applications/create";
    }

    @PostMapping("/applications/create")
    public String create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid CreateJobApplicationForm createJobApplicationForm,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return "applications/create";
        }

        User user = userRepository.findByUsername(principal.getUsername()).orElseThrow();

        JobApplication jobApplication = new JobApplication(
                user.getId(),
                createJobApplicationForm.getCompanyName(),
                createJobApplicationForm.getRecruiterName(),
                createJobApplicationForm.getRole()
        );
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }
}
