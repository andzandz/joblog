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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Controller
public class JobApplicationController {
    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;

    public JobApplicationController(JobApplicationRepository jobApplicationRepository, UserRepository users) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.userRepository = users;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleBadParameter(MethodArgumentTypeMismatchException ex) {
        return "redirect:/applications";
    }

    @GetMapping("/applications")
    public String list(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false)
            String status,
            @RequestParam(required = false)
            boolean active,
            @RequestParam(required = false)
            boolean closed,
            Model model) {
        User user = userRepository.findByUsername(principal.getUsername()).orElseThrow();

        model.addAttribute("filter", active ? "active" : closed ? "closed" : status);
        model.addAttribute("jobApplications", this.getJobApplicationsListForUser(user, status, active, closed));

        return "applications/list";
    }

    private List<JobApplication> getJobApplicationsListForUser(User user, String status, boolean active, boolean closed) {
        if(active) {
            return jobApplicationRepository.findByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationStatus[]{
                            JobApplicationStatus.SCREENED,
                            JobApplicationStatus.INTERVIEW_BOOKED,
                            JobApplicationStatus.INTERVIEWED,
                            JobApplicationStatus.JOB_OFFERED,
                            JobApplicationStatus.OFFER_ACCEPTED,
                    }
            );
        }
        else if("applied".equals(status)) {
            return jobApplicationRepository.findByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationStatus[]{JobApplicationStatus.APPLIED}
            );
        }
        else if("saved".equals(status)) {
            return jobApplicationRepository.findByUserIdAndStatusInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationStatus[]{JobApplicationStatus.SAVED, JobApplicationStatus.SAVED_UNAVAILABLE}
            );
        } else if (closed) {
            return jobApplicationRepository.findByUserIdAndClosedByInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationClosedBy[]{JobApplicationClosedBy.COMPANY, JobApplicationClosedBy.CANDIDATE}
            );
        }
        return jobApplicationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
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

        if (!user.getId().equals(jobApplication.getUserId())) {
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

        if (!user.getId().equals(jobApplication.getUserId())) {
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
