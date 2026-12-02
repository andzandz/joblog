package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.tag.Tag;
import com.andycknight.joblog.tag.TagRepository;
import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;

@Controller
public class JobApplicationController {
    private final JobApplicationRepository jobApplicationRepository;
    private final TagRepository tagRepository;
    private final UserRepository userRepository;

    public JobApplicationController(JobApplicationRepository jobApplicationRepository, TagRepository tagRepository, UserRepository userRepository) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.tagRepository = tagRepository;
        this.userRepository = userRepository;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleBadParameter(MethodArgumentTypeMismatchException ex) {
        return "redirect:/applications";
    }

    @GetMapping("/applications")
    public String index(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false)
            String status,
            @RequestParam(required = false)
            boolean active,
            @RequestParam(required = false)
            boolean closed,
            @RequestParam(required = false)
            Long tag,
            Model model) {
        User user = userRepository.findByUsername(principal.getUsername()).orElseThrow();

        model.addAttribute("filter", active ? "active" : closed ? "closed" : status);
        model.addAttribute("jobApplications", this.getJobApplicationsListForUser(user, status, active, closed, tag));
        model.addAttribute("currentTagId", tag);
        model.addAttribute("tags", this.tagRepository.findByUserIdOrderByNameAsc(user.getId()));

        return "applications/index";
    }

<<<<<<< Updated upstream
    private List<JobApplication> getJobApplicationsListForUser(User user, String status, boolean active, boolean closed) {
        if (active) {
            return jobApplicationRepository.findWithAppliedTagsByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationStatus[]{
                            JobApplicationStatus.SCREENED,
                            JobApplicationStatus.INTERVIEW_BOOKED,
                            JobApplicationStatus.INTERVIEWED,
                            JobApplicationStatus.JOB_OFFERED,
                            JobApplicationStatus.OFFER_ACCEPTED,
                    }
            );
        } else if ("applied".equals(status)) {
            return jobApplicationRepository.findWithAppliedTagsByUserIdAndClosedByNullAndStatusInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationStatus[]{JobApplicationStatus.APPLIED}
            );
        } else if ("saved".equals(status)) {
            return jobApplicationRepository.findWithAppliedTagsByUserIdAndStatusInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationStatus[]{JobApplicationStatus.SAVED, JobApplicationStatus.SAVED_UNAVAILABLE}
            );
        } else if (closed) {
            return jobApplicationRepository.findWithAppliedTagsByUserIdAndClosedByInOrderByCreatedAtDesc(
                    user.getId(),
                    new JobApplicationClosedBy[]{JobApplicationClosedBy.COMPANY, JobApplicationClosedBy.CANDIDATE}
            );
        }
        return jobApplicationRepository.findWithAppliedTagsByUserIdOrderByCreatedAtDesc(user.getId());
=======
    private List<JobApplication> getJobApplicationsListForUser(User user, String status, boolean active, boolean closed, Long tagId) {

        boolean closedByNull = false;
        boolean closedByNotNull = false;

        JobApplicationStatus[] statuses =
                active ? new JobApplicationStatus[] {
                        JobApplicationStatus.SCREENED,
                        JobApplicationStatus.INTERVIEW_BOOKED,
                        JobApplicationStatus.INTERVIEWED,
                        JobApplicationStatus.JOB_OFFERED,
                        JobApplicationStatus.OFFER_ACCEPTED,
                }
                : "applied".equals(status) ? new JobApplicationStatus[] {
                        JobApplicationStatus.APPLIED
                }
                : "saved".equals(status) ? new JobApplicationStatus[] {
                        JobApplicationStatus.SAVED,
                        JobApplicationStatus.SAVED_UNAVAILABLE
                }
                : new JobApplicationStatus[] {};

        if (active) {
            closedByNull = true;
        } else if ("applied".equals(status)) {
            closedByNull = true;
        } else if (closed) {
            closedByNotNull = true;
        }

        JobApplicationFilter filter = new JobApplicationFilter(closedByNull, closedByNotNull, statuses, tagId);

        return jobApplicationRepository.findAll(
                JobApplicationSpecs.matching(user.getId(), filter),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
>>>>>>> Stashed changes
    }

    @GetMapping("/applications/create")
    public String create(@AuthenticationPrincipal UserDetails user, CreateJobApplicationForm createJobApplicationForm) {
        return "applications/create";
    }

    @PostMapping("/applications")
    public String store(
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
    public String edit(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long jobApplicationId, Model model) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        JobApplication jobApplication = jobApplicationRepository.findWithAppliedTagsByIdAndUserId(jobApplicationId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        UpdateJobApplicationForm updateJobApplicationForm = UpdateJobApplicationForm.from(jobApplication);
        updateJobApplicationForm.setTagIds(jobApplication.getAppliedTags().stream().map(Tag::getId).toList());

        model.addAttribute("jobApplication", jobApplication);
        model.addAttribute("updateJobApplicationForm", updateJobApplicationForm);
        model.addAttribute("workplaceTypes", JobApplicationWorkplaceType.values());
        model.addAttribute("employmentTypes", JobApplicationEmploymentType.values());
        model.addAttribute("statuses", JobApplicationStatus.values());
        model.addAttribute("closedByValues", JobApplicationClosedBy.values());
        model.addAttribute("tags", tagRepository.findByUserIdOrderByNameAsc(user.getId()));
        return "applications/edit";
    }

    @PatchMapping("/applications/{jobApplicationId}")
    public String update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long jobApplicationId,
            @Valid UpdateJobApplicationForm updateJobApplicationForm,
            BindingResult bindingResult,
            Model model
    ) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        JobApplication jobApplication = jobApplicationRepository.findWithAppliedTagsByIdAndUserId(jobApplicationId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (bindingResult.hasErrors()) {
            model.addAttribute("jobApplication", jobApplication);
            model.addAttribute("updateJobApplicationForm", updateJobApplicationForm);
            model.addAttribute("workplaceTypes", JobApplicationWorkplaceType.values());
            model.addAttribute("employmentTypes", JobApplicationEmploymentType.values());
            model.addAttribute("statuses", JobApplicationStatus.values());
            model.addAttribute("closedByValues", JobApplicationClosedBy.values());
            return "applications/edit";
        }

        // Tags
        updateJobApplicationForm.applyTo(
                jobApplication,
                new HashSet<>(
                    tagRepository.findByIdInAndUserId(
                            updateJobApplicationForm.getTagIds(),
                            user.getId()
                    )
                )
        );
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }
}
