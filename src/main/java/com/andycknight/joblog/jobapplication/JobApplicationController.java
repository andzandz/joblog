package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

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
                createJobApplicationForm.getRole(),
                createJobApplicationForm.getLocation(),
                createJobApplicationForm.getWorkplaceType(),
                createJobApplicationForm.getEmploymentType(),
                createJobApplicationForm.getListingUrl()
        );
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }

    @GetMapping("/applications/{jobApplicationId}/edit")
    public String editForm(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long jobApplicationId, Model model) {
        JobApplication jobApplication = jobApplicationRepository.findById(jobApplicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if(!user.getId().equals(jobApplication.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        UpdateJobApplicationForm updateJobApplicationForm = UpdateJobApplicationForm.from(jobApplication);

        model.addAttribute("jobApplication", jobApplication);
        model.addAttribute("updateJobApplicationForm", updateJobApplicationForm);
        model.addAttribute("workplaceTypes", JobApplicationWorkplaceType.values());
        model.addAttribute("employmentTypes", JobApplicationEmploymentType.values());
        model.addAttribute("statuses", JobApplicationStatus.values());
        model.addAttribute("closedByValues", JobApplicationClosedBy.values());
        return "applications/edit";
    }

    @PostMapping("/applications/{jobApplicationId}/update")
    public String update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long jobApplicationId,
            @Valid UpdateJobApplicationForm updateJobApplicationForm,
            BindingResult bindingResult,
            Model model
    ) {
        JobApplication jobApplication = jobApplicationRepository.findById(jobApplicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if(!user.getId().equals(jobApplication.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("jobApplication", jobApplication);
            model.addAttribute("updateJobApplicationForm", updateJobApplicationForm);
            model.addAttribute("workplaceTypes", JobApplicationWorkplaceType.values());
            model.addAttribute("employmentTypes", JobApplicationEmploymentType.values());
            model.addAttribute("statuses", JobApplicationStatus.values());
            model.addAttribute("closedByValues", JobApplicationClosedBy.values());
            return "applications/edit";
        }

        updateJobApplicationForm.applyTo(jobApplication);
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }
}
